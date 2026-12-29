package com.civinar.chinesefolklore.mixin;

import com.civinar.chinesefolklore.Garments;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
abstract class VillagerPriceMixin {
    // Vanilla clears special prices when this customer closes the trade.
    @Inject(method = "updateSpecialPrices", at = @At("TAIL"))
    private void chineseFolklore$official(Player player, CallbackInfo callback) {
        if (Garments.OFFICIAL.full(player)) ((Villager)(Object)this).getOffers().forEach(Garments::discount);
    }
}
