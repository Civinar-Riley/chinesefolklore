package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.*;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

final class CorpseKing extends Monster implements GeoEntity {
    static final Supplier<EntityType<CorpseKing>> TYPE=Fuzhou.TYPES.register("corpse_king",()->
            EntityType.Builder.of(CorpseKing::new,MobCategory.MONSTER).sized(.98f,2.94f).eyeHeight(2.34f)
                    .clientTrackingRange(10).updateInterval(2).build(id("corpse_king").toString()));
    static final DeferredItem<Item> PLATE=ITEMS.registerSimpleItem("king_armor_fragment");
    static final DeferredItem<Item> SHARD=ITEMS.registerSimpleItem("broken_heart_mirror");
    static final DeferredBlock<KingHead> HEAD=block("corpse_king_head",KingHead::new);
    static final Supplier<SoundEvent> WAKE=sound("king_wake"), CHARGE=sound("king_charge"), LEAP=sound("king_leap");
    private static Supplier<SoundEvent> sound(String name) {
        return EscortBell.SOUNDS.register(name,()->SoundEvent.createVariableRangeEvent(id(name)));
    }
    static void register(IEventBus bus) {
        KingRitual.register();
        bus.addListener((EntityAttributeCreationEvent e)->e.put(TYPE.get(),Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH,300).add(Attributes.ARMOR,12).add(Attributes.ARMOR_TOUGHNESS,4)
                .add(Attributes.MOVEMENT_SPEED,.235).add(Attributes.ATTACK_DAMAGE,12).add(Attributes.FOLLOW_RANGE,40)
                .add(Attributes.KNOCKBACK_RESISTANCE,.8).add(Attributes.STEP_HEIGHT,1).build()));
    }
    enum Move {
        IDLE(0,0,0), PUNCH(12,10,40), LEAP(16,24,160), QUAKE(10,32,240), BREATH(6,30,360),
        CALL(0,36,600), DOUBLE(12,22,240);
        final int damage, windup, cooldown;
        Move(int damage,int windup,int cooldown) { this.damage=damage; this.windup=windup; this.cooldown=cooldown; }
        boolean leap() { return this==LEAP || this==DOUBLE; }
        boolean interruptible() { return this==QUAKE || this==BREATH || this==CALL; }
        static final Move[] ALL=values();
    }
    private static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(CorpseKing.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> MARK=SynchedEntityData.defineId(CorpseKing.class,EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> HEADING=SynchedEntityData.defineId(CorpseKing.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> RESTRAINT=SynchedEntityData.defineId(CorpseKing.class,EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> FLYING=SynchedEntityData.defineId(CorpseKing.class,EntityDataSerializers.BOOLEAN);
    private static final AttributeModifier RAGE=new AttributeModifier(id("king_fury"),.25,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private final ServerBossEvent bar=new ServerBossEvent(getDisplayName(),BossEvent.BossBarColor.RED,BossEvent.BossBarOverlay.PROGRESS);
    private final AnimatableInstanceCache animations=GeckoLibUtil.createInstanceCache(this);
    private final long[] ready=new long[Move.ALL.length];
    private BlockPos site;
    private float healthScale=1;
    private long boundUntil, immuneUntil, staggerUntil, releaseAt, recoverUntil;
    // A 0.49 upward launch lands after 13 movement steps on flat ground. Integrate the
    // normal 0.91 air drag and ignore the takeoff block's ground friction (including ice).
    private static final int LEAP_STEPS=13;
    private static final double FLIGHT_DISTANCE=(1-Math.pow(.91,LEAP_STEPS))/(1-.91);
    private int airTicks;
    private boolean followUp;
    private int lastPhase=1;

    CorpseKing(EntityType<? extends CorpseKing> type,Level w) {
        super(type,w); xpReward=0; setPersistenceRequired();
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ACTION,0); b.define(MARK,new Vector3f()); b.define(HEADING,0f);
        b.define(RESTRAINT,(byte)0); b.define(FLYING,false);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    void prepare(BlockPos pos,double multiplier) {
        site=pos.immutable();
        double maximum=300*multiplier;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(maximum);
        // Vanilla caps this attribute at 1024. Scale only final damage for larger custom fights.
        healthScale=(float)(maximum/getMaxHealth());
        setHealth(getMaxHealth()); bar.setProgress(1);
        recoverUntil=level().getGameTime()+20;
    }
    float healthScale() { return healthScale; }
    int phase() {
        float hp=getHealth(), max=getMaxHealth();
        return hp*100<=max*30 ? 3 : hp*100<=max*65 ? 2 : 1;
    }
    void updatePhase() {
        var speed=getAttribute(Attributes.MOVEMENT_SPEED);
        int phase=phase();
        if (phase==3 && !speed.hasModifier(RAGE.id())) {
            speed.addTransientModifier(RAGE);
            if (lastPhase!=3) playSound(SoundEvents.CHAIN_BREAK,1.4f,.64f);
        } else if (phase!=3 && speed.hasModifier(RAGE.id())) speed.removeModifier(RAGE.id());
        if (phase!=lastPhase) bar.setColor(phase==3?BossEvent.BossBarColor.PURPLE:BossEvent.BossBarColor.RED);
        lastPhase=phase;
        bar.setProgress(getHealth()/getMaxHealth());
    }
    void contribute(Player p) {
        if (site!=null && level() instanceof ServerLevel w && p.level()==w) {
            var book=KingTrials.get(w); book.join(book.active.get(getUUID()),p);
        }
    }
    @Override public boolean hurt(DamageSource src,float damage) {
        return super.hurt(src,src.is(DamageTypeTags.IS_PROJECTILE)?damage*.5f:damage);
    }
    @Override public void die(DamageSource source) {
        super.die(source);
        if (dead && site!=null && level() instanceof ServerLevel w) KingTrials.get(w).victory(w,this,w.getGameTime());
    }
    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); bar.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); bar.removePlayer(p); }
    @Override public boolean causeFallDamage(float height,float scale,DamageSource source) { return false; }
    @Override public boolean canUsePortal(boolean passengers) { return false; }
    @Override protected boolean canRide(Entity vehicle) { return false; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.IRON_GOLEM_DEATH; }
    Move move() { return Move.ALL[entityData.get(ACTION)]; }
    boolean airborne() { return entityData.get(FLYING); }
    boolean restrained() { return entityData.get(RESTRAINT)!=0; }
    boolean bound() { return entityData.get(RESTRAINT)==1; }
    float heading() { return entityData.get(HEADING); }
    Vec3 mark() { return new Vec3(entityData.get(MARK)).add(position()); }
    boolean bind(Player p) {
        long now=level().getGameTime();
        if (!isAlive() || now<immuneUntil || level().isClientSide) return false;
        boundUntil=now+40; immuneUntil=boundUntil+300;
        entityData.set(RESTRAINT,(byte)1);
        if (!airborne()) halt();
        if (p!=null) contribute(p);
        playSound(SoundEvents.BOOK_PAGE_TURN,1,.66f);
        return true;
    }
    boolean interrupt(Player p) {
        if (!isAlive() || !move().interruptible() || level().isClientSide) return false;
        long now=level().getGameTime();
        finish(now); staggerUntil=now+40;
        entityData.set(RESTRAINT,now<boundUntil?(byte)1:(byte)2);
        halt(); playSound(SoundEvents.SHIELD_BREAK,1,.84f);
        contribute(p);
        if (p instanceof ServerPlayer sp && site!=null) KingTrials.award(sp,"mirror_break");
        return true;
    }
    private void halt() {
        getNavigation().stop(); setJumping(false); setXxa(0); setZza(0);
        setDeltaMovement(0,Math.min(0,getDeltaMovement().y),0);
    }
    boolean canStart(Move attack,long now) {
        return attack!=Move.IDLE && move()==Move.IDLE && now>=ready[attack.ordinal()]
                && now>=boundUntil && now>=staggerUntil && now>=recoverUntil
                && (!attack.interruptible() || phase()>=2) && (attack!=Move.DOUBLE || phase()==3);
    }
    long cooldown(Move attack) { return ready[attack.ordinal()]; }
    private void lock(Move attack,Vec3 target,long now) {
        halt();
        var delta=target.subtract(position()).multiply(1,0,1);
        if (delta.lengthSqr()>100) delta=delta.normalize().scale(10);
        float yaw=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z));
        setYRot(yaw); setYHeadRot(yaw); setYBodyRot(yaw);
        entityData.set(HEADING,yaw);
        entityData.set(MARK,(attack.leap()?delta:Vec3.ZERO).toVector3f());
        entityData.set(ACTION,attack.ordinal());
        releaseAt=now+attack.windup;
        playSound(attack.leap()?LEAP.get():attack==Move.PUNCH?SoundEvents.CHAIN_HIT:CHARGE.get(),1.2f,
                attack==Move.BREATH?1.15f:attack==Move.CALL?.74f:1);
    }
    boolean begin(Move attack,Vec3 target,long now) {
        if (!canStart(attack,now)) return false;
        followUp=attack==Move.DOUBLE;
        lock(attack,target,now); return true;
    }
    private void finish(long now) {
        var attack=move();
        ready[attack.ordinal()]=now+attack.cooldown;
        entityData.set(ACTION,0); entityData.set(FLYING,false);
        recoverUntil=now+12; airTicks=0; followUp=false;
    }
    static boolean inside(Move move,Vec3 relative,float yaw) {
        if (Math.abs(relative.y)>3) return false;
        double sq=relative.horizontalDistanceSqr();
        return switch (move) {
            case PUNCH -> relative.lengthSqr()<=9;
            case QUAKE -> sq<=36;
            case LEAP,DOUBLE -> sq<=6.25;
            case BREATH -> {
                double a=Math.toRadians(yaw), dot=relative.z*Math.cos(a)-relative.x*Math.sin(a);
                yield sq<=64 && dot>=0 && 2*dot*dot+1e-6>=sq;
            }
            default -> false;
        };
    }
    boolean hit(Player p,Move move) {
        if (p.isSpectator() || p.isCreative() || !p.isAlive() || !inside(move,p.position().subtract(position()),heading())
                || !hasLineOfSight(p) || !p.hurt(damageSources().mobAttack(this),move.damage)) return false;
        if (move==Move.BREATH) CorpsePoison.infect(p);
        if (move==Move.QUAKE || move.leap()) p.knockback(.85,getX()-p.getX(),getZ()-p.getZ());
        return true;
    }
    void impact(ServerLevel w,Move attack) {
        if (attack==Move.CALL) { summon(w); return; }
        for (Player player:w.getEntitiesOfClass(Player.class,getBoundingBox().inflate(8,3,8))) {
            if (attack==Move.PUNCH && player!=getTarget()) continue;
            hit(player,attack);
        }
        if (attack==Move.BREATH) {
            var green=new DustParticleOptions(new Vector3f(.27f,.51f,.18f),1.6f);
            for (int i=0;i<22;i++) {
                double a=Math.toRadians(heading()-45+random.nextDouble()*90), d=1+random.nextDouble()*7;
                w.sendParticles(green,getX()-Math.sin(a)*d,getY()+1.1,getZ()+Math.cos(a)*d,2,.2,.35,.2,.015);
            }
            playSound(SoundEvents.FIRE_EXTINGUISH,.9f,.62f);
        } else if (attack==Move.PUNCH) {
            playSound(SoundEvents.IRON_GOLEM_ATTACK,1,.84f);
        } else {
            playSound(SoundEvents.GENERIC_EXPLODE.value(),1,.66f);
            w.sendParticles(ParticleTypes.DUST_PLUME,getX(),getY()+.15,getZ(),28,1.7,.08,1.7,.02);
        }
    }
    boolean summon(ServerLevel w) {
        var book=KingTrials.get(w); var f=book.active.get(getUUID());
        if (f==null || f.full()) return false;
        List<QingZombie> batch=new ArrayList<>(2);
        for (int i=0;i<2;i++) {
            var guard=Fuzhou.QING.get().create(w);
            var point=guard==null?null:KingRitual.findSpace(w,blockPosition(),i==0?getDirection().getClockWise():getDirection().getCounterClockWise(),guard,4);
            if (point==null) break;
            guard.moveTo(point.x,point.y,point.z,getYRot(),0);
            guard.setPersistenceRequired(); guard.setTarget(getTarget());
            guard.getPersistentData().putBoolean(Escort.SUMMON,true);
            guard.getPersistentData().putUUID(KingTrials.MASTER,getUUID());
            if (!w.addFreshEntity(guard)) break;
            batch.add(guard);
        }
        if (batch.size()!=2) { batch.forEach(Entity::discard); return false; }
        for (var guard:batch) {
            f.guards.add(guard.getUUID());
            w.sendParticles(ParticleTypes.SOUL,guard.getX(),guard.getY()+.5,guard.getZ(),10,.28,.5,.28,.04);
        }
        f.summoned+=2; book.setDirty(); return true;
    }
    private void choose(ServerLevel w,Player target,long now) {
        double sq=distanceToSqr(target);
        if (sq>1600 || !hasLineOfSight(target)) return;
        var at=target.position();
        if (sq<=36 && begin(Move.QUAKE,at,now)) return;
        if (sq<=64 && begin(Move.BREATH,at,now)) return;
        if (canStart(Move.CALL,now)) {
            var f=KingTrials.get(w).active.get(getUUID());
            if (f!=null && !f.full() && begin(Move.CALL,at,now)) return;
        }
        if (sq<=9 && begin(Move.PUNCH,at,now)) return;
        if (sq>=6.25 && sq<=100 && onGround()) {
            if (!begin(Move.DOUBLE,at,now)) begin(Move.LEAP,at,now);
        }
    }
    void advance(ServerLevel w,long now) {
        updatePhase();
        var attack=move();
        entityData.set(RESTRAINT,now<boundUntil?(byte)1:now<staggerUntil?(byte)2:(byte)0);
        if (restrained() && !airborne()) {
            halt();
            if (attack!=Move.IDLE) releaseAt++;
            if (now%8==0) w.sendParticles(ParticleTypes.WAX_ON,getX(),getY()+2,getZ(),3,.32,.35,.32,.01);
            return;
        }
        if (attack==Move.IDLE) {
            if (now<recoverUntil) { halt(); return; }
            if (getTarget() instanceof Player target && target.isAlive() && !target.isCreative() && !target.isSpectator()) {
                if (now%4==0) choose(w,target,now);
                if (move()==Move.IDLE) {
                    getLookControl().setLookAt(target,35,35);
                    if (distanceToSqr(target)<=4) getNavigation().stop();
                    else if (now%10==0) getNavigation().moveTo(target,1);
                }
            } else getNavigation().stop();
            return;
        }
        setYRot(heading()); setYHeadRot(heading()); setYBodyRot(heading());
        if (airborne()) {
            if (++airTicks>=LEAP_STEPS && !onGround()) setDeltaMovement(0,getDeltaMovement().y,0);
            if (airTicks>=22 || horizontalCollision || verticalCollision && !verticalCollisionBelow || airTicks>1 && onGround()) {
                if (!onGround() && airTicks<22) { setDeltaMovement(0,Math.min(0,getDeltaMovement().y),0); return; }
                halt(); entityData.set(FLYING,false); airTicks=0;
                if (onGround()) impact(w,attack);
                if (followUp && getTarget() instanceof Player p && p.isAlive()) {
                    followUp=false; lock(Move.DOUBLE,p.position(),now);
                } else finish(now);
            }
            return;
        }
        halt();
        if (now<releaseAt) return;
        if (attack.leap()) {
            var delta=mark().subtract(position());
            setOnGround(false);
            setDeltaMovement(delta.x/FLIGHT_DISTANCE,.49,delta.z/FLIGHT_DISTANCE); hasImpulse=true;
            entityData.set(FLYING,true); airTicks=0;
        } else { impact(w,attack); finish(now); }
    }
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        advance((ServerLevel)level(),level().getGameTime());
    }
    @Override public void tick() {
        if (site!=null && level() instanceof ServerLevel w && isAlive() && !KingTrials.get(w).active.containsKey(getUUID())) {
            discard(); return;
        }
        super.tick();
    }
    @Override public void addAdditionalSaveData(CompoundTag n) {
        super.addAdditionalSaveData(n);
        if (site!=null) n.putLong("KingSite",site.asLong());
        n.putFloat("HealthScale",healthScale); n.putLong("Bound",boundUntil); n.putLong("Immune",immuneUntil);
        n.putLong("Dazed",staggerUntil); n.putLongArray("Cooldowns",ready); n.putLong("Recover",recoverUntil);
        n.putInt("Move",move().ordinal()); n.putLong("Due",releaseAt); n.putBoolean("Second",followUp);
        n.putFloat("Aim",heading()); n.putBoolean("Air",airborne()); n.putInt("Flight",airTicks);
        var v=entityData.get(MARK); n.putFloat("XMark",v.x); n.putFloat("ZMark",v.z);
    }
    @Override public void readAdditionalSaveData(CompoundTag n) {
        super.readAdditionalSaveData(n);
        if (n.contains("KingSite")) site=BlockPos.of(n.getLong("KingSite"));
        healthScale=Math.max(1,n.getFloat("HealthScale"));
        boundUntil=n.getLong("Bound"); immuneUntil=n.getLong("Immune"); staggerUntil=n.getLong("Dazed");
        long[] saved=n.getLongArray("Cooldowns"); System.arraycopy(saved,0,ready,0,Math.min(saved.length,ready.length));
        recoverUntil=n.getLong("Recover"); followUp=n.getBoolean("Second");
        entityData.set(ACTION,Math.clamp(n.getInt("Move"),0,Move.ALL.length-1));
        releaseAt=Math.max(n.getLong("Due"),level().getGameTime()+move().windup);
        entityData.set(HEADING,n.getFloat("Aim")); entityData.set(FLYING,n.getBoolean("Air")); airTicks=n.getInt("Flight");
        entityData.set(MARK,new Vector3f(n.getFloat("XMark"),0,n.getFloat("ZMark")));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }
    private static final Map<String,RawAnimation> POSES=new HashMap<>();
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this,2,state->{
            String pose=restrained()?"bound":airborne()?"leap":move().leap()?"crouch":move()!=Move.IDLE?
                    move().name().toLowerCase(Locale.ROOT):state.isMoving()?"walk":"idle";
            return state.setAndContinue(POSES.computeIfAbsent(pose,name->RawAnimation.begin().thenLoop(name)));
        }));
    }
}
