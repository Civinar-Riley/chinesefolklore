package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Reversible wall decoration; swapping it never creates or consumes an item. */
final class FuPaper extends PaperCut {
    static final DeferredBlock<FuPaper> UPRIGHT=block("fu_paper",()->new FuPaper(false));
    static final DeferredBlock<FuPaper> INVERTED=block("inverted_fu_paper",()->new FuPaper(true));
    final boolean inverted;
    FuPaper(boolean inverted) {this.inverted=inverted;}
    static void register() {}
    @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos p,Player player,BlockHitResult hit) {
        if(!player.getMainHandItem().isEmpty())return InteractionResult.PASS;
        if(player.isSpectator() || !player.mayBuild() || !w.mayInteract(player,p))return InteractionResult.FAIL;
        if(!w.isClientSide)w.setBlock(p,(inverted?UPRIGHT:INVERTED).get().defaultBlockState().setValue(FACE,s.getValue(FACE)),UPDATE_ALL);
        return InteractionResult.sidedSuccess(w.isClientSide);
    }
}
