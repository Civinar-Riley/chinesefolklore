package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.CoffinBlock.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("chinese_folklore_coffin")
@PrefixGameTestTemplate(false)
public final class CoffinLidTests {
    @GameTest(template="empty") public static void bothHalvesAndOrientations(GameTestHelper h) {
        var w=h.getLevel();var player=player(h);var at=h.absolutePos(P);int count=0;
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)h.setBlock(P.offset(x,-1,z),Blocks.STONE);
        for(var block:java.util.List.of(WOOD.get(),BLACK.get(),RED.get(),WARD.get()))
            for(var face:Direction.Plane.HORIZONTAL)for(boolean up:java.util.List.of(false,true)) {
                var s=block.defaultBlockState().setValue(FACE,face).setValue(UP,up);
                w.setBlock(at,s,3);block.setPlacedBy(w,at,s,null,ItemStack.EMPTY);
                var other=at.relative(axis(s));var original=w.getBlockEntity(at);
                h.assertTrue(original instanceof Coffin && w.getBlockEntity(other)==null,"one owner");
                for(var clicked:java.util.List.of(other,at)) {
                    block.useItemOn(ItemStack.EMPTY,w.getBlockState(clicked),w,clicked,player,InteractionHand.MAIN_HAND,
                            new BlockHitResult(clicked.getCenter(),Direction.UP,clicked,false));
                    h.assertTrue(w.getBlockState(at).getValue(OPEN)==clicked.equals(other)
                            && w.getBlockState(other).getValue(OPEN)==clicked.equals(other),"paired interaction "+s);
                    h.assertTrue(w.getBlockEntity(at)==original,"toggle replaced animation owner");
                }
                w.removeBlock(at,false);h.assertTrue(w.isEmptyBlock(other),"paired removal");count++;
            }
        h.assertTrue(count==32,"orientation coverage");h.succeed();
    }
    @GameTest(template="empty") public static void royalLockAndReset(GameTestHelper h) {
        var w=h.getLevel();var at=h.absolutePos(P);
        var s=ROYAL.get().defaultBlockState().setValue(UP,true).setValue(PAPER,1);
        w.setBlock(at,s,3);ROYAL.get().setPlacedBy(w,at,s,null,ItemStack.EMPTY);
        var original=w.getBlockEntity(at);
        h.assertTrue(original instanceof Coffin,"royal animation owner");
        h.assertTrue(ROYAL.get().getTicker(w,s,TYPE.get())==null,"royal must not run ordinary occupant deadlines");
        for(int step:new int[]{0,1,2,3,4,0}) {
            KingRitual.setStep(w,at,step);var state=w.getBlockState(at);
            h.assertTrue(KingRitual.step(state)==step,"ritual stage changed");
            h.assertTrue(w.getBlockEntity(at)==original && w.getBlockEntity(at.above())==null,"royal duplicate renderer");
            h.assertTrue(new Coffin(at,state).lid(1)==(step==4?1:0),"royal lock/loading state "+step);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void storedBodyRoundTrip(GameTestHelper h) { CoffinTests.roundTrip(h); }
    @GameTest(template="empty") public static void breakHead(GameTestHelper h) { CoffinTests.breakHead(h); }
    @GameTest(template="empty") public static void breakFoot(GameTestHelper h) { CoffinTests.breakFoot(h); }
    @GameTest(template="empty") public static void emptyBed(GameTestHelper h) { CoffinTests.bedAndExclusions(h); }
    @GameTest(template="empty") public static void sealedInspection(GameTestHelper h) { CoffinTests.refreshedWarning(h); }
    @GameTest(template="empty") public static void overdueReload(GameTestHelper h) { CoffinTests.overdueReload(h); }
}
