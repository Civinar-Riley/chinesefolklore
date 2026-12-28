package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.*;
import org.joml.Vector3f;

final class HouseWard extends Block implements EntityBlock {
    static final DirectionProperty FACE = DirectionProperty.create("facing", d -> d != Direction.DOWN);
    static final DeferredBlock<HouseWard> POSTED = BLOCKS.register("house_ward", HouseWard::new);
    static final DeferredItem<BlockItem> PAPER = ITEMS.register("house_ward", () ->
            new BlockItem(POSTED.get(), new Item.Properties().stacksTo(16)) {
                @Override public InteractionResult useOn(UseOnContext ctx) {
                    var p = ctx.getPlayer();
                    if (p == null || p.isSpectator() || !ctx.isSecondaryUseActive()) return InteractionResult.PASS;
                    var result = super.useOn(ctx);
                    if (!result.consumesAction() && !ctx.getLevel().isClientSide) p.displayClientMessage(Fuzhou.msg("ward_invalid"), true);
                    return result;
                }
            });
    static final Supplier<BlockEntityType<Posted>> TYPE = ENTITIES.register("house_ward", () ->
            BlockEntityType.Builder.of(Posted::new, POSTED.get()).build(null));
    static void register() {}
    static boolean known(Player player) { return Handbook.knowledge(player).getBoolean("houseWard"); }
    HouseWard() { super(Properties.of().noCollission().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(FACE); }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACE, rotation.rotate(state.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) { return state.setValue(FACE, mirror.mirror(state.getValue(FACE))); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACE)) {
            case NORTH -> box(5,1,15,11,15,16);
            case SOUTH -> box(5,1,0,11,15,1);
            case EAST -> box(0,1,5,1,15,11);
            case WEST -> box(15,1,5,16,15,11);
            default -> box(5,0,1,11,1,15);
        };
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var face = ctx.getClickedFace();
        return face == Direction.DOWN ? null : defaultBlockState().setValue(FACE, face);
    }
    @Override protected boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        var face = state.getValue(FACE);
        var support = pos.relative(face.getOpposite());
        return world.getBlockState(support).isFaceSturdy(world, support, face);
    }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState next, LevelAccessor world, BlockPos pos, BlockPos from) {
        return side == state.getValue(FACE).getOpposite() && !canSurvive(state, world, pos) ? Blocks.AIR.defaultBlockState() : state;
    }
    @Override public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (world instanceof ServerLevel server) {
            var at = pos.getCenter().relative(state.getValue(FACE), -.4);
            server.sendParticles(new DustParticleOptions(new Vector3f(.95f,.12f,.04f), 1), at.x, at.y, at.z, 13, .12,.17,.12,.02);
        }
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player p, BlockHitResult hit) {
        if (!p.isShiftKeyDown() || !p.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (p.isSpectator() || !world.mayInteract(p, pos) || !p.mayUseItemAt(pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
        if (!world.isClientSide && world.removeBlock(pos, false) && !p.isCreative()) {
            p.getInventory().placeItemBackInInventory(new ItemStack(PAPER.get()));
        }
        return InteractionResult.sidedSuccess(world.isClientSide);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Posted(pos, state); }

    // Lifetime hooks keep the chunk index current without ticking individual papers.
    static final class Posted extends BlockEntity {
        Posted(BlockPos pos, BlockState state) { super(TYPE.get(), pos, state); }
        @Override public void onLoad() {
            super.onLoad();
            if (level instanceof ServerLevel server) IncenseAura.track(server, this);
        }
        @Override public void setRemoved() { IncenseAura.forget(this); super.setRemoved(); }
        @Override public void onChunkUnloaded() { IncenseAura.forget(this); super.onChunkUnloaded(); }
    }
}
