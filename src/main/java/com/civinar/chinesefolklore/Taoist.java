package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class Taoist extends PathfinderMob {
    static final Supplier<EntityType<Taoist>> YOUNG = type("young_taoist", 0x28585a);
    static final Supplier<EntityType<Taoist>> ELDER = type("elder_taoist", 0x42324d);
    static final Supplier<MenuType<TaoistMenu>> MENU = Fuzhou.MENUS.register("taoist", () ->
            new MenuType<>(TaoistMenu::new, FeatureFlags.DEFAULT_FLAGS));
    private static final TagKey<EntityType<?>> HOSTILE = TagKey.create(Registries.ENTITY_TYPE,id("supernatural"));
    private BlockPos home;
    boolean resident;

    private static Supplier<EntityType<Taoist>> type(String name, int color) {
        Supplier<EntityType<Taoist>> type = Fuzhou.TYPES.register(name, () -> EntityType.Builder.of(Taoist::new, MobCategory.CREATURE)
                .sized(.64f,1.95f).eyeHeight(1.62f).clientTrackingRange(10).build(id(name).toString()));
        ITEMS.register(name+"_spawn_egg", () -> new DeferredSpawnEggItem(type,color,0xe8b557,new Item.Properties()));
        return type;
    }
    static void register(IEventBus bus) {
        bus.addListener((EntityAttributeCreationEvent e) -> {
            for (var type : java.util.List.of(YOUNG,ELDER)) e.put(type.get(),Mob.createMobAttributes()
                    .add(Attributes.MAX_HEALTH,32).add(Attributes.MOVEMENT_SPEED,.28)
                    .add(Attributes.ATTACK_DAMAGE,6).add(Attributes.FOLLOW_RANGE,16).build());
        });
        bus.addListener((RegisterPayloadHandlersEvent e) -> Commission.register(e.registrar("1")));
    }
    static Component label(String key, Object... args) { return Component.translatable("taoist."+ID+"."+key,args); }
    Taoist(EntityType<? extends Taoist> type, Level level) {
        super(type,level);
        setPersistenceRequired();
    }
    boolean elder() { return getType() == ELDER.get(); }
    boolean atTemple() { return elder() && resident && level().dimension() == Level.OVERWORLD && isWithinRestriction(); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,1.1,false));
        goalSelector.addGoal(2,new MoveTowardsRestrictionGoal(this,1));
        goalSelector.addGoal(3,new LookAtPlayerGoal(this,Player.class,5,1));
        goalSelector.addGoal(4,new WaterAvoidingRandomStrollGoal(this,.65f) {
            @Override protected net.minecraft.world.phys.Vec3 getPosition() {
                var dest=super.getPosition();
                return dest!=null && home!=null && Math.abs(dest.y-home.getY())<.5 ? dest : null;
            }
        });
        goalSelector.addGoal(5,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Mob.class,15,true,false,
                e -> e.getType().is(HOSTILE) && !Sealing.protectedTarget(e)));
    }
    private static boolean playerResponsible(Entity entity) {
        return entity instanceof Player || entity instanceof OwnableEntity owned && owned.getOwnerUUID()!=null;
    }
    @Override public boolean isInvulnerableTo(DamageSource source) {
        return !TAOIST_PLAYER_ATTACKS.get() && playerResponsible(source.getEntity()) || super.isInvulnerableTo(source);
    }
    @Override public boolean canAttack(LivingEntity e) {
        return !(e instanceof Taoist) && !Sealing.protectedTarget(e)
                && (TAOIST_PLAYER_ATTACKS.get() || !playerResponsible(e))
                && (e.getType().is(HOSTILE) || e==getLastHurtByMob() || e==getTarget()) && super.canAttack(e);
    }
    @Override public boolean doHurtTarget(Entity target) {
        return target instanceof LivingEntity living && canAttack(living) && super.doHurtTarget(target);
    }
    @Override protected void customServerAiStep() {
        if (home == null) {
            home = blockPosition();
            restrictTo(home,9);
        }
        if (getTarget()!=null && (!canAttack(getTarget()) || !isWithinRestriction(getTarget().blockPosition()))) {
            setTarget(null);
            getNavigation().stop();
        }
        super.customServerAiStep();
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.putLong("TempleHome",home.asLong());
        tag.putBoolean("TempleResident",resident);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        resident = tag.getBoolean("TempleResident");
        if (tag.contains("TempleHome")) {
            home = BlockPos.of(tag.getLong("TempleHome"));
            restrictTo(home,9);
        }
    }
    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.isSpectator() || !isAlive() || getTarget()!=null) return InteractionResult.FAIL;
        if (player instanceof ServerPlayer p) {
            getNavigation().stop();
            getLookControl().setLookAt(p,30,30);
            p.openMenu(new SimpleMenuProvider((id,inv,user) -> new TaoistMenu(id,inv,this),getDisplayName()));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
