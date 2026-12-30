package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.DoorWards.*;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import java.util.*;
import io.netty.buffer.Unpooled;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class DoorWardTests {
    static final BlockPos P=new BlockPos(4,2,4);
    static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    static BlockPos at(GameTestHelper h) {return h.absolutePos(P);}
    static BlockState door(GameTestHelper h) {return door(h,P,Blocks.OAK_DOOR,Direction.NORTH,DoorHingeSide.LEFT,true);}
    static BlockState door(GameTestHelper h,BlockPos p,Block b,Direction facing,DoorHingeSide hinge,boolean open) {
        var w=h.getLevel();var a=h.absolutePos(p);w.setBlock(a.below(),Blocks.STONE.defaultBlockState(),3);
        var s=b.defaultBlockState().setValue(DoorBlock.FACING,facing).setValue(DoorBlock.HINGE,hinge).setValue(DoorBlock.OPEN,open);
        w.setBlock(a,s,3);w.setBlock(a.above(),s.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),3);return s;
    }
    static Player player(GameTestHelper h) {var p=h.makeMockPlayer(GameType.SURVIVAL);p.setPos(at(h).getCenter().add(0,0,-2));p.setShiftKeyDown(true);return p;}
    static InteractionResult click(GameTestHelper h,Player p,BlockPos pos,ItemStack stack,Direction face) {
        p.setItemInHand(HAND,stack);var hit=new BlockHitResult(pos.getCenter(),face,pos,false);
        var event=new PlayerInteractEvent.RightClickBlock(p,HAND,pos,hit);NeoForge.EVENT_BUS.post(event);return event.getCancellationResult();
    }
    static InteractionResult attach(GameTestHelper h,ItemStack stack) {var p=player(h);return click(h,p,at(h),stack,normal(h.getLevel().getBlockState(at(h))));}
    static void god(GameTestHelper h) {door(h);h.assertTrue(attach(h,new ItemStack(QIN_ITEM.get())).consumesAction(),"attach god");}
    static void pair(GameTestHelper h) {god(h);door(h,P.east(),Blocks.OAK_DOOR,Direction.NORTH,DoorHingeSide.RIGHT,true);var p=player(h);var other=at(h).east();click(h,p,other,new ItemStack(YUCHI_ITEM.get()),normal(h.getLevel().getBlockState(other)));}
    static boolean blocked(GameTestHelper h,LivingEntity target) {var s=h.getLevel().getBlockState(at(h));return Block.isShapeFullBlock(s.getCollisionShape(h.getLevel(),at(h),CollisionContext.of(target)));}
    static List<ItemEntity> drops(GameTestHelper h) {return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(at(h)).inflate(3),e->art(e.getItem())!=NONE || e.getItem().is(HouseWard.PAPER.get()) || e.getItem().is(Rites.NAIL.get()));}
    static void clearDrops(GameTestHelper h) {drops(h).forEach(Entity::discard);}
    static void full(Player p) {for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));}
    static int count(Player p,Item item) {return p.getInventory().countItem(item);}

    @GameTest(template="empty") public static void recipeAndWrongIngredients(GameTestHelper h) {
        var result=craft(h,3,"minecraft:paper","minecraft:paper","minecraft:paper","minecraft:paper","minecraft:red_dye","minecraft:gold_nugget");
        h.assertTrue(result.is(SET.get()) && result.getCount()==1,"door god set recipe");
        var input=CraftingInput.of(3,2,List.of(new ItemStack(Items.PAPER),new ItemStack(Items.PAPER),new ItemStack(Items.PAPER),new ItemStack(Items.RED_DYE),new ItemStack(Items.GOLD_NUGGET),ItemStack.EMPTY));
        h.assertTrue(h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream().noneMatch(r->r.value().matches(input,h.getLevel())),"missing paper accepted");h.succeed();
    }
    @GameTest(template="empty") public static void kitGivesBothExactlyOnce(GameTestHelper h) {
        var p=player(h);p.setItemInHand(HAND,new ItemStack(SET.get()));h.assertTrue(unpack(p,HAND) && !unpack(p,HAND) && count(p,QIN_ITEM.get())==1 && count(p,YUCHI_ITEM.get())==1,"kit duplicates or missing painting");h.succeed();
    }
    @GameTest(template="empty") public static void fullKitStaysIntact(GameTestHelper h) {
        var p=player(h);full(p);p.setItemInHand(HAND,new ItemStack(SET.get(),2));
        h.assertFalse(unpack(p,HAND),"unpacked into full inventory");h.assertTrue(p.getMainHandItem().getCount()==2 && count(p,QIN_ITEM.get())==0 && count(p,YUCHI_ITEM.get())==0,"partial kit delivery");h.succeed();
    }
    @GameTest(template="empty") public static void oneFreedSlotAndConsumedKitSlotFitBoth(GameTestHelper h) {
        var p=player(h);full(p);p.setItemInHand(HAND,new ItemStack(SET.get()));p.getInventory().setItem(10,ItemStack.EMPTY);
        h.assertTrue(unpack(p,HAND) && count(p,QIN_ITEM.get())==1 && count(p,YUCHI_ITEM.get())==1,"consumed slot not reused");h.succeed();
    }
    @GameTest(template="empty") public static void stackedKitNeedsTwoSlotsOrMerge(GameTestHelper h) {
        var p=player(h);full(p);p.setItemInHand(HAND,new ItemStack(SET.get(),2));p.getInventory().setItem(10,ItemStack.EMPTY);
        h.assertFalse(unpack(p,HAND),"partial kit");p.getInventory().setItem(11,new ItemStack(QIN_ITEM.get(),63));
        h.assertTrue(unpack(p,HAND) && p.getMainHandItem().getCount()==1 && count(p,QIN_ITEM.get())==64 && count(p,YUCHI_ITEM.get())==1,"merge simulation");h.succeed();
    }
    @GameTest(template="empty") public static void offhandKitCannotBorrowHotbarSlot(GameTestHelper h) {
        var p=player(h);full(p);p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(SET.get()));p.getInventory().setItem(10,ItemStack.EMPTY);
        h.assertFalse(unpack(p,InteractionHand.OFF_HAND),"offhand partial delivery");p.getInventory().setItem(11,ItemStack.EMPTY);
        h.assertTrue(unpack(p,InteractionHand.OFF_HAND) && p.getOffhandItem().isEmpty(),"offhand kit failed");h.succeed();
    }
    @GameTest(template="empty") public static void realEventAttachesAcrossEveryFacingAndHinge(GameTestHelper h) {
        for(var f:Direction.Plane.HORIZONTAL)for(var hinge:DoorHingeSide.values())for(boolean open:List.of(false,true)) {
            h.getLevel().removeBlock(at(h),false);clearDrops(h);var s=door(h,P,Blocks.OAK_DOOR,f,hinge,open);var stack=new ItemStack(QIN_ITEM.get(),2);
            h.assertTrue(attach(h,stack).consumesAction() && stack.getCount()==1 && get(h.getLevel(),at(h)).art()==QIN,"real click did not attach");
            h.assertTrue(h.getLevel().getBlockState(at(h))==s && h.getLevel().getBlockEntity(at(h))==null,"replaced or ticked original door");
        }h.succeed();
    }
    @GameTest(template="empty") public static void drawingWardAndNailUseIndependentSlots(GameTestHelper h) {
        god(h);attach(h,new ItemStack(HouseWard.PAPER.get()));attach(h,new ItemStack(Rites.NAIL.get()));var e=get(h.getLevel(),at(h));
        h.assertTrue(e.art()==QIN && e.ward() && e.nailed(),"slots overwrote each other");h.succeed();
    }
    @GameTest(template="empty") public static void repeatAttachmentNeverConsumesOrReplaces(GameTestHelper h) {
        god(h);var stack=new ItemStack(YUCHI_ITEM.get(),3);h.assertFalse(attach(h,stack).consumesAction(),"replaced god");
        h.assertTrue(stack.getCount()==3 && get(h.getLevel(),at(h)).art()==QIN,"occupied mutation");
        attach(h,new ItemStack(HouseWard.PAPER.get()));var wards=new ItemStack(HouseWard.PAPER.get(),3);attach(h,wards);
        attach(h,new ItemStack(Rites.NAIL.get()));var nails=new ItemStack(Rites.NAIL.get(),3);attach(h,nails);
        h.assertTrue(wards.getCount()==3 && nails.getCount()==3,"repeated material charged");h.succeed();
    }
    @GameTest(template="empty") public static void fuVariantsSurviveOpenAndClose(GameTestHelper h) {
        door(h);for(var b:List.of(FuPaper.UPRIGHT.get(),FuPaper.INVERTED.get())) {
            attach(h,new ItemStack(b));var e=get(h.getLevel(),at(h));var w=h.getLevel();
            for(int i=0;i<4;i++) {var s=w.getBlockState(at(h));((DoorBlock)s.getBlock()).setOpen(null,w,s,at(h),!s.getValue(DoorBlock.OPEN));h.assertTrue(e.equals(get(w,at(h))),"toggle lost Fu");}
            var p=player(h);click(h,p,at(h).above(),ItemStack.EMPTY,normal(w.getBlockState(at(h))));h.assertTrue(count(p,b.asItem())==1,"wrong Fu returned");
        }h.succeed();
    }
    @GameTest(template="empty") public static void upperAndLowerClicksRetrieveOnePaperEach(GameTestHelper h) {
        god(h);attach(h,new ItemStack(HouseWard.PAPER.get()));var p=player(h);var face=normal(h.getLevel().getBlockState(at(h)));
        click(h,p,at(h).above(),ItemStack.EMPTY,face);h.assertTrue(count(p,QIN_ITEM.get())==1 && get(h.getLevel(),at(h)).ward(),"upper retrieval");
        click(h,p,at(h),ItemStack.EMPTY,face);h.assertTrue(count(p,HouseWard.PAPER.get())==1 && get(h.getLevel(),at(h))==null,"lower retrieval");h.succeed();
    }
    @GameTest(template="empty") public static void thinEdgeRejectsWithoutCost(GameTestHelper h) {
        var s=door(h);var p=player(h);var stack=new ItemStack(QIN_ITEM.get(),2);
        h.assertFalse(click(h,p,at(h),stack,normal(s).getClockWise()).consumesAction(),"edge attached");h.assertTrue(stack.getCount()==2 && get(h.getLevel(),at(h))==null,"edge mutation");h.succeed();
    }
    @GameTest(template="empty") public static void canceledAndDeniedEventsKeepDoorAndItem(GameTestHelper h) {
        var s=door(h);var p=player(h);p.setItemInHand(HAND,new ItemStack(QIN_ITEM.get(),2));var hit=new BlockHitResult(at(h).getCenter(),normal(s),at(h),false);
        var canceled=new PlayerInteractEvent.RightClickBlock(p,HAND,at(h),hit);canceled.setCanceled(true);NeoForge.EVENT_BUS.post(canceled);
        for(boolean block:List.of(true,false)) {var e=new PlayerInteractEvent.RightClickBlock(p,HAND,at(h),hit);if(block)e.setUseBlock(TriState.FALSE);else e.setUseItem(TriState.FALSE);NeoForge.EVENT_BUS.post(e);}
        h.assertTrue(p.getMainHandItem().getCount()==2 && get(h.getLevel(),at(h))==null && h.getLevel().getBlockState(at(h))==s,"permission refusal mutated state");h.succeed();
    }
    @GameTest(template="empty") public static void adventureAndSpectatorCannotAttach(GameTestHelper h) {
        var s=door(h);for(var mode:List.of(GameType.ADVENTURE,GameType.SPECTATOR)) {var p=h.makeMockPlayer(mode);mode.updatePlayerAbilities(p.getAbilities());p.setShiftKeyDown(true);var stack=new ItemStack(QIN_ITEM.get(),2);click(h,p,at(h),stack,normal(s));h.assertTrue(stack.getCount()==2 && get(h.getLevel(),at(h))==null,"restricted player attached");}h.succeed();
    }
    @GameTest(template="empty") public static void singleGodBlocksAllFiveZombiesAndPaperDoll(GameTestHelper h) {
        god(h);for(var type:List.of(EntityType.ZOMBIE,EntityType.HUSK,EntityType.DROWNED,EntityType.ZOMBIE_VILLAGER,Fuzhou.QING.get(),PaperDoll.TYPE.get())) {
            var mob=(LivingEntity)type.create(h.getLevel());h.assertTrue(blocked(h,mob),"single god missed "+type);
        }h.succeed();
    }
    @GameTest(template="empty") public static void singleGodDoesNotBlockGhostOrOrdinaryMobs(GameTestHelper h) {
        god(h);for(var type:List.of(WanderingGhost.TYPE.get(),EntityType.SKELETON,EntityType.CREEPER,EntityType.COW,CorpseKing.TYPE.get()))
            h.assertFalse(blocked(h,(LivingEntity)type.create(h.getLevel())),"unexpected barrier for "+type);h.assertFalse(blocked(h,player(h)),"player blocked");h.succeed();
    }
    @GameTest(template="empty") public static void complementaryPairBlocksGhostAcrossBothLeaves(GameTestHelper h) {
        pair(h);var ghost=WanderingGhost.TYPE.get().create(h.getLevel());h.assertTrue(blocked(h,ghost),"paired ghost barrier");
        var p=at(h).east();h.assertTrue(Block.isShapeFullBlock(h.getLevel().getBlockState(p).getCollisionShape(h.getLevel(),p,CollisionContext.of(ghost))),"other leaf barrier");h.succeed();
    }
    @GameTest(template="empty") public static void duplicatesAndNonMatchingDoorsDoNotFormPair(GameTestHelper h) {
        pair(h);var w=h.getLevel();var p=at(h).east();var e=get(w,p);changed(w,p,e.drawing(QIN,e.artBack()));
        var ghost=WanderingGhost.TYPE.get().create(w);h.assertFalse(blocked(h,ghost),"duplicate god pair");
        changed(w,p,e);var s=w.getBlockState(p);w.setBlock(p,s.setValue(DoorBlock.HINGE,DoorHingeSide.LEFT),3);h.assertFalse(blocked(h,ghost),"same hinge pair");
        w.setBlock(p,s.setValue(DoorBlock.FACING,Direction.SOUTH),3);h.assertFalse(blocked(h,ghost),"opposite facing pair");h.succeed();
    }
    @GameTest(template="empty") public static void oppositeFacesDoNotPair(GameTestHelper h) {
        pair(h);var w=h.getLevel();var p=at(h).east();var e=get(w,p);changed(w,p,e.drawing(YUCHI,!e.artBack()));
        h.assertFalse(blocked(h,WanderingGhost.TYPE.get().create(w)),"back-to-front pair");h.succeed();
    }
    @GameTest(template="empty") public static void sealedAndControlledTargetsPassImmediately(GameTestHelper h) {
        god(h);var w=h.getLevel();var z=EntityType.ZOMBIE.create(w);z.setPos(at(h).getCenter());
        h.assertTrue(blocked(h,z),"baseline");z.addEffect(new MobEffectInstance(Sealing.SEALED,200));h.assertFalse(blocked(h,z),"sealed blocked");
        z.removeEffect(Sealing.SEALED);h.assertTrue(blocked(h,z),"unseal did not restore barrier");
        Sealing.bind(z);h.assertTrue(new Escort().add(player(h),z,w.getGameTime()),"escort setup");h.assertFalse(blocked(h,z),"procession blocked");h.succeed();
    }
    @GameTest(template="empty") public static void curingVillagerAndCorpseKingAlwaysPass(GameTestHelper h) {
        pair(h);var v=EntityType.ZOMBIE_VILLAGER.create(h.getLevel());var n=new CompoundTag();n.putInt("ConversionTime",200);v.readAdditionalSaveData(n);
        h.assertTrue(v.isConverting() && !blocked(h,v) && !blocked(h,CorpseKing.TYPE.get().create(h.getLevel())),"cure or boss blocked");h.succeed();
    }
    @GameTest(template="empty") public static void movementActuallyStopsZombieAtOpenDoor(GameTestHelper h) {
        god(h);var z=EntityType.ZOMBIE.create(h.getLevel());z.setPos(at(h).getX()+.55,at(h).getY(),at(h).getZ()-.8);
        z.move(MoverType.SELF,new Vec3(0,0,2.6));h.assertTrue(z.getZ()<at(h).getZ(),"zombie crossed open protected door");
        z.addEffect(new MobEffectInstance(Sealing.SEALED,200));z.move(MoverType.SELF,new Vec3(0,0,2.6));h.assertTrue(z.getZ()>at(h).getZ()+1,"sealed zombie could not pass open leaf");h.succeed();
    }
    @GameTest(template="empty") public static void physicalGhostBarrierRequiresPair(GameTestHelper h) {
        pair(h);var g=WanderingGhost.TYPE.get().create(h.getLevel());g.setPos(at(h).getX()+.55,at(h).getY(),at(h).getZ()-.8);
        g.move(MoverType.SELF,new Vec3(0,0,2.6));h.assertTrue(g.getZ()<at(h).getZ(),"ghost crossed pair");
        h.getLevel().removeBlock(at(h).east(),false);g.move(MoverType.SELF,new Vec3(0,0,2.6));h.assertTrue(g.getZ()>at(h).getZ()+1,"ghost barrier survived loss of partner");h.succeed();
    }
    @GameTest(template="empty") public static void mountedWardHasSixBlockBoundaryAndExemptions(GameTestHelper h) {
        door(h);attach(h,new ItemStack(HouseWard.PAPER.get()));var w=h.getLevel();var z=EntityType.HUSK.create(w);
        z.setPos(at(h).getCenter().add(6.01,0,0));h.assertTrue(wardSource(w,z)==null,"outside ward radius");z.setPos(at(h).getCenter().add(6,0,0));
        h.assertTrue(at(h).equals(wardSource(w,z)),"ward boundary");z.addEffect(new MobEffectInstance(Sealing.SEALED,200));h.assertTrue(wardSource(w,z)==null,"sealed repelled");
        var skeleton=EntityType.SKELETON.create(w);skeleton.setPos(at(h).getCenter());h.assertTrue(wardSource(w,skeleton)==null,"skeleton repelled");h.succeed();
    }
    @GameTest(template="empty") public static void mountedWardFeedsExistingAvoidGoal(GameTestHelper h) {
        door(h);attach(h,new ItemStack(HouseWard.PAPER.get()));var z=h.spawn(EntityType.ZOMBIE,P.north(2));z.setNoAi(true);
        var avoid=z.goalSelector.getAvailableGoals().stream().map(g->g.getGoal()).filter(g->g instanceof IncenseAura.Avoid).findFirst().orElseThrow();
        h.assertTrue(avoid.canUse(),"door ward not discovered by goal");Sealing.bind(z);h.assertFalse(avoid.canContinueToUse(),"ward avoidance did not yield to seal");h.succeed();
    }
    @GameTest(template="empty") public static void reinforcementBlocksZombieDoorDestruction(GameTestHelper h) {
        door(h);attach(h,new ItemStack(Rites.NAIL.get()));var z=EntityType.ZOMBIE.create(h.getLevel());
        for(var p:List.of(at(h),at(h).above())) {var event=new LivingDestroyBlockEvent(z,p,h.getLevel().getBlockState(p));NeoForge.EVENT_BUS.post(event);h.assertTrue(event.isCanceled(),"reinforced half destroyed");}
        var boss=new LivingDestroyBlockEvent(CorpseKing.TYPE.get().create(h.getLevel()),at(h),h.getLevel().getBlockState(at(h)));NeoForge.EVENT_BUS.post(boss);h.assertFalse(boss.isCanceled(),"boss nail exception");h.succeed();
    }
    @GameTest(template="empty") public static void onlyWoodenDoorsAcceptNails(GameTestHelper h) {
        for(var b:List.of(Blocks.IRON_DOOR,Blocks.COPPER_DOOR)) {h.getLevel().removeBlock(at(h),false);door(h,P,b,Direction.NORTH,DoorHingeSide.LEFT,false);var nails=new ItemStack(Rites.NAIL.get(),2);h.assertFalse(attach(h,nails).consumesAction(),"metal door reinforced");h.assertTrue(nails.getCount()==2,"metal nail lost");}h.succeed();
    }
    @GameTest(template="empty") public static void breakEitherHalfDropsAttachmentsOnce(GameTestHelper h) {
        for(boolean upper:List.of(false,true)) {god(h);attach(h,new ItemStack(HouseWard.PAPER.get()));attach(h,new ItemStack(Rites.NAIL.get()));
            var w=h.getLevel();w.destroyBlock(upper?at(h).above():at(h),true);w.destroyBlock(upper?at(h):at(h).above(),true);var out=drops(h);
            h.assertTrue(out.size()==2 && out.stream().mapToInt(e->e.getItem().getCount()).sum()==2 && get(w,at(h))==null,"missing, duplicated or refunded nail");clearDrops(h);
        }h.succeed();
    }
    @GameTest(template="empty") public static void supportLossDropsPapersOnce(GameTestHelper h) {
        god(h);attach(h,new ItemStack(HouseWard.PAPER.get()));h.getLevel().removeBlock(at(h).below(),false);
        h.assertTrue(h.getLevel().getBlockState(at(h)).isAir() && h.getLevel().getBlockState(at(h).above()).isAir() && get(h.getLevel(),at(h))==null && drops(h).size()==2,"support loss lifecycle");h.succeed();
    }
    @GameTest(template="empty") public static void creativeRemovalDoesNotDropAttachedPaper(GameTestHelper h) {
        god(h);attach(h,new ItemStack(HouseWard.PAPER.get()));var w=h.getLevel();var p=h.makeMockPlayer(GameType.CREATIVE);var s=w.getBlockState(at(h).above());s.getBlock().playerWillDestroy(w,at(h).above(),s,p);w.removeBlock(at(h).above(),false);
        h.assertTrue(get(w,at(h))==null && drops(h).isEmpty(),"creative duplicate paper");h.succeed();
    }
    @GameTest(template="empty") public static void savedDataRetainsAllSlotsAndChunkIndex(GameTestHelper h) {
        god(h);attach(h,new ItemStack(HouseWard.PAPER.get()));attach(h,new ItemStack(Rites.NAIL.get()));var w=h.getLevel();
        var restored=Store.load(store(w).save(new CompoundTag(),w.registryAccess()),w.registryAccess());
        h.assertTrue(get(w,at(h)).equals(restored.get(at(h))) && restored.chunks.containsKey(ChunkPos.asLong(at(h))),"saved attachments lost");h.succeed();
    }
    @GameTest(template="empty") public static void chunkSyncCodecPreservesEntriesAndRemoval(GameTestHelper h) {
        god(h);var w=h.getLevel();long key=ChunkPos.asLong(at(h));var packet=new Sync(w.dimension().location(),key,store(w).chunk(key));var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),w.registryAccess());
        try {Sync.CODEC.encode(buf,packet);var copy=Sync.CODEC.decode(buf);h.assertTrue(copy.equals(packet),"chunk sync round trip");}finally{buf.release();}
        w.removeBlock(at(h),false);h.assertTrue(store(w).chunk(key).getList("Doors",10).stream().noneMatch(t->BlockPos.of(((CompoundTag)t).getLong("Pos")).equals(at(h))),"removal left ghost data");h.succeed();
    }
    @GameTest(template="empty") public static void redstoneAndManualOpeningKeepMaterials(GameTestHelper h) {
        god(h);attach(h,new ItemStack(HouseWard.PAPER.get()));attach(h,new ItemStack(Rites.NAIL.get()));var w=h.getLevel();var e=get(w,at(h));
        w.setBlock(at(h).west(),Blocks.REDSTONE_BLOCK.defaultBlockState(),3);h.assertTrue(w.getBlockState(at(h)).getValue(DoorBlock.OPEN),"redstone did not open");w.removeBlock(at(h).west(),false);
        h.assertFalse(w.getBlockState(at(h)).getValue(DoorBlock.OPEN),"redstone did not close");h.assertTrue(e.equals(get(w,at(h))) && drops(h).isEmpty(),"redstone duplicated or removed attachments");h.succeed();
    }
}
