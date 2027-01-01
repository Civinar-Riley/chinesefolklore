package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.CoffinBlock.*;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Real client render-clock and player interaction regression; excluded from release jars. */
final class QingZombiePreview {
    private static int ticks;
    private static BlockPos base;
    private static final List<BlockPos> coffins=new ArrayList<>();
    private static volatile boolean pending;
    private static volatile Throwable failure;
    private static UUID released;
    private static double initialDistance;
    private static long pursuitAt;
    private static volatile boolean pursuitVerified,meleeVerified;
    private static final StringBuilder report=new StringBuilder();
    private static void check(boolean ok,String why) {if (!ok) throw new IllegalStateException(why);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> action) {
        pending=true;var uuid=mc.player.getUUID();
        mc.getSingleplayerServer().execute(()->{
            try {action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));}
            catch (Throwable problem) {failure=problem;} finally {pending=false;}
        });
    }
    private static void use(ServerPlayer p,BlockPos at) {
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
        p.setShiftKeyDown(false);
        p.gameMode.useItemOn(p,p.serverLevel(),ItemStack.EMPTY,InteractionHand.MAIN_HAND,new BlockHitResult(at.getCenter(),Direction.UP,at,false));
    }
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();base=new BlockPos(p.getBlockX(),-60,p.getBlockZ());
        p.setGameMode(GameType.CREATIVE);w.setDayTime(4000);w.setWeatherParameters(24000,0,false,false);
        for (int x=-10;x<=11;x++) for (int z=-7;z<=13;z++) {
            w.setBlock(base.offset(x,-1,z),BuiltInRegistries.BLOCK.get(id(z%4==0?"polished_bluestone":"bluestone")).defaultBlockState(),3);
            for (int y=0;y<=6;y++) w.setBlock(base.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        }
        for (int x=-10;x<=11;x++) for (int y=0;y<=4;y++) w.setBlock(base.offset(x,y,-5),
                BuiltInRegistries.BLOCK.get(id(x%4==0?"vermilion_pillar":y==0?"blue_bricks":y==4?"dark_oak_carved_beam":"lime_wall")).defaultBlockState(),3);
        for (int i=0;i<4;i++) {
            var at=base.offset(-5+i*3,0,-2);
            var block=i%2==0?BLACK.get():RED.get();var state=block.defaultBlockState().setValue(UP,i%2==0).setValue(FACE,Direction.NORTH);
            w.setBlock(at,state,3);block.setPlacedBy(w,at,state,p,ItemStack.EMPTY);
            var mob=(i<2?Fuzhou.QING.get():i==2?EntityType.ZOMBIE:EntityType.HUSK).create(w);
            var body=new CompoundTag();check(mob.save(body),"save display appearance");
            var tag=new CompoundTag();tag.put("Body",body);tag.putLong("Until",w.getGameTime()+36000);
            var c=(Coffin)w.getBlockEntity(at);c.loadWithComponents(tag,w.registryAccess());
            use(p,at.relative(axis(state)));check(c.getBlockState().getValue(OPEN) && !c.empty(),"sealed inspection via head");
            coffins.add(at);
        }
        p.setGameMode(GameType.SPECTATOR);p.connection.teleport(base.getX()-.2,base.getY()+1.1,base.getZ()+4.8,180,12);
    }
    private static List<Float> bones(GeoEntityRenderer<?> renderer) {
        var result=new ArrayList<Float>();
        for (var bone:renderer.getGeoModel().getAnimationProcessor().getRegisteredBones()) {
            result.add(bone.getRotX());result.add(bone.getRotY());result.add(bone.getRotZ());
            result.add(bone.getPosX());result.add(bone.getPosY());result.add(bone.getPosZ());
        }
        return result;
    }
    private static void renderClock(Minecraft mc) {
        var renderer=new CoffinClient();var buffers=mc.renderBuffers().bufferSource();
        double maxClockSpread=0,maxBoneDelta=0;int samples=0;
        for (var at:coffins) {
            var c=(Coffin)mc.level.getBlockEntity(at);check(c!=null && c.model()!=null,"missing coffin display");
            var mob=c.model();check(mob.isNoAi() && mob.onGround(),"display must stay inert");
            if (!(mob instanceof QingZombie q)) continue;
            var geo=(GeoEntityRenderer<?>)mc.getEntityRenderDispatcher().getRenderer(q);
            List<Float> first=null;double firstClock=Double.NaN;
            for (float partial:new float[]{0,.25f,.8f,.05f,.95f,0,.65f}) {
                renderer.render(c,partial,new PoseStack(),buffers,0x00f000f0,0);buffers.endBatch();
                var pose=bones(geo);double clock=q.getAnimatableInstanceCache().getManagerForId(q.getId()).getLastUpdateTime();
                if (first==null) {first=pose;firstClock=clock;}
                check(pose.size()==first.size() && !pose.isEmpty(),"missing display bones");
                for (int i=0;i<pose.size();i++) maxBoneDelta=Math.max(maxBoneDelta,Math.abs(pose.get(i)-first.get(i)));
                maxClockSpread=Math.max(maxClockSpread,Math.abs(clock-firstClock));samples++;
            }
        }
        check(maxClockSpread<.000001 && maxBoneDelta<.000001,"coffin animation rewound: clock="+maxClockSpread+" bones="+maxBoneDelta);
        report.append("display_types=qing_zombie,zombie,husk orientations=upright,horizontal samples=").append(samples)
                .append(" max_clock_spread=").append(maxClockSpread).append(" max_bone_delta=").append(maxBoneDelta).append((char)10);
        System.out.println("FOLKLORE_QING_DISPLAY_OK "+report);
    }
    private static void openUnsealed(ServerPlayer p) {
        var w=p.serverLevel();p.setGameMode(GameType.CREATIVE);
        var at=base.offset(8,0,-2);var s=CoffinBlock.WOOD.get().defaultBlockState().setValue(UP,true);
        w.setBlock(at,s,3);CoffinBlock.WOOD.get().setPlacedBy(w,at,s,p,ItemStack.EMPTY);
        var tag=new CompoundTag();tag.putInt("OldSeal",-1);
        var c=(Coffin)w.getBlockEntity(at);c.loadWithComponents(tag,w.registryAccess());c.checkDeadline(w);
        released=c.saveWithoutMetadata(w.registryAccess()).getCompound("Body").getUUID("UUID");
        use(p,at.above());
    }
    static void tick(Minecraft mc) throws Exception {
        if (failure!=null) throw new IllegalStateException("Qing zombie client verification failed",failure);
        if (pending) return;
        if (meleeVerified) {
            Files.writeString(Path.of("qing-client-ok.txt"),report.toString());
            System.out.println("FOLKLORE_QING_CLIENT_OK "+report);mc.stop();return;
        }
        check(ticks<1200,"client verification timed out");
        switch (++ticks) {
            case 12->run(mc,QingZombiePreview::setup);
            case 100->{renderClock(mc);mc.getToasts().clear();}
            case 140->ClientPreview.photo(mc,"qing-coffins.png");
            case 150->run(mc,QingZombiePreview::openUnsealed);
            case 180->run(mc,p->{
                var w=p.serverLevel();var z=(QingZombie)w.getEntity(released);
                var c=(Coffin)w.getBlockEntity(base.offset(8,0,-2));
                check(c.empty() && z!=null && w.noCollision(z),"open unsealed coffin did not release safely");
                check(z.getTarget()==null && !z.isNoAi(),"released zombie retained display state or daytime aggro");
                p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);p.setHealth(200);
                // A released mob can be on either side of the upright coffin.
                // Establish a visible player before testing acquisition and pursuit.
                Vec3 start=null;
                for (double[] site:new double[][]{{8.5,9.5},{-8.5,9.5},{-8.5,-3.5},{10.5,9.5}}) {
                    var candidate=new Vec3(base.getX()+site[0],base.getY(),base.getZ()+site[1]);p.setPos(candidate);
                    if (w.noCollision(p) && z.hasLineOfSight(p) && z.distanceTo(p)>8) {start=candidate;break;}
                }
                check(start!=null,"no visible pursuit starting point");
                p.connection.teleport(start.x,start.y,start.z,180,0);
                p.setGameMode(GameType.SURVIVAL);w.setDayTime(18000);initialDistance=z.distanceTo(p);pursuitAt=w.getGameTime();
                System.out.println("FOLKLORE_QING_PURSUIT_START tick="+w.getGameTime()+" zombie="+z.position()+" player="+p.position()+" distance="+initialDistance);
            });
        }
        if (ticks>=200 && ticks%10==0 && !pending) run(mc,p->{
            var w=p.serverLevel();var z=(QingZombie)w.getEntity(released);long elapsed=w.getGameTime()-pursuitAt;
            if (!pursuitVerified && z!=null && z.getTarget()==p && z.distanceTo(p)<initialDistance-3) {
                pursuitVerified=true;report.append("safe_release=true initial_LOS=true night_target=real_player initial_distance=").append(initialDistance)
                        .append(" pursuit_distance=").append(z.distanceTo(p)).append(" server_ticks=").append(elapsed).append((char)10);
            }
            check(pursuitVerified || elapsed<240,"night pursuit timed out: zombie="+(z==null?null:z.position())+" player="+p.position()
                    +" target="+(z==null?null:z.getTarget())+" LOS="+(z!=null && z.hasLineOfSight(p)));
            if (pursuitVerified && p.getHealth()<p.getMaxHealth()) {
                report.append("real_player_melee_damage=").append(p.getMaxHealth()-p.getHealth()).append(" server_ticks=").append(elapsed).append((char)10);
                p.setGameMode(GameType.SPECTATOR);meleeVerified=true;
            }
            check(meleeVerified || elapsed<360,"real-player melee attack did not land");
        });
    }
}
