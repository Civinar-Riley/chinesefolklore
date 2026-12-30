package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Single-block fittings for the underside of a beam or the top of a table. */
abstract class GardenDecor extends Block {
    static final DirectionProperty FACE = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty TABLE = BooleanProperty.create("on_table");
    static final BooleanProperty BEAM = BooleanProperty.create("on_beam");
    private static final TagKey<Block> BEAMS = TagKey.create(Registries.BLOCK, id("hanging_beams"));
    static final BooleanProperty RINGING = BooleanProperty.create("ringing");
    static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    private static Supplier<SoundEvent> sound(String key) {
        return EscortBell.SOUNDS.register(key, () -> SoundEvent.createVariableRangeEvent(id(key)));
    }
    private static final Supplier<SoundEvent> BELL_SOUND = sound("bronze_bell");
    private static final Supplier<SoundEvent> CHIME_SOUND = sound("wind_chime");
    private static final Supplier<SoundEvent> FISH_SOUND = sound("wooden_fish");
    static final DeferredBlock<Blind> BLIND = block("bamboo_blind", Blind::new);
    static final DeferredBlock<Instrument> BELL = block("bronze_bell", () ->
            new Instrument(Properties.ofFullCopy(Blocks.COPPER_BLOCK), Direction.UP, BELL_SOUND, 24, box(2,2,2,14,16,14)));
    static final DeferredBlock<Instrument> CHIME = block("wind_chime", () ->
            new Instrument(Properties.ofFullCopy(Blocks.COPPER_BLOCK).strength(.6f).noCollission(), Direction.UP,
                    CHIME_SOUND, 20, box(4,1,4,12,16,12)));
    static final DeferredBlock<WoodenFish> FISH = block("wooden_fish", WoodenFish::new);
    static final DeferredBlock<TableCenser> CENSER = block("table_censer", TableCenser::new);
    static final Supplier<BlockEntityType<TableCenser.Contents>> INCENSE_HOLDER = ENTITIES.register("table_censer", () ->
            BlockEntityType.Builder.of(TableCenser.Contents::new, CENSER.get()).build(null));

    static void register() {}
    private final Direction support;

    GardenDecor(Properties properties, Direction support) {
        super(properties.noOcclusion().pushReaction(PushReaction.BLOCK));
        this.support = support;
        var state = defaultBlockState().setValue(FACE, Direction.NORTH);
        registerDefaultState(support == Direction.UP ? state.setValue(BEAM, false) : state);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACE); }
    @Override protected BlockState rotate(BlockState state, Rotation turn) { return state.setValue(FACE, turn.rotate(state.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) { return state.setValue(FACE, mirror.mirror(state.getValue(FACE))); }

    // The table renders ordinary displayed items itself. A working instrument occupies the entire section.
    static boolean coversTable(Level world, BlockPos table) {
        var above = world.getBlockState(table.above());
        return above.getBlock() instanceof GardenDecor && above.hasProperty(TABLE) && above.getValue(TABLE);
    }
    private static boolean isTable(BlockState base) {
        return base.getBlock() instanceof DisplayTable || base.getBlock() instanceof OfferingTable t && !t.altar;
    }
    private static boolean freeSection(Level world, BlockPos pos, BlockState base, Player player) {
        if (player == null || !world.mayInteract(player, pos)) return false;
        var storage = world.getBlockEntity(pos);
        if (base.getBlock() instanceof OfferingTable table) {
            return table.permitted(world, pos, base, player) && storage instanceof Offerings tray
                    && tray.items.stream().allMatch(ItemStack::isEmpty);
        }
        return storage instanceof DisplayTable.Contents table && table.items.stream().allMatch(ItemStack::isEmpty);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var world = ctx.getLevel();
        var pos = ctx.getClickedPos();
        var state = defaultBlockState().setValue(FACE, ctx.getHorizontalDirection().getOpposite());
        if (support == Direction.UP) state = state.setValue(BEAM, world.getBlockState(pos.above()).is(BEAMS));
        if (state.hasProperty(TABLE)) {
            var base = world.getBlockState(pos.below());
            if (isTable(base)) {
                if (!freeSection(world, pos.below(), base, ctx.getPlayer())) return null;
                state = state.setValue(TABLE, true);
            }
        }
        return state.canSurvive(world, pos) ? state : null;
    }
    @Override protected boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        var at = pos.relative(support);
        if (!world.hasChunkAt(at)) return false;
        var base = world.getBlockState(at);
        if (support == Direction.UP) return base.is(BEAMS) || Block.canSupportCenter(world, at, Direction.DOWN);
        return state.getValue(TABLE) ? isTable(base) : base.isFaceSturdy(world, at, Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState other,
                                                LevelAccessor world, BlockPos pos, BlockPos neighbour) {
        if (side != support) return state;
        if (!state.canSurvive(world, pos)) return Blocks.AIR.defaultBlockState();
        return support == Direction.UP ? state.setValue(BEAM, other.is(BEAMS)) : state;
    }
    static boolean permitted(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit, ItemStack held) {
        return !player.isSpectator() && player.isAlive() && player.mayBuild() && player.level() == world
                && world.hasChunkAt(pos) && world.getBlockState(pos) == state && state.canSurvive(world, pos)
                && world.mayInteract(player, pos) && player.mayUseItemAt(pos, hit.getDirection(), held);
    }

    static final class Blind extends GardenDecor {
        private static final VoxelShape FULL_X = box(0,0,6,16,16,10), ROLL_X = box(0,12,6,16,16,10);
        private static final VoxelShape FULL_Z = box(6,0,0,10,16,16), ROLL_Z = box(6,12,0,10,16,16);
        Blind() {
            super(Properties.ofFullCopy(Blocks.BAMBOO_PLANKS).strength(.6f).noCollission(), Direction.UP);
            registerDefaultState(defaultBlockState().setValue(OPEN, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACE, OPEN, BEAM); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
            boolean spanX = state.getValue(FACE).getAxis() == Direction.Axis.Z;
            return state.getValue(OPEN) ? (spanX ? ROLL_X : ROLL_Z) : (spanX ? FULL_X : FULL_Z);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            if (!permitted(state, world, pos, player, hit, ItemStack.EMPTY)) return InteractionResult.FAIL;
            if (!world.isClientSide) {
                var next = state.cycle(OPEN);
                if (!world.setBlock(pos, next, UPDATE_ALL)) return InteractionResult.FAIL;
                boolean raised = next.getValue(OPEN);
                world.playSound(null, pos, SoundEvents.BAMBOO_WOOD_HIT, SoundSource.BLOCKS, .6f, raised ? 1.25f : .85f);
                world.gameEvent(player, raised ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
            }
            return InteractionResult.sidedSuccess(world.isClientSide);
        }
    }

    static class Instrument extends GardenDecor {
        final Supplier<SoundEvent> sound;
        final int cooldown;
        private final VoxelShape shape;
        Instrument(Properties properties, Direction support, Supplier<SoundEvent> sound, int cooldown, VoxelShape shape) {
            super(properties, support);
            this.cooldown = cooldown;
            this.shape = shape;
            this.sound = sound;
            registerDefaultState(defaultBlockState().setValue(RINGING, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACE, RINGING, BEAM); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) { return shape; }
        @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                                             Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.isEmpty() ? hand != InteractionHand.MAIN_HAND : !stack.is(Items.STICK))
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!permitted(state, world, pos, player, hit, stack)) return ItemInteractionResult.FAIL;
            if (!world.isClientSide && !state.getValue(RINGING)) {
                if (!world.setBlock(pos, state.setValue(RINGING, true), UPDATE_CLIENTS)) return ItemInteractionResult.FAIL;
                world.scheduleTick(pos, this, cooldown);
                world.playSound(null, pos, sound.get(), SoundSource.BLOCKS, this == CHIME.get() ? .55f : .9f, 1);
                world.gameEvent(player, GameEvent.BLOCK_ACTIVATE, pos);
            }
            return ItemInteractionResult.sidedSuccess(world.isClientSide);
        }
        @Override protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
            if (state.getValue(RINGING)) world.setBlock(pos, state.setValue(RINGING, false), UPDATE_CLIENTS);
        }
        @Override public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
            if (this == CHIME.get() && !state.getValue(RINGING) && random.nextInt(96) == 0) {
                world.playLocalSound(pos, sound.get(), SoundSource.AMBIENT, .26f, .94f + .12f * random.nextFloat(), false);
            }
        }
    }

    static final class WoodenFish extends Instrument {
        private static final VoxelShape ON_TABLE = box(2,0,2,14,8,14);
        WoodenFish() {
            super(Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS), Direction.DOWN, FISH_SOUND, 5, box(2,0,2,14,10,14));
            registerDefaultState(defaultBlockState().setValue(TABLE, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACE, RINGING, TABLE); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
            return state.getValue(TABLE) ? ON_TABLE : super.getShape(state, world, pos, ctx);
        }
    }
}
