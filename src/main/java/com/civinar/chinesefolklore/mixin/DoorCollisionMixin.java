package com.civinar.chinesefolklore.mixin;

import com.civinar.chinesefolklore.DoorWards;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class DoorCollisionMixin {
    @Inject(method="getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",at=@At("HEAD"),cancellable=true)
    private void chineseFolklore$doorWard(BlockGetter world,BlockPos pos,CollisionContext context,CallbackInfoReturnable<VoxelShape> callback) {
        var state=(BlockState)(Object)this;
        if(state.getBlock() instanceof DoorBlock && context instanceof EntityCollisionContext collision && collision.getEntity() instanceof LivingEntity target
                && DoorWards.blocks(world,pos,state,target))callback.setReturnValue(Shapes.block());
    }
}
