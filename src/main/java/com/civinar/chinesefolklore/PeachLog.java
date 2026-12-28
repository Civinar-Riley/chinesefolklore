package com.civinar.chinesefolklore;

import java.util.function.Supplier;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

final class PeachLog extends RotatedPillarBlock {
    private final Supplier<RotatedPillarBlock> stripped;

    PeachLog(Supplier<RotatedPillarBlock> stripped) {
        super(ChineseFolklore.wood());
        this.stripped = stripped;
    }

    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext use, ItemAbility ability, boolean simulate) {
        if (ability == ItemAbilities.AXE_STRIP && use.getItemInHand().canPerformAction(ability)) {
            return stripped.get().defaultBlockState().setValue(AXIS, state.getValue(AXIS));
        }
        return super.getToolModifiedState(state, use, ability, simulate);
    }
}
