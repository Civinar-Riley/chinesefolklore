package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Wood and stone furniture share temporary seat entities. Empty seats have no ticker. */
final class Seating extends Block {
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final IntegerProperty PART=IntegerProperty.create("part",0,1);
    static final List<DeferredBlock<Seating>> ALL=new ArrayList<>();
    static {
        for(String wood:List.of("peach","dark_oak")) for(boolean chair:new boolean[]{false,true})
            ALL.add(block(wood+(chair?"_armchair":"_bench"),()->new Seating(chair)));
    }
    static final Supplier<EntityType<Seat>> SEAT=Fuzhou.TYPES.register("furniture_seat",()->
            EntityType.Builder.of(Seat::new,MobCategory.MISC).sized(.2f,.1f).noSave().noSummon()
                    .clientTrackingRange(6).build(id("furniture_seat").toString()));
    final boolean chair;
    static void register() {}
    Seating(boolean chair) {
        super(Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).noOcclusion().pushReaction(PushReaction.BLOCK));
        this.chair=chair;registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH).setValue(PART,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {b.add(FACE,PART);}
    BlockPos section(BlockPos pos,BlockState s,int part) {
        return pos.relative(chair?Direction.UP:s.getValue(FACE).getClockWise(),part-s.getValue(PART));
    }
    boolean complete(LevelReader w,BlockPos pos,BlockState s) {
        var other=section(pos,s,1-s.getValue(PART));
        return w.hasChunkAt(other) && w.getBlockState(other)==s.setValue(PART,1-s.getValue(PART));
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var s=defaultBlockState().setValue(FACE,ctx.getHorizontalDirection().getOpposite());var w=ctx.getLevel();
        for(int i=0;i<2;i++) {
            var at=section(ctx.getClickedPos(),s,i);var part=s.setValue(PART,i);
            if(w.isOutsideBuildHeight(at) || !w.getWorldBorder().isWithinBounds(at) || !w.hasChunkAt(at)
                    || i!=0 && !w.getBlockState(at).canBeReplaced(ctx)
                    || !w.isUnobstructed(part,at,CollisionContext.empty())
                    || ctx.getPlayer()!=null && !w.mayInteract(ctx.getPlayer(),at)
                    || (!chair || i==0) && !part.canSurvive(w,at))return null;
        }
        return s;
    }
    @Override public void setPlacedBy(Level w,BlockPos p,BlockState s,LivingEntity user,ItemStack item) {
        w.setBlock(section(p,s,1),s.setValue(PART,1),UPDATE_ALL);
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos pos) {
        if(chair && s.getValue(PART)==1)return complete(w,pos,s);
        return w.hasChunkAt(pos.below()) && w.getBlockState(pos.below()).isFaceSturdy(w,pos.below(),Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState s,Direction side,BlockState neighbor,LevelAccessor w,BlockPos p,BlockPos q) {
        // onRemove removes the companion without generating a second furniture drop.
        return side==Direction.DOWN && (!chair || s.getValue(PART)==0) && !s.canSurvive(w,p)?Blocks.AIR.defaultBlockState():s;
    }
    @Override protected BlockState rotate(BlockState s,Rotation r) {return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState s,Mirror m) {
        var result=s.setValue(FACE,m.mirror(s.getValue(FACE)));
        return !chair && m!=Mirror.NONE?result.setValue(PART,1-s.getValue(PART)):result;
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c) {
        if(!chair)return s.getValue(FACE).getAxis()==Direction.Axis.Z?box(0,0,3,16,8,13):box(3,0,0,13,8,16);
        var face=s.getValue(FACE);
        var back=switch(face) {
            case NORTH->box(2,0,12,14,s.getValue(PART)==0?16:13,15);
            case SOUTH->box(2,0,1,14,s.getValue(PART)==0?16:13,4);
            case EAST->box(1,0,2,4,s.getValue(PART)==0?16:13,14);
            default->box(12,0,2,15,s.getValue(PART)==0?16:13,14);
        };
        return s.getValue(PART)==1?back:Shapes.or(box(1,0,1,15,8,15),back);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos pos,Player p,BlockHitResult hit) {
        var root=section(pos,s,0);var at=chair?root:pos;
        if(!w.mayInteract(p,pos) || !w.mayInteract(p,root) || !complete(w,pos,s))return InteractionResult.FAIL;
        return sit(s,w,at,p,chair);
    }
    static InteractionResult sit(BlockState s,Level w,BlockPos at,Player p,boolean chair) {
        if(p.isSpectator() || p.isPassenger() || p.isSleeping() || p.isShiftKeyDown() || !p.getMainHandItem().isEmpty())return InteractionResult.FAIL;
        var front=s.getValue(FACE);
        var sit=Vec3.atBottomCenterOf(at).add(chair?front.getStepX()*.1:0,.5,chair?front.getStepZ()*.1:0);
        var bounds=new AABB(sit.x-.3,sit.y+.3,sit.z-.3,sit.x+.3,sit.y+1.3,sit.z+.3);
        if(!w.noCollision(p,bounds))return InteractionResult.FAIL;
        var seats=w.getEntitiesOfClass(Seat.class,new AABB(at),seat->seat.blockPosition().equals(at));
        if(seats.stream().anyMatch(Entity::isVehicle))return InteractionResult.FAIL;
        if(!w.isClientSide) {
            seats.forEach(Entity::discard);
            var seat=new Seat(SEAT.get(),w);seat.setPos(sit);seat.setYRot(s.getValue(FACE).toYRot());
            if(!w.addFreshEntity(seat) || !p.startRiding(seat)) {seat.discard();return InteractionResult.FAIL;}
        }
        return InteractionResult.sidedSuccess(w.isClientSide);
    }
    @Override protected void onRemove(BlockState s,Level w,BlockPos p,BlockState next,boolean moving) {
        if(next.is(this))return;super.onRemove(s,w,p,next,moving);if(w.isClientSide)return;
        var other=section(p,s,1-s.getValue(PART));
        clearSeats(w,p,other);
        if(w.hasChunkAt(other) && w.getBlockState(other)==s.setValue(PART,1-s.getValue(PART)))w.removeBlock(other,false);
    }
    static void clearSeats(Level w,BlockPos p,BlockPos other) {
        for(var seat:w.getEntitiesOfClass(Seat.class,new AABB(p).minmax(new AABB(other))))
            if(seat.blockPosition().equals(p) || seat.blockPosition().equals(other)) {seat.ejectPassengers();seat.discard();}
    }
    static final class Seat extends Entity {
        Seat(EntityType<? extends Seat> type,Level w) {super(type,w);noPhysics=true;}
        @Override public void tick() {
            super.tick();if(level().isClientSide)return;
            var state=level().getBlockState(blockPosition());
            boolean valid=state.is(Courtyard.STOOL.get()) || state.getBlock() instanceof Seating b && (!b.chair || state.getValue(PART)==0) && b.complete(level(),blockPosition(),state);
            if(!isVehicle() || getPassengers().stream().anyMatch(p->!p.isAlive() || p.isRemoved()) || !valid) {ejectPassengers();discard();}
        }
        @Override public Vec3 getPassengerRidingPosition(Entity p) {return position();}
        @Override public Vec3 getDismountLocationForPassenger(LivingEntity p) {
            var state=level().getBlockState(blockPosition());
            var front=state.getBlock() instanceof Seating?state.getValue(FACE):Direction.fromYRot(getYRot());
            for(var d:new Direction[]{front,front.getClockWise(),front.getCounterClockWise(),front.getOpposite()})
                for(int y:new int[]{0,1,-1}) {
                    var at=blockPosition().relative(d).offset(0,y,0);if(!level().hasChunkAt(at))continue;
                    var safe=DismountHelper.findSafeDismountLocation(p.getType(),level(),at,true);if(safe!=null)return safe;
                }
            return super.getDismountLocationForPassenger(p);
        }
        @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}
        @Override protected void readAdditionalSaveData(CompoundTag t) {}
        @Override protected void addAdditionalSaveData(CompoundTag t) {}
    }
}
