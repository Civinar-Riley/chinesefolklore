package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

/** The shrine tablet only occurs in world generation. Its front faces the incense stand. */
final class Shrine extends Block {
    static final DeferredBlock<Shrine> TABLET = BLOCKS.register("earth_god_tablet", Shrine::new);
    static final Supplier<MenuType<ShrineMenu>> MENU = Fuzhou.MENUS.register("earth_shrine", () ->
            new MenuType<>(ShrineMenu::new, FeatureFlags.DEFAULT_FLAGS));
    static final DirectionProperty FACE = BlockStateProperties.HORIZONTAL_FACING;
    static void register() {}
    Shrine() {
        super(Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).noLootTable().pushReaction(PushReaction.BLOCK)
                .noOcclusion().lightLevel(s -> 7));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(FACE); }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACE, rotation.rotate(state.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) { return state.setValue(FACE, mirror.mirror(state.getValue(FACE))); }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSpectator() || !world.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (player instanceof ServerPlayer p) {
            p.openMenu(new SimpleMenuProvider((n, inv, user) -> new ShrineMenu(n, inv, pos), label("title")));
        }
        return InteractionResult.sidedSuccess(world.isClientSide);
    }
    static Component label(String key, Object... args) { return Component.translatable("shrine." + ID + "." + key, args); }
    static int bearing(BlockPos from, BlockPos to) {
        double angle = Math.atan2(to.getX() - from.getX(), from.getZ() - to.getZ());
        return Math.floorMod((int)Math.round(angle * 4 / Math.PI), 8);
    }
}
