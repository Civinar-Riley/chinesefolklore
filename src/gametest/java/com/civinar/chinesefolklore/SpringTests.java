package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.SpringCouplet.*;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import java.util.*;
import io.netty.buffer.Unpooled;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class SpringTests {
    private static final BlockPos P=new BlockPos(4,2,4);
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    private static List<SpringCouplet> papers() {return List.of(UPPER.get(),LOWER.get(),HEADER.get());}
    private static void full(Player p) {for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));}
    private static void empty(Player p,int... slots) {for(int i:slots)p.getInventory().setItem(i,ItemStack.EMPTY);}
    private static List<ItemStack> inventory(Player p) {var out=new ArrayList<ItemStack>();for(int i=0;i<36;i++)out.add(p.getInventory().getItem(i).copy());return out;}
    private static void same(GameTestHelper h,Player p,List<ItemStack> before) {for(int i=0;i<36;i++)h.assertTrue(ItemStack.matches(p.getInventory().getItem(i),before.get(i)),"inventory changed on failure "+i);}
    private static int count(Player p,Block b) {return p.getInventory().countItem(b.asItem());}
    private static void walls(GameTestHelper h,BlockState s) {
        var w=h.getLevel();var at=h.absolutePos(P);var face=s.getValue(FACE);
        w.removeBlock(at,false);w.removeBlock(at.relative(step(s)),false);
        for(var p:List.of(at,at.relative(step(s))))w.setBlock(p.relative(face.getOpposite()),Blocks.STONE.defaultBlockState(),3);
    }
    private static Writing place(GameTestHelper h,SpringCouplet block,Direction face,ItemStack item) {
        var s=block.defaultBlockState().setValue(FACE,face);walls(h,s);var at=h.absolutePos(P);
        h.getLevel().setBlock(at,s,3);block.setPlacedBy(h.getLevel(),at,s,null,item);
        return (Writing)h.getLevel().getBlockEntity(at);
    }
    private static Writing place(GameTestHelper h) {return place(h,UPPER.get(),Direction.SOUTH,new ItemStack(UPPER.get()));}
    private static List<ItemEntity> drops(GameTestHelper h) {return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(3),e->papers().stream().anyMatch(b->e.getItem().is(b.asItem())));}
    private static void noDrops(GameTestHelper h) {for(var e:drops(h))e.discard();}
    private static Player player(GameTestHelper h) {var p=h.makeMockPlayer(GameType.SURVIVAL);var at=h.absolutePos(P);p.moveTo(at.getX()+.5,at.getY(),at.getZ()+2);return p;}

    @GameTest(template="empty") public static void recipes(GameTestHelper h) {
        var set=craft(h,3,"minecraft:paper","minecraft:paper","minecraft:paper","minecraft:red_dye","minecraft:ink_sac");
        h.assertTrue(set.is(SET.get()) && set.getCount()==1,"kit recipe");
        var fu=craft(h,2,"minecraft:paper","minecraft:red_dye","minecraft:ink_sac");
        h.assertTrue(fu.is(FuPaper.UPRIGHT.get().asItem()) && fu.getCount()==2,"fu recipe");h.succeed();
    }
    @GameTest(template="empty") public static void fuCraftingReversesWithoutLoss(GameTestHelper h) {
        var down=craft(h,1,"fu_paper");var up=craft(h,1,"inverted_fu_paper");
        h.assertTrue(down.is(FuPaper.INVERTED.get().asItem()) && down.getCount()==1 && up.is(FuPaper.UPRIGHT.get().asItem()) && up.getCount()==1,"fu conversion");h.succeed();
    }
    @GameTest(template="empty") public static void kitUnpacksExactlyThree(GameTestHelper h) {
        var p=player(h);p.setItemInHand(HAND,new ItemStack(SET.get()));
        h.assertTrue(unpack(p,HAND),"unpack");
        for(var b:papers())h.assertTrue(count(p,b)==1,"missing component");
        h.assertTrue(p.getInventory().countItem(SET.get())==0 && !unpack(p,HAND),"repeat unpack created components");h.succeed();
    }
    @GameTest(template="empty") public static void fullInventoryIsAtomic(GameTestHelper h) {
        var p=player(h);full(p);p.setItemInHand(HAND,new ItemStack(SET.get(),2));var before=inventory(p);
        h.assertTrue(!unpack(p,HAND),"unpacked into full inventory");same(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void twoFreeSlotsAreNotEnoughForStackedKit(GameTestHelper h) {
        var p=player(h);full(p);p.setItemInHand(HAND,new ItemStack(SET.get(),2));empty(p,10,11);var before=inventory(p);
        h.assertTrue(!unpack(p,HAND),"partial delivery");same(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void consumedKitSlotCanHoldOnePiece(GameTestHelper h) {
        var p=player(h);full(p);p.setItemInHand(HAND,new ItemStack(SET.get()));empty(p,10,11);
        h.assertTrue(unpack(p,HAND),"did not reuse consumed kit slot");for(var b:papers())h.assertTrue(count(p,b)==1,"missing part");h.succeed();
    }
    @GameTest(template="empty") public static void kitMergesExistingStacks(GameTestHelper h) {
        var p=player(h);full(p);p.setItemInHand(HAND,new ItemStack(SET.get(),2));int i=10;
        for(var b:papers())p.getInventory().setItem(i++,new ItemStack(b,63));
        h.assertTrue(unpack(p,HAND) && p.getMainHandItem().getCount()==1,"kit count");
        for(var b:papers())h.assertTrue(count(p,b)==64,"merge count");h.succeed();
    }
    @GameTest(template="empty") public static void offhandKitCannotBorrowAnOccupiedSlot(GameTestHelper h) {
        var p=player(h);full(p);p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(SET.get()));empty(p,10,11);var before=inventory(p);
        h.assertTrue(!unpack(p,InteractionHand.OFF_HAND) && p.getOffhandItem().getCount()==1,"offhand kit lost");same(h,p,before);
        empty(p,12);h.assertTrue(unpack(p,InteractionHand.OFF_HAND) && p.getOffhandItem().isEmpty(),"offhand unpack");
        for(var b:papers())h.assertTrue(count(p,b)==1,"offhand missing part");h.succeed();
    }
    @GameTest(template="empty") public static void realBlockItemPlacesTwoHalves(GameTestHelper h) {
        var p=player(h);var w=h.getLevel();var at=h.absolutePos(P);
        for(var block:papers())for(var face:Direction.Plane.HORIZONTAL) {
            var s=block.defaultBlockState().setValue(FACE,face);walls(h,s);p.setItemInHand(HAND,new ItemStack(block,2));
            var support=at.relative(face.getOpposite());var hit=new BlockHitResult(support.getCenter(),face,support,false);
            var result=block.asItem().useOn(new UseOnContext(p,HAND,hit));
            h.assertTrue(result.consumesAction() && p.getMainHandItem().getCount()==1,"item placement "+block.kind+" / "+face+" / "+result+" / count="+p.getMainHandItem().getCount());
            h.assertTrue(w.getBlockState(at)==s && partner(s,w.getBlockState(at.relative(step(s)))) && w.getBlockEntity(at) instanceof Writing
                    && w.getBlockEntity(at.relative(step(s)))==null,"two halves or BE count");
            h.assertTrue(s.canSurvive(w,at) && s.getCollisionShape(w,at).isEmpty() && !s.isRandomlyTicking() && block.getTicker(w,s,TYPE.get())==null,"idle work or collision");
            w.removeBlock(at,false);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void incompleteBackingRejectsWithoutConsuming(GameTestHelper h) {
        var p=player(h);var w=h.getLevel();var at=h.absolutePos(P);
        for(var block:papers()) {
            var s=block.defaultBlockState().setValue(FACE,Direction.SOUTH);walls(h,s);
            w.removeBlock(at.relative(step(s)).north(),false);p.setItemInHand(HAND,new ItemStack(block,2));
            var hit=new BlockHitResult(at.north().getCenter(),Direction.SOUTH,at.north(),false);
            h.assertTrue(!block.asItem().useOn(new UseOnContext(p,HAND,hit)).consumesAction() && w.getBlockState(at).isAir() && p.getMainHandItem().getCount()==2,"missing support accepted");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void occupiedSecondHalfRejects(GameTestHelper h) {
        var p=player(h);var block=HEADER.get();var s=block.defaultBlockState().setValue(FACE,Direction.SOUTH);walls(h,s);var at=h.absolutePos(P);
        h.getLevel().setBlock(at.relative(step(s)),Blocks.STONE.defaultBlockState(),3);p.setItemInHand(HAND,new ItemStack(block));
        var hit=new BlockHitResult(at.north().getCenter(),Direction.SOUTH,at.north(),false);
        h.assertTrue(!block.asItem().useOn(new UseOnContext(p,HAND,hit)).consumesAction() && p.getMainHandItem().getCount()==1,"overwrote occupied half");h.succeed();
    }
    @GameTest(template="empty") public static void breakEitherHalfReturnsOneWrittenPiece(GameTestHelper h) {
        var w=h.getLevel();var at=h.absolutePos(P);
        for(var block:papers())for(boolean second:List.of(false,true)) {
            var text=place(h,block,Direction.SOUTH,new ItemStack(block));text.text=block.horizontal()?"阖家安康":"灯火万家春意暖";text.gold=false;text.waxed=true;
            var state=w.getBlockState(at);var other=at.relative(step(state));var expected=text.item();
            w.destroyBlock(second?other:at,true);w.destroyBlock(second?at:other,true);
            var out=drops(h);h.assertTrue(w.getBlockState(at).isAir() && w.getBlockState(other).isAir() && out.size()==1
                    && out.getFirst().getItem().getCount()==1 && ItemStack.isSameItemSameComponents(out.getFirst().getItem(),expected),"missing or duplicate written drop "+block.kind+" / "+second);
            noDrops(h);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void removingEitherSupportReturnsOne(GameTestHelper h) {
        var w=h.getLevel();var at=h.absolutePos(P);
        for(var b:papers())for(boolean second:List.of(false,true)) {
            place(h,b,Direction.SOUTH,new ItemStack(b));var state=w.getBlockState(at);var other=at.relative(step(state));
            w.removeBlock((second?other:at).north(),false);
            var out=drops(h);h.assertTrue(w.getBlockState(at).isAir() && w.getBlockState(other).isAir() && out.size()==1,"support drop");noDrops(h);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void creativeRemovalDoesNotDrop(GameTestHelper h) {
        var w=h.getLevel();var at=h.absolutePos(P);var p=h.makeMockPlayer(GameType.CREATIVE);
        for(boolean second:List.of(false,true)) {
            place(h);var s=w.getBlockState(at);var target=second?at.above():at;var state=w.getBlockState(target);
            state.getBlock().playerWillDestroy(w,target,state,p);w.removeBlock(target,false);
            h.assertTrue(drops(h).isEmpty() && w.getBlockState(at).isAir() && w.getBlockState(at.above()).isAir(),"creative dropped or left a half");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void writingAndItemPersistence(GameTestHelper h) {
        var text=place(h);text.text="春和景明";text.gold=false;text.waxed=true;var w=h.getLevel();var at=h.absolutePos(P);var state=text.getBlockState();
        var saved=text.saveWithFullMetadata(w.registryAccess());var restored=new Writing(at,state);restored.loadWithComponents(saved,w.registryAccess());
        h.assertTrue(restored.text.equals(text.text) && !restored.gold && restored.waxed,"block NBT");
        var item=ItemStack.parseOptional(w.registryAccess(),(CompoundTag)text.item().save(w.registryAccess()));w.removeBlock(at,false);noDrops(h);
        var placed=place(h,UPPER.get(),Direction.EAST,item);
        h.assertTrue(placed.text.equals("春和景明") && !placed.gold && placed.waxed,"item re-placement");h.succeed();
    }
    @GameTest(template="empty") public static void textLimitsAndInvalidFormatting(GameTestHelper h) {
        h.assertTrue(valid("春".repeat(11),11) && !valid("春".repeat(12),11) && valid("福".repeat(6),6) && !valid("福".repeat(7),6),"text lengths");
        for(String text:List.of(""," ","春\n风","春§a风","春\u202e风","春\u0000风",String.valueOf((char)0xd800)))
            h.assertTrue(!valid(text,11),"invalid text accepted");h.succeed();
    }
    @GameTest(template="empty") public static void corruptSavedTextFallsBack(GameTestHelper h) {
        var text=place(h);var data=new CompoundTag();data.putString("Text","春".repeat(400));data.putBoolean("Waxed",true);text.read(data);
        h.assertTrue(text.text.equals(PRESETS[0][0]) && text.gold && text.waxed,"unsafe saved text");h.succeed();
    }
    @GameTest(template="empty") public static void serverEditorSavesAndRejectsASecondSave(GameTestHelper h) {
        var text=place(h);var p=player(h);var menu=new Editor(17,p.getInventory(),text);
        h.assertTrue(menu.save(p,"平安顺遂",false) && text.text.equals("平安顺遂") && !text.gold,"valid edit");
        h.assertTrue(!menu.save(p,"旧窗口",true) && text.text.equals("平安顺遂"),"repeated save overwrote writing");h.succeed();
    }
    @GameTest(template="empty") public static void concurrentEditorsCannotOverwriteNewWriting(GameTestHelper h) {
        var text=place(h);var p=player(h);var q=player(h);var a=new Editor(17,p.getInventory(),text);var b=new Editor(18,q.getInventory(),text);
        h.assertTrue(a.save(p,"春来福至",true) && !b.save(q,"过期题字",false) && text.text.equals("春来福至"),"lost update");h.succeed();
    }
    @GameTest(template="empty") public static void sealingConsumesOnceAndBlocksOpenEditors(GameTestHelper h) {
        var text=place(h);var p=player(h);var menu=new Editor(17,p.getInventory(),text);var at=h.absolutePos(P);var w=h.getLevel();var honey=new ItemStack(Items.HONEYCOMB,2);p.setItemInHand(HAND,honey);
        var top=at.above();var s=w.getBlockState(top);var hit=new BlockHitResult(top.getCenter(),Direction.SOUTH,top,false);
        UPPER.get().useItemOn(honey,s,w,top,p,HAND,hit);UPPER.get().useItemOn(honey,s,w,top,p,HAND,hit);
        h.assertTrue(text.waxed && honey.getCount()==1 && !menu.save(p,"不能改字",false),"seal bypass or repeated honey cost");h.succeed();
    }
    @GameTest(template="empty") public static void editorCannotEditReplacementOrDistantPaper(GameTestHelper h) {
        var text=place(h);var p=player(h);var menu=new Editor(17,p.getInventory(),text);var at=h.absolutePos(P);
        p.moveTo(at.getX()+20,at.getY(),at.getZ());h.assertTrue(!menu.save(p,"远程改字",true),"distance bypass");
        p.moveTo(at.getX(),at.getY(),at.getZ()+2);h.getLevel().removeBlock(at,false);place(h);
        h.assertTrue(!menu.save(p,"旧纸窗口",true),"edited replacement");h.succeed();
    }
    @GameTest(template="empty") public static void editorChecksViewerAndBuildPermission(GameTestHelper h) {
        var text=place(h);var p=player(h);var q=player(h);var menu=new Editor(17,p.getInventory(),text);
        h.assertTrue(!menu.save(q,"他人窗口",false),"viewer bypass");p.getAbilities().mayBuild=false;
        h.assertTrue(!menu.save(p,"权限不足",false),"build permission bypass");p.getAbilities().mayBuild=true;
        h.assertTrue(!menu.save(p,"过长".repeat(6),false),"server length bypass");h.succeed();
    }
    @GameTest(template="empty") public static void editPayloadRoundTrip(GameTestHelper h) {
        var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),h.getLevel().registryAccess());
        try {var value=new Edit(17,"阖家平安",false);Edit.CODEC.encode(buf,value);h.assertTrue(Edit.CODEC.decode(buf).equals(value),"payload round trip");}finally{buf.release();}h.succeed();
    }
    @GameTest(template="empty") public static void fuWallFlipDoesNotCreateItems(GameTestHelper h) {
        var p=player(h);var w=h.getLevel();var at=h.absolutePos(P);
        for(var face:Direction.Plane.HORIZONTAL)for(var support:List.of(Blocks.STONE,Blocks.GLASS,Blocks.GLASS_PANE)) {
            w.setBlock(at.relative(face.getOpposite()),support.defaultBlockState(),3);
            w.setBlock(at,FuPaper.UPRIGHT.get().defaultBlockState().setValue(PaperCut.FACE,face),3);
            for(int i=0;i<6;i++)h.useBlock(P,p);
            h.assertTrue(w.getBlockState(at).is(FuPaper.UPRIGHT.get()) && w.getBlockState(at).getValue(PaperCut.FACE)==face,"fu flip lost direction");
        }
        int count=w.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(2),e->e.getItem().is(FuPaper.UPRIGHT.get().asItem()) || e.getItem().is(FuPaper.INVERTED.get().asItem())).size();
        h.assertTrue(count==0,"fu flip dropped items");w.destroyBlock(at,true);
        count=w.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(2),e->e.getItem().is(FuPaper.UPRIGHT.get().asItem())).stream().mapToInt(e->e.getItem().getCount()).sum();
        h.assertTrue(count==1,"fu removal drop");h.succeed();
    }
    @GameTest(template="empty") public static void transformsKeepHalvesPaired(GameTestHelper h) {
        h.assertTrue(!HEADER.get().defaultBlockState().getValue(REVERSED) && step(HEADER.get().defaultBlockState().setValue(FACE,Direction.SOUTH))==Direction.EAST,"default header direction");
        for(var b:papers())for(var f:Direction.Plane.HORIZONTAL)for(var m:Mirror.values()) {
            var first=b.defaultBlockState().setValue(FACE,f);var second=first.setValue(SECOND,true);
            var a=first.mirror(m);var c=second.mirror(m);var vector=BlockPos.ZERO.relative(step(first));
            var transformed=net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(vector,m,Rotation.NONE,BlockPos.ZERO);
            var expected=BlockPos.ZERO.relative(a.getValue(SECOND)?step(a).getOpposite():step(a));
            h.assertTrue(partner(a,c) && transformed.equals(expected),"mirrored header lost pairing");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void mirroredHeaderKeepsItsWritingAnchor(GameTestHelper h) {
        var text=place(h,HEADER.get(),Direction.SOUTH,new ItemStack(HEADER.get()));text.text="岁岁平安";text.gold=false;text.waxed=true;
        var w=h.getLevel();var saved=text.saveWithFullMetadata(w.registryAccess());
        for(var mirror:Mirror.values()) {
            var state=text.getBlockState().mirror(mirror);
            h.assertTrue(!state.getValue(SECOND),"mirroring moved the writing into the non-BE half");
            var restored=new Writing(text.getBlockPos(),state);restored.loadWithComponents(saved,w.registryAccess());
            h.assertTrue(restored.text.equals("岁岁平安") && !restored.gold && restored.waxed,"mirroring lost writing data");
        }
        h.succeed();
    }

}
