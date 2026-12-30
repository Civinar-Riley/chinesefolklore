package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Firecrackers.*;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class FirecrackerTests {
    static final BlockPos P=new BlockPos(4,2,4);
    static Player player(GameTestHelper h) {var p=h.makeMockPlayer(GameType.SURVIVAL);p.setPos(h.absolutePos(P).getCenter());return p;}
    static BlockHitResult hit(GameTestHelper h,BlockPos pos) {return new BlockHitResult(h.absolutePos(pos).getCenter(),Direction.UP,h.absolutePos(pos),false);}
    static void output(GameTestHelper h,ItemStack s,Item item,int count) {h.assertTrue(s.is(item) && s.getCount()==count,"recipe output "+s);}
    static <T extends Mob> T target(GameTestHelper h,EntityType<T> type,Vec3 at) {
        var mob=h.spawn(type,P);mob.setNoAi(true);mob.setNoGravity(true);mob.moveTo(at.x,at.y,at.z,0,0);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);mob.setHealth(200);
        mob.getAttribute(Attributes.ARMOR).setBaseValue(0);mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        return mob;
    }
    static Vec3 at(GameTestHelper h) {return h.absolutePos(P).getBottomCenter().add(0,.15,0);}
    static void health(GameTestHelper h,LivingEntity e,float expected,String reason) {h.assertTrue(Math.abs(e.getHealth()-expected)<.01,reason+" health="+e.getHealth());}
    static Fuse place(GameTestHelper h,Firecrackers block) {h.setBlock(P.below(),Blocks.STONE);h.setBlock(P,block);return (Fuse)h.getBlockEntity(P);}
    static void noRecipe(GameTestHelper h,String... names) {
        var grid=Arrays.stream(names).map(n->n.isEmpty()?ItemStack.EMPTY:new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id(n)))).toList();
        var input=CraftingInput.of(3,3,grid);h.assertTrue(h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream().noneMatch(r->r.value().matches(input,h.getLevel())),"invalid firecracker recipe");
    }
    @GameTest(template="empty") public static void singleRecipe(GameTestHelper h) {
        output(h,craft(h,3,"minecraft:paper","minecraft:gunpowder","minecraft:paper","minecraft:gunpowder","minecraft:paper"),ITEM.get(),4);h.succeed();
    }
    @GameTest(template="empty") public static void ringRecipes(GameTestHelper h) {
        for(var pair:List.of(List.of("firecracker","small_firecrackers"),List.of("small_firecrackers","firecracker_string"))) {
            String a=pair.get(0);var expected=pair.get(1).equals("small_firecrackers")?SMALL_ITEM.get():STRING_ITEM.get();
            output(h,craft(h,3,a,a,a,a,"",a,a,a,a),expected,1);
            noRecipe(h,a,a,a,a,a,a,a,a,a);
            noRecipe(h,a,a,a,a,"",a,a,a,"");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void gongRecipe(GameTestHelper h) {
        output(h,craft(h,3,"minecraft:copper_ingot","minecraft:copper_ingot","minecraft:copper_ingot","minecraft:copper_ingot","minecraft:copper_ingot","minecraft:copper_ingot","minecraft:stick","red_cord"),Gong.BLOCK.get().asItem(),1);h.succeed();
    }
    @GameTest(template="empty") public static void floorPlacementOnly(GameTestHelper h) {
        var p=player(h);h.setBlock(P.below(),Blocks.STONE);
        for(var b:List.of(SINGLE.get(),SMALL.get(),STRING.get(),Gong.BLOCK.get())) {
            var ctx=new BlockPlaceContext(p,InteractionHand.MAIN_HAND,new ItemStack(b),hit(h,P.below()));var s=b.getStateForPlacement(ctx);
            h.assertTrue(s!=null && s.canSurvive(h.getLevel(),h.absolutePos(P)),"floor placement");
            var wall=new BlockHitResult(h.absolutePos(P).getCenter(),Direction.EAST,h.absolutePos(P.west()),false);
            h.assertTrue(b.getStateForPlacement(new BlockPlaceContext(p,InteractionHand.MAIN_HAND,new ItemStack(b),wall))==null,"wall placement");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void unlitRemovalDropsOnce(GameTestHelper h) {
        place(h,SMALL.get());h.setBlock(P.below(),Blocks.AIR);h.setBlock(P.below(),Blocks.STONE);h.setBlock(P.below(),Blocks.AIR);
        h.runAfterDelay(3,()->{int count=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(2),e->e.getItem().is(SMALL_ITEM.get())).stream().mapToInt(e->e.getItem().getCount()).sum();h.assertTrue(count==1 && h.getBlockState(P).isAir(),"support drop "+count);h.succeed();});
    }
    @GameTest(template="empty") public static void litRemovalGivesNoUnusedItem(GameTestHelper h) {
        place(h,STRING.get());ignite(h.getLevel(),h.absolutePos(P),null);h.getLevel().destroyBlock(h.absolutePos(P),true);
        h.runAfterDelay(3,()->{h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(2),e->e.getItem().is(STRING_ITEM.get())).isEmpty(),"lit string refunded");h.succeed();});
    }
    @GameTest(template="empty") public static void flintWearAndDuplicateIgnition(GameTestHelper h) {
        var p=player(h);var w=h.getLevel();place(h,SINGLE.get());var flint=new ItemStack(Items.FLINT_AND_STEEL);p.setItemInHand(InteractionHand.MAIN_HAND,flint);
        SINGLE.get().useItemOn(flint,h.getBlockState(P),w,h.absolutePos(P),p,InteractionHand.MAIN_HAND,hit(h,P));
        var f=(Fuse)h.getBlockEntity(P);long due=f.due;
        SINGLE.get().useItemOn(flint,h.getBlockState(P),w,h.absolutePos(P),p,InteractionHand.MAIN_HAND,hit(h,P));
        h.assertTrue(h.getBlockState(P).getValue(LIT) && f.due==due && flint.getDamageValue()==1 && p.getUUID().equals(f.owner),"duplicate ignition spent tool or reset fuse");h.succeed();
    }
    @GameTest(template="empty") public static void incenseRequiresActiveLifetime(GameTestHelper h) {
        var p=player(h);var w=h.getLevel();var incense=new ItemStack(IncenseItem.LIT.get());place(h,SINGLE.get());
        h.assertTrue(!igniter(incense,w),"uninitialized incense active");
        IncenseItem.LIT.get().inventoryTick(incense,w,p,0,true);var before=incense.copy();
        SINGLE.get().useItemOn(incense,h.getBlockState(P),w,h.absolutePos(P),p,InteractionHand.MAIN_HAND,hit(h,P));
        h.assertTrue(h.getBlockState(P).getValue(LIT) && ItemStack.isSameItemSameComponents(before,incense),"incense consumed or not lit");h.succeed();
    }
    @GameTest(template="empty") public static void rejectedInteractionSpendsNothing(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.ADVENTURE);p.getAbilities().mayBuild=false;var w=h.getLevel();place(h,SMALL.get());var flint=new ItemStack(Items.FLINT_AND_STEEL);
        var result=SMALL.get().useItemOn(flint,h.getBlockState(P),w,h.absolutePos(P),p,InteractionHand.MAIN_HAND,hit(h,P));
        h.assertTrue(result==ItemInteractionResult.FAIL && !h.getBlockState(P).getValue(LIT) && flint.getDamageValue()==0,"adventure ignition");h.succeed();
    }
    @GameTest(template="empty") public static void singleFiftyTickFuse(GameTestHelper h) {
        place(h,SINGLE.get());var cow=target(h,EntityType.COW,at(h));ignite(h.getLevel(),h.absolutePos(P),null);
        h.runAfterDelay(48,()->{health(h,cow,200,"early burst");h.assertTrue(h.getBlockState(P).is(SINGLE.get()),"early disappearance");});
        h.runAfterDelay(52,()->{health(h,cow,197,"single burst");h.assertTrue(h.getBlockState(P).isAir(),"single did not finish");h.succeed();});
    }
    @GameTest(template="empty",timeoutTicks=170) public static void smallFourSeparateBursts(GameTestHelper h) {
        place(h,SMALL.get());var cow=target(h,EntityType.COW,at(h));ignite(h.getLevel(),h.absolutePos(P),null);
        h.runAfterDelay(52,()->{health(h,cow,197,"first shot");h.assertTrue(((Fuse)h.getBlockEntity(P)).fired==1,"first shot count");});
        h.runAfterDelay(68,()->{health(h,cow,188,"four shots must bypass equal-damage immunity");h.assertTrue(h.getBlockState(P).isAir(),"bunch did not finish");h.succeed();});
    }
    @GameTest(template="empty",timeoutTicks=170) public static void stringSixteenSeparateBursts(GameTestHelper h) {
        place(h,STRING.get());var cow=target(h,EntityType.COW,at(h));ignite(h.getLevel(),h.absolutePos(P),null);
        h.runAfterDelay(123,()->{h.assertTrue(h.getBlockState(P).is(STRING.get()),"string ended before final shot");health(h,cow,155,"fifteen shots");});
        h.runAfterDelay(130,()->{health(h,cow,152,"sixteen shots");h.assertTrue(h.getBlockState(P).isAir(),"string did not finish");h.succeed();});
    }
    @GameTest(template="empty") public static void radiusAndZombieDamage(GameTestHelper h) {
        var origin=at(h);var inside=target(h,EntityType.COW,origin.add(2.99,0,0));var outside=target(h,EntityType.COW,origin.add(-3.01,0,0));
        var zombie=target(h,EntityType.HUSK,origin.add(0,0,1));blast(h.getLevel(),origin,null,null);
        health(h,inside,197,"inside radius");health(h,outside,200,"outside radius");health(h,zombie,194,"zombie damage");
        h.assertTrue(zombie.getEffect(Sealing.FEAR)!=null && zombie.getEffect(Sealing.FEAR).getDuration()==40,"fear duration");h.succeed();
    }
    @GameTest(template="empty") public static void protectsEveryPlayerAndPet(GameTestHelper h) {
        var p=player(h);var other=player(h);var dog=target(h,EntityType.WOLF,at(h));dog.setTame(true,true);
        var horse=target(h,EntityType.HORSE,at(h));horse.setTamed(true);
        h.assertTrue(protectedFrom(p,null) && protectedFrom(other,p) && protectedFrom(dog,null) && protectedFrom(horse,other),"friendly classification");
        blast(h.getLevel(),at(h),p,null);health(h,dog,40,"pet harmed");health(h,horse,200,"horse harmed");h.succeed();
    }
    @GameTest(template="empty") public static void protectsVillagersAndBothTaoists(GameTestHelper h) {
        for(var type:List.of(EntityType.VILLAGER,Taoist.YOUNG.get(),Taoist.ELDER.get())) {
            var mob=target(h,type,at(h));h.assertTrue(protectedFrom(mob,null),"friendly NPC classification");blast(h.getLevel(),at(h),null,null);health(h,mob,200,"friendly NPC harmed");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void protectsSealedProcessionAndCure(GameTestHelper h) {
        var p=player(h);var z=target(h,EntityType.HUSK,at(h));Sealing.bind(z);blast(h.getLevel(),at(h),null,null);health(h,z,200,"sealed target harmed");
        var ledger=new Escort();h.assertTrue(ledger.add(p,z,h.getLevel().getGameTime()),"procession setup");blast(h.getLevel(),at(h),null,null);health(h,z,200,"controlled target harmed");
        var v=target(h,EntityType.ZOMBIE_VILLAGER,at(h));var n=v.saveWithoutId(new CompoundTag());n.putInt("ConversionTime",600);v.load(n);
        h.assertTrue(v.isConverting(),"cure setup");blast(h.getLevel(),at(h),null,null);health(h,v,200,"curing target harmed");h.succeed();
    }
    @GameTest(template="empty") public static void friendlyFireSettingIsExplicit(GameTestHelper h) {
        var dog=target(h,EntityType.WOLF,at(h));dog.setTame(true,true);boolean before=FRIENDLY_FIRE.get();
        try {FRIENDLY_FIRE.set(true);h.assertTrue(!protectedFrom(dog,null),"config did not enable pet damage");blast(h.getLevel(),at(h),null,null);health(h,dog,37,"opt-in damage");}
        finally {FRIENDLY_FIRE.set(before);}
        h.succeed();
    }
    @GameTest(template="empty") public static void noBlockDamageOrFire(GameTestHelper h) {
        for(var pos:List.of(P.below(),P.north(),P.south(),P.east(),P.west(),P.above()))h.setBlock(pos,Blocks.OAK_PLANKS);
        for(int i=0;i<16;i++)blast(h.getLevel(),at(h),null,null);
        for(var pos:List.of(P.below(),P.north(),P.south(),P.east(),P.west(),P.above()))h.assertTrue(h.getBlockState(pos).is(Blocks.OAK_PLANKS),"damaged wood");
        h.assertTrue(h.getBlockState(P).isAir(),"created fire");h.succeed();
    }
    @GameTest(template="empty") public static void adjacentChainIgnition(GameTestHelper h) {
        place(h,SINGLE.get());h.setBlock(P.east().below(),Blocks.STONE);h.setBlock(P.east(),SMALL.get());var owner=UUID.randomUUID();ignite(h.getLevel(),h.absolutePos(P),owner);
        h.runAfterDelay(3,()->{h.assertTrue(h.getBlockState(P.east()).getValue(LIT) && owner.equals(((Fuse)h.getBlockEntity(P.east())).owner),"chain owner or ignition");h.succeed();});
    }
    @GameTest(template="empty") public static void adjacentBurningIncenseIgnites(GameTestHelper h) {
        h.setBlock(P.below(),Blocks.STONE);h.setBlock(P.east(),INCENSE.get());var incense=(IncenseEntity)h.getBlockEntity(P.east());h.assertTrue(incense.ignite(h.getLevel()),"incense ignition");h.setBlock(P,SINGLE.get());
        h.runAfterDelay(3,()->{h.assertTrue(h.getBlockState(P).getValue(LIT),"incense failed to ignite neighbor");h.succeed();});
    }
    @GameTest(template="empty") public static void savedFuseRetainsShotsAndOwner(GameTestHelper h) {
        var f=place(h,STRING.get());var owner=UUID.randomUUID();ignite(h.getLevel(),h.absolutePos(P),owner);f.fired=7;f.due=h.getLevel().getGameTime()+3;
        var n=f.saveWithFullMetadata(h.getLevel().registryAccess());var copy=new Fuse(f.getBlockPos(),f.getBlockState());copy.loadWithComponents(n,h.getLevel().registryAccess());
        h.assertTrue(copy.fired==7 && copy.due==f.due && owner.equals(copy.owner),"saved progress");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=170) public static void reloadedFuseOnlyFinishesRemainingShots(GameTestHelper h) {
        place(h,STRING.get());ignite(h.getLevel(),h.absolutePos(P),null);var cow=target(h,EntityType.COW,at(h));
        h.runAfterDelay(118,()->{
            var f=(Fuse)h.getBlockEntity(P);h.assertTrue(f.fired==14,"reload timing");health(h,cow,158,"first fourteen shots");
            var n=f.saveWithFullMetadata(h.getLevel().registryAccess());var state=f.getBlockState();
            h.getLevel().removeBlockEntity(h.absolutePos(P));var copy=new Fuse(h.absolutePos(P),state);copy.loadWithComponents(n,h.getLevel().registryAccess());h.getLevel().setBlockEntity(copy);copy.onLoad();
        });
        h.runAfterDelay(132,()->{health(h,cow,152,"saved fuse replayed finished shots");h.assertTrue(h.getBlockState(P).isAir(),"remaining shots incomplete");h.succeed();});
    }
    @GameTest(template="empty") public static void throwAndToolConsumption(GameTestHelper h) {
        var p=player(h);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ITEM.get(),2));p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.FLINT_AND_STEEL));
        var result=ITEM.get().use(h.getLevel(),p,InteractionHand.MAIN_HAND);var flights=h.getLevel().getEntitiesOfClass(FirecrackerFlight.class,new AABB(h.absolutePos(P)).inflate(3));
        h.assertTrue(result.getResult().consumesAction() && p.getMainHandItem().getCount()==1 && p.getOffhandItem().getDamageValue()==1 && flights.size()==1 && flights.get(0).owner.equals(p.getUUID()),"throw transaction");h.succeed();
    }
    @GameTest(template="empty") public static void bunchAndStringCannotBeThrown(GameTestHelper h) {
        var p=player(h);p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.FLINT_AND_STEEL));
        for(var item:List.of(SMALL_ITEM.get(),STRING_ITEM.get())) {p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item,2));h.assertTrue(item.use(h.getLevel(),p,InteractionHand.MAIN_HAND).getResult()==InteractionResult.PASS && p.getMainHandItem().getCount()==2,"large firecracker thrown");}
        h.assertTrue(p.getOffhandItem().getDamageValue()==0,"tool spent");h.succeed();
    }
    @GameTest(template="empty") public static void groundedFlightStillWaitsFiftyTicks(GameTestHelper h) {
        h.setBlock(P.below(),Blocks.STONE);var f=new FirecrackerFlight(FLIGHT.get(),h.getLevel());f.setPos(at(h));h.getLevel().addFreshEntity(f);
        h.runAfterDelay(45,()->h.assertTrue(f.isAlive() && f.onGround(),"impact detonated or no landing"));
        h.runAfterDelay(53,()->{h.assertTrue(f.isRemoved(),"fuse did not detonate");h.succeed();});
    }
    @GameTest(template="empty") public static void flightSaveDoesNotResetFuse(GameTestHelper h) {
        var f=new FirecrackerFlight(FLIGHT.get(),h.getLevel());f.remaining=13;f.owner=UUID.randomUUID();var copy=new FirecrackerFlight(FLIGHT.get(),h.getLevel());copy.load(f.saveWithoutId(new CompoundTag()));
        h.assertTrue(copy.remaining==13 && f.owner.equals(copy.owner),"flight reload reset");h.succeed();
    }
    @GameTest(template="empty") public static void gongStrikeAndReset(GameTestHelper h) {
        var p=player(h);h.setBlock(P.below(),Blocks.STONE);h.setBlock(P,Gong.BLOCK.get());
        h.assertTrue(Gong.ring(h.getLevel(),h.absolutePos(P),p,hit(h,P)) && h.getBlockState(P).getValue(Gong.RINGING),"gong did not ring");
        var stick=new ItemStack(Items.STICK,2);Gong.BLOCK.get().useItemOn(stick,h.getBlockState(P),h.getLevel(),h.absolutePos(P),p,InteractionHand.MAIN_HAND,hit(h,P));h.assertTrue(stick.getCount()==2,"beater consumed");
        h.runAfterDelay(13,()->{h.assertTrue(!h.getBlockState(P).getValue(Gong.RINGING) && !h.getBlockState(P).hasBlockEntity(),"gong kept ticking");h.succeed();});
    }
    @GameTest(template="empty") public static void gongAndCrackersStayIdle(GameTestHelper h) {
        var w=h.getLevel();
        for(var b:List.of(SINGLE.get(),SMALL.get(),STRING.get())) {place(h,b);var s=h.getBlockState(P);h.assertTrue(b.getTicker(w,s,TYPE.get())==null && !s.isRandomlyTicking(),"idle ticker");}
        h.setBlock(P,Gong.BLOCK.get());var p=h.makeMockPlayer(GameType.SPECTATOR);h.assertTrue(!Gong.ring(w,h.absolutePos(P),p,hit(h,P)) && !h.getBlockState(P).getValue(Gong.RINGING),"spectator rang gong");h.succeed();
    }
}
