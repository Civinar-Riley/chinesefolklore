package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Static 2x3x3 furniture; each column has a native sleeping position, with no saved occupancy. */
final class CanopyBed extends Block {
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final IntegerProperty PART=IntegerProperty.create("part",0,17);
    static final List<DeferredBlock<CanopyBed>> ALL=new ArrayList<>();
    private static final Set<Removal> REMOVING=new HashSet<>();
    private record Removal(Level level,BlockPos root) {}
    private static final VoxelShape[][] COLLISION=new VoxelShape[4][18],OUTLINE=new VoxelShape[4][18];
    static {
        for(String wood:List.of("peach","dark_oak"))for(String color:List.of("red","blue","plain"))
            ALL.add(block(wood+"_"+color+"_canopy_bed",CanopyBed::new));
        for(int part=0;part<18;part++) {
            int side=part%2,depth=part/2%3,height=part/6;
            var shape=height==0?box(0,0,0,16,10,16):Shapes.empty();
            double x=side==0?1:13;
            if(depth!=1) {double z=depth==0?13:1;shape=Shapes.or(shape,box(x,0,z,x+2,16,z+2));}
            if(height==2)shape=Shapes.or(shape,box(0,12,0,16,16,16));
            if(depth==2 && height==1)shape=Shapes.or(shape,box(0,0,0,16,8,2));
            var outline=Shapes.or(shape,side==0?box(0,0,0,1,16,16):box(15,0,0,16,16,16));
            for(int i=0;i<4;i++) {COLLISION[i][part]=shape;OUTLINE[i][part]=outline;shape=turn(shape);outline=turn(outline);}
        }
    }
    static void register() {}
    CanopyBed() {
        super(Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).noOcclusion().isSuffocating((s,w,p)->false)
                .isViewBlocking((s,w,p)->false).pushReaction(PushReaction.BLOCK));
        registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH).setValue(PART,0));
    }
    private static VoxelShape turn(VoxelShape s) {
        var result=Shapes.empty();for(var a:s.toAabbs())result=Shapes.or(result,Shapes.box(1-a.maxZ,a.minY,a.minX,1-a.minZ,a.maxY,a.maxX));return result;
    }
    private static int rotation(BlockState s) {return Math.floorMod(s.getValue(FACE).get2DDataValue()+2,4);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {b.add(FACE,PART);}
    static BlockPos section(BlockPos p,BlockState s,int part) {
        int old=s.getValue(PART);return p.relative(s.getValue(FACE).getClockWise(),part%2-old%2)
                .relative(s.getValue(FACE),part/2%3-old/2%3).above(part/6-old/6);
    }
    static boolean complete(LevelReader w,BlockPos p,BlockState s) {
        for(int i=0;i<18;i++) {var at=section(p,s,i);if(!w.hasChunkAt(at) || w.getBlockState(at)!=s.setValue(PART,i))return false;}return true;
    }
    static boolean permitted(Level w,BlockPos p,BlockState s,Player player) {
        if(player.isSpectator() || player.isSleeping() || !complete(w,p,s))return false;
        for(int i=0;i<18;i++)if(!w.mayInteract(player,section(p,s,i)))return false;return true;
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var s=defaultBlockState().setValue(FACE,ctx.getHorizontalDirection());var w=ctx.getLevel();
        for(int i=0;i<18;i++) {
            var at=section(ctx.getClickedPos(),s,i);var part=s.setValue(PART,i);
            if(w.isOutsideBuildHeight(at) || !w.getWorldBorder().isWithinBounds(at) || !w.hasChunkAt(at)
                    || i!=0 && !w.getBlockState(at).canBeReplaced(ctx) || !w.isUnobstructed(part,at,CollisionContext.empty())
                    || ctx.getPlayer()!=null && !w.mayInteract(ctx.getPlayer(),at) || i<6 && !part.canSurvive(w,at))return null;
        }return s;
    }
    @Override public void setPlacedBy(Level w,BlockPos p,BlockState s,LivingEntity user,ItemStack stack) {
        for(int i=1;i<18;i++)w.setBlock(section(p,s,i),s.setValue(PART,i),UPDATE_ALL);
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p) {
        var floor=p.below(s.getValue(PART)/6+1);return w.hasChunkAt(floor) && w.getBlockState(floor).isFaceSturdy(w,floor,Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState s,Direction side,BlockState n,LevelAccessor w,BlockPos p,BlockPos q) {
        return side==Direction.DOWN && s.getValue(PART)<6 && !s.canSurvive(w,p)?Blocks.AIR.defaultBlockState():s;
    }
    @Override protected BlockState rotate(BlockState s,Rotation r) {return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState s,Mirror m) {
        var next=s.setValue(FACE,m.mirror(s.getValue(FACE)));return m==Mirror.NONE?next:next.setValue(PART,s.getValue(PART)^1);
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c) {return OUTLINE[rotation(s)][s.getValue(PART)];}
    @Override protected VoxelShape getCollisionShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c) {return COLLISION[rotation(s)][s.getValue(PART)];}
    @Override public boolean isBed(BlockState s,BlockGetter w,BlockPos p,LivingEntity user) {return s.getValue(PART)==4 || s.getValue(PART)==5;}
    @Override public Direction getBedDirection(BlockState s,LevelReader w,BlockPos p) {return s.getValue(FACE);}
    // Occupancy belongs to the live sleeper. Leaving, dying or reconnecting cannot leave a saved flag.
    @Override public void setBedOccupied(BlockState s,Level w,BlockPos p,LivingEntity user,boolean occupied) {}
    static boolean occupied(Level w,BlockPos head) {
        return !w.getEntitiesOfClass(LivingEntity.class,new AABB(head).inflate(1),e->e.isAlive() && !e.isRemoved() && e.getSleepingPos().filter(head::equals).isPresent()).isEmpty();
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos pos,Player player,BlockHitResult hit) {
        if(!permitted(w,pos,s,player))return InteractionResult.FAIL;
        if(w.isClientSide)return InteractionResult.CONSUME;
        var head=section(pos,s,4+s.getValue(PART)%2);
        if(!BedBlock.canSetSpawn(w)) {
            w.removeBlock(pos,false);var center=head.getCenter();
            w.explode(null,w.damageSources().badRespawnPointExplosion(center),null,center,5,true,Level.ExplosionInteraction.BLOCK);
        } else if(occupied(w,head))player.displayClientMessage(Component.translatable("block.minecraft.bed.occupied"),true);
        else player.startSleepInBed(head).ifLeft(problem->{if(problem.getMessage()!=null)player.displayClientMessage(problem.getMessage(),true);});
        return InteractionResult.SUCCESS;
    }
    @Override public Optional<ServerPlayer.RespawnPosAngle> getRespawnPosition(BlockState s,EntityType<?> type,LevelReader w,BlockPos p,float angle) {
        if(!w.dimensionType().bedWorks() || !isBed(s,w,p,null) || !complete(w,p,s))return Optional.empty();
        var root=section(p,s,0);var face=s.getValue(FACE);int preferred=s.getValue(PART)%2==0?-1:2;
        var candidates=new ArrayList<BlockPos>();
        for(int side:new int[]{preferred,1-preferred})for(int depth:new int[]{2,1,0})candidates.add(root.relative(face.getClockWise(),side).relative(face,depth));
        for(int depth:new int[]{-1,3})for(int side=0;side<2;side++)candidates.add(root.relative(face.getClockWise(),side).relative(face,depth));
        for(var at:candidates)if(w.hasChunkAt(at) && w.hasChunkAt(at.below()) && w.hasChunkAt(at.above())) {
            var safe=DismountHelper.findSafeDismountLocation(type,w,at,true);if(safe!=null)return Optional.of(ServerPlayer.RespawnPosAngle.of(safe,p));
        }return Optional.empty();
    }
    @Override protected List<ItemStack> getDrops(BlockState s,LootParams.Builder loot) {
        return PendingStorageRemoval.pending(loot.getLevel(),BlockPos.containing(loot.getParameter(LootContextParams.ORIGIN)),s)?List.of():super.getDrops(s,loot);
    }
    @Override protected void onRemove(BlockState s,Level w,BlockPos p,BlockState next,boolean moving) {
        if(next.is(this))return;super.onRemove(s,w,p,next,moving);if(w.isClientSide)return;
        var root=section(p,s,0);var key=new Removal(w,root);if(!REMOVING.add(key))return;
        try {
            var bounds=new AABB(root).minmax(new AABB(section(root,s.setValue(PART,0),17))).inflate(1);
            for(var user:w.getEntitiesOfClass(LivingEntity.class,bounds,e->e.isSleeping() && e.getSleepingPos().map(at->at.equals(section(p,s,4)) || at.equals(section(p,s,5))).orElse(false))) {
                if(user instanceof Player player)player.stopSleepInBed(true,true);else user.stopSleeping();
            }
            for(int i=0;i<18;i++) {
                var at=section(p,s,i);if(at.equals(p))continue;
                if(!w.hasChunkAt(at))PendingStorageRemoval.keep((ServerLevel)w,at,s.setValue(PART,i));
                else if(w.getBlockState(at)==s.setValue(PART,i))w.removeBlock(at,false);
            }
        }finally {REMOVING.remove(key);}
    }
}
