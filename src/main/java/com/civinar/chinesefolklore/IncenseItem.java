package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

final class IncenseItem extends BlockItem {
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ID);
    private static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> EXPIRES = COMPONENTS.registerComponentType(
            "burn_until", b -> b.persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));
    static final DeferredItem<Lit> LIT = ITEMS.register("lit_incense", Lit::new);
    static void register(IEventBus bus) {
        ITEMS.register("incense", IncenseItem::new);
        COMPONENTS.register(bus);
        IncenseAura.EFFECTS.register(bus);
    }
    IncenseItem() { super(INCENSE.get(), new Item.Properties()); }

    static boolean active(ItemStack stack, Level world) {
        return stack.is(LIT.get()) && stack.getOrDefault(EXPIRES.get(), 0L) > world.getGameTime();
    }
    static void useIgniter(ItemStack stack, Player player, InteractionHand hand) {
        if (stack.is(Items.FIRE_CHARGE)) stack.consume(1, player);
        else stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack bundle = player.getItemInHand(hand);
        ItemStack igniter = player.getOffhandItem();
        if (hand != InteractionHand.MAIN_HAND || !(igniter.is(Items.FLINT_AND_STEEL) || igniter.is(Items.FIRE_CHARGE))) {
            return InteractionResultHolder.pass(bundle);
        }
        if (level instanceof ServerLevel server) {
            if (bundle.getCount() > 1 && player.getInventory().getFreeSlot() == -1) return InteractionResultHolder.fail(bundle);
            ItemStack lit = new ItemStack(LIT.get());
            lit.set(EXPIRES.get(), server.getGameTime() + IncenseEntity.LIFETIME);
            useIgniter(igniter, player, InteractionHand.OFF_HAND);
            ItemStack rest = bundle.copyWithCount(bundle.getCount() - 1);
            if (!rest.isEmpty()) player.getInventory().setItem(player.getInventory().getFreeSlot(), rest);
            server.playSound(null, player.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 1, 1);
            return InteractionResultHolder.consume(lit);
        }
        return InteractionResultHolder.success(bundle);
    }

    static final class Lit extends Item {
        Lit() { super(new Properties().stacksTo(1)); }
        @Override public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean selected) {
            if (!(level instanceof ServerLevel server) || !(owner instanceof Player player)) return;
            if (!stack.has(EXPIRES.get())) stack.set(EXPIRES.get(), level.getGameTime() + IncenseEntity.LIFETIME);
            long left = stack.get(EXPIRES.get()) - level.getGameTime();
            if (left <= 0) {
                stack.shrink(1);
                player.getInventory().placeItemBackInInventory(new ItemStack(ASH.get()));
            } else if (left % 160 == 0 && (selected || player.getOffhandItem() == stack)) {
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, player.getX(), player.getEyeY() - .3, player.getZ(), 1, 0, 0, 0, .01);
            }
        }
        @Override public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
            if (!entity.level().isClientSide && stack.has(EXPIRES.get()) && !active(stack, entity.level())) {
                entity.setItem(new ItemStack(ASH.get()));
            }
            return false;
        }
    }
}
