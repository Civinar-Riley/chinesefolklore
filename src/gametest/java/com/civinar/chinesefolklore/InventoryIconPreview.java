package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/** Check the loaded GUI vertices and photograph adjacent icons in a real container. */
final class InventoryIconPreview {
    private static final List<String> KINDS=List.of("long_table","bench","medicine_cabinet","cabinet","wall_weapon_rack");
    private static int ticks;
    private static volatile boolean pending;
    private static volatile Throwable failure;
    private static List<ItemStack> samples() {
        var result=new ArrayList<ItemStack>();
        for(var wood:List.of("peach","dark_oak")) {
            for(var kind:KINDS)result.add(new ItemStack(BuiltInRegistries.ITEM.get(id(wood+"_"+kind))));
            for(var name:List.of("peach_log","peach_planks","peach_square_table","peach_horizontal_weapon_rack"))
                result.add(new ItemStack(BuiltInRegistries.ITEM.get(id(name))));
        }
        for(var i=0;i<9;i++)result.add(result.get(i).copy());
        return result;
    }
    private static void check(boolean ok,String message) {if(!ok)throw new IllegalStateException(message);}
    private static void inspect(Minecraft mc) {
        check(mc.screen instanceof ContainerScreen screen && screen.getSlotUnderMouse()==null,"container hidden or tooltip covering icons");
        var expected=samples();
        for(int i=0;i<expected.size();i++)
            check(ItemStack.matches(expected.get(i),mc.player.containerMenu.getSlot(i).getItem()),"wrong sample at "+i);
        int count=0;
        for(int slot:new int[]{0,1,2,3,4,9,10,11,12,13}) {
            var stack=mc.player.containerMenu.getSlot(slot).getItem();
            var model=mc.getItemRenderer().getModel(stack,mc.level,mc.player,0);
            check(model!=mc.getModelManager().getMissingModel(),"missing model "+stack);
            var pose=new PoseStack();
            model=model.applyTransform(ItemDisplayContext.GUI,pose,false);
            pose.translate(-.5,-.5,-.5);
            float minX=Float.POSITIVE_INFINITY,minY=minX,maxX=Float.NEGATIVE_INFINITY,maxY=maxX;
            int vertices=0;
            for(int side=0;side<7;side++)for(var quad:model.getQuads(null,side==6?null:Direction.values()[side],RandomSource.create(4),ModelData.EMPTY,null)) {
                var data=quad.getVertices();int stride=data.length/4;
                for(int v=0;v<4;v++) {
                    var point=new Vector3f(Float.intBitsToFloat(data[v*stride]),Float.intBitsToFloat(data[v*stride+1]),Float.intBitsToFloat(data[v*stride+2]));
                    pose.last().pose().transformPosition(point);point.mul(16);
                    minX=Math.min(minX,point.x);maxX=Math.max(maxX,point.x);
                    minY=Math.min(minY,point.y);maxY=Math.max(maxY,point.y);vertices++;
                }
            }
            check(vertices>0,"empty model "+stack);
            check(minX>=-7.01 && maxX<=7.01 && minY>=-7.01 && maxY<=7.01,
                    "icon outside padding "+stack+" bounds="+minX+","+minY+","+maxX+","+maxY);
            check(Math.abs(minX+maxX)<.002 && Math.abs(minY+maxY)<.002,"off-centre icon "+stack);
            System.out.println("FOLKLORE_ICON_BOUNDS "+BuiltInRegistries.ITEM.getKey(stack.getItem())+" bounds="+minX+","+minY+","+maxX+","+maxY);
            count++;
        }
        System.out.println("FOLKLORE_INVENTORY_ICONS_OK items="+count+" guiScale="+mc.getWindow().getGuiScale());
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Inventory icon preview failed",failure);
        if(pending)return;
        switch(++ticks) {
            case 12->{
                mc.options.hideGui=false;pending=true;var uuid=mc.player.getUUID();
                mc.getToasts().clear();
                // Virtual windows can ignore cursor warps; keep tooltips off the sample grid.
                NeoForge.EVENT_BUS.addListener((ScreenEvent.Render.Pre event)->{
                    if(event.getScreen() instanceof ContainerScreen screen) {
                        event.setCanceled(true);
                        screen.renderWithTooltip(event.getGuiGraphics(),0,0,event.getPartialTick());
                    }
                });
                mc.getSingleplayerServer().execute(()->{
                    try {
                        var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);
                        p.getInventory().clearContent();
                        var chest=new SimpleContainer(27);var stacks=samples();
                        for(int i=0;i<stacks.size();i++)chest.setItem(i,stacks.get(i));
                        p.openMenu(new SimpleMenuProvider((id,inv,owner)->ChestMenu.threeRows(id,inv,chest),Component.translatable("container.chest")));
                    } catch(Throwable e){failure=e;}finally{pending=false;}
                });
            }
            case 42->{inspect(mc);mc.options.guiScale().set(3);mc.resizeDisplay();}
            case 70->{inspect(mc);photo(mc,"inventory-icons.png");}
            case 75->mc.stop();
        }
    }
}
