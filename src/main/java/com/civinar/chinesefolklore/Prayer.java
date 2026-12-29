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
    static final TagKey<EntityType<?>> SPIRITS = TagKey.create(Registries.ENTITY_TYPE, id("supernatural"));
    static final DeferredHolder<MobEffect, MobEffect> PROTECTION = IncenseAura.EFFECTS.register("prayer",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xe7b854) {});
    static final int SHRINE_DURATION = 24000;
    private static final String SHRINE_UNTIL = ID + ".shrineUntil";
    static final DeferredHolder<MobEffect, MobEffect> SHRINE = IncenseAura.EFFECTS.register("shrine_blessing",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x67c9a6) {});
    static void register() {}
    static void bless(Player p) {
        p.getPersistentData().putLong(SHRINE_UNTIL, p.level().getGameTime() + SHRINE_DURATION);
        p.addEffect(new MobEffectInstance(SHRINE, SHRINE_DURATION, 0, false, false, true));
    }
    static void grant(Player p) {
        p.getPersistentData().putLong(UNTIL, p.level().getGameTime() + DURATION);
        p.addEffect(new MobEffectInstance(PROTECTION, DURATION, 0, false, false, true));
    }
    // Reconcile the visible countdown with world time after a disconnect.
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        var p = event.getEntity();
        reconcile(p, PROTECTION, UNTIL, DURATION);
        reconcile(p, SHRINE, SHRINE_UNTIL, SHRINE_DURATION);
    }
    private static void reconcile(Player p, DeferredHolder<MobEffect, MobEffect> effect, String key, int duration) {
        var data = p.getPersistentData();
        if (!p.hasEffect(effect) || !data.contains(key)) return;
        long left = data.getLong(key) - p.level().getGameTime();
        p.removeEffect(effect);
        if (left > 0) p.addEffect(new MobEffectInstance(effect, (int)Math.min(left, duration), 0, false, false, true));
        else data.remove(key);
    }
    @SubscribeEvent public static void protect(LivingDamageEvent.Pre event) {
        var attacker = event.getSource().getEntity();
        if (!(event.getEntity() instanceof Player p) || event.getNewDamage()<=0) return;
        int reduction=attacker!=null && p.hasEffect(PROTECTION) && attacker.getType().is(SPIRITS) ? 5 : 0;
        if (attacker != null && attacker.getType().is(SPIRITS) && Garments.YELLOW.full(p)) reduction += 15;
        if (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FALL) && Garments.GUARD.full(p)) reduction += 20;
        if (attacker!=null) reduction+=Ornament.reduction(Ornament.worn(p),attacker);
        if (p.hasEffect(Charm.SHELTER)) {
            reduction+=15;
            if (p.level() instanceof net.minecraft.server.level.ServerLevel w) Charm.glint(w,p);
        }
        if (reduction>0) event.setNewDamage(event.getNewDamage() * (100-Math.min(40,reduction))/100f);
    }
}
