package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.*;

final class WanderingGhost extends Monster {
    static final Supplier<EntityType<WanderingGhost>> TYPE = Fuzhou.TYPES.register("wandering_ghost", () ->
            EntityType.Builder.of(WanderingGhost::new,MobCategory.MONSTER).sized(.6f,2f).eyeHeight(1.73f)
                    .clientTrackingRange(8).build(id("wandering_ghost").toString()));
    private static final TagKey<Structure> HAUNTS=TagKey.create(Registries.STRUCTURE,id("haunts"));
    private static final TagKey<DamageType> PHYSICAL=TagKey.create(Registries.DAMAGE_TYPE,id("physical"));
    private static final EntityDataAccessor<Byte> APPEARANCE=SynchedEntityData.defineId(WanderingGhost.class,EntityDataSerializers.BYTE);
    private static final byte ROAMING=0, HIDDEN=1, REVEALED=2, AT_REST=3;
    private static final int VISIBLE_TICKS=240, HIDDEN_TICKS=80;
    private long revealUntil, hideAt;
    // A menu can only reserve one loaded ghost. Neither side persists the reservation.
    private RitualMenu ritual;
    java.util.UUID guideOwner;
    java.util.UUID festival;BlockPos festivalSite;private long fadeAt;
    boolean festivalBound() {return festival!=null;}
    void bindFestival(java.util.UUID id,BlockPos site) {festival=id;festivalSite=site.immutable();setPersistenceRequired();}
    void fadeFestival(long until) {if(fadeAt==0)fadeAt=until;setNoAi(true);setInvulnerable(true);}
    boolean reveal(Player who,int ticks) {
        if(festivalBound() && !GhostFestival.allowed(this,who))return false;
        boolean effective=!revealedFor(ticks);reveal(ticks);if(festivalBound() && effective)GhostFestival.revealed(this,who);return true;
    }
    boolean revealedFor(int ticks) {return level().getGameTime()+ticks<=revealUntil;}

    static void register(IEventBus bus) {
        ITEMS.register("wandering_ghost_spawn_egg",()->new DeferredSpawnEggItem(TYPE,0x9ab5ba,0x304152,new Item.Properties()));
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(TYPE.get(),Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH,20).add(Attributes.ATTACK_DAMAGE,4).add(Attributes.FOLLOW_RANGE,24)
                .add(Attributes.MOVEMENT_SPEED,.235).build()));
        bus.addListener((RegisterSpawnPlacementsEvent e) -> e.register(TYPE.get(),SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,WanderingGhost::spawn,RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }
    WanderingGhost(EntityType<? extends WanderingGhost> type,Level level) {
        super(type,level);
        hideAt=level.getGameTime()+VISIBLE_TICKS;
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(APPEARANCE,ROAMING);
    }
    static boolean spawn(EntityType<WanderingGhost> type,ServerLevelAccessor region,MobSpawnType reason,BlockPos pos,RandomSource rng) {
        var world=region.getLevel();
        return world.dimension()==Level.OVERWORLD && world.isNight() && region.getMaxLocalRawBrightness(pos)<=7
                && !GraveSites.get(world).quiet(pos) && checkAnyLightMonsterSpawnRules(type,region,reason,pos,rng) && nearHaunt(world,pos);
    }
    // Look at structure references only in already-loaded chunks intersecting the eight-block margin.
    static boolean nearHaunt(ServerLevel world,BlockPos pos) {
        var chunks=world.getChunkSource();
        var registry=world.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (int x=(pos.getX()-8)>>4;x<=(pos.getX()+8)>>4;x++) for (int z=(pos.getZ()-8)>>4;z<=(pos.getZ()+8)>>4;z++) {
            var chunk=chunks.getChunkNow(x,z);
            if (chunk==null) continue;
            for (var entry:chunk.getAllReferences().entrySet()) {
                var structure=entry.getKey();
                if (!registry.wrapAsHolder(structure).is(HAUNTS)) continue;
                for (long ref:entry.getValue()) {
                    var origin=chunks.getChunkNow(ChunkPos.getX(ref),ChunkPos.getZ(ref));
                    if (origin==null) continue;
                    var start=origin.getStartForStructure(structure);
                    if (start!=null && start.isValid() && start.getBoundingBox().inflatedBy(8,3,8).isInside(pos)) return true;
                }
            }
        }
        return false;
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(-3,new GraveRelics.GuideGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,1,true));
        goalSelector.addGoal(3,new WaterAvoidingRandomStrollGoal(this,.7));
        goalSelector.addGoal(4,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.VEX_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ALLAY_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ALLAY_DEATH; }
    @Override protected float getSoundVolume() { return .38f; }
    @Override public float getVoicePitch() { return .68f; }
    @Override public boolean isInvisible() {
        return switch (entityData.get(APPEARANCE)) {
            case HIDDEN -> true;
            case REVEALED,AT_REST -> false;
            default -> super.isInvisible();
        };
    }
    @Override public boolean isCurrentlyGlowing() { return super.isCurrentlyGlowing() || revealed(); }
    @Override public boolean hurt(DamageSource source,float amount) {
        if(festivalBound() && (!(source.getEntity() instanceof Player p) || !GhostFestival.allowed(this,p)))return false;
        if (!revealed() && source.is(PHYSICAL)) amount*=.5f;
        return super.hurt(source,amount);
    }
    boolean revealed() { return level().isClientSide ? entityData.get(APPEARANCE)>=REVEALED : level().getGameTime()<revealUntil; }
    boolean inRitual() { return entityData.get(APPEARANCE)==AT_REST; }
    boolean availableTo(RitualMenu menu) { return revealed() && !GraveSites.bound(this) && (ritual==null || ritual==menu); }
    void reveal(int ticks) {
        long now=level().getGameTime();
        revealUntil=Math.max(revealUntil,now+ticks);
        hideAt=revealUntil+VISIBLE_TICKS;
        updateAppearance(now);
    }
    void updateAppearance(long now) {
        if (now>=hideAt+HIDDEN_TICKS) hideAt=now+VISIBLE_TICKS;
        byte state=ritual!=null ? AT_REST : now<revealUntil ? REVEALED : now>=hideAt ? HIDDEN : ROAMING;
        if (entityData.get(APPEARANCE)!=state) entityData.set(APPEARANCE,state);
    }
    boolean reserve(RitualMenu menu) {
        if (!availableTo(menu) || !isAlive()) return false;
        ritual=menu;
        GraveRelics.stop(this);
        Sealing.stop(this);
        updateAppearance(level().getGameTime());
        return true;
    }
    void release(RitualMenu menu) {
        if (ritual==menu) {
            ritual=null;
            if (level() instanceof ServerLevel w && IncenseAura.illuminated(w,this)) reveal(100);
            else updateAppearance(level().getGameTime());
        }
    }
    @Override protected boolean isImmobile() { return ritual!=null || super.isImmobile(); }
    @Override public boolean canAttack(LivingEntity target) { return ritual==null && guideOwner==null && !GraveSites.calm(this) && (!festivalBound() || target instanceof Player p && GhostFestival.allowed(this,p)) && super.canAttack(target); }
    @Override protected boolean shouldDespawnInPeaceful() {return !GraveSites.calm(this) && super.shouldDespawnInPeaceful();}
    @Override public void tick() {
        if (!level().isClientSide) {
            if(festivalBound() && level() instanceof ServerLevel w) {
                if(GhostFestival.get(w).session(this)==null)fadeFestival(w.getGameTime()+60);
                if(fadeAt>0) {
                    if(w.getGameTime()>=fadeAt) {discard();return;}
                    if(tickCount%5==0)w.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL,getX(),getY()+1,getZ(),2,.2,.4,.2,.01);
                    Sealing.stop(this);
                }
                if(getTarget()!=null && !canAttack(getTarget()))setTarget(null);
                if(fadeAt==0 && distanceToSqr(festivalSite.getCenter())>36*36 && tickCount%20==0)getNavigation().moveTo(festivalSite.getX()+.5,festivalSite.getY(),festivalSite.getZ()+.5,1);
            }
            if (ritual!=null && !ritual.holds(this)) ritual=null;
            if (level() instanceof ServerLevel w && IncenseAura.illuminated(w,this)) reveal(100);
            else updateAppearance(level().getGameTime());
            if (ritual!=null) Sealing.stop(this);
        }
        super.tick();
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("RevealUntil",revealUntil);
        tag.putLong("HideAt",hideAt);
        if(festivalBound()) {tag.putUUID("GhostFestival",festival);tag.putLong("FestivalSite",festivalSite.asLong());tag.putLong("FestivalFade",fadeAt);}
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        revealUntil=tag.getLong("RevealUntil");
        if (tag.contains("HideAt")) hideAt=tag.getLong("HideAt");
        festival=tag.hasUUID("GhostFestival")?tag.getUUID("GhostFestival"):null;festivalSite=festival==null?null:BlockPos.of(tag.getLong("FestivalSite"));fadeAt=tag.getLong("FestivalFade");
        ritual=null;
        updateAppearance(level().getGameTime());
    }
}
