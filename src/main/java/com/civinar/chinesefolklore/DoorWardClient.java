package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.DoorWards.*;
import java.util.*;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;
import net.neoforged.neoforge.event.level.*;

/** Paper is baked into chunk geometry again only when a door or its attachments change. */
@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class DoorWardClient {
    @EventBusSubscriber(modid=ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
    public static final class Init {
        @SubscribeEvent public static void setup(FMLClientSetupEvent event) {event.enqueueWork(()->clientUpdates=DoorWardClient::receive);}
    }
    static void receive(Sync sync) {
        var mc=Minecraft.getInstance();if(mc.level==null || !mc.level.dimension().location().equals(sync.dimension()))return;
        if(!sync.dimension().equals(clientDimension)) {CLIENT.clear();clientDimension=sync.dimension();}
        var old=CLIENT.remove(sync.chunk());var entries=new HashMap<BlockPos,Entry>();
        for(var tag:sync.data().getList("Doors",Tag.TAG_COMPOUND)) {var n=(CompoundTag)tag;var p=BlockPos.of(n.getLong("Pos"));var e=Entry.load(n);if(!e.empty() && ChunkPos.asLong(p)==sync.chunk())entries.put(p,e);}
        if(!entries.isEmpty())CLIENT.put(sync.chunk(),Map.copyOf(entries));
        var positions=new HashSet<>(entries.keySet());if(old!=null)positions.addAll(old.keySet());
        for(var p:positions)for(int y=p.getY()>>4;y<=(p.getY()+1)>>4;y++)mc.levelRenderer.setSectionDirty(p.getX()>>4,y,p.getZ()>>4);
    }
    @SubscribeEvent public static void unload(LevelEvent.Unload e) {if(e.getLevel() instanceof ClientLevel) {CLIENT.clear();clientDimension=null;}}
    @SubscribeEvent public static void chunkUnload(ChunkEvent.Unload e) {if(e.getLevel() instanceof ClientLevel)CLIENT.remove(e.getChunk().getPos().toLong());}
    record Layer(BlockPos part,Direction face,float x,float z,float width,float bottom,float top,float vBottom,float vTop,TextureAtlasSprite sprite) {}
    @SubscribeEvent public static void geometry(AddSectionGeometryEvent event) {
        var world=event.getLevel();if(!world.dimension().location().equals(clientDimension))return;var origin=event.getSectionOrigin();
        var entries=CLIENT.get(ChunkPos.asLong(origin));if(entries==null)return;var layers=new ArrayList<Layer>();
        for(var item:entries.entrySet()) {
            var p=item.getKey();var data=item.getValue();if(!valid(world,p,data))continue;var state=world.getBlockState(p);
            if(data.art()!=NONE)add(layers,origin,p,state,data.artBack(),data.god()?.72f:.68f,data.god()?.18f:1.12f,data.god()?1.83f:1.80f,
                    switch(data.art()) {case QIN->"block/door_god_qin";case YUCHI->"block/door_god_yuchi";case FU->"block/fu_paper";default->"block/inverted_fu_paper";});
            if(data.ward())add(layers,origin,p,state,data.wardBack(),.26f,.35f,.96f,"block/house_ward");
            if(data.nailed())add(layers,origin,p,state,data.nailBack(),.22f,.08f,.30f,"item/peach_nail");
        }
        if(layers.isEmpty())return;var snapshot=List.copyOf(layers);event.addRenderer(context->{
            var pose=context.getPoseStack().last();var out=context.getOrCreateChunkBuffer(RenderType.cutout());
            for(var layer:snapshot) {
                float dx=layer.face().getCounterClockWise().getStepX()*layer.width()/2,dz=layer.face().getCounterClockWise().getStepZ()*layer.width()/2;
                float x=layer.part().getX()-origin.getX()+layer.x(),z=layer.part().getZ()-origin.getZ()+layer.z(),y=layer.part().getY()-origin.getY();
                var sprite=layer.sprite();float u0=sprite.getU0(),u1=sprite.getU1(),v0=sprite.getV0(),dv=sprite.getV1()-v0;
                int light=LevelRenderer.getLightColor(context.getRegion(),layer.part().relative(layer.face()));
                vertex(out,pose,x-dx,y+layer.bottom(),z-dz,u0,v0+dv*layer.vBottom(),light,layer.face());
                vertex(out,pose,x+dx,y+layer.bottom(),z+dz,u1,v0+dv*layer.vBottom(),light,layer.face());
                vertex(out,pose,x+dx,y+layer.top(),z+dz,u1,v0+dv*layer.vTop(),light,layer.face());
                vertex(out,pose,x-dx,y+layer.top(),z-dz,u0,v0+dv*layer.vTop(),light,layer.face());
            }
        });
    }
    private static void add(List<Layer> layers,BlockPos origin,BlockPos p,BlockState s,boolean back,float width,float bottom,float top,String texture) {
        var normal=normal(s);var face=back?normal.getOpposite():normal;
        float cx=.5f-normal.getStepX()*.40625f,cz=.5f-normal.getStepZ()*.40625f;
        cx+=face.getStepX()*.095f;cz+=face.getStepZ()*.095f;
        var sprite=Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id(texture));
        for(int half=0;half<2;half++) {
            var part=p.above(half);if((part.getY()>>4)!=(origin.getY()>>4))continue;
            float lo=Math.max(bottom,half),hi=Math.min(top,half+1);if(lo>=hi)continue;
            layers.add(new Layer(part,face,cx,cz,width,lo-half,hi-half,1-(lo-bottom)/(top-bottom),1-(hi-bottom)/(top-bottom),sprite));
        }
    }
    private static void vertex(VertexConsumer out,com.mojang.blaze3d.vertex.PoseStack.Pose pose,float x,float y,float z,float u,float v,int light,Direction n) {
        out.addVertex(pose,x,y,z).setColor(255,255,255,255).setUv(u,v).setLight(light).setNormal(pose,n.getStepX(),0,n.getStepZ());
    }
}
