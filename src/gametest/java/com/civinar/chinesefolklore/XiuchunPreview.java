package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static net.minecraft.world.InteractionHand.*;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Vector3f;

/** Opt-in real-client views; excluded from the release jar. */
final class XiuchunPreview {
    private static int ticks;
    private static BlockPos base;
    private static volatile boolean pending;
    private static volatile Throwable failure;
    private static final StringBuilder report = new StringBuilder();
    private static ItemStack saber() {return new ItemStack(BuiltInRegistries.ITEM.get(id("xiuchun_saber")));}
    private static void check(boolean ok,String why) {if(!ok)throw new IllegalStateException(why);}
    private static void run(Minecraft mc, Consumer<ServerPlayer> action) {
        pending=true;var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            try {action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));}
            catch(Throwable problem) {failure=problem;} finally {pending=false;}
        });
    }
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.connection.teleport(base.getX()+x,base.getY()+y,base.getZ()+z,yaw,pitch);
        p.setYHeadRot(yaw);p.setYBodyRot(yaw);
    }
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();base=new BlockPos(p.getBlockX(),-60,p.getBlockZ());
        p.setGameMode(GameType.CREATIVE);w.setDayTime(4000);w.setWeatherParameters(24000,0,false,false);
        for(int x=-10;x<=10;x++)for(int z=-7;z<=10;z++) {
            w.setBlock(base.offset(x,-1,z),BuiltInRegistries.BLOCK.get(id(z%4==0?"polished_bluestone":"bluestone")).defaultBlockState(),3);
            for(int y=0;y<=6;y++)w.setBlock(base.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        }
        for(int x=-10;x<=10;x++)for(int y=0;y<=5;y++) {
            String name=Math.abs(x)%5==0?"vermilion_pillar":y==0?"blue_bricks":y>=4?"dark_oak_carved_beam":"lime_wall";
            w.setBlock(base.offset(x,y,-6),BuiltInRegistries.BLOCK.get(id(name)).defaultBlockState(),3);
        }
        p.getInventory().clearContent();
        for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}) {
            String suffix=switch(slot) {case HEAD->"helmet";case CHEST->"chestplate";case LEGS->"leggings";default->"boots";};
            p.setItemSlot(slot,new ItemStack(BuiltInRegistries.ITEM.get(id("guard_"+suffix))));
        }
        p.setItemInHand(MAIN_HAND,saber());p.setItemInHand(OFF_HAND,ItemStack.EMPTY);
        var f=new ItemFrame(w,base.offset(3,2,-5),Direction.SOUTH);f.setItem(saber(),false);
        check(f.survives()&&w.addFreshEntity(f),"saber item frame");
        view(p,.5,0,1.5,180,0);
    }
    private static void models(Minecraft mc) throws Exception {
        var stack=saber();var outer=mc.getItemRenderer().getModel(stack,mc.level,mc.player,0);
        int contexts=0;
        for(var context:ItemDisplayContext.values()) {
            if(context==ItemDisplayContext.NONE||context==ItemDisplayContext.HEAD)continue;
            boolean left=context==ItemDisplayContext.FIRST_PERSON_LEFT_HAND||context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
            var pose=new PoseStack();var model=outer.applyTransform(context,pose,left);
            var quads=model.getQuads(null,null,mc.level.random,ModelData.EMPTY,null);
            check(!quads.isEmpty(),"empty saber model: "+context);
            for(var q:quads)check(!q.getSprite().contents().name().getPath().equals("missingno"),"missing saber texture: "+context);
            if(context.firstPerson()||context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND||context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
                var palm=pose.last().pose().transformPosition(new Vector3f(0,-11.8f/16,0));
                check(palm.length()<.00002,"grip misses palm in "+context+": "+palm);
                report.append(context+" palm_error="+palm.length()+" quads="+quads.size()+"\n");
            } else report.append(context+" quads="+quads.size()+"\n");
            contexts++;
        }
        check(contexts==7,"display context count: "+contexts);
        Files.writeString(Path.of("xiuchun-models.txt"),report.toString());
        System.out.println("FOLKLORE_XIUCHUN_MODELS_OK contexts="+contexts+" palm_anchor=matched textures=loaded");
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Xiuchun preview failed",failure);
        if(pending)return;
        switch(++ticks) {
            case 12->{mc.options.fov().set(70);run(mc,XiuchunPreview::setup);}
            case 90->{models(mc);mc.getToasts().clear();mc.options.hideGui=false;}
            case 140->photo(mc,"xiuchun-first-right.png");
            case 155->run(mc,p->{p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(OFF_HAND,saber());});
            case 205->photo(mc,"xiuchun-first-left.png");
            case 220->{mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.options.hideGui=true;run(mc,p->{
                p.setItemInHand(MAIN_HAND,saber());p.setItemInHand(OFF_HAND,ItemStack.EMPTY);view(p,.5,0,1.5,15,-5);});}
            case 290->photo(mc,"xiuchun-third-right.png");
            case 305->run(mc,p->{p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(OFF_HAND,saber());view(p,.5,0,1.5,-15,-5);});
            case 375->photo(mc,"xiuchun-third-left.png");
            case 390->{mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.fov().set(45);run(mc,p->{
                p.setItemInHand(OFF_HAND,ItemStack.EMPTY);view(p,3.5,0,-1.3,180,-13);});}
            case 450->photo(mc,"xiuchun-display.png");
            case 465->{Files.writeString(Path.of("xiuchun-client-ok.txt"),"contexts=7 screenshots=5 right_left_first_third=complete\n"+report);
                System.out.println("FOLKLORE_XIUCHUN_CLIENT_OK screenshots=5");mc.stop();}
        }
    }
}
