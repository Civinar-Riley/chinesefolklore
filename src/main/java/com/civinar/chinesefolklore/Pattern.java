package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredItem;

/** The trace index is persisted in the player's mastery bitset. Entries must stay in this order. */
enum Pattern {
    SEAL(null, () -> Fuzhou.SEAL.get(), () -> Fuzhou.DOG_BLOOD.get()),
    BLAST(null, () -> Fuzhou.BLAST.get(), () -> Items.GUNPOWDER),
    REVEAL("revelation", () -> Revelation.CHARM.get(), () -> Items.GLOWSTONE_DUST),
    WARD("houseWard", () -> HouseWard.PAPER.get(), () -> PLANKS.get().asItem()),
    SWIFT("swift", () -> Swiftness.CHARM.get(), () -> Items.FEATHER),
    CLEANSE("cleanse", () -> Charm.CLEANSE.get(), () -> RICE.get()),
    GUARD("guard", () -> Charm.GUARD.get(), () -> Items.IRON_NUGGET),
    THUNDER("thunder", () -> Charm.THUNDER.get(), () -> Items.COPPER_INGOT);

    static final Pattern[] ALL=values();
    final String key;
    final Supplier<? extends Item> charm, ingredient;
    final DeferredItem<Scroll> scroll;
    Pattern(String key, Supplier<? extends Item> charm, Supplier<? extends Item> ingredient) {
        this.key=key;
        this.charm=charm;
        this.ingredient=ingredient;
        scroll=key==null ? null : ITEMS.register(name().toLowerCase(java.util.Locale.ROOT)+"_scroll", () -> new Scroll(this));
    }
    boolean known(Player p) { return key==null || Handbook.knowledge(p).getBoolean(key); }
    static Pattern match(FuzhouRecipe recipe, ItemStack extra) {
        for (var pattern:ALL) {
            if (recipe==null ? extra.is(pattern.ingredient.get()) : recipe.result().is(pattern.charm.get())) return pattern;
        }
        return SEAL;
    }
    static final class Scroll extends Item {
        private final Pattern pattern;
        Scroll(Pattern pattern) {
            super(new Properties().stacksTo(16));
            this.pattern=pattern;
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            var stack=p.getItemInHand(hand);
            if (p.isSpectator() || !p.isAlive()) return InteractionResultHolder.pass(stack);
            if (!level.isClientSide) {
                if (pattern.known(p)) {
                    p.displayClientMessage(Fuzhou.msg("scroll_known"),true);
                    return InteractionResultHolder.fail(stack);
                }
                Handbook.knowledge(p).putBoolean(pattern.key,true);
                p.displayClientMessage(Fuzhou.msg("scroll_read",pattern.charm.get().getDescription(),pattern.ingredient.get().getDescription()),true);
                stack.consume(1,p);
            }
            return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
        }
        @Override public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
            if (!level.isClientSide && entity instanceof Player p && !p.isSpectator() && p.tickCount%20==0
                    && !Handbook.knowledge(p).getBoolean("scrollHint")) {
                Handbook.knowledge(p).putBoolean("scrollHint",true);
                p.displayClientMessage(Fuzhou.msg("scroll_hint"),true);
            }
        }
    }
}
