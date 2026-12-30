package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.WeaponRack.*;
import static net.minecraft.world.InteractionHand.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class WeaponRackTests {
    static ItemStack heirloom(GameTestHelper h) {
        var s=new ItemStack(RitualWeapons.PEACH.get());s.setDamageValue(37);s.set(Rites.BLESSED.get(),true);
        s.set(DataComponents.CUSTOM_NAME,Component.literal("传家桃木剑"));
        s.enchant(h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.UNBREAKING),2);return s;
    }
    private static BlockState place(GameTestHelper h,int index,Direction face) {
        var b=ALL.get(index).get();var s=b.defaultBlockState().setValue(FACE,face);var pos=h.absolutePos(P);
        h.setBlock(P.below(),Blocks.STONE);if(b.kind==Kind.WALL)h.setBlock(P.relative(face.getOpposite()),Blocks.STONE);
        h.getLevel().setBlock(pos,s,3);b.setPlacedBy(h.getLevel(),pos,s,player(h),new ItemStack(b));return s;
    }
    private static Contents contents(GameTestHelper h) {return (Contents)h.getLevel().getBlockEntity(h.absolutePos(P));}
    private static ItemInteractionResult use(GameTestHelper h,Player p,BlockState state,BlockPos pos,int slot,boolean offhand) {
        var b=(WeaponRack)state.getBlock();var right=state.getValue(FACE).getClockWise();
        var point=b.kind==Kind.UPRIGHT?pos.getCenter().add(right.getStepX()*((slot+.5)/4-.5),0,right.getStepZ()*((slot+.5)/4-.5))
                :new Vec3(pos.getX()+.5,pos.getY()+(b.kind==Kind.WALL?.5:.35+slot*.34),pos.getZ()+.5);
        var hand=offhand?OFF_HAND:MAIN_HAND;
        return state.useItemOn(p.getItemInHand(hand),h.getLevel(),p,hand,new BlockHitResult(point,state.getValue(FACE),pos,false));
    }
    @GameTest(template="empty") public static void survivalRecipes(GameTestHelper h) {
        for(int i=0;i<6;i++) {
            var b=ALL.get(i).get();String wood=i<3?"peach_planks":"minecraft:dark_oak_planks";var ingredients=new ArrayList<String>();
            ingredients.addAll(Collections.nCopies(b.kind==Kind.UPRIGHT?4:b.kind==Kind.HORIZONTAL?3:2,wood));
            ingredients.addAll(Collections.nCopies(b.kind==Kind.UPRIGHT?4:b.kind==Kind.HORIZONTAL?2:0,"minecraft:stick"));
            ingredients.addAll(Collections.nCopies(b.kind==Kind.UPRIGHT?1:2,b.kind==Kind.UPRIGHT?"minecraft:iron_ingot":"minecraft:iron_nugget"));
            while(ingredients.size()<9)ingredients.add("");
            var result=FolkloreTests.craft(h,3,ingredients.toArray(String[]::new));
            h.assertTrue(result.is(b.asItem()) && result.getCount()==1,"survival recipe "+i);
        }h.succeed();
    }
    @GameTest(template="empty") public static void acceptedWeapons(GameTestHelper h) {
        for(var item:List.of(RitualWeapons.PEACH.get(),RitualWeapons.COINS.get(),Garments.SABER.get(),Items.DIAMOND_SWORD,Items.IRON_AXE,Items.BOW,Items.CROSSBOW,Items.TRIDENT,Items.MACE))
            h.assertTrue(new ItemStack(item).is(WEAPONS),"weapon tag: "+item);
        for(var item:List.of(Items.DIRT,Items.DIAMOND_PICKAXE,Items.APPLE,Items.ARROW))h.assertFalse(new ItemStack(item).is(WEAPONS),"non-weapon accepted");h.succeed();
    }
    @GameTest(template="empty") public static void specificSlotsAndComponents(GameTestHelper h) {
        var w=h.getLevel();var pos=h.absolutePos(P);var p=player(h);var original=heirloom(h);
        for(int i=0;i<6;i++) {
            var state=place(h,i,Direction.NORTH);var rack=contents(h);
            for(int slot=0;slot<rack.items.size();slot++) {
                p.setItemInHand(MAIN_HAND,original.copy());use(h,p,state,pos,slot,false);
                h.assertTrue(p.getMainHandItem().isEmpty() && ItemStack.matches(rack.items.get(slot),original),"insertion or components");
            }
            for(int slot=rack.items.size()-1;slot>=0;slot--) {
                p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);use(h,p,state,pos,slot,false);
                h.assertTrue(rack.items.get(slot).isEmpty(),"wrong position removed");
                var recovered=p.getInventory().items.stream().filter(s->ItemStack.matches(s,original)).count();
                h.assertTrue(recovered>0,"retrieval lost components");p.getInventory().clearContent();
            }w.removeBlock(pos,false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void occupiedAndRejectedDoNotConsume(GameTestHelper h) {
        var s=place(h,0,Direction.NORTH);var pos=h.absolutePos(P);var p=player(h);var rack=contents(h);
        var original=heirloom(h);rack.items.set(0,original.copy());p.setItemInHand(MAIN_HAND,new ItemStack(Items.IRON_SWORD));
        h.assertTrue(use(h,p,s,pos,0,false)==ItemInteractionResult.FAIL && p.getMainHandItem().is(Items.IRON_SWORD) && ItemStack.matches(rack.items.get(0),original),"occupied replacement");
        p.setItemInHand(MAIN_HAND,new ItemStack(Items.DIRT,8));
        h.assertTrue(use(h,p,s,pos,1,false)==ItemInteractionResult.FAIL && p.getMainHandItem().getCount()==8 && rack.items.get(1).isEmpty(),"rejected item changed state");h.succeed();
    }
    @GameTest(template="empty") public static void stackAndOffhand(GameTestHelper h) {
        var s=place(h,0,Direction.SOUTH);var p=player(h);p.setItemInHand(MAIN_HAND,new ItemStack(Items.DIRT,8));p.setItemInHand(OFF_HAND,new ItemStack(Items.IRON_SWORD,3));
        use(h,p,s,h.absolutePos(P),1,true);
        h.assertTrue(p.getOffhandItem().getCount()==2 && p.getMainHandItem().getCount()==8 && contents(h).items.get(1).getCount()==1,"one item from correct hand");h.succeed();
    }
    @GameTest(template="empty") public static void sharedSlotsRemainAtomic(GameTestHelper h) {
        var s=place(h,2,Direction.NORTH);var a=player(h);var b=player(h);var pos=h.absolutePos(P);
        a.setItemInHand(MAIN_HAND,new ItemStack(Items.DIAMOND_SWORD));b.setItemInHand(MAIN_HAND,new ItemStack(Items.IRON_SWORD));
        use(h,a,s,pos,0,false);use(h,b,s,pos,0,false);
        h.assertTrue(a.getMainHandItem().isEmpty() && b.getMainHandItem().is(Items.IRON_SWORD),"concurrent insertion consumed second weapon");
        b.setItemInHand(MAIN_HAND,ItemStack.EMPTY);use(h,b,s,pos,0,false);
        h.assertTrue(contents(h).items.get(0).isEmpty() && b.getInventory().countItem(Items.DIAMOND_SWORD)==1,"shared retrieval");
        use(h,a,s,pos,0,false);h.assertTrue(a.getInventory().countItem(Items.DIAMOND_SWORD)==0,"duplicate retrieval");h.succeed();
    }
    @GameTest(template="empty") public static void creativeAndSpectator(GameTestHelper h) {
        var s=place(h,0,Direction.NORTH);var p=h.makeMockPlayer(GameType.CREATIVE);p.getAbilities().instabuild=true;p.setItemInHand(MAIN_HAND,new ItemStack(Items.IRON_SWORD));
        use(h,p,s,h.absolutePos(P),0,false);h.assertTrue(p.getMainHandItem().getCount()==1 && contents(h).items.get(0).getCount()==1,"creative insertion");
        var spectator=h.makeMockPlayer(GameType.SPECTATOR);spectator.setItemInHand(MAIN_HAND,new ItemStack(Items.IRON_SWORD));
        h.assertTrue(use(h,spectator,s,h.absolutePos(P),1,false)==ItemInteractionResult.FAIL && contents(h).items.get(1).isEmpty(),"spectator insertion");h.succeed();
    }
    @GameTest(template="empty") public static void canceledInteractionPreservesEverything(GameTestHelper h) {
        var s=place(h,0,Direction.NORTH);var p=player(h);var pos=h.absolutePos(P);p.setItemInHand(MAIN_HAND,heirloom(h));var original=p.getMainHandItem().copy();
        Consumer<UseItemOnBlockEvent> deny=e->{if(e.getUseOnContext().getClickedPos().equals(pos)) {e.setCanceled(true);e.setCancellationResult(ItemInteractionResult.FAIL);}};
        NeoForge.EVENT_BUS.addListener(deny);
        try {h.assertTrue(use(h,p,s,pos,0,false)==ItemInteractionResult.FAIL && contents(h).items.get(0).isEmpty() && ItemStack.matches(p.getMainHandItem(),original),"canceled placement changed state");}
        finally {NeoForge.EVENT_BUS.unregister(deny);}h.succeed();
    }
    @GameTest(template="empty") public static void saveLoadAndUpdateTags(GameTestHelper h) {
        for(int i=0;i<6;i++) {
            var state=place(h,i,Direction.EAST);var rack=contents(h);var original=heirloom(h);
            for(int slot=0;slot<rack.items.size();slot++)rack.items.set(slot,original.copy());
            var r=h.getLevel().registryAccess();var saved=rack.saveWithFullMetadata(r);var copy=(Contents)BlockEntity.loadStatic(rack.getBlockPos(),state,saved,r);
            h.assertTrue(copy!=null && copy.items.size()==rack.items.size() && copy.items.stream().allMatch(s->ItemStack.matches(s,original)),"persistent component round trip");
            var client=new Contents(rack.getBlockPos(),state);client.loadWithComponents(rack.getUpdateTag(r),r);
            h.assertTrue(client.items.stream().allMatch(s->ItemStack.matches(s,original)) && rack.getUpdatePacket()!=null,"client update tag");
            client.loadWithComponents(new net.minecraft.nbt.CompoundTag(),r);h.assertTrue(client.items.stream().allMatch(ItemStack::isEmpty),"stale inventory after empty load");
            rack.items.clear();h.getLevel().removeBlock(rack.getBlockPos(),false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void upperUsesOneInventory(GameTestHelper h) {
        var state=place(h,1,Direction.WEST);var w=h.getLevel();var pos=h.absolutePos(P);var upper=w.getBlockState(pos.above());
        h.assertTrue(upper==state.setValue(Tall.HALF,DoubleBlockHalf.UPPER) && w.getBlockEntity(pos.above())==null,"extra inventory on top");
        var p=player(h);p.setItemInHand(MAIN_HAND,heirloom(h));use(h,p,upper,pos.above(),3,false);
        h.assertTrue(contents(h).items.get(3).is(RitualWeapons.PEACH.get()) && contents(h).items.stream().filter(s->!s.isEmpty()).count()==1,"upper wrote wrong slot");h.succeed();
    }
    @GameTest(template="empty") public static void slotGeometryAllDirections(GameTestHelper h) {
        var pos=h.absolutePos(P);
        for(var face:Direction.Plane.HORIZONTAL) {
            var state=ALL.get(1).get().defaultBlockState().setValue(FACE,face);var b=(WeaponRack)state.getBlock();var right=face.getClockWise();
            for(int i=0;i<4;i++) {double x=(i+.5)/4-.5;var point=pos.getCenter().add(right.getStepX()*x,0,right.getStepZ()*x);
                h.assertTrue(b.slot(pos,state,point)==i && b.slot(pos.above(),state.setValue(Tall.HALF,DoubleBlockHalf.UPPER),point.add(0,1,0))==i,"rotated or upper hit position");}
        }h.succeed();
    }
    @GameTest(template="empty") public static void blockedPlacementCostsNothing(GameTestHelper h) {
        var b=ALL.get(1).get();var p=player(h);var pos=h.absolutePos(P);h.setBlock(P.below(),Blocks.STONE);h.setBlock(P.above(),Blocks.STONE);p.setPos(pos.getCenter().add(3,0,0));
        p.setItemInHand(MAIN_HAND,new ItemStack(b));var hit=new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0,.5,0),Direction.UP,pos.below(),false);
        var result=((BlockItem)b.asItem()).place(new BlockPlaceContext(p,MAIN_HAND,p.getMainHandItem(),hit));
        h.assertTrue(!result.consumesAction() && p.getMainHandItem().getCount()==1 && h.getLevel().isEmptyBlock(pos) && h.getLevel().getBlockState(pos.above()).is(Blocks.STONE),"blocked tall placement consumed or overwrote");
        var wall=ALL.get(2).get();p.setItemInHand(MAIN_HAND,new ItemStack(wall));
        h.assertTrue(wall.getStateForPlacement(new BlockPlaceContext(p,MAIN_HAND,p.getMainHandItem(),hit))==null,"wall rack placed on floor");h.succeed();
    }
    private static void breakCheck(GameTestHelper h,int index,int target) {
        var s=place(h,index,Direction.NORTH);var pos=h.absolutePos(P);var rack=contents(h);var original=heirloom(h);rack.items.set(0,original.copy());
        var at=target==1?pos.above():target==2?(rack.getBlockState().getBlock() instanceof WeaponRack b && b.kind==Kind.WALL?pos.south():pos.below()):pos;
        h.getLevel().destroyBlock(at,true);var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(2));
        h.assertTrue(drops.stream().filter(it->it.getItem().is(s.getBlock().asItem())).mapToInt(it->it.getItem().getCount()).sum()==1,"rack dropped twice or vanished: "+index+"/"+target);
        h.assertTrue(drops.stream().filter(it->ItemStack.matches(it.getItem(),original)).count()==1,"weapon dropped twice or lost components");
        h.assertTrue(h.getLevel().isEmptyBlock(pos) && (!(s.getBlock() instanceof Tall) || h.getLevel().isEmptyBlock(pos.above())),"orphan half");drops.forEach(ItemEntity::discard);
    }
    @GameTest(template="empty") public static void destructionReturnsOnce(GameTestHelper h) {for(int i=0;i<6;i++)breakCheck(h,i,0);h.succeed();}
    @GameTest(template="empty") public static void upperDestructionReturnsOnce(GameTestHelper h) {breakCheck(h,1,1);breakCheck(h,4,1);h.succeed();}
    @GameTest(template="empty") public static void supportRemovalReturnsOnce(GameTestHelper h) {for(int i=0;i<6;i++)breakCheck(h,i,2);h.succeed();}
    @GameTest(template="empty") public static void staticAndPistonSafe(GameTestHelper h) {
        for(var entry:ALL) {var b=entry.get();var state=b.defaultBlockState();
            h.assertTrue(!state.isRandomlyTicking() && b.getTicker(h.getLevel(),state,CONTENTS.get())==null && state.getPistonPushReaction()==PushReaction.BLOCK,"idle computation or piston duplication");}
        h.succeed();
    }
}
