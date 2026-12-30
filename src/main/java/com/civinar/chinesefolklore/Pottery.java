package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.*;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Both vessels need a solid base. Only the planter holds an item. */
abstract class Pottery extends Block {
    static final IntegerProperty WATER = IntegerProperty.create("level", 0, 3);
    static final DeferredBlock<Jar> JAR = block("water_jar", Jar::new);
    static final DeferredBlock<Planter> PLANTER = block("large_flower_pot", Planter::new);
    static final Supplier<BlockEntityType<Plant>> PLANT = ENTITIES.register("large_flower_pot", () ->
            BlockEntityType.Builder.of(Plant::new, PLANTER.get()).build(null));

    static void register() {}
    private Pottery(Properties properties) {
        super(properties.noOcclusion().pushReaction(PushReaction.BLOCK));
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = defaultBlockState();
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }
    @Override protected boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        return world.hasChunkAt(pos.below()) && world.getBlockState(pos.below()).isFaceSturdy(world, pos.below(), Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor world, BlockPos pos, BlockPos from) {
        return side == Direction.DOWN && !state.canSurvive(world, pos) ? Blocks.AIR.defaultBlockState() : state;
    }
    private static boolean permitted(BlockState state, Level world, BlockPos pos, Player player) {
        return !player.isSpectator() && player.isAlive() && player.mayBuild() && player.level() == world
                && world.hasChunkAt(pos) && world.getBlockState(pos) == state && state.canSurvive(world, pos)
                && world.mayInteract(player, pos);
    }
    private static Component levelText(int level) {
        return Component.translatable("pottery." + ID + ".water_level", level);
    }

    static final class Jar extends Pottery {
        private static final VoxelShape SHAPE = Shapes.or(box(3,0,3,13,2,13), box(1,2,1,15,12,15), box(0,12,0,16,14,16));
        Jar() {
            super(Properties.ofFullCopy(Blocks.TERRACOTTA));
            registerDefaultState(defaultBlockState().setValue(WATER, 0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(WATER); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) { return SHAPE; }
        @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
            var stored = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(WATER);
            lines.add(levelText(stored == null ? 0 : stored));
        }
        @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level world, BlockPos pos,
                                                             Player player, InteractionHand hand, BlockHitResult hit) {
            int amount;
            ItemStack result;
            SoundEvent sound;
            if (held.is(Items.WATER_BUCKET)) {
                amount = 3;
                result = new ItemStack(Items.BUCKET);
                sound = SoundEvents.BUCKET_EMPTY;
            } else if (held.is(Items.BUCKET)) {
                amount = -3;
                result = new ItemStack(Items.WATER_BUCKET);
                sound = SoundEvents.BUCKET_FILL;
            } else if (held.is(Items.GLASS_BOTTLE)) {
                amount = -1;
                result = PotionContents.createItemStack(Items.POTION, Potions.WATER);
                sound = SoundEvents.BOTTLE_FILL;
            } else if (held.is(Items.POTION) && held.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER)) {
                amount = 1;
                result = new ItemStack(Items.GLASS_BOTTLE);
                sound = SoundEvents.BOTTLE_EMPTY;
            } else if (held.getItem() instanceof DispensibleContainerItem || held.getItem() instanceof PotionItem || held.is(Items.MILK_BUCKET)) {
                // Swallow the click so a rejected bucket cannot empty next to the jar.
                return ItemInteractionResult.CONSUME_PARTIAL;
            } else return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

            int level = state.getValue(WATER);
            int next = level + amount;
            if (!permitted(state, world, pos, player)) return ItemInteractionResult.CONSUME_PARTIAL;
            if (next < 0 || next > 3) {
                if (!world.isClientSide) player.displayClientMessage(levelText(level), true);
                return ItemInteractionResult.CONSUME_PARTIAL;
            }
            if (!world.isClientSide) {
                if (!world.setBlock(pos, state.setValue(WATER, next), UPDATE_ALL)) return ItemInteractionResult.FAIL;
                player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, result));
                world.playSound(null, pos, sound, SoundSource.BLOCKS, 1, 1);
                world.gameEvent(player, amount > 0 ? GameEvent.FLUID_PLACE : GameEvent.FLUID_PICKUP, pos);
                player.displayClientMessage(levelText(next), true);
            }
            return ItemInteractionResult.sidedSuccess(world.isClientSide);
        }
    }

    static final class Planter extends Pottery implements EntityBlock {
        private static final VoxelShape POT = Shapes.or(box(2,0,2,14,5,14), box(1,5,1,15,6,15));
        private static final VoxelShape PLANTED = Shapes.or(POT, box(4,6,4,12,15,12));
        Planter() { super(Properties.ofFullCopy(Blocks.TERRACOTTA).dynamicShape()); }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Plant(pos, state); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
            return world.getBlockEntity(pos) instanceof Plant plant && !plant.stack.isEmpty() ? PLANTED : POT;
        }
        @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) { return POT; }
        private static boolean accepts(ItemStack stack) {
            return stack.is(Items.BAMBOO) || stack.is(SAPLING.get().asItem())
                    || stack.getItem() instanceof BlockItem && stack.is(ItemTags.FLOWERS);
        }
        @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level world, BlockPos pos,
                                                             Player player, InteractionHand hand, BlockHitResult hit) {
            if (!permitted(state, world, pos, player) || !(world.getBlockEntity(pos) instanceof Plant plant))
                return ItemInteractionResult.CONSUME_PARTIAL;
            boolean taking = held.isEmpty();
            if (taking && plant.stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!taking && (!plant.stack.isEmpty() || !accepts(held))) return ItemInteractionResult.CONSUME_PARTIAL;
            if (!world.isClientSide) {
                if (taking) {
                    var item = plant.stack;
                    plant.set(ItemStack.EMPTY);
                    player.getInventory().placeItemBackInInventory(item);
                } else {
                    plant.set(held.copyWithCount(1));
                    held.consume(1, player);
                }
                world.playSound(null, pos, taking ? SoundEvents.GRASS_BREAK : SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, .65f, 1);
                world.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
            return ItemInteractionResult.sidedSuccess(world.isClientSide);
        }
        @Override protected void onRemove(BlockState state, Level world, BlockPos pos, BlockState next, boolean moving) {
            if (!next.is(this) && !world.isClientSide && world.getBlockEntity(pos) instanceof Plant plant) {
                var item = plant.stack;
                plant.stack = ItemStack.EMPTY;
                popResource(world, pos, item);
            }
            super.onRemove(state, world, pos, next, moving);
        }
    }

    static final class Plant extends BlockEntity {
        private ItemStack stack = ItemStack.EMPTY;
        Plant(BlockPos pos, BlockState state) { super(PLANT.get(), pos, state); }
        ItemStack stack() { return stack; }
        private void set(ItemStack value) {
            stack = value;
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), UPDATE_CLIENTS);
        }
        @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Version", 1);
            if (!stack.isEmpty()) tag.put("Plant", stack.save(registries));
        }
        @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            var saved = ItemStack.parseOptional(registries, tag.getCompound("Plant"));
            stack = Planter.accepts(saved) ? saved.copyWithCount(1) : ItemStack.EMPTY;
        }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    }
}
