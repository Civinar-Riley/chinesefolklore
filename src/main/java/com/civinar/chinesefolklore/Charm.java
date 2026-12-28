package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.registries.*;
import org.joml.Vector3f;

final class Charm extends Item {
    static final DeferredItem<Charm> CLEANSE=ITEMS.register("cleanse_talisman", () -> new Charm(16,100));
    static final DeferredItem<Charm> GUARD=ITEMS.register("guard_talisman", () -> new Charm(16,600));
    static final DeferredItem<Charm> THUNDER=ITEMS.register("thunder_talisman", () -> new Charm(8,300));
    static final DeferredHolder<MobEffect,MobEffect> SHELTER=IncenseAura.EFFECTS.register("shelter", () ->
            new MobEffect(MobEffectCategory.BENEFICIAL,0xffca59) {});
    private static final TagKey<EntityType<?>> KINGS=TagKey.create(Registries.ENTITY_TYPE,id("corpse_kings"));
    private static final DustParticleOptions GOLD=new DustParticleOptions(new Vector3f(1,.8f,.31f),1);
    private static final DustParticleOptions BLUE=new DustParticleOptions(new Vector3f(.48f,.85f,1),1.5f);
    private final int cooldown;
    static void register() {}
    private Charm(int stack, int cooldown) { super(new Properties().stacksTo(stack)); this.cooldown=cooldown; }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        var stack=p.getItemInHand(hand);
        return new InteractionResultHolder<>(interactLivingEntity(stack,p,p,hand),stack);
    }
    @Override public InteractionResult interactLivingEntity(ItemStack stack, Player p, LivingEntity entity, InteractionHand hand) {
        boolean thunder=this==THUNDER.get();
        if (!thunder && !(entity instanceof Player)) return InteractionResult.PASS;
        if (!p.isAlive() || p.isSpectator() || p.getCooldowns().isOnCooldown(this)
                || !entity.isAlive() || entity.isSpectator()) return InteractionResult.FAIL;
        if (p.level() instanceof ServerLevel w) {
            if (thunder) {
                if (!strike(w,p)) {
                    p.displayClientMessage(Fuzhou.msg("thunder_miss"),true);
                    return InteractionResult.FAIL;
                }
            } else if (this==CLEANSE.get()) {
                var target=(Player)entity;
                boolean cured=CorpsePoison.cure(target);
                if (!target.removeEffect(Sealing.FEAR) && !cured) {
                    p.displayClientMessage(Fuzhou.msg("cleanse_miss"),true);
                    return InteractionResult.FAIL;
                }
                w.sendParticles(ParticleTypes.END_ROD,target.getX(),target.getY()+1,target.getZ(),9,.25,.45,.25,.02);
                KingTrials.support(p,target);
                glint(w,target);
            } else if (!entity.addEffect(new MobEffectInstance(SHELTER,900,0,false,false,true),p)) return InteractionResult.FAIL;
            stack.consume(1,p);
            p.getCooldowns().addCooldown(this,cooldown);
        }
        return InteractionResult.sidedSuccess(p.level().isClientSide);
    }
    static void glint(ServerLevel level, Player p) {
        for (int i=0;i<12;i++) {
            double a=i*Math.PI/6;
            level.sendParticles(GOLD,p.getX()+.6*Math.cos(a),p.getY()+1+.15*(i%2),p.getZ()+.6*Math.sin(a),1,0,0,0,0);
        }
    }
    static boolean valid(Player caster, LivingEntity mob) {
        return mob instanceof Mob && mob.isAlive() && !mob.isInvulnerable() && !mob.isAlliedTo(caster)
                && !(mob instanceof Taoist) && !Sealing.protectedTarget(mob)
                && !(mob instanceof TamableAnimal pet && pet.isTame()) && !(mob instanceof AbstractHorse horse && horse.isTamed());
    }
    static int damage(LivingEntity target) {
        return target.getType().is(KINGS) ? 30 : target.getType().is(Prayer.SPIRITS) ? 20 : 12;
    }
    private static boolean strike(ServerLevel w, Player p) {
        Vec3 start=p.getEyePosition(), end=p.pick(20,1,false).getLocation();
        var hit=ProjectileUtil.getEntityHitResult(p,start,end,new AABB(start,end).inflate(1),
                e -> !e.isSpectator() && e.isPickable(),400.001);
        if (hit==null || !(hit.getEntity() instanceof LivingEntity target) || !valid(p,target)) return false;
        var source=w.damageSources().indirectMagic(p,p);
        var center=target.position();
        if (!target.hurt(source,damage(target))) return false;
        for (var other:w.getEntitiesOfClass(Mob.class,new AABB(center,center).inflate(3.1),
                m -> m!=target && m instanceof Enemy && valid(p,m) && m.distanceToSqr(center)<=9)) {
            other.hurt(source,damage(other)*.5f);
        }
        // A narrow arc and sparks, without summoning a vanilla lightning entity or lighting the sky.
        for (int i=0;i<32;i++) {
            double t=i/8., dx=.23*Math.sin(t*5), dz=.16*Math.cos(t*4);
            w.sendParticles(BLUE,center.x+dx,center.y+t,center.z+dz,1,0,0,0,0);
        }
        w.sendParticles(ParticleTypes.ELECTRIC_SPARK,center.x,center.y+.3,center.z,20,.5,.1,.5,.12);
        w.playSound(null,center.x,center.y,center.z,SoundEvents.TRIDENT_THUNDER,SoundSource.PLAYERS,.45f,1.45f);
        return true;
    }
}
