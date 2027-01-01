package com.civinar.chinesefolklore;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class MintBlock extends Block implements EntityBlock {
    MintBlock() {
        super(Properties.ofFullCopy(Blocks.FURNACE).noOcclusion().lightLevel(s -> s.getValue(LIT) ? 13 : 0));
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH).setValue(LIT, false));
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return WorkstationShapes.mint(state.getValue(HORIZONTAL_FACING));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING, LIT);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(HORIZONTAL_FACING, ctx.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(HORIZONTAL_FACING)));
    }
    @Override public Mint newBlockEntity(BlockPos pos, BlockState state) { return new Mint(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level w, BlockState state, BlockEntityType<T> type) {
        return w.isClientSide || type != Economy.FURNACE.get() ? null : (level, pos, s, be) -> ((Mint)be).tick();
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level w, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p && w.getBlockEntity(pos) instanceof Mint mint) p.openMenu(mint);
        return InteractionResult.sidedSuccess(w.isClientSide);
    }
    @Override protected void onRemove(BlockState state, Level w, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !w.isClientSide && w.getBlockEntity(pos) instanceof Mint mint) {
            Containers.dropContents(w, pos, mint);
        }
        super.onRemove(state, w, pos, next, moving);
    }
}
