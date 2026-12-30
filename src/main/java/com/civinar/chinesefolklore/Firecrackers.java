package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.*;

/** Scheduled bursts: unlit decorations have no ticker or scheduled work. */
final class Firecrackers extends Block implements EntityBlock {
    enum Kind {
        SINGLE(1,1), SMALL(4,2), STRING(16,4);
        final int bursts, fright;
        Kind(int bursts,int fright) {this.bursts=bursts;this.fright=fright;}
    }
    static final BooleanProperty LIT=BlockStateProperties.LIT;
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final DeferredBlock<Firecrackers> SINGLE=BLOCKS.register("ground_firecracker",()->new Firecrackers(Kind.SINGLE));
    static final DeferredBlock<Firecrackers> SMALL=BLOCKS.register("small_firecrackers",()->new Firecrackers(Kind.SMALL));
    static final DeferredBlock<Firecrackers> STRING=BLOCKS.register("firecracker_string",()->new Firecrackers(Kind.STRING));
    static final DeferredItem<CrackerItem> ITEM=ITEMS.register("firecracker",()->new CrackerItem(SINGLE.get()));
    static final DeferredItem<CrackerItem> SMALL_ITEM=ITEMS.register("small_firecrackers",()->new CrackerItem(SMALL.get()));
    static final DeferredItem<CrackerItem> STRING_ITEM=ITEMS.register("firecracker_string",()->new CrackerItem(STRING.get()));
    static final Supplier<BlockEntityType<Fuse>> TYPE=ENTITIES.register("firecracker_fuse",()->
            BlockEntityType.Builder.of(Fuse::new,SINGLE.get(),SMALL.get(),STRING.get()).build(null));
    static final Supplier<EntityType<FirecrackerFlight>> FLIGHT=Fuzhou.TYPES.register("lit_firecracker",()->
            EntityType.Builder.<FirecrackerFlight>of(FirecrackerFlight::new,MobCategory.MISC).sized(.2f,.2f)
                    .clientTrackingRange(6).updateInterval(3).build(id("lit_firecracker").toString()));
    static final ResourceKey<DamageType> DAMAGE=ResourceKey.create(Registries.DAMAGE_TYPE,id("firecracker"));
    final Kind kind;
    static void register() {}
    Firecrackers(Kind kind) {
        super(Properties.of().strength(.15f).noOcclusion().noCollission().sound(SoundType.GRASS)
                .pushReaction(PushReaction.DESTROY).lightLevel(s->s.getValue(LIT)?5:0));
        this.kind=kind;
        registerDefaultState(stateDefinition.any().setValue(LIT,false).setValue(FACE,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {b.add(LIT,FACE);}
    @Override protected BlockState rotate(BlockState s,Rotation r) {return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState s,Mirror m) {return s.setValue(FACE,m.mirror(s.getValue(FACE)));}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        return c.getClickedFace()==Direction.UP?defaultBlockState().setValue(FACE,c.getHorizontalDirection().getOpposite()):null;
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c) {
        return kind==Kind.SINGLE?box(5,0,5,11,3,11):box(2,0,2,14,kind==Kind.SMALL?3:5,14);
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p) {
        return w.getBlockState(p.below()).isFaceSturdy(w,p.below(),Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState s,Direction d,BlockState other,LevelAccessor w,BlockPos p,BlockPos from) {
        return d==Direction.DOWN && !canSurvive(s,w,p)?Blocks.AIR.defaultBlockState():s;
    }
    static boolean igniter(ItemStack s,Level w) {return s.is(Items.FLINT_AND_STEEL) || IncenseItem.active(s,w);}
    private static boolean mayUse(Player p,Level w,BlockPos at,Direction face,ItemStack stack) {
        return !p.isSpectator() && p.mayBuild() && w.mayInteract(p,at) && p.mayUseItemAt(at,face,stack);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState s,Level w,BlockPos p,Player who,InteractionHand hand,BlockHitResult hit) {
        if(!igniter(stack,w))return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(!mayUse(who,w,p,hit.getDirection(),stack))return ItemInteractionResult.FAIL;
        if(w instanceof ServerLevel server && ignite(server,p,who.getUUID()) && stack.is(Items.FLINT_AND_STEEL))
            IncenseItem.useIgniter(stack,who,hand);
        return ItemInteractionResult.sidedSuccess(w.isClientSide);
    }
    static boolean ignite(ServerLevel w,BlockPos p,UUID owner) {
        var s=w.getBlockState(p);
        if(!(s.getBlock() instanceof Firecrackers block) || s.getValue(LIT) || !(w.getBlockEntity(p) instanceof Fuse fuse))return false;
        fuse.owner=owner;fuse.fired=0;fuse.due=w.getGameTime()+50;fuse.setChanged();
        w.setBlock(p,s.setValue(LIT,true),UPDATE_ALL);
        w.scheduleTick(p,block,50);
        w.playSound(null,p,SoundEvents.TNT_PRIMED,SoundSource.BLOCKS,.55f,1.6f);
        w.gameEvent(GameEvent.PRIME_FUSE,p,GameEvent.Context.of(owner==null?null:w.getEntity(owner)));
        return true;
    }
    private static boolean nearbyIgniter(ServerLevel w,BlockPos p) {
        for(var d:Direction.values()) {
            var at=p.relative(d);if(!w.hasChunkAt(at))continue;
            var s=w.getBlockState(at);
            if(s.getBlock() instanceof Firecrackers && s.getValue(LIT))return true;
            if(w.getBlockEntity(at) instanceof IncenseEntity incense && incense.active(w.getGameTime()))return true;
        }
        return false;
    }
    @Override protected void neighborChanged(BlockState s,Level w,BlockPos p,Block from,BlockPos at,boolean moving) {
        if(w instanceof ServerLevel server && !s.getValue(LIT) && nearbyIgniter(server,p))w.scheduleTick(p,this,1);
    }
    @Override protected void onPlace(BlockState s,Level w,BlockPos p,BlockState before,boolean moving) {
        if(!before.is(this) && w instanceof ServerLevel server && !s.getValue(LIT) && nearbyIgniter(server,p))w.scheduleTick(p,this,1);
    }
    @Override protected void tick(BlockState s,ServerLevel w,BlockPos p,RandomSource random) {
        if(!s.getValue(LIT)) {
            if(nearbyIgniter(w,p)) {
                UUID owner=null;
                for(var d:Direction.values())if(w.hasChunkAt(p.relative(d)) && w.getBlockEntity(p.relative(d)) instanceof Fuse f && f.getBlockState().getValue(LIT)) {owner=f.owner;break;}
                ignite(w,p,owner);
            }
            return;
        }
        if(!(w.getBlockEntity(p) instanceof Fuse fuse))return;
        if(w.getGameTime()<fuse.due) {w.scheduleTick(p,this,(int)Math.clamp(fuse.due-w.getGameTime(),1,50));return;}
        if(fuse.fired>=kind.bursts) {w.removeBlock(p,false);return;}
        Vec3 at=p.getBottomCenter().add(0,.15,0);
        if(kind!=Kind.SINGLE)at=at.add(((fuse.fired*2)%3-1)*.65,0,((fuse.fired/3)%3-1)*.65);
        // Commit the shot before effects; a saved fuse can never repeat a completed burst.
        if(fuse.fired==0 && kind==Kind.STRING)fuse.opening=SpringFestival.opening(w,p,fuse.owner);
        fuse.fired++;fuse.due=w.getGameTime()+5;fuse.setChanged();
        blast(w,at,fuse.owner==null?null:w.getEntity(fuse.owner),null,kind,fuse.opening);
        if(fuse.fired==kind.bursts)w.removeBlock(p,false);else w.scheduleTick(p,this,5);
    }
    @Override public void animateTick(BlockState s,Level w,BlockPos p,RandomSource r) {
        if(s.getValue(LIT)) {w.addParticle(ParticleTypes.SMOKE,p.getX()+.5,p.getY()+.3,p.getZ()+.5,0,.025,0);if(r.nextBoolean())w.addParticle(ParticleTypes.FLAME,p.getX()+.5,p.getY()+.25,p.getZ()+.5,0,.015,0);}
    }
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s) {return new Fuse(p,s);}
    static boolean protectedFrom(LivingEntity target,Entity caster) {
        if(target.isSpectator() || !target.isAlive())return true;
        boolean friendly=target instanceof Player || target instanceof AbstractVillager || target instanceof Taoist
                || target instanceof TamableAnimal pet && pet.isTame()
                || target instanceof AbstractHorse horse && horse.isTamed() || Sealing.protectedTarget(target);
        if(friendly && !FRIENDLY_FIRE.get())return true;
        return target instanceof Player other && caster instanceof Player player && other!=player && !player.canHarmPlayer(other);
    }
    static void blast(ServerLevel w,Vec3 at,Entity caster,Entity direct) {
        blast(w,at,caster,direct,Kind.SINGLE,false);
    }
    static void blast(ServerLevel w,Vec3 at,Entity caster,Entity direct,Kind kind,boolean opening) {
        if(!opening)SpringFestival.scare(w,at,caster,kind.fright);
        var damage=new DamageSource(w.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE),direct,caster,at);
        w.playSound(null,at.x,at.y,at.z,SoundEvents.FIREWORK_ROCKET_BLAST,SoundSource.BLOCKS,.7f,1.15f);
        w.playSound(null,at.x,at.y,at.z,SoundEvents.GENERIC_EXPLODE.value(),SoundSource.BLOCKS,.25f,.72f);
        w.sendParticles(ParticleTypes.EXPLOSION,at.x,at.y,at.z,1,0,0,0,0);
        w.sendParticles(ParticleTypes.SMOKE,at.x,at.y,at.z,9,.35,.3,.35,.04);
        w.sendParticles(new ItemParticleOption(ParticleTypes.ITEM,new ItemStack(Items.RED_DYE)),at.x,at.y,at.z,9,.35,.3,.35,.13);
        w.gameEvent(GameEvent.EXPLODE,at,GameEvent.Context.of(caster));
        for(var target:w.getEntitiesOfClass(LivingEntity.class,new AABB(at,at).inflate(3))) {
            if(target.distanceToSqr(at)>9 || protectedFrom(target,caster))continue;
            boolean zombie=Sealing.zombie(target);
            if(target.hurt(damage,zombie?6:3)) {
                double x=at.x-target.getX(),z=at.z-target.getZ();if(x*x+z*z<1e-5)x=.01;
                target.knockback(.6,x,z);
                if(zombie)target.addEffect(new MobEffectInstance(Sealing.FEAR,40,0));
            }
        }
    }
    static final class Fuse extends BlockEntity {
        UUID owner;long due;int fired;boolean opening;
        Fuse(BlockPos p,BlockState s) {super(TYPE.get(),p,s);}
        @Override public void onLoad() {
            super.onLoad();
            if(level instanceof ServerLevel server && getBlockState().getValue(LIT))
                server.scheduleTick(worldPosition,getBlockState().getBlock(),(int)Math.clamp(due-server.getGameTime(),1,50));
        }
        @Override protected void saveAdditional(CompoundTag n,HolderLookup.Provider p) {
            super.saveAdditional(n,p);n.putInt("Version",1);n.putLong("NextBurst",due);n.putInt("Fired",fired);if(owner!=null)n.putUUID("Igniter",owner);
            n.putBoolean("Opening",opening);
        }
        @Override protected void loadAdditional(CompoundTag n,HolderLookup.Provider p) {
            super.loadAdditional(n,p);due=n.getLong("NextBurst");fired=Math.clamp(n.getInt("Fired"),0,((Firecrackers)getBlockState().getBlock()).kind.bursts);
            owner=n.hasUUID("Igniter")?n.getUUID("Igniter"):null;
            opening=n.getBoolean("Opening");
        }
    }
    static final class CrackerItem extends BlockItem {
        CrackerItem(Firecrackers block) {super(block,new Item.Properties());}
        @Override public InteractionResult useOn(UseOnContext c) {
            var p=c.getPlayer();
            if(p==null || p.isSpectator() || !p.mayBuild())return InteractionResult.FAIL;
            // On a block the same offhand gesture throws; otherwise it places without a cooldown.
            if(this==ITEM.get() && c.getHand()==InteractionHand.MAIN_HAND && igniter(p.getOffhandItem(),c.getLevel())) {
                if(!mayUse(p,c.getLevel(),c.getClickedPos(),c.getClickedFace(),c.getItemInHand()))return InteractionResult.FAIL;
                return use(c.getLevel(),p,c.getHand()).getResult();
            }
            return super.useOn(c);
        }
        @Override public InteractionResultHolder<ItemStack> use(Level w,Player p,InteractionHand hand) {
            var stack=p.getItemInHand(hand);
            if(this!=ITEM.get() || hand!=InteractionHand.MAIN_HAND || !igniter(p.getOffhandItem(),w))return InteractionResultHolder.pass(stack);
            if(p.isSpectator() || !p.mayBuild() || !w.mayInteract(p,p.blockPosition()))return InteractionResultHolder.fail(stack);
            if(w instanceof ServerLevel server) {
                var flight=new FirecrackerFlight(server,p);
                if(!server.addFreshEntity(flight))return InteractionResultHolder.fail(stack);
                stack.consume(1,p);if(p.getOffhandItem().is(Items.FLINT_AND_STEEL))IncenseItem.useIgniter(p.getOffhandItem(),p,InteractionHand.OFF_HAND);
                w.playSound(null,p.blockPosition(),SoundEvents.SNOWBALL_THROW,SoundSource.PLAYERS,.55f,.8f);
            }
            return InteractionResultHolder.sidedSuccess(stack,w.isClientSide);
        }
        @Override public String getDescriptionId() {return getBlock()==SINGLE.get()?"item."+ID+".firecracker":super.getDescriptionId();}
        @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag flags) {
            lines.add(Component.translatable("firecracker."+ID+"."+(this==ITEM.get()?"single_hint":this==SMALL_ITEM.get()?"small_hint":"string_hint")));
            lines.add(Component.translatable("firecracker."+ID+".protection"));
        }
    }
}
