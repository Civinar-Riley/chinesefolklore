package com.civinar.chinesefolklore.mixin;

import com.civinar.chinesefolklore.Garments;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class AirSupplyMixin {
    // The breathing event can change the drain rate but not the cap used to refill and draw bubbles.
    @Inject(method = "getMaxAirSupply", at = @At("RETURN"), cancellable = true)
    private void chineseFolklore$air(CallbackInfoReturnable<Integer> result) {
        if ((Object)this instanceof Player player && player.getInventory() != null && Garments.CROCODILE.full(player))
            result.setReturnValue(result.getReturnValueI() + 300);
    }
}
