package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

@EventBusSubscriber(modid = ID)
public final class Prayer {
    static final int COST = 2, DURATION = 12000;
    private static final String UNTIL = ID + ".prayerUntil";
    private static final TagKey<EntityType<?>> SPIRITS = TagKey.create(Registries.ENTITY_TYPE, id("supernatural"));
    static final DeferredHolder<MobEffect, MobEffect> PROTECTION = IncenseAura.EFFECTS.register("prayer",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xe7b854) {});
    static void register() {}
    static void grant(Player p) {
        p.getPersistentData().putLong(UNTIL, p.level().getGameTime() + DURATION);
        p.addEffect(new MobEffectInstance(PROTECTION, DURATION, 0, false, false, true));
    }
    // Reconcile the visible countdown with world time after a disconnect.
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        var p = event.getEntity();
        if (!p.hasEffect(PROTECTION) || !p.getPersistentData().contains(UNTIL)) return;
        long left = p.getPersistentData().getLong(UNTIL) - p.level().getGameTime();
        p.removeEffect(PROTECTION);
        if (left > 0) p.addEffect(new MobEffectInstance(PROTECTION, (int)Math.min(left, DURATION), 0, false, false, true));
    }
    @SubscribeEvent public static void protect(LivingDamageEvent.Pre event) {
        var attacker = event.getSource().getEntity();
        if (attacker != null && event.getEntity() instanceof Player p && p.hasEffect(PROTECTION)
                && attacker.getType().is(SPIRITS)) event.setNewDamage(event.getNewDamage() * .95f);
    }
}
