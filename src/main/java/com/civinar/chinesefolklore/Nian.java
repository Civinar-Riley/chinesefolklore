package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

/** All target selection and area attacks pass through the saved event's participant list. */
final class Nian extends Monster implements GeoEntity {
    static final Supplier<EntityType<Nian>> TYPE=Fuzhou.TYPES.register("nian",()->EntityType.Builder.of(Nian::new,MobCategory.MONSTER)
            .sized(1.75f,1.65f).eyeHeight(1.2f).clientTrackingRange(10).updateInterval(2).build(id("nian").toString()));
    static final DeferredItem<Item> HORN=ITEMS.registerSimpleItem("nian_horn");
    static final DeferredBlock<KingHead> STAND=block("nian_horn_stand",KingHead::new),HEAD=block("nian_head",KingHead::new);
    static final DeferredBlock<KingHead> MASK=BLOCKS.register("nian_lion_mask",KingHead::new);
    static final DeferredBlock<PeachLantern> LANTERN=block("nian_lantern",()->new PeachLantern(15,Block.box(2,0,2,14,16,14)));
    private static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(Nian.class,EntityDataSerializers.INT);
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private final Set<UUID> struck=new HashSet<>();
    private UUID encounter;
    private BlockPos home=BlockPos.ZERO;
    private Vec3 mark=Vec3.ZERO;
    private long due,nextMove,orphanSince=-1;
    long calmUntil;
    float healthScale=1;
    static void register(IEventBus bus) {
        SpringMenu.register();
        ITEMS.register("nian_lion_mask",()->new MaskItem(MASK.get()));
        bus.addListener((EntityAttributeCreationEvent e)->e.put(TYPE.get(),Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH,200).add(Attributes.ARMOR,8).add(Attributes.MOVEMENT_SPEED,.27)
                .add(Attributes.ATTACK_DAMAGE,8).add(Attributes.FOLLOW_RANGE,48).add(Attributes.KNOCKBACK_RESISTANCE,.5)
                .add(Attributes.STEP_HEIGHT,1).build()));
    }
    static final class MaskItem extends BlockItem implements Equipable {
        MaskItem(KingHead block) {super(block,new Item.Properties().stacksTo(1));}
        @Override public EquipmentSlot getEquipmentSlot() {return EquipmentSlot.HEAD;}
        @Override public InteractionResultHolder<ItemStack> use(Level w,Player p,InteractionHand hand) {return p.isSpectator()?InteractionResultHolder.fail(p.getItemInHand(hand)):swapWithEquipmentSlot(this,w,p,hand);}
        @Override public boolean isEnchantable(ItemStack stack) {return false;}
    }
    Nian(EntityType<? extends Nian> type,Level w) {super(type,w);xpReward=0;setPersistenceRequired();}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {super.defineSynchedData(b);b.define(ACTION,0);}
    @Override protected void registerGoals() {goalSelector.addGoal(0,new FloatGoal(this));}
    @Override public boolean canAttack(LivingEntity target) {return target instanceof Player p && SpringFestival.allowed(this,p);}
    @Override public boolean canBeAffected(MobEffectInstance effect) {return false;}
    @Override public boolean canUsePortal(boolean passengers) {return false;}
    @Override public boolean isPushable() {return false;}
    @Override public void push(Entity other) {}
    @Override public boolean hurt(DamageSource source,float amount) {
        if(source.is(DamageTypes.GENERIC_KILL))return super.hurt(source,amount);
        if(!(source.getEntity() instanceof Player p) || !SpringFestival.allowed(this,p))return false;
        return super.hurt(source,amount);
    }
    void prepare(UUID id,BlockPos site,double health) {
        encounter=id;home=site.immutable();getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        healthScale=(float)(health/getMaxHealth());setHealth(getMaxHealth());nextMove=level().getGameTime()+40;
    }
    UUID session() {return encounter;}
    BlockPos site() {return home;}
    int action() {return entityData.get(ACTION);}
    private void action(int id,int ticks) {entityData.set(ACTION,id);due=level().getGameTime()+ticks;struck.clear();getNavigation().stop();}
    void flinch(int ticks) {action(6,ticks);}
    private void sound(SoundEvent event,float pitch) {level().playSound(null,blockPosition(),event,SoundSource.HOSTILE,1.1f,pitch);}
    private void hit(ServerLevel w,SpringFestival.Session f,Vec3 at,double radius,int damage,boolean once) {
        for(var p:w.getEntitiesOfClass(Player.class,new AABB(at,at).inflate(radius))) {
            if(!f.accepts(p) || p.isCreative() || p.distanceToSqr(at)>radius*radius || once && !struck.add(p.getUUID()))continue;
            if(p.hurt(damageSources().mobAttack(this),damage))p.knockback(.7,getX()-p.getX(),getZ()-p.getZ());
        }
    }
    @Override protected void customServerAiStep() {
        super.customServerAiStep();if(!(level() instanceof ServerLevel w) || encounter==null)return;
        var f=SpringFestival.get(w).session(this);long now=w.getGameTime();
        if(f==null) {if(orphanSince<0)orphanSince=now;else if(now-orphanSince>100)discard();return;}orphanSince=-1;
        if(f.defeated || f.fear>=f.fearLimit()) {getNavigation().stop();return;}
        Player target=w.getEntitiesOfClass(Player.class,new AABB(home).inflate(48),p->f.accepts(p) && !p.isCreative())
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        setTarget(target);
        if(action()!=0) {
            int move=action();getNavigation().stop();
            if(move==2) {
                var direction=mark.subtract(position()).multiply(1,0,1).normalize();
                setDeltaMovement(direction.scale(.72).add(0,getDeltaMovement().y,0));hit(w,f,position(),2.25,12,true);
                if(horizontalCollision || position().distanceToSqr(mark)<2.25)due=now;
            } else if(move==6 && target!=null) {
                var away=position().subtract(target.position()).multiply(1,0,1).normalize().scale(.19);
                setDeltaMovement(away.x,getDeltaMovement().y,away.z);
            } else if(move!=4)setDeltaMovement(0,getDeltaMovement().y,0);
            if(now<due && !(move==4 && onGround() && now>due-10))return;
            if(move==1) {action(2,20);return;}
            if(move==3) {
                action(4,16);var delta=mark.subtract(position()).multiply(1,0,1);if(delta.length()>6)delta=delta.normalize().scale(6);
                setDeltaMovement(delta.scale(.09).add(0,.48,0));hasImpulse=true;return;
            }
            if(move==4) {hit(w,f,position(),2.8,10,false);sound(SoundEvents.RAVAGER_STEP,.7f);}
            if(move==7 && target!=null && distanceToSqr(target)<10.24 && f.accepts(target))doHurtTarget(target);
            entityData.set(ACTION,0);nextMove=now+(now<calmUntil?55:25);return;
        }
        if(target==null) {getNavigation().stop();return;}
        getLookControl().setLookAt(target,24,24);
        if(now<nextMove) {getNavigation().moveTo(target,now<calmUntil?.62:1);return;}
        double distance=distanceToSqr(target);mark=target.position();
        if(distance>16 && distance<225 && random.nextInt(3)==0) {
            action(1,25);getLookControl().setLookAt(mark.x,mark.y+1,mark.z);sound(SoundEvents.RAVAGER_ROAR,.78f);
        } else if(distance>9 && distance<100 && random.nextInt(3)==0)action(3,20);
        else if(random.nextInt(8)==0) {action(5,28);sound(SoundEvents.RAVAGER_ROAR,1.05f);}
        else if(distance<10.24)action(7,10);
        else {getNavigation().moveTo(target,now<calmUntil?.62:1);nextMove=now+12;}
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new AnimationController<>(this,"nian",4,state->{
            String name=switch(action()) {case 1->"warn";case 2->"run";case 3,4->"leap";case 5->"roar";case 6->"flee";case 7->"bite";default->state.isMoving()?"walk":"idle";};
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.nian."+name));
        }));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() {return cache;}
    @Override public void addAdditionalSaveData(CompoundTag n) {
        super.addAdditionalSaveData(n);n.putInt("FolkloreVersion",1);if(encounter!=null)n.putUUID("Festival",encounter);n.putLong("Site",home.asLong());
        n.putFloat("HealthScale",healthScale);n.putInt("Action",action());n.putLong("Due",due);n.putLong("NextMove",nextMove);n.putLong("Calm",calmUntil);
        n.putDouble("MarkX",mark.x);n.putDouble("MarkY",mark.y);n.putDouble("MarkZ",mark.z);
        var hits=new ListTag();for(var id:struck) {var tag=new CompoundTag();tag.putUUID("Id",id);hits.add(tag);}n.put("Struck",hits);
    }
    @Override public void readAdditionalSaveData(CompoundTag n) {
        super.readAdditionalSaveData(n);encounter=n.hasUUID("Festival")?n.getUUID("Festival"):null;home=BlockPos.of(n.getLong("Site"));
        healthScale=Math.max(1,n.getFloat("HealthScale"));entityData.set(ACTION,Math.clamp(n.getInt("Action"),0,7));due=n.getLong("Due");nextMove=n.getLong("NextMove");calmUntil=n.getLong("Calm");
        mark=new Vec3(n.getDouble("MarkX"),n.getDouble("MarkY"),n.getDouble("MarkZ"));struck.clear();for(var tag:n.getList("Struck",Tag.TAG_COMPOUND))if(((CompoundTag)tag).hasUUID("Id"))struck.add(((CompoundTag)tag).getUUID("Id"));
    }
}
