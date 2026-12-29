package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.List;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Static household lighting. No block entities, ticking or fuel inventory. */
final class HouseholdLights {
    static final DeferredBlock<PeachLantern> RED = lamp("red_lantern",15,2,14);
    static final DeferredBlock<PeachLantern> WHITE = lamp("white_paper_lantern",12,4,12);
    static final DeferredBlock<PeachLantern> PALACE = lamp("palace_lantern",15,2,14);
    static final DeferredBlock<PeachLantern> SHADOW = lamp("shadow_lantern",14,2,14);
    static final DeferredBlock<PeachLantern> STRING = lamp("red_lantern_string",15,4,12);
    static final List<String> CUTS = List.of("red_papercut","dragon_papercut","phoenix_papercut","fish_papercut");
    static final DeferredBlock<RiverLantern> RIVER = BLOCKS.register("river_lantern",RiverLantern::new);
    private static DeferredBlock<PeachLantern> lamp(String name,int light,int low,int high) {
        return block(name,()->new PeachLantern(light,Block.box(low,0,low,high,16,high)));
    }
    static void register() {
        for (var name : CUTS) block(name,PaperCut::new);
        ITEMS.register("river_lantern",()->new PlaceOnWaterBlockItem(RIVER.get(),new Item.Properties()));
    }
}
