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
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Vector3f;

/** Explicitly enabled real-client handbell inspection, absent from release jars. */
final class BellModelPreview {
    private static int ticks;
    private static BlockPos base;
    private static volatile boolean pending;
    private static volatile Throwable failure;
    private static final StringBuilder report = new StringBuilder();
    private static ItemStack bell(boolean blessed) {
        var stack = new ItemStack(Rites.BELL.get());
        if (blessed) stack.set(Rites.BLESSED.get(), true);
        return stack;
    }
    private static void check(boolean ok, String why) {if (!ok) throw new IllegalStateException(why);}
    private static void run(Minecraft mc, Consumer<ServerPlayer> action) {
        pending=true; var uuid=mc.player.getUUID();
        mc.getSingleplayerServer().execute(()->{
            try {action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));}
            catch (Throwable problem) {failure=problem;} finally {pending=false;}
        });
    }
    private static void view(ServerPlayer p, double x, double y, double z, float yaw, float pitch) {
        p.connection.teleport(base.getX()+x, base.getY()+y, base.getZ()+z, yaw, pitch);
        p.setYHeadRot(yaw); p.setYBodyRot(yaw);
    }
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel(); base=new BlockPos(p.getBlockX(),-60,p.getBlockZ());
        p.setGameMode(GameType.CREATIVE); w.setDayTime(4000); w.setWeatherParameters(24000,0,false,false);
        for (int x=-9;x<=9;x++) for (int z=-7;z<=9;z++) {
            w.setBlock(base.offset(x,-1,z),BuiltInRegistries.BLOCK.get(id(z%4==0?"polished_bluestone":"bluestone")).defaultBlockState(),3);
            for (int y=0;y<=6;y++) w.setBlock(base.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        }
        for (int x=-9;x<=9;x++) for (int y=0;y<=5;y++) {
            String name=Math.abs(x)%5==0?"vermilion_pillar":y==0?"blue_bricks":y>=4?"dark_oak_carved_beam":"lime_wall";
            w.setBlock(base.offset(x,y,-6),BuiltInRegistries.BLOCK.get(id(name)).defaultBlockState(),3);
        }
        p.getInventory().clearContent();
        for (var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}) {
            String suffix=switch(slot) {case HEAD->"helmet";case CHEST->"chestplate";case LEGS->"leggings";default->"boots";};
            p.setItemSlot(slot,new ItemStack(BuiltInRegistries.ITEM.get(id("indigo_"+suffix))));
        }
        p.setItemInHand(MAIN_HAND,bell(false));p.setItemInHand(OFF_HAND,bell(true));
        for (int x=2;x<=3;x++) {
            var frame=new ItemFrame(w,base.offset(x,2,-5),Direction.SOUTH);frame.setItem(bell(x==3),false);
            check(frame.survives()&&w.addFreshEntity(frame),"bell item frame "+x);
        }
        view(p,.5,0,1.5,180,0);
    }
    private static void models(Minecraft mc) throws Exception {
        int contexts=0;
        for (boolean blessed:new boolean[]{false,true}) {
            var outer=mc.getItemRenderer().getModel(bell(blessed),mc.level,mc.player,0);
            for (var context:ItemDisplayContext.values()) {
                if (context==ItemDisplayContext.NONE||context==ItemDisplayContext.HEAD) continue;
                boolean left=context==ItemDisplayContext.FIRST_PERSON_LEFT_HAND||context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
                var pose=new PoseStack();var baked=outer.applyTransform(context,pose,left);
                var quads=baked.getQuads(null,null,mc.level.random,ModelData.EMPTY,null);
                check(!quads.isEmpty(),"empty bell model: "+context+" blessed="+blessed);
                for (var quad:quads) check(!quad.getSprite().contents().name().getPath().equals("missingno"),"missing bell texture: "+context);
                String expected="item/escort_bell"+(blessed?"_blessed":"");
                if (context==ItemDisplayContext.GUI) check(quads.stream().allMatch(q->q.getSprite().contents().name().getPath().equals(expected)),"wrong bell icon variant");
                else check(quads.stream().anyMatch(q->q.getSprite().contents().name().getPath().equals("item/escort_bell_seal"))==blessed,"wrong 3D bell variant: "+context);
                if (context.firstPerson()||context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND||context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
                    var palm=pose.last().pose().transformPosition(new Vector3f(0,4.4f/16,0));
                    if (context.firstPerson()) palm.sub(left?.078125f:-.078125f,.45f,0);
                    check(palm.length()<.00002,"bell grip misses palm: "+context+" "+palm);
                    report.append("blessed="+blessed+" "+context+" palm_error="+palm.length()+" quads="+quads.size()+"\n");
                } else report.append("blessed="+blessed+" "+context+" quads="+quads.size()+"\n");
                if (context==ItemDisplayContext.GROUND) check(quads.size()>100,"ground must use hollow 3D bell");
                contexts++;
            }
        }
        check(contexts==14,"bell display context count");
        Files.writeString(Path.of("bell-models.txt"),report.toString());
        System.out.println("FOLKLORE_BELL_MODELS_OK contexts="+contexts+" grip=matched textures=loaded");
    }
    static void tick(Minecraft mc) throws Exception {
        if (failure!=null) throw new IllegalStateException("Bell preview failed",failure);
        if (pending) return;
        switch (++ticks) {
            case 12->{mc.options.fov().set(70);run(mc,BellModelPreview::setup);}
            case 90->{models(mc);mc.getToasts().clear();mc.options.hideGui=false;}
            case 140->photo(mc,"bell-first-both.png");
            case 155->{mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.options.hideGui=true;
                run(mc,p->view(p,.5,0,1.5,10,-5));}
            case 230->photo(mc,"bell-third-both.png");
            case 245->run(mc,p->{p.setItemInHand(MAIN_HAND,bell(true));p.setItemInHand(OFF_HAND,bell(false));view(p,.5,0,1.5,-10,-5);});
            case 320->photo(mc,"bell-third-swapped.png");
            case 335->{mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.hideGui=false;
                run(mc,p->view(p,.5,0,1.5,180,0));}
            case 395->photo(mc,"bell-first-swapped.png");
            case 410->{mc.options.fov().set(45);mc.options.hideGui=true;run(mc,p->{
                p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(OFF_HAND,ItemStack.EMPTY);
                view(p,3.0,0,-1.3,180,-13);});}
            case 470->photo(mc,"bell-display.png");
            case 485->{Files.writeString(Path.of("bell-client-ok.txt"),"contexts=14 screenshots=5 both_variants_both_hands=complete\n"+report);
                System.out.println("FOLKLORE_BELL_CLIENT_OK screenshots=5");mc.stop();}
        }
    }
}
