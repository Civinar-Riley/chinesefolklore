package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static net.minecraft.world.InteractionHand.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class FurnitureTests {
    private static List<DisplayTable> tables() {return List.of(DisplayTable.PEACH.get(),DisplayTable.DARK.get(),DisplayTable.STONE.get());}
    private static BlockState table(GameTestHelper h,DisplayTable material,Direction face) {
        h.setBlock(P.below(),Blocks.STONE);var s=material.defaultBlockState().setValue(DisplayTable.FACE,face);h.setBlock(P,s);return s;
    }
    private static DisplayTable.Contents contents(GameTestHelper h) {return (DisplayTable.Contents)h.getLevel().getBlockEntity(h.absolutePos(P));}
    private static Vec3 corner(BlockPos pos,BlockState s,int slot) {
        var f=s.getValue(DisplayTable.FACE);var r=f.getClockWise();double side=slot%2==0?-.24:.24,front=slot<2?-.24:.24;
        return Vec3.atBottomCenterOf(pos).add(r.getStepX()*side+f.getStepX()*front,.875,r.getStepZ()*side+f.getStepZ()*front);
    }
    private static ItemInteractionResult use(GameTestHelper h,Player p,BlockState s,int slot,InteractionHand hand) {
        var pos=h.absolutePos(P);return s.useItemOn(p.getItemInHand(hand),h.getLevel(),p,hand,new BlockHitResult(corner(pos,s,slot),Direction.UP,pos,false));
    }
    private static BlockState seating(GameTestHelper h,int index,Direction face) {
        var b=Seating.ALL.get(index).get();var s=b.defaultBlockState().setValue(Seating.FACE,face);var pos=h.absolutePos(P);
        h.setBlock(P.below(),Blocks.STONE);h.getLevel().setBlock(b.section(pos,s,1).below(),Blocks.STONE.defaultBlockState(),3);
        h.getLevel().setBlock(pos,s,3);b.setPlacedBy(h.getLevel(),pos,s,player(h),new ItemStack(b));return s;
    }
    private static InteractionResult sit(GameTestHelper h,Player p,BlockPos at) {
        var w=h.getLevel();var s=w.getBlockState(at);return s.useWithoutItem(w,p,new BlockHitResult(at.getCenter(),s.getValue(Seating.FACE),at,false));
    }
    private static void clearSeats(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(Seating.Seat.class,new AABB(h.absolutePos(P)).inflate(4)).forEach(s->{s.ejectPassengers();s.discard();});
    }
    @GameTest(template="empty") public static void sixSurvivalRecipes(GameTestHelper h) {
        for(String wood:List.of("peach","dark_oak"))for(String kind:List.of("square_table","bench","armchair")) {
            var ingredients=new ArrayList<String>();ingredients.addAll(Collections.nCopies(kind.equals("armchair")?5:3,wood.equals("peach")?"peach_planks":"minecraft:dark_oak_planks"));
            ingredients.addAll(Collections.nCopies(kind.equals("square_table")?4:kind.equals("bench")?2:3,"minecraft:stick"));while(ingredients.size()<9)ingredients.add("");
            var result=FolkloreTests.craft(h,3,ingredients.toArray(String[]::new));
            h.assertTrue(result.is(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id(wood+"_"+kind))) && result.getCount()==1,"recipe "+wood+kind);
        }h.succeed();
    }
    @GameTest(template="empty") public static void fourCornersAllDirections(GameTestHelper h) {
        var pos=h.absolutePos(P);var p=player(h);var original=WeaponRackTests.heirloom(h);
        for(var material:tables())for(var face:Direction.Plane.HORIZONTAL) {
            var s=table(h,material,face);var c=contents(h);
            for(int i=0;i<4;i++) {p.setItemInHand(MAIN_HAND,original.copy());use(h,p,s,i,MAIN_HAND);h.assertTrue(ItemStack.matches(c.items.get(i),original) && p.getMainHandItem().isEmpty(),"corner orientation or components");}
            for(int i=3;i>=0;i--) {use(h,p,s,i,MAIN_HAND);h.assertTrue(c.items.get(i).isEmpty() && p.getInventory().items.stream().anyMatch(it->ItemStack.matches(it,original)),"retrieve wrong corner");p.getInventory().clearContent();}
        }h.succeed();
    }
    @GameTest(template="empty") public static void occupiedSharedAndOffhand(GameTestHelper h) {
        var s=table(h,DisplayTable.PEACH.get(),Direction.NORTH);var a=player(h);var b=player(h);
        a.setItemInHand(OFF_HAND,new ItemStack(Items.APPLE,5));a.setItemInHand(MAIN_HAND,new ItemStack(Items.DIRT,9));use(h,a,s,2,OFF_HAND);
        b.setItemInHand(MAIN_HAND,new ItemStack(Items.DIAMOND));var result=use(h,b,s,2,MAIN_HAND);
        h.assertTrue(result==ItemInteractionResult.FAIL && a.getOffhandItem().getCount()==4 && a.getMainHandItem().getCount()==9 && b.getMainHandItem().is(Items.DIAMOND) && contents(h).items.get(2).getCount()==1,"overwrite or wrong hand consumed");
        b.setItemInHand(MAIN_HAND,ItemStack.EMPTY);use(h,b,s,2,MAIN_HAND);var third=player(h);use(h,third,s,2,MAIN_HAND);
        h.assertTrue(b.getInventory().countItem(Items.APPLE)==1 && third.getInventory().countItem(Items.APPLE)==0,"shared retrieval duplicated");h.succeed();
    }
    @GameTest(template="empty") public static void rotateOnlyChosenDisplay(GameTestHelper h) {
        var s=table(h,DisplayTable.DARK.get(),Direction.WEST);var p=player(h);var c=contents(h);var old=WeaponRackTests.heirloom(h);c.items.set(3,old.copy());p.setShiftKeyDown(true);p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK,3));
        for(int i=0;i<9;i++)use(h,p,s,3,MAIN_HAND);
        h.assertTrue(c.angles[3]==1 && c.angles[0]==0 && p.getMainHandItem().getCount()==3 && ItemStack.matches(old,c.items.get(3)),"rotation changed quantity or another corner");
        use(h,p,s,0,MAIN_HAND);h.assertTrue(c.items.get(0).isEmpty() && c.angles[0]==0,"rotating empty corner placed item");
        p.setItemInHand(MAIN_HAND,new ItemStack(Fuzhou.SEAL.get()));use(h,p,s,3,MAIN_HAND);h.assertTrue(c.angles[3]==1 && p.getMainHandItem().getCount()==1,"talisman rotated display");h.succeed();
    }
    @GameTest(template="empty") public static void tableCreativeAndSpectator(GameTestHelper h) {
        var s=table(h,DisplayTable.PEACH.get(),Direction.NORTH);var creative=h.makeMockPlayer(GameType.CREATIVE);creative.getAbilities().instabuild=true;creative.setItemInHand(MAIN_HAND,new ItemStack(Items.APPLE,3));use(h,creative,s,0,MAIN_HAND);
        var spec=h.makeMockPlayer(GameType.SPECTATOR);spec.setItemInHand(MAIN_HAND,new ItemStack(Items.DIAMOND));
        h.assertTrue(creative.getMainHandItem().getCount()==3 && use(h,spec,s,1,MAIN_HAND)==ItemInteractionResult.FAIL && contents(h).items.get(1).isEmpty(),"creative or spectator");h.succeed();
    }
    @GameTest(template="empty") public static void sneakRotationRoutesThroughAllowedBlock(GameTestHelper h) {
        var s=table(h,DisplayTable.PEACH.get(),Direction.NORTH);var pos=h.absolutePos(P);var p=player(h);p.setShiftKeyDown(true);p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK));contents(h).items.set(0,new ItemStack(Items.APPLE));
        var hit=new BlockHitResult(corner(pos,s,0),Direction.UP,pos,false);
        var allowed=new PlayerInteractEvent.RightClickBlock(p,MAIN_HAND,pos,hit);NeoForge.EVENT_BUS.post(allowed);
        h.assertTrue(allowed.getUseBlock().isTrue() && allowed.getUseItem().isFalse() && contents(h).angles[0]==0,"sneak routing skipped block or directly mutated");
        var denied=new PlayerInteractEvent.RightClickBlock(p,MAIN_HAND,pos,hit);denied.setUseBlock(TriState.FALSE);NeoForge.EVENT_BUS.post(denied);
        h.assertTrue(denied.getUseBlock().isFalse() && denied.getUseItem().isDefault(),"overrode interaction deny");
        var canceled=new PlayerInteractEvent.RightClickBlock(p,MAIN_HAND,pos,hit);canceled.setCanceled(true);NeoForge.EVENT_BUS.post(canceled);h.assertTrue(canceled.isCanceled() && canceled.getUseBlock().isFalse(),"overrode cancellation");
        p.setItemInHand(MAIN_HAND,new ItemStack(Fuzhou.SEAL.get()));var talisman=new PlayerInteractEvent.RightClickBlock(p,MAIN_HAND,pos,hit);NeoForge.EVENT_BUS.post(talisman);h.assertTrue(talisman.getUseBlock().isDefault() && talisman.getUseItem().isDefault(),"intercepted talisman");h.succeed();
    }
    @GameTest(template="empty") public static void tablePersistenceAndEmptyLoad(GameTestHelper h) {
        for(var material:tables()) {
            var s=table(h,material,Direction.EAST);var c=contents(h);var old=WeaponRackTests.heirloom(h);for(int i=0;i<4;i++){c.items.set(i,old.copy());c.angles[i]=(byte)(i+2);}
            var r=h.getLevel().registryAccess();var copy=(DisplayTable.Contents)BlockEntity.loadStatic(c.getBlockPos(),s,c.saveWithFullMetadata(r),r);
            h.assertTrue(copy!=null && copy.items.stream().allMatch(it->ItemStack.matches(it,old)) && Arrays.equals(copy.angles,c.angles),"save lost components or angles");
            copy.loadWithComponents(c.getUpdateTag(r),r);h.assertTrue(copy.items.size()==4 && c.getUpdatePacket()!=null,"update packet");
            copy.loadWithComponents(new CompoundTag(),r);h.assertTrue(copy.items.stream().allMatch(ItemStack::isEmpty) && Arrays.equals(copy.angles,new byte[4]),"empty reload left stale state");
            var malformed=new CompoundTag();malformed.putByteArray("Angles",new byte[]{-1,127});copy.loadWithComponents(malformed,r);h.assertTrue(copy.angles[0]==7 && copy.angles[1]==7 && copy.angles[2]==0,"bad angles");c.items.clear();
        }h.succeed();
    }
    @GameTest(template="empty") public static void canceledTableUseKeepsItem(GameTestHelper h) {
        var s=table(h,DisplayTable.PEACH.get(),Direction.NORTH);var pos=h.absolutePos(P);var p=player(h);var old=WeaponRackTests.heirloom(h);p.setItemInHand(MAIN_HAND,old.copy());
        Consumer<UseItemOnBlockEvent> deny=e->{if(e.getUseOnContext().getClickedPos().equals(pos)){e.setCanceled(true);e.setCancellationResult(ItemInteractionResult.FAIL);}};NeoForge.EVENT_BUS.addListener(deny);
        try {h.assertTrue(use(h,p,s,0,MAIN_HAND)==ItemInteractionResult.FAIL && ItemStack.matches(p.getMainHandItem(),old) && contents(h).items.get(0).isEmpty(),"canceled mutation");}finally{NeoForge.EVENT_BUS.unregister(deny);}h.succeed();
    }
    @GameTest(template="empty") public static void fullTableDropsExactlyOnce(GameTestHelper h) {
        var pos=h.absolutePos(P);for(var material:tables())for(boolean support:new boolean[]{false,true}) {
            var s=table(h,material,Direction.NORTH);var c=contents(h);var old=WeaponRackTests.heirloom(h);for(int i=0;i<4;i++)c.items.set(i,old.copy());h.getLevel().destroyBlock(support?pos.below():pos,true);
            var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(3));
            h.assertTrue(drops.stream().filter(e->e.getItem().is(s.getBlock().asItem())).mapToInt(e->e.getItem().getCount()).sum()==1 && drops.stream().filter(e->ItemStack.matches(e.getItem(),old)).count()==4,"table or display lost/duplicated");drops.forEach(Entity::discard);
        }h.succeed();
    }
    @GameTest(template="empty") public static void twoIndependentBenchPlaces(GameTestHelper h) {
        for(int index:new int[]{0,2}) {
            var s=seating(h,index,Direction.NORTH);var b=(Seating)s.getBlock();var pos=h.absolutePos(P);var a=player(h);var p=player(h);var third=player(h);
            h.assertTrue(sit(h,a,pos).consumesAction() && sit(h,p,b.section(pos,s,1)).consumesAction(),"two players could not sit");
            h.assertTrue(a.getVehicle()!=p.getVehicle() && !sit(h,third,pos).consumesAction() && !third.isPassenger(),"occupied bench place reused");
            var former=a.getVehicle();a.stopRiding();former.tick();h.assertTrue(former.isRemoved() && p.isPassenger() && sit(h,third,pos).consumesAction(),"one dismount disturbed other place");clearSeats(h);h.getLevel().removeBlock(pos,false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void chairUpperAccessAndDirections(GameTestHelper h) {
        for(int index:new int[]{1,3})for(var face:Direction.Plane.HORIZONTAL) {
            var s=seating(h,index,face);var p=player(h);var pos=h.absolutePos(P);
            h.assertTrue(sit(h,p,pos.above()).consumesAction() && p.getVehicle().blockPosition().equals(pos) && !sit(h,player(h),pos).consumesAction(),"chair upper used extra place");clearSeats(h);h.getLevel().removeBlock(pos,false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void seatingRestrictions(GameTestHelper h) {
        var s=seating(h,0,Direction.NORTH);var pos=h.absolutePos(P);var p=player(h);p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK));
        h.assertFalse(sit(h,p,pos).consumesAction(),"held item seated player");p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);p.setShiftKeyDown(true);h.assertFalse(sit(h,p,pos).consumesAction(),"sneaking sat");p.setShiftKeyDown(false);
        h.assertFalse(sit(h,h.makeMockPlayer(GameType.SPECTATOR),pos).consumesAction(),"spectator sat");h.setBlock(P.above(),Blocks.STONE);h.assertFalse(sit(h,p,pos).consumesAction(),"low ceiling seated player");h.succeed();
    }
    @GameTest(template="empty") public static void departureAndDeathReleaseSeat(GameTestHelper h) {
        seating(h,0,Direction.NORTH);var pos=h.absolutePos(P);var p=player(h);sit(h,p,pos);var seat=p.getVehicle();p.setHealth(0);seat.tick();
        h.assertTrue(seat.isRemoved() && !p.isPassenger() && sit(h,player(h),pos).consumesAction(),"death retained place");clearSeats(h);
        var next=player(h);sit(h,next,pos);var empty=next.getVehicle();next.stopRiding();empty.tick();h.assertTrue(empty.isRemoved(),"departure retained empty seat");h.succeed();
    }
    @GameTest(template="empty") public static void seatNotSavedAndSafeDismount(GameTestHelper h) {
        var s=seating(h,1,Direction.NORTH);var p=player(h);var pos=h.absolutePos(P);h.setBlock(P.north().below(),Blocks.STONE);sit(h,p,pos);var seat=(Seating.Seat)p.getVehicle();
        h.assertFalse(seat.save(new CompoundTag()),"temporary occupancy saved");var exit=seat.getDismountLocationForPassenger(p);
        h.assertTrue(BlockPos.containing(exit).equals(pos.north()) && h.getLevel().noCollision(p,p.getBoundingBox().move(exit.subtract(p.position()))),"unsafe dismount");clearSeats(h);h.succeed();
    }
    private static void dismantle(GameTestHelper h,int index,int part,boolean support) {
        var s=seating(h,index,Direction.NORTH);var b=(Seating)s.getBlock();var pos=h.absolutePos(P);var other=b.section(pos,s,1);
        var a=player(h);sit(h,a,pos);var p=player(h);if(!b.chair)sit(h,p,other);
        var at=part==0?pos:other;h.getLevel().destroyBlock(support?at.below():at,true);
        var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(pos).minmax(new AABB(other)).inflate(2));
        h.assertTrue(drops.stream().filter(e->e.getItem().is(b.asItem())).mapToInt(e->e.getItem().getCount()).sum()==1,"furniture drop count");
        h.assertTrue(h.getLevel().isEmptyBlock(pos) && h.getLevel().isEmptyBlock(other) && !a.isPassenger() && !p.isPassenger(),"orphan part or rider");drops.forEach(Entity::discard);
    }
    @GameTest(template="empty") public static void eitherPartDismantlesOnce(GameTestHelper h) {for(int i=0;i<4;i++)for(int part=0;part<2;part++)dismantle(h,i,part,false);h.succeed();}
    @GameTest(template="empty") public static void supportRemovalReleasesBothSeats(GameTestHelper h) {for(int i=0;i<4;i++){dismantle(h,i,0,true);if(i%2==0)dismantle(h,i,1,true);}h.succeed();}
    @GameTest(template="empty") public static void placementChecksWholeFurniture(GameTestHelper h) {
        var pos=h.absolutePos(P);var p=player(h);p.setPos(pos.getCenter().add(4,0,0));
        for(int index=0;index<4;index++) {
            var b=Seating.ALL.get(index).get();var s=b.defaultBlockState().setValue(Seating.FACE,p.getDirection().getOpposite());var other=b.section(pos,s,1);
            h.setBlock(P.below(),Blocks.STONE);if(!b.chair)h.getLevel().setBlock(other.below(),Blocks.STONE.defaultBlockState(),3);h.getLevel().setBlock(other,Blocks.STONE.defaultBlockState(),3);
            p.setItemInHand(MAIN_HAND,new ItemStack(b));var hit=new BlockHitResult(pos.getCenter().add(0,-.5,0),Direction.UP,pos.below(),false);
            var result=((BlockItem)b.asItem()).place(new BlockPlaceContext(p,MAIN_HAND,p.getMainHandItem(),hit));
            h.assertTrue(!result.consumesAction() && p.getMainHandItem().getCount()==1 && h.getLevel().isEmptyBlock(pos) && h.getLevel().getBlockState(other).is(Blocks.STONE),"blocked multi-block placement");h.getLevel().removeBlock(other,false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void supportedPlacementAllFacings(GameTestHelper h) {
        var pos=h.absolutePos(P);var p=player(h);p.setPos(pos.getCenter().add(4,0,4));
        for(int index=0;index<4;index++)for(var face:Direction.Plane.HORIZONTAL) {
            var b=Seating.ALL.get(index).get();p.setYRot(face.getOpposite().toYRot());var s=b.defaultBlockState().setValue(Seating.FACE,face);var other=b.section(pos,s,1);
            h.setBlock(P.below(),Blocks.STONE);if(!b.chair)h.getLevel().setBlock(other.below(),Blocks.STONE.defaultBlockState(),3);p.setItemInHand(MAIN_HAND,new ItemStack(b));
            var hit=new BlockHitResult(pos.getCenter().add(0,-.5,0),Direction.UP,pos.below(),false);var result=((BlockItem)b.asItem()).place(new BlockPlaceContext(p,MAIN_HAND,p.getMainHandItem(),hit));
            h.assertTrue(result.consumesAction() && p.getMainHandItem().isEmpty() && h.getLevel().getBlockState(pos)==s && h.getLevel().getBlockState(other)==s.setValue(Seating.PART,1),"whole placement or orientation");h.getLevel().removeBlock(pos,false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void unsupportedBenchConsumesNothing(GameTestHelper h) {
        var p=player(h);var pos=h.absolutePos(P);p.setPos(pos.getCenter().add(4,0,4));var b=Seating.ALL.get(0).get();h.setBlock(P.below(),Blocks.STONE);
        p.setItemInHand(MAIN_HAND,new ItemStack(b));var hit=new BlockHitResult(pos.getCenter().add(0,-.5,0),Direction.UP,pos.below(),false);var ctx=new BlockPlaceContext(p,MAIN_HAND,p.getMainHandItem(),hit);
        h.assertTrue(b.getStateForPlacement(ctx)==null && !((BlockItem)b.asItem()).place(ctx).consumesAction() && p.getMainHandItem().getCount()==1,"unsupported bench consumed");h.succeed();
    }
    @GameTest(template="empty") public static void idleFurnitureDoesNotTick(GameTestHelper h) {
        for(var entry:Seating.ALL){var b=entry.get();var s=b.defaultBlockState();h.assertTrue(!s.hasBlockEntity() && !s.isRandomlyTicking() && s.getPistonPushReaction()==PushReaction.BLOCK,"empty seats have work");}
        var b=DisplayTable.PEACH.get();h.assertTrue(b.getTicker(h.getLevel(),b.defaultBlockState(),DisplayTable.CONTENTS.get())==null && b.defaultBlockState().getPistonPushReaction()==PushReaction.BLOCK,"table ticking or pushable");h.succeed();
    }
}
