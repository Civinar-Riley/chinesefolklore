package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

/** A five-second snapshot; rendering and expiry never query the server or its world. */
@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class FieldToolsClient {
    static Wayfinding.Reading reading;static int remaining;private static Level level;
    static void receive(Wayfinding.Reading result) {reading=result;remaining=100;level=Minecraft.getInstance().level;}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e) {
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.level!=level) {remaining=0;reading=null;}
        else if(!mc.isPaused() && remaining>0)remaining--;
    }
    @SubscribeEvent public static void render(RenderGuiEvent.Post e) {
        var mc=Minecraft.getInstance();if(remaining<=0 || reading==null || mc.player==null || mc.options.hideGui)return;
        var g=e.getGuiGraphics();var text=reading.text();int width=mc.font.width(text),x=(g.guiWidth()-width)/2,y=34;
        g.fill(x-12,y-7,x+width+12,y+16,0xd91e292a);g.fill(x-12,y-7,x+width+12,y-6,0xffd6b26e);
        g.drawString(mc.font,text,x,y,0xfff0d7a0);
    }
}
