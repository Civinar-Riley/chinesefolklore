package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** A dedicated disposable client run, independent of other work-in-progress previews. */
@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class GraveEventPreviewBoot {
    private static boolean started;
    @SubscribeEvent public static void tick(ClientTickEvent.Post e) throws Exception {
        if(!Boolean.getBoolean("folklore.graveEvents"))return;
        var mc=Minecraft.getInstance();
        if(!started && mc.screen instanceof TitleScreen title) {
            started=true;var missing=mc.getModelManager().getMissingModel();int states=0;
            for(var b:BLOCKS.getEntries())for(var s:b.get().getStateDefinition().getPossibleStates()) {if(mc.getBlockRenderer().getBlockModel(s)==missing)throw new IllegalStateException("Missing block model: "+s);states++;}
            for(var item:ITEMS.getEntries())if(mc.getItemRenderer().getModel(item.get().getDefaultInstance(),null,null,0)==missing)throw new IllegalStateException("Missing item model: "+item.getId());
            System.out.println("FOLKLORE_GRAVE_MODELS_OK states="+states+" items="+ITEMS.getEntries().size());mc.options.hideGui=true;
            String reload=System.getProperty("folklore.graveReload","");
            if(!reload.isEmpty()) {mc.createWorldOpenFlows().openWorld(reload,()->mc.setScreen(title));return;}
            var rules=new GameRules();rules.getRule(GameRules.RULE_DAYLIGHT).set(false,null);rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false,null);rules.getRule(GameRules.RULE_RANDOMTICKING).set(0,null);
            var settings=new LevelSettings("Cemetery Field Test",GameType.CREATIVE,false,Difficulty.NORMAL,true,rules,WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("grave_field_"+System.currentTimeMillis(),settings,new WorldOptions(271230L,true,false),r->r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).createWorldDimensions(),title);return;
        }
        if(started && mc.level!=null && mc.player!=null && mc.getSingleplayerServer()!=null) {
            if(System.getProperty("folklore.graveReload","").isEmpty())GraveEventPreview.tick(mc);else GraveEventPreview.reload(mc);
        }
    }
}
