package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static net.minecraft.world.item.ArmorItem.Type.*;
import java.util.*;
import java.util.function.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.registries.*;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

@EventBusSubscriber(modid = ID)
public enum Garments {
    INDIGO("indigo", 16, 16, 2, 5, 4, 2),
    YELLOW("yellow", 22, 18, 3, 7, 5, 3),
    GUARD("guard", 25, 14, 2, 7, 5, 2),
    OFFICIAL("official", 22, 12, 2, 6, 5, 2),
    CROCODILE("crocodile", 20, 12, 2, 5, 4, 2);

    static final List<ArmorItem.Type> PARTS = List.of(HELMET, CHESTPLATE, LEGGINGS, BOOTS);
    static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ID);
    static final DeferredItem<Item> INDIGO_CLOTH = ITEMS.registerSimpleItem("indigo_cloth");
    static final DeferredItem<Item> YELLOW_CLOTH = ITEMS.registerSimpleItem("yellow_cloth");
    static final DeferredItem<SwordItem> SABER = ITEMS.register("xiuchun_saber", () ->
            new SwordItem(RitualWeapons.Material.SABER, new Item.Properties().attributes(
                    SwordItem.createAttributes(RitualWeapons.Material.SABER, 6, -2.2f))));
    final String key;
    final int durability, enchantment;
    final Map<ArmorItem.Type, Integer> armor;
    final Map<ArmorItem.Type, DeferredItem<ArmorItem>> pieces = new EnumMap<>(ArmorItem.Type.class);

    Garments(String key, int durability, int enchantment, int head, int chest, int legs, int feet) {
        this.key = key;
        this.durability = durability;
        this.enchantment = enchantment;
        armor = Map.of(HELMET, head, CHESTPLATE, chest, LEGGINGS, legs, BOOTS, feet);
    }
    private Item repair() {
        return switch (this) {
            case INDIGO -> INDIGO_CLOTH.get();
            case YELLOW -> YELLOW_CLOTH.get();
            case GUARD -> Items.BLACK_WOOL;
            case OFFICIAL -> Items.RED_WOOL;
            case CROCODILE -> Wildlife.HIDE.get();
        };
    }
    static void register(IEventBus bus) {
        for (String name : List.of("black_cloth", "scarlet_cloth", "embroidery")) ITEMS.registerSimpleItem(name);
        for (var suit : values()) {
            var material = MATERIALS.register(suit.key, () -> new ArmorMaterial(suit.armor, suit.enchantment,
                    SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(suit.repair()),
                    List.of(new ArmorMaterial.Layer(id(suit.key))), 0, 0));
            for (var part : PARTS) {
                suit.pieces.put(part, ITEMS.<ArmorItem>register(suit.key + "_" + part.getName(), () ->
                        suit == CROCODILE ? new Piece(suit, material, part) : new Robe(suit, material, part)));
            }
        }
        MATERIALS.register(bus);
    }
    private boolean matches(Player player, ArmorItem.Type part) {
        return player.getItemBySlot(part.getSlot()).getItem() instanceof Piece piece && piece.suit == this && piece.getType() == part;
    }
    int count(Player player) {
        int n = 0;
        for (var part : PARTS) if (matches(player, part)) n++;
        return n;
    }
    public boolean full(Player player) {
        return matches(player, CHESTPLATE) && matches(player, HELMET) && matches(player, LEGGINGS) && matches(player, BOOTS);
    }
    static class Piece extends ArmorItem {
        final Garments suit;
        Piece(Garments suit, Holder<ArmorMaterial> material, Type part) {
            super(material, part, new Properties().durability(part.getDurability(suit.durability)));
            this.suit = suit;
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flags) {
            lines.add(Fuzhou.msg(suit.key + "_set").copy().withStyle(ChatFormatting.GOLD));
            lines.add(Fuzhou.msg(suit.key + "_bonus").copy().withStyle(ChatFormatting.AQUA));
            lines.add(Fuzhou.msg("suit_repair", suit.repair().getDescription()).copy().withStyle(ChatFormatting.GRAY));
        }
    }
    static final class Robe extends Piece implements GeoItem {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        Robe(Garments suit, Holder<ArmorMaterial> material, Type part) { super(suit, material, part); }
        @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
        @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
        @Override public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) { consumer.accept(new RobeRenderer()); }
    }

    static boolean conserve(Player player) { return INDIGO.full(player) && player.getRandom().nextInt(5) == 0; }
    static int inkCost(Player player, int count) {
        int spent = count;
        if (INDIGO.full(player)) for (int i = 0; i < count; i++) if (player.getRandom().nextInt(5) == 0) spent--;
        return spent;
    }
    private static final AttributeModifier SWIFT = bonus("guard_stride", .10);
    private static final AttributeModifier QUICK = bonus("guard_strike", .05);
    private static final AttributeModifier SWIM = bonus("crocodile_swim", .25);
    private static AttributeModifier bonus(String name, double value) {
        return new AttributeModifier(id(name), value, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }
    private static void toggle(AttributeInstance stat, AttributeModifier bonus, boolean enabled) {
        if (stat == null || stat.hasModifier(bonus.id()) == enabled) return;
        if (enabled) stat.addTransientModifier(bonus);
        else stat.removeModifier(bonus.id());
    }
    @SubscribeEvent public static void change(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof Player player && event.getSlot().isArmor() && !player.level().isClientSide) refresh(player);
    }
    static void refresh(Player player) {
        boolean guard = GUARD.full(player);
        toggle(player.getAttribute(Attributes.MOVEMENT_SPEED), SWIFT, guard);
        toggle(player.getAttribute(Attributes.ATTACK_SPEED), QUICK, guard);
        toggle(player.getAttribute(NeoForgeMod.SWIM_SPEED), SWIM, CROCODILE.full(player));
        if (player.getAirSupply() > player.getMaxAirSupply()) player.setAirSupply(player.getMaxAirSupply());
    }
    @SubscribeEvent public static void attack(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)) return;
        if (YELLOW.full(player) && event.getEntity().getType().is(Prayer.SPIRITS)) event.setAmount(event.getAmount() * 1.1f);
        else if (event.getSource().is(DamageTypes.PLAYER_ATTACK) && player.getMainHandItem().is(SABER.get()) && GUARD.full(player))
            event.setAmount(event.getAmount() * 1.05f);
    }
    // Use the price after demand, reputation and Hero of the Village, before vanilla opens the screen.
    public static void discount(MerchantOffer offer) {
        if (!offer.getBaseCostA().is(Items.EMERALD)) return;
        int base = offer.getBaseCostA().getCount();
        int demand = Math.max(0, (int)Math.floor(base * offer.getDemand() * offer.getPriceMultiplier()));
        int price = Math.max(1, offer.getCostA().getCount() * 85 / 100);
        offer.setSpecialPriceDiff(price - base - demand);
    }
}
