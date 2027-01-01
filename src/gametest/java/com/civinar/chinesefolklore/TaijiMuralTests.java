package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.TaijiMural.*;
import static com.civinar.chinesefolklore.TemplePanel.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class TaijiMuralTests {
    private static boolean place(GameTestHelper h,Player player,BlockPos bottom,Direction face) {
        player.setYRot(face.getOpposite().toYRot());
        h.getLevel().setBlock(bottom.below(),Blocks.STONE.defaultBlockState(),3);
        return player.getMainHandItem().useOn(new UseOnContext(player,MAIN_HAND,
                new BlockHitResult(bottom.getBottomCenter(),Direction.UP,bottom.below(),false))).consumesAction();
    }
    private static Player visitor(GameTestHelper h,BlockPos bottom) {
        var player=player(h);player.setPos(bottom.getCenter().add(4,0,4));
        player.setItemInHand(MAIN_HAND,new ItemStack(MURAL.get(),2));return player;
    }
    private static void whole(GameTestHelper h,BlockPos bottom,Direction face,boolean present) {
        for(int tile=0;tile<9;tile++) {
            var state=h.getLevel().getBlockState(part(bottom,face,tile));
            h.assertTrue(present?state.is(MURAL.get()) && state.getValue(TILE)==tile && state.getValue(FACE)==face
                    :!state.is(MURAL.get()),"whole mural tile "+tile+" facing "+face+" found "+state);
        }
    }
    private static long drops(GameTestHelper h,BlockPos bottom) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(bottom).inflate(5)).stream()
                .filter(e->e.getItem().is(MURAL.get().asItem())).mapToLong(e->e.getItem().getCount()).sum();
    }
    private static void clearDrops(GameTestHelper h,BlockPos bottom) {
        h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(bottom).inflate(5)).forEach(Entity::discard);
    }
    @GameTest(template="empty") public static void recipeMakesOneCompleteMural(GameTestHelper h) {
        String p="minecraft:dark_oak_planks";
        var result=FolkloreTests.craft(h,3,p,p,p,"minecraft:black_dye","minecraft:white_dye","minecraft:gold_nugget",p,p,p);
        h.assertTrue(result.is(MURAL.get().asItem()) && result.getCount()==1,"mural recipe output");h.succeed();
    }
    @GameTest(template="empty") public static void nativePlacementAllFourFacings(GameTestHelper h) {
        var bottom=h.absolutePos(P);var player=visitor(h,bottom);
        for(var face:Direction.Plane.HORIZONTAL) {
            player.setItemInHand(MAIN_HAND,new ItemStack(MURAL.get(),2));
            h.assertTrue(place(h,player,bottom,face) && player.getMainHandItem().getCount()==1,"native placement or consumption");
            whole(h,bottom,face,true);h.getLevel().removeBlock(bottom,false);whole(h,bottom,face,false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void everySectionReturnsOneAllFacings(GameTestHelper h) {
        var bottom=h.absolutePos(P);var player=visitor(h,bottom);
        for(var face:Direction.Plane.HORIZONTAL)for(int tile=0;tile<9;tile++) {
            player.setItemInHand(MAIN_HAND,new ItemStack(MURAL.get(),2));
            h.assertTrue(place(h,player,bottom,face),"setup placement");
            h.getLevel().destroyBlock(part(bottom,face,tile),true);whole(h,bottom,face,false);
            h.assertTrue(drops(h,bottom)==1,"one drop per mural at tile "+tile);clearDrops(h,bottom);
        }h.succeed();
    }
    @GameTest(template="empty") public static void obstructedCornerKeepsItemAndWorld(GameTestHelper h) {
        var bottom=h.absolutePos(P);var player=visitor(h,bottom);var obstacle=part(bottom,Direction.SOUTH,0);
        h.getLevel().setBlock(obstacle,Blocks.DIAMOND_BLOCK.defaultBlockState(),3);
        h.assertTrue(!place(h,player,bottom,Direction.SOUTH) && player.getMainHandItem().getCount()==2
                && h.getLevel().isEmptyBlock(bottom) && h.getLevel().getBlockState(obstacle).is(Blocks.DIAMOND_BLOCK),"corner obstruction changed world or consumed item");h.succeed();
    }
    @GameTest(template="empty") public static void liquidsAreNotOverwritten(GameTestHelper h) {
        var bottom=h.absolutePos(P);var player=visitor(h,bottom);var obstacle=part(bottom,Direction.SOUTH,0);
        h.getLevel().setBlock(obstacle,Blocks.WATER.defaultBlockState(),3);
        h.assertTrue(!place(h,player,bottom,Direction.SOUTH) && player.getMainHandItem().getCount()==2
                && h.getLevel().getBlockState(obstacle).is(Blocks.WATER) && h.getLevel().isEmptyBlock(bottom),"water overwritten or charged");h.succeed();
    }
    @GameTest(template="empty") public static void entityInCornerPreventsPlacement(GameTestHelper h) {
        var bottom=h.absolutePos(P);var player=visitor(h,bottom);var pig=h.spawn(EntityType.PIG,P.above(2).west());
        pig.setNoAi(true);
        h.assertTrue(!place(h,player,bottom,Direction.SOUTH) && player.getMainHandItem().getCount()==2
                && h.getLevel().isEmptyBlock(bottom),"entity was enclosed by secondary tile");h.succeed();
    }
    @GameTest(template="empty") public static void buildHeightFailureKeepsItem(GameTestHelper h) {
        var bottom=new BlockPos(h.absolutePos(P).getX(),h.getLevel().getMaxBuildHeight()-2,h.absolutePos(P).getZ());
        var player=visitor(h,bottom);
        try {h.assertTrue(!place(h,player,bottom,Direction.SOUTH) && player.getMainHandItem().getCount()==2
                && h.getLevel().isEmptyBlock(bottom),"top outside world accepted");}
        finally {h.getLevel().removeBlock(bottom.below(),false);}h.succeed();
    }
    @GameTest(template="empty") public static void noBuildPermissionDoesNotPlace(GameTestHelper h) {
        var bottom=h.absolutePos(P);var player=visitor(h,bottom);player.getAbilities().mayBuild=false;
        h.assertTrue(!place(h,player,bottom,Direction.SOUTH) && player.getMainHandItem().getCount()==2
                && h.getLevel().isEmptyBlock(bottom),"no-build player placed mural");h.succeed();
    }
    @GameTest(template="empty") public static void stateComponentsCannotBypassSpaceCheck(GameTestHelper h) {
        var bottom=h.absolutePos(P);var player=visitor(h,bottom);
        player.getMainHandItem().set(DataComponents.BLOCK_STATE,BlockItemStateProperties.EMPTY.with(FACE,Direction.EAST).with(TILE,0));
        h.getLevel().setBlock(part(bottom,Direction.EAST,0),Blocks.STONE.defaultBlockState(),3);
        h.assertTrue(!place(h,player,bottom,Direction.SOUTH) && player.getMainHandItem().getCount()==2
                && h.getLevel().isEmptyBlock(bottom),"component facing bypassed validation");h.succeed();
    }
    @GameTest(template="empty") public static void taggedTileStillPlacesCompleteMural(GameTestHelper h) {
        var bottom=h.absolutePos(P);var player=visitor(h,bottom);
        player.getMainHandItem().set(DataComponents.BLOCK_STATE,BlockItemStateProperties.EMPTY.with(TILE,0));
        h.assertTrue(place(h,player,bottom,Direction.SOUTH),"tagged item rejected");whole(h,bottom,Direction.SOUTH,true);h.succeed();
    }
    @GameTest(template="empty") public static void adjacentMuralSurvivesRemoval(GameTestHelper h) {
        var bottom=h.absolutePos(P);var next=bottom.east(3);var player=visitor(h,bottom);
        h.assertTrue(place(h,player,bottom,Direction.SOUTH) && place(h,player,next,Direction.SOUTH),"adjacent placement");
        h.getLevel().destroyBlock(bottom.above(2).east(),true);whole(h,bottom,Direction.SOUTH,false);whole(h,next,Direction.SOUTH,true);
        h.assertTrue(drops(h,bottom)==1,"adjacent drop count");h.succeed();
    }
    @GameTest(template="empty") public static void replacementIsNotRemoved(GameTestHelper h) {
        var bottom=h.absolutePos(P);var player=visitor(h,bottom);h.assertTrue(place(h,player,bottom,Direction.SOUTH),"setup");
        var corner=part(bottom,Direction.SOUTH,0);h.getLevel().setBlock(corner,Blocks.DIAMOND_BLOCK.defaultBlockState(),3);
        whole(h,bottom,Direction.SOUTH,false);h.assertTrue(h.getLevel().getBlockState(corner).is(Blocks.DIAMOND_BLOCK),"cleanup erased replacement");h.succeed();
    }
    @GameTest(template="empty",batch="taiji_mural_cross_chunk") public static void crossChunkRemovalCleansAllNine(GameTestHelper h) {
        var p=h.absolutePos(P);var bottom=new BlockPos((p.getX()>>4)*16,p.getY(),p.getZ());var player=visitor(h,bottom);
        h.getLevel().getChunkAt(bottom.west());h.getLevel().getChunkAt(bottom.east());
        for(int tile=0;tile<9;tile++)h.getLevel().removeBlock(part(bottom,Direction.SOUTH,tile),false);
        h.assertTrue(place(h,player,bottom,Direction.SOUTH),"cross-chunk placement");
        h.getLevel().destroyBlock(bottom.above(2).west(),true);whole(h,bottom,Direction.SOUTH,false);
        h.assertTrue(drops(h,bottom)==1,"cross-chunk duplicated drop");h.succeed();
    }
    @GameTest(template="empty",batch="taiji_mural_player") public static void progressRequiresSuccessfulPlacement(GameTestHelper h) {
        var bottom=h.absolutePos(P);var player=KingPartyTests.connect(h,new GameProfile(UUID.randomUUID(),"TaijiBuilder"),5);
        player.setPos(bottom.getCenter().add(4,0,4));
        try {
            var adv=player.server.getAdvancements().get(id("taiji_at_home"));h.assertTrue(adv!=null,"mural advancement missing");
            player.setItemInHand(MAIN_HAND,new ItemStack(MURAL.get(),2));player.inventoryMenu.broadcastChanges();
            h.assertFalse(player.getAdvancements().getOrStartProgress(adv).isDone(),"owning item completed advancement");
            var obstacle=part(bottom,Direction.SOUTH,0);h.getLevel().setBlock(obstacle,Blocks.STONE.defaultBlockState(),3);
            h.assertTrue(!place(h,player,bottom,Direction.SOUTH) && !player.getAdvancements().getOrStartProgress(adv).isDone(),"failed placement earned advancement");
            h.getLevel().removeBlock(obstacle,false);
            h.assertTrue(place(h,player,bottom,Direction.SOUTH) && player.getAdvancements().getOrStartProgress(adv).isDone(),"complete placement did not earn advancement");
        }finally {KingPartyTests.leave(player);}h.succeed();
    }
    @GameTest(template="empty",batch="taiji_mural_creative") public static void creativePlacementAndBreakDoNotDuplicate(GameTestHelper h) {
        var bottom=h.absolutePos(P);var player=KingPartyTests.connect(h,new GameProfile(UUID.randomUUID(),"TaijiCreative"),5);
        player.setPos(bottom.getCenter().add(4,0,4));player.setGameMode(GameType.CREATIVE);
        try {
            player.setItemInHand(MAIN_HAND,new ItemStack(MURAL.get(),2));
            h.assertTrue(place(h,player,bottom,Direction.SOUTH) && player.getMainHandItem().getCount()==2,"creative consumed mural");
            player.gameMode.destroyBlock(part(bottom,Direction.SOUTH,0));whole(h,bottom,Direction.SOUTH,false);
            h.assertTrue(drops(h,bottom)==0,"creative duplicated mural");
        }finally {KingPartyTests.leave(player);}h.succeed();
    }
    @GameTest(template="empty") public static void legacyTempleCanBePickedAndRemainsIndependent(GameTestHelper h) {
        var bottom=h.absolutePos(P);var old=BuiltInRegistries.BLOCK.get(id("temple_panel"));
        for(int tile=0;tile<9;tile++)h.getLevel().setBlock(part(bottom,Direction.SOUTH,tile),old.defaultBlockState().setValue(FACE,Direction.SOUTH).setValue(TILE,tile),3);
        var stack=old.getCloneItemStack(h.getLevel(),bottom,h.getLevel().getBlockState(bottom));
        h.assertTrue(stack.is(MURAL.get().asItem()),"legacy pick did not return complete mural");
        h.getLevel().destroyBlock(bottom,true);
        h.assertTrue(h.getLevel().getBlockState(bottom.above()).is(old) && drops(h,bottom)==0,"legacy wall removal changed");h.succeed();
    }
    @GameTest(template="empty") public static void modelsAreStaticAndPistonsCannotSplitMural(GameTestHelper h) {
        for(var state:MURAL.get().getStateDefinition().getPossibleStates()) {
            h.assertTrue(!state.hasBlockEntity() && !state.isRandomlyTicking() && state.getPistonPushReaction()==PushReaction.BLOCK,"idle work or piston splitting");
            for(var rotation:Rotation.values())h.assertTrue(state.rotate(rotation).getValue(TILE).equals(state.getValue(TILE)),"rotation changed tile");
            for(var mirror:Mirror.values())h.assertTrue(state.mirror(mirror).mirror(mirror).equals(state),"mirror did not restore tile");
        }h.succeed();
    }
}
