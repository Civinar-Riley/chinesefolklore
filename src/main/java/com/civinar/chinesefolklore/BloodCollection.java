package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.Fuzhou.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = ChineseFolklore.ID)
public final class BloodCollection {
    static final String NEXT = ChineseFolklore.ID + ".next_bottle";
    @SubscribeEvent public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (!event.getItemStack().is(Items.GLASS_BOTTLE) || !(event.getTarget() instanceof Animal animal)
                || !(animal instanceof Chicken || animal instanceof BlackDog || animal instanceof Deer)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getLevel().isClientSide) collect(event.getEntity(), event.getHand(), animal);
    }
    static boolean collect(Player player, InteractionHand hand, Animal animal) {
        if (!player.getItemInHand(hand).is(Items.GLASS_BOTTLE) || player.isSpectator() || !animal.isAlive()) return false;
        long now = animal.level().getGameTime();
        boolean dog = animal instanceof BlackDog;
        boolean chicken = animal instanceof Chicken;
        if (!dog && !chicken && !(animal instanceof Deer)) return false;
        if (animal.isBaby()) return deny(player, "young");
        if (animal instanceof BlackDog pet && pet.isTame() && !player.getUUID().equals(pet.getOwnerUUID())) return deny(player, "owner");
        if (!chicken && animal.getHealth() <= 6) return deny(player, "health");
        long left = animal.getPersistentData().getLong(NEXT) - now;
        if (left > 0) return deny(player, "wait", (left + 19) / 20);
        animal.getPersistentData().putLong(NEXT, now + (chicken ? 1200 : 600));
        if (!chicken) animal.setHealth(animal.getHealth() - 2);
        player.setItemInHand(hand, ItemUtils.createFilledResult(player.getItemInHand(hand), player,
                new ItemStack(dog ? DOG_BLOOD.get() : chicken ? CHICKEN_BLOOD.get() : Wildlife.BLOOD.get())));
        animal.level().playSound(null, animal.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, .6f, .9f);
        return true;
    }
    private static boolean deny(Player player, String key, Object... args) {
        player.displayClientMessage(msg(key, args), true);
        return false;
    }
}
