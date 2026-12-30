package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

/** A single stored stack preserves repairs, enchantments and the altar mark. No block ticker. */
final class WallMirror extends Block implements EntityBlock {
    static final DeferredBlock<WallMirror> BLOCK=BLOCKS.register("wall_mirror",WallMirror::new);
    static final Supplier<BlockEntityType<Mount>> TYPE=ENTITIES.register("wall_mirror",()->
            BlockEntityType.Builder.of(Mount::new,BLOCK.get()).build(null));
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty LIT=BlockStateProperties.LIT;
    static void register() {}
    WallMirror() {
        super(Properties.of().noLootTable().noCollission().strength(.6f).sound(SoundType.COPPER).pushReaction(PushReaction.DESTROY));
        registerDefaultState(defaultBlockState().setValue(LIT,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACE,LIT); }
    @Override protected BlockState rotate(BlockState s,Rotation r) { return s.setValue(FACE,r.rotate(s.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState s,Mirror m) { return rotate(s,m.getRotation(s.getValue(FACE))); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var face=ctx.getClickedFace();
        return face.getAxis().isHorizontal()?defaultBlockState().setValue(FACE,face)
                .setValue(LIT,RitualWeapons.readyMirror(ctx.getItemInHand())):null;
    }
    @Override protected boolean canSurvive(BlockState state,LevelReader w,BlockPos pos) {
        var face=state.getValue(FACE); var at=pos.relative(face.getOpposite());
        return w.getBlockState(at).isFaceSturdy(w,at,face);
    }
    @Override protected BlockState updateShape(BlockState s,Direction side,BlockState next,LevelAccessor w,BlockPos pos,BlockPos from) {
        return side==s.getValue(FACE).getOpposite() && !canSurvive(s,w,pos)?Blocks.AIR.defaultBlockState():s;
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext ctx) {
        return switch (s.getValue(FACE)) {
            case SOUTH -> box(2,1,0,14,16,2.5);
            case WEST -> box(13.5,1,2,16,16,14);
            case EAST -> box(0,1,2,2.5,16,14);
            default -> box(2,1,13.5,14,16,16);
        };
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s) { return new Mount(pos,s); }
    @Override public void setPlacedBy(Level w,BlockPos pos,BlockState s,LivingEntity owner,ItemStack stack) {
        if (w.getBlockEntity(pos) instanceof Mount m) { m.stack=stack.copyWithCount(1);m.owner=owner==null?null:owner.getUUID();m.setChanged(); }
    }
    @Override public BlockState playerWillDestroy(Level w,BlockPos pos,BlockState s,Player player) {
        if (player.isCreative() && w.getBlockEntity(pos) instanceof Mount m) m.stack=ItemStack.EMPTY;
        return super.playerWillDestroy(w,pos,s,player);
    }
    @Override protected void onRemove(BlockState s,Level w,BlockPos pos,BlockState next,boolean moving) {
        if (next.is(this)) return;
        if (!w.isClientSide && w.getBlockEntity(pos) instanceof Mount m && !m.stack.isEmpty()) {
            var stack=m.stack; m.stack=ItemStack.EMPTY; popResource(w,pos,stack);
        }
        super.onRemove(s,w,pos,next,moving);
    }
    static final class Mount extends BlockEntity {
        ItemStack stack=ItemStack.EMPTY;
        java.util.UUID owner;
        Mount(BlockPos pos,BlockState s) { super(TYPE.get(),pos,s); }
        boolean shinesOn(PathfinderMob mob) {
            if (!(level instanceof ServerLevel w) || isRemoved() || !getBlockState().getValue(LIT)
                    || !RitualWeapons.readyMirror(stack) || mob instanceof CorpseKing || Sealing.protectedTarget(mob)) return false;
            var ownerPlayer=owner==null?null:w.getPlayerByUUID(owner);
            if(mob instanceof WanderingGhost ghost && ghost.festivalBound() && (ownerPlayer==null || !GhostFestival.allowed(ghost,ownerPlayer)))return false;
            var face=getBlockState().getValue(FACE);
            var center=worldPosition.getCenter(); var end=mob.getBoundingBox().getCenter();
            if (!RitualWeapons.cone(Vec3.atLowerCornerOf(face.getNormal()),end.subtract(center),8)) return false;
            return w.clip(new ClipContext(center,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mob)).getType()==HitResult.Type.MISS;
        }
        @Override protected void saveAdditional(CompoundTag n,HolderLookup.Provider p) {
            super.saveAdditional(n,p); if (!stack.isEmpty()) n.put("Mirror",stack.save(p));if(owner!=null)n.putUUID("Owner",owner);
        }
        @Override protected void loadAdditional(CompoundTag n,HolderLookup.Provider p) {
            super.loadAdditional(n,p); stack=ItemStack.parseOptional(p,n.getCompound("Mirror"));
            owner=n.hasUUID("Owner")?n.getUUID("Owner"):null;
        }
        @Override public void onLoad() {
            super.onLoad(); if (getBlockState().getValue(LIT) && level instanceof ServerLevel w) IncenseAura.track(w,this);
        }
        @Override public void setRemoved() { IncenseAura.forget(this);super.setRemoved(); }
        @Override public void onChunkUnloaded() { IncenseAura.forget(this);super.onChunkUnloaded(); }
    }
}
