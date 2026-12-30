package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.WallDecor.*;
import static net.minecraft.world.InteractionHand.*;
import java.util.*;
import io.netty.buffer.Unpooled;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class WallDecorTests {
    static final BlockPos P=new BlockPos(4,2,4);
    private static List<WallDecor> blocks() {return List.of(SCROLL.get(),TAIJI.get(),PLAQUE.get());}
    private static Player player(GameTestHelper h) {var p=h.makeMockPlayer(GameType.SURVIVAL);p.setPos(h.absolutePos(P).getCenter().add(0,0,2));return p;}
    private static BlockHitResult hit(BlockPos at,Direction face) {return new BlockHitResult(at.getCenter(),face,at,false);}
    private static void clear(GameTestHelper h) {h.getLevel().removeBlock(h.absolutePos(P),false);drops(h).forEach(Entity::discard);}
    private static List<ItemEntity> drops(GameTestHelper h) {return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(2),e->blocks().stream().anyMatch(b->e.getItem().is(b.asItem())));}
    private static BlockState place(GameTestHelper h,WallDecor b,Direction face) {
        clear(h);var w=h.getLevel();var at=h.absolutePos(P);w.setBlock(at.relative(face.getOpposite()),Blocks.STONE.defaultBlockState(),3);
        var s=b.defaultBlockState().setValue(FACE,face);w.setBlock(at,s,3);return s;
    }
    private static Writing writing(GameTestHelper h) {place(h,PLAQUE.get(),Direction.SOUTH);return (Writing)h.getLevel().getBlockEntity(h.absolutePos(P));}
    @GameTest(template="empty") public static void allThreeRecipesAreUnique(GameTestHelper h) {
        var scroll=FolkloreTests.craft(h,3,"minecraft:paper","minecraft:paper","minecraft:paper","minecraft:stick","minecraft:stick","minecraft:ink_sac");
        var chart=FolkloreTests.craft(h,3,"minecraft:paper","minecraft:paper","minecraft:paper","minecraft:paper","minecraft:black_dye","minecraft:white_dye");
        for(String plank:List.of("peach_planks","minecraft:dark_oak_planks","minecraft:oak_planks")) {
            var plaque=FolkloreTests.craft(h,2,plank,plank,plank,"minecraft:ink_sac");h.assertTrue(plaque.is(PLAQUE.get().asItem()) && plaque.getCount()==1,"plaque recipe");
        }
        h.assertTrue(scroll.is(SCROLL.get().asItem()) && scroll.getCount()==1 && chart.is(TAIJI.get().asItem()) && chart.getCount()==1,"scroll/chart recipe");h.succeed();
    }
    @GameTest(template="empty") public static void blockItemsPlaceAgainstEveryWall(GameTestHelper h) {
        var p=player(h);var at=h.absolutePos(P);var w=h.getLevel();
        for(var b:blocks())for(var face:Direction.Plane.HORIZONTAL) {
            clear(h);var support=at.relative(face.getOpposite());w.setBlock(support,Blocks.STONE.defaultBlockState(),3);p.setItemInHand(MAIN_HAND,new ItemStack(b,2));
            var result=b.asItem().useOn(new UseOnContext(p,MAIN_HAND,hit(support,face)));
            h.assertTrue(result.consumesAction() && p.getMainHandItem().getCount()==1 && w.getBlockState(at).is(b) && w.getBlockState(at).getValue(FACE)==face,"wall placement "+b+" "+face);
        }h.succeed();
    }
    @GameTest(template="empty") public static void missingBackingFloorsAndCeilingsRefuse(GameTestHelper h) {
        var p=player(h);var at=h.absolutePos(P);var w=h.getLevel();
        for(var b:blocks())for(var face:Direction.values()) {
            clear(h);w.removeBlock(at.relative(face.getOpposite()),false);p.setItemInHand(MAIN_HAND,new ItemStack(b));
            var ctx=new BlockPlaceContext(w,p,MAIN_HAND,p.getMainHandItem(),hit(at,face));
            h.assertTrue(b.getStateForPlacement(ctx)==null && p.getMainHandItem().getCount()==1,"unsupported or vertical face accepted");
        }h.succeed();
    }
    @GameTest(template="empty") public static void backingRemovalReturnsEachDecorationOnce(GameTestHelper h) {
        for(var b:blocks())for(var face:Direction.Plane.HORIZONTAL) {
            place(h,b,face);var at=h.absolutePos(P);h.getLevel().destroyBlock(at.relative(face.getOpposite()),false);
            h.assertTrue(h.getLevel().isEmptyBlock(at) && drops(h).size()==1 && drops(h).getFirst().getItem().getCount()==1,"backing recovery "+b+" "+face);
        }h.succeed();
    }
    @GameTest(template="empty") public static void scrollCyclesWithoutItemsAndSurvivesRecovery(GameTestHelper h) {
        var p=player(h);var s=place(h,SCROLL.get(),Direction.SOUTH);var w=h.getLevel();var at=h.absolutePos(P);
        for(int i=1;i<=4;i++) {SCROLL.get().useWithoutItem(w.getBlockState(at),w,at,p,hit(at,Direction.SOUTH));h.assertTrue(w.getBlockState(at).getValue(STYLE)==i%3 && drops(h).isEmpty(),"style cycle");}
        w.destroyBlock(at,true);h.assertTrue(drops(h).size()==1,"scroll drop count");var item=drops(h).getFirst().getItem().copy();
        p.setItemInHand(MAIN_HAND,item);var support=at.north();SCROLL.get().asItem().useOn(new UseOnContext(p,MAIN_HAND,hit(support,Direction.SOUTH)));
        h.assertTrue(w.getBlockState(at).is(SCROLL.get()) && w.getBlockState(at).getValue(STYLE)==1 && p.getMainHandItem().isEmpty(),"style lost when placed again");h.succeed();
    }
    @GameTest(template="empty") public static void heldItemsDoNotChangeScrolls(GameTestHelper h) {
        var p=player(h);var s=place(h,SCROLL.get(),Direction.SOUTH);p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK,3));
        h.assertTrue(SCROLL.get().useWithoutItem(s,h.getLevel(),h.absolutePos(P),p,hit(h.absolutePos(P),Direction.SOUTH))==InteractionResult.PASS && h.getLevel().getBlockState(h.absolutePos(P))==s && p.getMainHandItem().getCount()==3,"held item interaction");h.succeed();
    }
    @GameTest(template="empty") public static void serverEditsAndRepeatedSave(GameTestHelper h) {
        var t=writing(h);var p=player(h);var menu=new Editor(17,p.getInventory(),t);
        h.assertTrue(menu.save(p,"小院听风",false) && t.text.equals("小院听风") && !t.gold,"save");
        h.assertFalse(menu.save(p,"重复请求",true),"repeated save");h.succeed();
    }
    @GameTest(template="empty") public static void concurrentEditorsCannotOverwriteNewerText(GameTestHelper h) {
        var t=writing(h);var p=player(h);var q=player(h);var a=new Editor(17,p.getInventory(),t);var b=new Editor(18,q.getInventory(),t);
        h.assertTrue(a.save(p,"春和景明",true) && !b.save(q,"过期窗口",false) && t.text.equals("春和景明"),"lost concurrent edit");h.succeed();
    }
    @GameTest(template="empty") public static void unchangedSaveStillInvalidatesOtherEditors(GameTestHelper h) {
        var t=writing(h);var p=player(h);var a=new Editor(17,p.getInventory(),t);var b=new Editor(18,p.getInventory(),t);
        h.assertTrue(a.save(p,t.text,t.gold) && !b.save(p,"过期窗口",false),"revision unchanged");h.succeed();
    }
    @GameTest(template="empty") public static void honeycombSealsOnceAndBlocksAnOpenEditor(GameTestHelper h) {
        var t=writing(h);var p=player(h);var menu=new Editor(17,p.getInventory(),t);var at=h.absolutePos(P);var w=h.getLevel();var honey=new ItemStack(Items.HONEYCOMB,2);p.setItemInHand(OFF_HAND,honey);
        for(int i=0;i<2;i++)PLAQUE.get().useItemOn(honey,t.getBlockState(),w,at,p,OFF_HAND,hit(at,Direction.SOUTH));
        h.assertTrue(t.waxed && honey.getCount()==1 && !menu.save(p,"封存后改字",false),"seal bypass or extra cost");h.succeed();
    }
    @GameTest(template="empty") public static void deniedBuildDoesNotEditSealOrChangeArt(GameTestHelper h) {
        var t=writing(h);var p=player(h);var menu=new Editor(17,p.getInventory(),t);p.getAbilities().mayBuild=false;var at=h.absolutePos(P);var honey=new ItemStack(Items.HONEYCOMB,2);
        h.assertFalse(menu.save(p,"无权题字",false),"build save permission");PLAQUE.get().useItemOn(honey,t.getBlockState(),h.getLevel(),at,p,MAIN_HAND,hit(at,Direction.SOUTH));
        h.assertTrue(!t.waxed && honey.getCount()==2,"denied honey changed state");var s=place(h,SCROLL.get(),Direction.SOUTH);
        SCROLL.get().useWithoutItem(s,h.getLevel(),at,p,hit(at,Direction.SOUTH));h.assertTrue(h.getLevel().getBlockState(at)==s,"denied art change");h.succeed();
    }
    @GameTest(template="empty") public static void spectatorsCannotEditOrSeal(GameTestHelper h) {
        var t=writing(h);var p=h.makeMockPlayer(GameType.SPECTATOR);p.setPos(h.absolutePos(P).getCenter());var honey=new ItemStack(Items.HONEYCOMB);
        h.assertFalse(new Editor(17,p.getInventory(),t).save(p,"旁观者",true),"spectator editor");
        PLAQUE.get().useItemOn(honey,t.getBlockState(),h.getLevel(),t.getBlockPos(),p,MAIN_HAND,hit(t.getBlockPos(),Direction.SOUTH));
        h.assertTrue(!t.waxed && honey.getCount()==1,"spectator wax");h.succeed();
    }
    @GameTest(template="empty") public static void editorCannotEditReplacementOrDistantBlock(GameTestHelper h) {
        var t=writing(h);var p=player(h);var menu=new Editor(17,p.getInventory(),t);p.setPos(h.absolutePos(P).getCenter().add(20,0,0));
        h.assertFalse(menu.save(p,"远程题字",true),"distance");p.setPos(h.absolutePos(P).getCenter().add(0,0,2));var replacement=writing(h);
        h.assertTrue(!menu.save(p,"已替换",false) && replacement.text.equals(PRESETS[0]),"replacement edited");h.succeed();
    }
    @GameTest(template="empty") public static void onlyTheMenuViewerCanSave(GameTestHelper h) {
        var t=writing(h);var p=player(h);var q=player(h);h.assertFalse(new Editor(17,p.getInventory(),t).save(q,"冒用窗口",false),"menu viewer");h.succeed();
    }
    @GameTest(template="empty") public static void invalidTextAndUnicodeLimits(GameTestHelper h) {
        h.assertTrue(valid("春".repeat(8)) && !valid("春".repeat(9)) && valid("𠀀".repeat(8)),"code point limit");
        var t=writing(h);var p=player(h);
        for(String value:List.of(""," ","春\n风","春§a风","春\u202e风","春\u0000风",String.valueOf((char)0xd800),"春".repeat(9)))
            h.assertTrue(!valid(value) && !new Editor(17,p.getInventory(),t).save(p,value,true),"invalid text accepted");h.succeed();
    }
    @GameTest(template="empty") public static void malformedSavedTextFallsBack(GameTestHelper h) {
        var t=writing(h);var data=new CompoundTag();data.putString("Text","坏".repeat(400));data.putBoolean("Waxed",true);t.read(data);
        h.assertTrue(t.text.equals(PRESETS[0]) && t.gold && t.waxed,"corrupt text fallback");h.succeed();
    }
    @GameTest(template="empty") public static void writingPersistsInWorldUpdatesAndItem(GameTestHelper h) {
        var t=writing(h);t.text="一院清风";t.gold=false;t.waxed=true;var w=h.getLevel();
        var restored=new Writing(t.getBlockPos(),t.getBlockState());restored.loadWithComponents(t.saveWithFullMetadata(w.registryAccess()),w.registryAccess());
        var client=new Writing(t.getBlockPos(),t.getBlockState());client.loadWithComponents(t.getUpdateTag(w.registryAccess()),w.registryAccess());
        for(var value:List.of(restored,client))h.assertTrue(value.text.equals(t.text) && !value.gold && value.waxed && value.data().getInt("Version")==1,"world/client data");
        var item=ItemStack.parseOptional(w.registryAccess(),(CompoundTag)t.item().save(w.registryAccess()));var pos=t.getBlockPos();place(h,PLAQUE.get(),Direction.EAST);
        PLAQUE.get().setPlacedBy(w,pos,w.getBlockState(pos),null,item);var placed=(Writing)w.getBlockEntity(pos);
        h.assertTrue(placed.text.equals("一院清风") && !placed.gold && placed.waxed,"item data");h.succeed();
    }
    @GameTest(template="empty") public static void plaqueBreakReturnsOneDataBearingItem(GameTestHelper h) {
        var t=writing(h);t.text="风过竹林";t.gold=false;t.waxed=true;var at=t.getBlockPos();var w=h.getLevel();w.destroyBlock(at,true);w.destroyBlock(at,true);
        h.assertTrue(drops(h).size()==1,"duplicate plaque");var data=drops(h).getFirst().getItem().getOrDefault(DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getCompound(DATA);
        h.assertTrue(data.getString("Text").equals("风过竹林") && !data.getBoolean("Gold") && data.getBoolean("Waxed"),"drop lost text");h.succeed();
    }
    @GameTest(template="empty") public static void creativeBreakAndTileDropRuleDoNotDuplicate(GameTestHelper h) {
        var t=writing(h);var w=h.getLevel();var at=t.getBlockPos();PLAQUE.get().playerWillDestroy(w,at,t.getBlockState(),h.makeMockPlayer(GameType.CREATIVE));w.removeBlock(at,false);
        h.assertTrue(drops(h).isEmpty(),"creative break dropped plaque");writing(h);var rule=w.getGameRules().getRule(GameRules.RULE_DOBLOCKDROPS);boolean before=rule.get();
        try {rule.set(false,w.getServer());w.destroyBlock(at,true);h.assertTrue(drops(h).isEmpty(),"tile drop rule ignored");}finally {rule.set(before,w.getServer());}h.succeed();
    }
    @GameTest(template="empty") public static void pickBlockPreservesArtAndPlaqueText(GameTestHelper h) {
        var t=writing(h);t.text="拾取保留";t.waxed=true;var item=PLAQUE.get().getCloneItemStack(h.getLevel(),t.getBlockPos(),t.getBlockState());
        h.assertTrue(item.getOrDefault(DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getCompound(DATA).getBoolean("Waxed"),"clone plaque data");
        var s=place(h,SCROLL.get(),Direction.WEST).setValue(STYLE,2);item=SCROLL.get().getCloneItemStack(h.getLevel(),h.absolutePos(P),s);
        h.assertTrue(item.get(DataComponents.BLOCK_STATE).get(STYLE)==2,"clone style");h.succeed();
    }
    @GameTest(template="empty") public static void payloadRoundTrip(GameTestHelper h) {
        var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),h.getLevel().registryAccess());
        try {var value=new Edit(17,"山水人家",false);Edit.CODEC.encode(buf,value);h.assertTrue(value.equals(Edit.CODEC.decode(buf)),"edit payload");}finally {buf.release();}h.succeed();
    }
    @GameTest(template="empty") public static void transformsPreserveStyleAndNoIdleWork(GameTestHelper h) {
        for(var b:blocks())for(var face:Direction.Plane.HORIZONTAL) {
            var s=b.defaultBlockState().setValue(FACE,face);if(b instanceof Picture)s=s.setValue(STYLE,2);
            for(var r:Rotation.values())h.assertTrue(s.rotate(r).getValue(FACE)==r.rotate(face),"rotate facing");
            for(var m:Mirror.values()) {var transformed=s.mirror(m);h.assertTrue(transformed.getValue(FACE)==m.mirror(face) && (!(b instanceof Picture) || transformed.getValue(STYLE)==2),"mirror style");}
            h.assertTrue(!s.isRandomlyTicking() && s.getCollisionShape(h.getLevel(),h.absolutePos(P)).isEmpty(),"idle random ticks or collision");
            h.assertTrue(!(b instanceof EntityBlock entity) || entity.getTicker(h.getLevel(),s,TYPE.get())==null,"idle ticker");
        }h.succeed();
    }
}
