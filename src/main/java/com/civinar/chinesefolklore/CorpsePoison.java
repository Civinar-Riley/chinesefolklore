package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

@EventBusSubscriber(modid = ID)
public final class CorpsePoison {
    static final DeferredHolder<MobEffect, MobEffect> POISON = IncenseAura.EFFECTS.register("corpse_poison",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x536c48) {});
    private static final String END = ID + ".poisonEnd", REST = ID + ".riceUntil";
    private static final AttributeModifier WEAK = new AttributeModifier(id("poison_weak"), -4, AttributeModifier.Operation.ADD_VALUE);
    private static final AttributeModifier SLOW = new AttributeModifier(id("poison_slow"), -.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    static void register() {}

    @SubscribeEvent public static void bite(LivingDamageEvent.Post e) {
        if (e.getEntity() instanceof Player p && p.level() instanceof ServerLevel && e.getNewDamage() > 0 && p.isAlive()
                && e.getSource().getDirectEntity() instanceof QingZombie && p.getRandom().nextInt(100) < POISON_RATE.get()) infect(p);
    }
    static void infect(Player p) {
        if (!POISON_ENABLED.get() || p.isSpectator() || p.isCreative()) return;
        var effect = p.getEffect(POISON);
        if (effect == null ? p.hasEffect(Prayer.SHRINE) : effect.getAmplifier() >= 2) return;
        if (effect == null && Garments.YELLOW.full(p) && p.getRandom().nextBoolean()) return;
        stage(p, effect == null ? 0 : effect.getAmplifier()+1, p.level().getGameTime() + STAGE_SECONDS.get()*20L);
    }
    private static void stage(Player p, int amp, long end) {
        p.getPersistentData().putLong(END, end);
        // The icon counts this stage down. Timers use server uptime across reconnects.
        p.removeEffect(POISON);
        p.addEffect(new MobEffectInstance(POISON, (int)(end-p.level().getGameTime())+1, amp, false, false, true));
        modifiers(p, amp, p.level().getGameTime());
    }
    static void reduce(Player p) {
        if (!p.hasEffect(POISON)) return;
        long now = p.level().getGameTime();
        long end = p.getPersistentData().getLong(END);
        if (end <= now) {
            update(p, now);
            end = p.getPersistentData().getLong(END);
        }
        var illness = p.getEffect(POISON);
        if (illness == null) return;
        if (illness.getAmplifier() == 0) cure(p);
        else stage(p, illness.getAmplifier() - 1, end);
    }
    static void relieve(Player p) {
        long now = p.level().getGameTime();
        if (p.hasEffect(POISON) && p.getPersistentData().getLong(REST) <= now) {
            p.getPersistentData().putLong(REST, now+300);
            modifiers(p,-1,now);
        }
    }
    static boolean cure(Player p) {
        var data = p.getPersistentData();
        data.remove(REST); data.remove(END);
        modifiers(p,-1,0);
        return p.removeEffect(POISON);
    }
    private static void toggle(AttributeInstance value, AttributeModifier modifier, boolean active) {
        if (active && !value.hasModifier(modifier.id())) value.addTransientModifier(modifier);
        if (!active && value.hasModifier(modifier.id())) value.removeModifier(modifier.id());
    }
    private static void modifiers(Player p, int amp, long now) {
        boolean ill = now >= p.getPersistentData().getLong(REST);
        toggle(p.getAttribute(Attributes.ATTACK_DAMAGE), WEAK, ill && (amp == 0 || amp == 1));
        toggle(p.getAttribute(Attributes.MOVEMENT_SPEED), SLOW, ill && amp == 1);
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post e) {
        Player player = e.getEntity();
        if (player.level() instanceof ServerLevel && player.getPersistentData().contains(END)) update(player, player.level().getGameTime());
    }
    static void update(Player p, long now) {
        var data = p.getPersistentData();
        var effect = p.getEffect(POISON);
        if (effect == null || !POISON_ENABLED.get()) { cure(p); return; }
        long end = data.getLong(END);
        int amp = effect.getAmplifier();
        while (now >= end) {
            if (++amp > 2) { cure(p); return; }
            end += STAGE_SECONDS.get()*20L;
        }
        if (amp != effect.getAmplifier() || Math.abs(effect.getDuration() - (end-now)) > 2) stage(p,amp,end);
        modifiers(p,amp,now);
        if (data.getLong(REST) > now) return;
        if (now%40 == 0 && p.level() instanceof ServerLevel w)
            w.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,p.getX(),p.getY(.6),p.getZ(),3,.25,.25,.25,.01);
        if (amp == 2) {
            p.causeFoodExhaustion(.005f);
            if ((end-now)%100 == 1 && p.getHealth() > 1) p.hurt(p.damageSources().magic(),Math.min(1,p.getHealth()-1));
        }
    }
}
