package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.common.util.FakePlayer;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class QingZombieTests {
    private static final BlockPos START=new BlockPos(4,2,7), END=new BlockPos(13,2,7);
    private static void floor(GameTestHelper h) {
        for (int x=1;x<=16;x++) for (int z=1;z<=16;z++) h.setBlock(new BlockPos(x,1,z),Blocks.STONE);
    }
    private static QingZombie walker(GameTestHelper h) {
        floor(h);
        var z=h.spawn(Fuzhou.QING.get(),START);
        z.goalSelector.removeAllGoals(g->true);
        z.targetSelector.removeAllGoals(g->true);
        z.setPersistenceRequired();
        return z;
    }
    private static ServerPlayer visitor(GameTestHelper h,BlockPos at,GameType mode) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"qing-ai-test"));
        p.setGameMode(mode);p.setPos(h.absolutePos(at).getBottomCenter());h.getLevel().addNewPlayer(p);
        return p;
    }
    private static void leave(ServerPlayer p) {p.discard();}
    private static QingZombie hunter(GameTestHelper h,boolean day) {
        floor(h);h.getLevel().setDayTime(day?6000:18000);
        var z=h.spawn(Fuzhou.QING.get(),START);z.setPersistenceRequired();z.getRandom().setSeed(2027);return z;
    }
    @GameTest(template="qing_ai_arena",timeoutTicks=220,batch="qing_navigation")
    public static void blockedPathIsAbandoned(GameTestHelper h) {
        var z=walker(h);
        h.runAfterDelay(5,()->{
            var end=h.absolutePos(END);
            h.assertTrue(z.getNavigation().moveTo(end.getX()+.5,end.getY(),end.getZ()+.5,1),"initial open path");
            for (int x=-1;x<=1;x++) for (int dz=-1;dz<=1;dz++) if (x!=0 || dz!=0)
                // Suppress block-change replanning to exercise the stuck watchdog itself.
                for (int y=0;y<4;y++) h.getLevel().setBlock(h.absolutePos(START.offset(x,y,dz)),Blocks.STONE.defaultBlockState(),0);
        });
        h.runAfterDelay(185,()->{
            h.assertTrue(z.getNavigation().isDone(),"blocked navigation never times out");
            h.succeed();
        });
    }
    @GameTest(template="qing_ai_arena",timeoutTicks=70,batch="qing_navigation")
    public static void zeroSpeedDoesNotHop(GameTestHelper h) {
        var z=walker(h);z.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        h.runAfterDelay(5,()->{
            var end=h.absolutePos(END);
            h.assertTrue(z.getNavigation().moveTo(end.getX()+.5,end.getY(),end.getZ()+.5,1),"path at zero speed");
        });
        h.runAfterDelay(18,()->{
            h.assertTrue(z.onGround() && Math.abs(z.getY()-h.absolutePos(START).getY())<.01,"immobilized zombie still hops");
            h.succeed();
        });
    }
    @GameTest(template="qing_ai_arena",timeoutTicks=240,batch="qing_navigation")
    public static void followsPathAroundWall(GameTestHelper h) {
        var z=walker(h);
        for (int dz=3;dz<=9;dz++) for (int y=2;y<=5;y++) h.setBlock(new BlockPos(8,y,dz),Blocks.STONE);
        h.runAfterDelay(5,()->{
            var end=h.absolutePos(END);
            h.assertTrue(z.getNavigation().moveTo(end.getX()+.5,end.getY(),end.getZ()+.5,1),"path around wall");
        });
        h.succeedWhen(()->h.assertTrue(z.distanceToSqr(h.absolutePos(END).getBottomCenter())<1.8,"did not round wall: "+z.position()));
    }
    @GameTest(template="qing_ai_arena",timeoutTicks=160,batch="qing_navigation")
    public static void climbsOneBlockStep(GameTestHelper h) {
        var z=walker(h);
        for (int x=8;x<=16;x++) for (int dz=1;dz<=16;dz++) h.setBlock(new BlockPos(x,2,dz),Blocks.STONE);
        h.runAfterDelay(5,()->{
            var end=h.absolutePos(END.above());
            h.assertTrue(z.getNavigation().moveTo(end.getX()+.5,end.getY(),end.getZ()+.5,1),"path up step");
        });
        h.succeedWhen(()->h.assertTrue(z.distanceToSqr(h.absolutePos(END.above()).getBottomCenter())<1.8,"did not climb step"));
    }
    @GameTest(template="qing_ai_arena",timeoutTicks=100,batch="qing_navigation")
    public static void sealStopsActiveHop(GameTestHelper h) {
        var z=walker(h);var end=h.absolutePos(END);
        h.runAfterDelay(5,()->z.getNavigation().moveTo(end.getX()+.5,end.getY(),end.getZ()+.5,1));
        h.runAfterDelay(15,()->h.assertTrue(Sealing.bind(z),"seal moving zombie"));
        h.runAfterDelay(40,()->{
            h.assertTrue(z.getTarget()==null && z.getNavigation().isDone() && z.onGround()
                    && z.getDeltaMovement().horizontalDistanceSqr()<.00001,"sealed zombie keeps moving");
            h.succeed();
        });
    }
    @GameTest(template="qing_ai_arena",timeoutTicks=70,batch="qing_navigation")
    public static void stoppedPathDoesNotQueueAnotherHop(GameTestHelper h) {
        var z=walker(h);var end=h.absolutePos(END);boolean[] stopped={false},landed={false};
        h.runAfterDelay(5,()->z.getNavigation().moveTo(end.getX()+.5,end.getY(),end.getZ()+.5,1));
        h.runAfterDelay(8,()->{h.assertFalse(z.onGround(),"expected an active hop");z.getNavigation().stop();stopped[0]=true;});
        h.onEachTick(()->{
            if (!stopped[0]) return;
            if (z.onGround()) landed[0]=true;
            if (landed[0]) h.assertFalse(!z.onGround() && z.getDeltaMovement().y>.1,"stopped path launched another hop");
        });
        h.runAfterDelay(45,()->{h.assertTrue(landed[0],"never landed");h.succeed();});
    }
    private static void releaseFromHead(GameTestHelper h,boolean upright) {
        floor(h);var w=h.getLevel();w.setDayTime(6000);w.updateSkyBrightness();var ids=new java.util.ArrayList<UUID>();
        int i=0;
        for (var face:Direction.Plane.HORIZONTAL) {
            var at=new BlockPos(4+(i%2)*8,2,4+(i/2)*8);i++;var absolute=h.absolutePos(at);
            var state=CoffinBlock.WOOD.get().defaultBlockState().setValue(CoffinBlock.UP,upright).setValue(CoffinBlock.FACE,face);
            w.setBlock(absolute,state,3);CoffinBlock.WOOD.get().setPlacedBy(w,absolute,state,null,ItemStack.EMPTY);
            var tag=new CompoundTag();tag.putInt("OldSeal",-1);var c=(Coffin)w.getBlockEntity(absolute);
            c.loadWithComponents(tag,w.registryAccess());c.checkDeadline(w);
            ids.add(c.saveWithoutMetadata(w.registryAccess()).getCompound("Body").getUUID("UUID"));
            var p=h.makeMockPlayer(GameType.SURVIVAL);p.setPos(absolute.getBottomCenter().add(2,0,2));
            h.useBlock(at.relative(CoffinBlock.axis(state)),p);
            h.runAfterDelay(5,()->{
                h.assertTrue(c.empty() && c.getBlockState().getValue(CoffinBlock.OPEN),"head interaction did not open and release "+face);
            });
        }
        h.runAfterDelay(8,()->{
            for (var id:ids) {
                var mob=w.getEntity(id);
                h.assertTrue(mob instanceof QingZombie && w.noCollision(mob) && !((QingZombie)mob).isNoAi(),"unsafe or inert released body: "+id);
            }
            h.succeed();
        });
    }
    @GameTest(template="qing_ai_arena",timeoutTicks=60,batch="qing_coffin_day")
    public static void uprightCoffinReleasesInAllDirections(GameTestHelper h) {releaseFromHead(h,true);}
    @GameTest(template="qing_ai_arena",timeoutTicks=60,batch="qing_coffin_day")
    public static void horizontalCoffinReleasesInAllDirections(GameTestHelper h) {releaseFromHead(h,false);}
    @GameTest(template="qing_ai_arena",timeoutTicks=100,batch="qing_day")
    public static void daylightDoesNotProvoke(GameTestHelper h) {
        var z=hunter(h,true);var p=visitor(h,END,GameType.SURVIVAL);
        h.runAfterDelay(65,()->{try {
            h.assertTrue(z.getTarget()==null && p.getHealth()==p.getMaxHealth(),"unprovoked daytime attack");h.succeed();
        } finally {leave(p);}});
    }
    @GameTest(template="qing_ai_arena",timeoutTicks=100,batch="qing_day")
    public static void daylightRetaliates(GameTestHelper h) {
        var z=hunter(h,true);var p=h.makeMockPlayer(GameType.SURVIVAL);p.setPos(h.absolutePos(END).getBottomCenter());
        h.runAfterDelay(5,()->z.hurt(h.getLevel().damageSources().playerAttack(p),1));
        h.succeedWhen(()->h.assertTrue(z.getTarget()==p,"daytime provocation ignored"));
    }
    @GameTest(template="qing_ai_arena",timeoutTicks=100,batch="qing_night")
    public static void nightChoosesNearestSurvivalPlayer(GameTestHelper h) {
        var z=hunter(h,false);var near=visitor(h,END.west(3),GameType.SURVIVAL);var far=visitor(h,END.east(2),GameType.SURVIVAL);
        h.runAfterDelay(45,()->{try {
            h.assertTrue(z.getTarget()==near,"nearest visible survival player was not selected");h.succeed();
        } finally {leave(near);leave(far);}});
    }
    @GameTest(template="qing_ai_arena",timeoutTicks=100,batch="qing_night")
    public static void creativeAndSpectatorAreIgnored(GameTestHelper h) {
        var z=hunter(h,false);var creative=visitor(h,END.west(3),GameType.CREATIVE);var spectator=visitor(h,END.west(2),GameType.SPECTATOR);
        h.runAfterDelay(55,()->{try {
            h.assertTrue(z.getTarget()==null,"creative or spectator player targeted");h.succeed();
        } finally {leave(creative);leave(spectator);}});
    }
    @GameTest(template="qing_ai_arena",timeoutTicks=100,batch="qing_night")
    public static void opaqueWallPreventsAcquisition(GameTestHelper h) {
        var z=hunter(h,false);var p=visitor(h,END,GameType.SURVIVAL);
        for (int dz=0;dz<=17;dz++) for (int y=2;y<=6;y++) h.setBlock(new BlockPos(8,y,dz),Blocks.STONE);
        h.runAfterDelay(45,()->{try {
            h.assertTrue(z.getTarget()==null,"acquired player through opaque wall");h.succeed();
        } finally {leave(p);}});
    }
    @GameTest(template="qing_ai_arena",timeoutTicks=100,batch="qing_day")
    public static void summonedGuardCanAcquireByDay(GameTestHelper h) {
        var z=hunter(h,true);z.getPersistentData().putBoolean(Escort.SUMMON,true);var p=visitor(h,END,GameType.SURVIVAL);
        h.runAfterDelay(45,()->{try {
            h.assertTrue(z.getTarget()==p,"summoned guard ignored daytime player");h.succeed();
        } finally {leave(p);}});
    }
}
