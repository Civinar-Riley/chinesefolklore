package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

final class PaperDoll extends Monster {
    static final Supplier<EntityType<PaperDoll>> TYPE = Fuzhou.TYPES.register("hostile_paper_doll", () ->
            EntityType.Builder.of(PaperDoll::new, MobCategory.MONSTER).sized(.68f,1.875f).eyeHeight(1.5f)
                    .clientTrackingRange(8).build(id("hostile_paper_doll").toString()));
    private static final Supplier<SoundEvent> STEP=EscortBell.SOUNDS.register("paper_step",
            ()->SoundEvent.createVariableRangeEvent(id("paper_step")));
    private static final TagKey<DamageType> FIRECRACKERS = TagKey.create(Registries.DAMAGE_TYPE,id("firecracker"));
    private static final EntityDataAccessor<Byte> POSE = SynchedEntityData.defineId(PaperDoll.class,EntityDataSerializers.BYTE);
    private static final byte STILL=0, STALKING=1, FIGHTING=2;
    private static final int INTERVAL=5, DELAY=10;
    private long unseenSince = -1;

    static void register(IEventBus bus) {
        PaperFigure.register();
        ITEMS.register("hostile_paper_doll_spawn_egg", () -> new DeferredSpawnEggItem(TYPE,0xf7dfad,0xd33e32,new Item.Properties()));
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(TYPE.get(),Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH,16).add(Attributes.ATTACK_DAMAGE,5).add(Attributes.FOLLOW_RANGE,16)
                .add(Attributes.MOVEMENT_SPEED,.265).build()));
    }
    PaperDoll(EntityType<? extends PaperDoll> type,Level level) { super(type,level); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POSE,STILL);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(1,new FloatGoal(this));
        goalSelector.addGoal(2,new MeleeAttackGoal(this,1,true));
        targetSelector.addGoal(1,new HurtByTargetGoal(this) {
            @Override public boolean canUse() { return fighting() && super.canUse(); }
        });
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<Player>(this,Player.class,true) {
            @Override public boolean canUse() { return fighting() && super.canUse(); }
        });
    }
    boolean fighting() { return entityData.get(POSE)==FIGHTING; }
    boolean still() { return entityData.get(POSE)==STILL; }
    void unmask() {
        if (fighting()) return;
        entityData.set(POSE,FIGHTING);
        playSound(SoundEvents.BOOK_PAGE_TURN,.85f,.64f);
    }
    boolean checkDue(long now) { return !fighting() && (now+getId())%INTERVAL==0; }

    // The eye ray is the expensive check. First reject players outside the range and cone.
    private boolean looking(Player player) {
        var ray=getEyePosition().subtract(player.getEyePosition());
        double forward=player.getLookAngle().dot(ray);
        return forward>0 && 2*forward*forward+1e-6>=ray.lengthSqr() && player.hasLineOfSight(this);
    }
    void observe(Iterable<? extends Player> players,long now) {
        if (fighting()) return;
        boolean watched=false;
        Player nearest=null;
        double closest=Double.MAX_VALUE;
        for (var p:players) {
            if (p.level()!=level() || !p.isAlive() || p.isSpectator()) continue;
            double distance=distanceToSqr(p);
            if (distance>16*16) continue;
            if (!p.isCreative() && distance<closest && canAttack(p)) {
                closest=distance;
                nearest=p;
            }
            // Even after finding a witness, a second player may be close enough to break the disguise.
            if (!watched && closest>9) watched=looking(p);
        }
        if (closest<=9) {
            unmask();
            setTarget(nearest);
            return;
        }
        if (watched || nearest==null) unseenSince=-1;
        else if (unseenSince<0) unseenSince=now;
        if (unseenSince<0 || now-unseenSince<DELAY) {
            entityData.set(POSE,STILL);
            Sealing.stop(this);
        } else {
            entityData.set(POSE,STALKING);
            if (getTarget()!=nearest) setTarget(nearest);
        }
    }
    @Override public void tick() {
        if (!level().isClientSide && isAlive() && !isNoAi() && checkDue(level().getGameTime()))
            observe(level().players(),level().getGameTime());
        super.tick();
    }
    @Override protected boolean isImmobile() { return still() || super.isImmobile(); }
    @Override public boolean doHurtTarget(Entity victim) { return fighting() && super.doHurtTarget(victim); }
    @Override public boolean hurt(DamageSource source,float amount) {
        return super.hurt(source,source.is(DamageTypeTags.IS_FIRE) || source.is(FIRECRACKERS) ? amount*2 : amount);
    }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.BOOK_PAGE_TURN; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ITEM_BREAK; }
    @Override protected void playStepSound(BlockPos pos,BlockState state) { playSound(STEP.get(),.46f,.94f+random.nextFloat()*.12f); }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Unmasked",fighting());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(POSE,tag.getBoolean("Unmasked") ? FIGHTING : STILL);
        unseenSince=-1;
    }
}
