package com.civinar.chinesefolklore.mixin;

import com.civinar.chinesefolklore.DoorWards;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DoorBlock.class)
abstract class DoorLifecycleMixin extends Block {
    DoorLifecycleMixin(Properties p) {super(p);}
    @Override protected void onRemove(BlockState before,Level world,BlockPos pos,BlockState after,boolean moving) {
        if(!before.is(after.getBlock()))DoorWards.removed(world,pos,before,true);
        super.onRemove(before,world,pos,after,moving);
    }
    @Inject(method="playerWillDestroy",at=@At("HEAD"))
    private void chineseFolklore$creative(Level world,BlockPos pos,BlockState state,Player player,CallbackInfoReturnable<BlockState> callback) {
        if(player.isCreative())DoorWards.removed(world,pos,state,false);
    }
}
