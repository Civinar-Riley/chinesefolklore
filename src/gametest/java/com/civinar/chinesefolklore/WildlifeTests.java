package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import static com.civinar.chinesefolklore.Wildlife.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class WildlifeTests {
    static Item item(String name) { return BuiltInRegistries.ITEM.getOptional(id(name)).orElseThrow(); }
    static ServerPlayer join(GameTestHelper h, String role) {
        return KingPartyTests.connect(h, new GameProfile(UUID.randomUUID(), role), 1);
    }
    static Deer stag(GameTestHelper h, boolean male) {
        var deer = h.spawn(DEER.get(), P);
        var data = deer.saveWithoutId(new CompoundTag());
        data.putBoolean("Stag", male);
        deer.load(data);
        return deer;
    }
    @GameTest(template="empty") public static void attributesAndEggs(GameTestHelper h) {
        var deer=h.spawn(DEER.get(),P); var croc=h.spawn(CROC.get(),P.east()); var dog=h.spawn(Fuzhou.DOG.get(),P.west());
        h.assertTrue(deer.getHealth()==12 && croc.getHealth()==30 && croc.getArmorValue()==2 && dog.getHealth()==20,"animal stats");
        h.assertTrue(dog.getAttributeValue(Attributes.FOLLOW_RANGE)==12 && dog.getAttributeValue(Attributes.ATTACK_DAMAGE)==3
                && croc.getAttributeValue(Attributes.ATTACK_DAMAGE)==5 && croc.canBreatheUnderwater(),"attack and breathing");
        for (var type : List.of(DEER.get(),CROC.get(),Fuzhou.DOG.get(),Fuzhou.QING.get(),Taoist.YOUNG.get(),Taoist.ELDER.get(),
                WanderingGhost.TYPE.get(), PaperDoll.TYPE.get())) h.assertTrue(SpawnEggItem.byId(type)!=null,"egg "+type);
        h.assertTrue(SpawnEggItem.byId(CorpseKing.TYPE.get())==null,"king egg");
        h.succeed();
    }
    @GameTest(template="empty") public static void habitat(GameTestHelper h) {
        var biomes=h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var species=List.of(Fuzhou.DOG.get(),DEER.get(),CROC.get());
        int[] found=new int[3];
        for (var biome : biomes.entrySet()) {
            if (!biome.getKey().location().getNamespace().equals("minecraft")) continue;
            for (var group : biome.getValue().getMobSettings().getMobs(MobCategory.CREATURE).unwrap()) {
                int i=species.indexOf(group.type);
                if (i<0) continue;
                found[i]++;
                h.assertTrue(group.getWeight().asInt()==new int[]{8,10,6}[i] && group.minCount==(i==1?2:1)
                        && group.maxCount==(i==1?4:2),"spawn group "+group);
                if (i==2) h.assertTrue(List.of(Biomes.RIVER,Biomes.SWAMP,Biomes.MANGROVE_SWAMP).contains(biome.getKey()),"dry habitat");
            }
        }
        h.assertTrue(Arrays.equals(found,new int[]{6,6,3}),"biome counts "+Arrays.toString(found));
        h.succeed();
    }
    @GameTest(template="empty") public static void bankAndSurface(GameTestHelper h) {
        var w=h.getLevel(); var site=h.absolutePos(P);
        h.setBlock(P.below(), Blocks.GRASS_BLOCK);
        h.assertFalse(Crocodile.spawn(CROC.get(),w,MobSpawnType.NATURAL,site,w.random),"dry spawn");
        h.setBlock(P.below().east(),Blocks.WATER);
        h.assertTrue(Crocodile.spawn(CROC.get(),w,MobSpawnType.NATURAL,site,w.random),"river bank");
        h.setBlock(P, Blocks.WATER);
        h.assertTrue(Crocodile.spawn(CROC.get(),w,MobSpawnType.NATURAL,site,w.random),"surface");
        h.setBlock(P.above(), Blocks.WATER);
        h.assertFalse(Crocodile.spawn(CROC.get(),w,MobSpawnType.NATURAL,site,w.random),"submerged");
        h.succeed();
    }
    @GameTest(template="empty",batch="wild_guard") public static void threeCommands(GameTestHelper h) {
        var dog=h.spawn(Fuzhou.DOG.get(),P); var p=join(h,"KeepHome"); var q=join(h,"Visitor");
        try {
            dog.tame(p); dog.setOrderedToSit(false);
            dog.mobInteract(p, MAIN_HAND);
            h.assertTrue(dog.isOrderedToSit() && !dog.guarding(),"sit");
            dog.mobInteract(p, MAIN_HAND);
            h.assertFalse(dog.isOrderedToSit() || dog.guarding(),"follow");
            q.setShiftKeyDown(true); dog.mobInteract(q,MAIN_HAND);
            h.assertFalse(dog.guarding(),"stranger");
            p.setShiftKeyDown(true); dog.mobInteract(p,MAIN_HAND);
            var post=dog.blockPosition();
            h.assertTrue(dog.guarding() && dog.getRestrictCenter().equals(post) && dog.getRestrictRadius()==16,"guard");
            var save=dog.saveWithoutId(new CompoundTag()); dog.load(save);
            p.setPos(dog.position().add(35,0,0));
            h.assertTrue(dog.guarding() && !dog.shouldTryTeleportToOwner(),"lost post after reload");
            var z=h.spawn(EntityType.HUSK,P.east());
            dog.setPos(post.east(10).getCenter()); z.setPos(post.east(17).getCenter());
            h.assertFalse(dog.canAttack(z),"chased outside post");
            z.setPos(post.east(16).getCenter()); h.assertTrue(dog.canAttack(z),"ignored edge");
            dog.setPos(post.east(16).getCenter());z.setPos(post.east(15).getCenter());
            h.assertTrue(dog.isWithinRestriction() && dog.canAttack(z),"guard at boundary");
            dog.setPos(post.east(17).getCenter());h.assertFalse(dog.isWithinRestriction() || dog.canAttack(z),"outside guard radius");
            dog.mobInteract(p,MAIN_HAND);
            h.assertTrue(!dog.guarding() && !dog.isOrderedToSit() && dog.shouldTryTeleportToOwner(),"release");
        } finally { KingPartyTests.leave(q,p); }
        h.succeed();
    }
    @GameTest(template="empty",batch="wild_guard_food") public static void feedingAndCollar(GameTestHelper h) {
        var p=join(h,"DogOwner");
        try {
            var dog=h.spawn(Fuzhou.DOG.get(),P);var other=h.spawn(Fuzhou.DOG.get(),P.east());
            for (var animal : List.of(dog,other)) { animal.tame(p); animal.setOrderedToSit(false); animal.setInSittingPose(false); }
            dog.setHealth(12); p.setItemInHand(MAIN_HAND,new ItemStack(item("venison")));
            dog.mobInteract(p,MAIN_HAND); h.assertTrue(dog.getHealth()==16 && p.getMainHandItem().isEmpty(),"feed");
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.BLUE_DYE)); dog.mobInteract(p,MAIN_HAND);
            h.assertTrue(dog.getCollarColor()==DyeColor.BLUE,"collar");
            dog.setHealth(20); p.setItemInHand(MAIN_HAND,new ItemStack(item("cooked_crocodile"),2));
            dog.mobInteract(p,MAIN_HAND); other.mobInteract(p,MAIN_HAND);
            var pup=dog.getBreedOffspring(h.getLevel(),other);
            h.assertTrue(dog.canMate(other) && p.getMainHandItem().isEmpty() && pup.isOwnedBy(p),"breeding");
        } finally { KingPartyTests.leave(p); }
        h.succeed();
    }
    @GameTest(template="empty") public static void hiddenWarning(GameTestHelper h) {
        var dog=h.spawn(Fuzhou.DOG.get(),P);var doll=h.spawn(PaperDoll.TYPE.get(),P.north());
        h.assertTrue(dog.detectsSpirit(),"hidden doll");
        doll.setPos(dog.position().add(12.01,0,0)); h.assertFalse(dog.detectsSpirit(),"too far");
        doll.setPos(dog.position().add(12,0,0)); h.assertTrue(dog.detectsSpirit(),"at boundary");
        h.succeed();
    }
    @GameTest(template="empty") public static void crossOwnerProtection(GameTestHelper h) {
        var dog=h.spawn(Fuzhou.DOG.get(),P); var tao=h.spawn(Taoist.YOUNG.get(),P.east());
        var p=player(h); var q=player(h); dog.tame(p); dog.setOrderedToSit(false);
        var z=h.spawn(EntityType.HUSK,P.north()); dog.setTarget(z); tao.setTarget(z);
        Sealing.bind(z,q); p.setLastHurtMob(z);
        h.assertFalse(dog.doHurtTarget(z) || tao.doHurtTarget(z),"seal during attack");
        var escort=new Escort(); h.assertTrue(escort.add(q,z,h.getLevel().getGameTime()),"recruit");
        for (var ally : List.<Mob>of(dog,tao)) {
            ally.setTarget(null);ally.setTarget(z);
            h.assertFalse(ally.canAttack(z) || ally.getTarget()!=null || ally.doHurtTarget(z),"foreign party");
        }
        var villager=h.spawn(EntityType.ZOMBIE_VILLAGER,P.south());
        var saved=villager.saveWithoutId(new CompoundTag());saved.putInt("ConversionTime",600);villager.load(saved);
        h.assertFalse(dog.canAttack(villager) || tao.canAttack(villager) || dog.doHurtTarget(villager),"conversion");
        h.succeed();
    }
    @GameTest(template="empty") public static void deerFoodAndSex(GameTestHelper h) {
        var doe=stag(h,false);var buck=stag(h,true);
        h.assertTrue(buck.isStag() && buck.hasVelvet() && !doe.hasVelvet() && !doe.isStag(),"sex sync");
        h.assertTrue(buck.isFood(new ItemStack(Items.WHEAT)) && doe.isFood(new ItemStack(Items.CARROT))
                && !doe.isFood(new ItemStack(Items.BEETROOT)) && buck.getBreedOffspring(h.getLevel(),doe)!=null,"deer breeding");
        buck.setBaby(true); var shears=new ItemStack(Items.SHEARS);
        h.assertFalse(buck.isShearable(null,shears,h.getLevel(),P) || doe.isShearable(null,shears,h.getLevel(),P),"invalid velvet");
        h.succeed();
    }
    @GameTest(template="empty") public static void shearAndKill(GameTestHelper h) {
        var buck=stag(h,true); var p=player(h); var w=h.getLevel();var shears=new ItemStack(Items.SHEARS);
        p.setItemInHand(MAIN_HAND,shears);
        h.assertTrue(Items.SHEARS.interactLivingEntity(shears,p,buck,MAIN_HAND).consumesAction(),"shears");
        h.assertFalse(Items.SHEARS.interactLivingEntity(shears,p,buck,MAIN_HAND).consumesAction(),"second clipping");
        h.assertTrue(!buck.hasVelvet() && shears.getDamageValue()==1 && !buck.saveWithoutId(new CompoundTag()).getBoolean("HasVelvet"),"clipped state");
        buck.hurt(w.damageSources().playerAttack(p),100);
        var drops=w.getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(2));
        h.assertTrue(count(drops,VELVET.get())==1 && count(drops,item("venison"))>=1 && count(drops,item("deer_hide"))>=1,"harvest and loot");
        h.succeed();
    }
    private static int count(List<ItemEntity> drops, Item item) {
        return drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }
    @GameTest(template="empty",batch="velvet_regrowth",timeoutTicks=72100) public static void velvetClock(GameTestHelper h) {
        var w=h.getLevel();var buck=stag(h,true);buck.setNoAi(true);buck.setNoGravity(true);
        var tool=new ItemStack(Items.SHEARS); var p=player(h);
        long start=w.getGameTime();
        h.assertTrue(buck.onSheared(p,tool,w,buck.blockPosition()).size()==1 && !buck.hasVelvet(),"initial clip");
        var tag=buck.saveWithoutId(new CompoundTag());
        h.assertTrue(tag.getLong("VelvetRegrowth")==start+72000,"deadline");
        h.runAfterDelay(24000,()->{buck.load(tag); h.assertFalse(buck.hasVelvet(),"reload");});
        h.runAfterDelay(48000,()->h.assertFalse(buck.isShearable(p,tool,w,buck.blockPosition()),"day two"));
        h.runAfterDelay(71999,()->h.assertFalse(buck.hasVelvet(),"one tick early"));
        h.runAfterDelay(72001,()->{
            h.assertTrue(buck.hasVelvet() && buck.onSheared(p,tool,w,buck.blockPosition()).size()==1,"second harvest");
            h.succeed();
        });
    }
    @GameTest(template="empty") public static void deerBlood(GameTestHelper h) {
        var p=player(h);var deer=stag(h,false);p.setItemInHand(MAIN_HAND,new ItemStack(Items.GLASS_BOTTLE,2));
        deer.setBaby(true);h.assertFalse(BloodCollection.collect(p,MAIN_HAND,deer),"fawn");
        deer.setBaby(false);deer.setHealth(6);h.assertFalse(BloodCollection.collect(p,MAIN_HAND,deer),"health");
        deer.setHealth(12);long tick=h.getLevel().getGameTime();
        h.assertTrue(BloodCollection.collect(p,MAIN_HAND,deer) && deer.getHealth()==10 && deer.getTarget()==null
                && deer.getPersistentData().getLong(BloodCollection.NEXT)==tick+600,"deer collection");
        deer.load(deer.saveWithoutId(new CompoundTag()));
        h.assertFalse(BloodCollection.collect(p,MAIN_HAND,deer),"reloaded cooldown");
        h.assertTrue(p.getInventory().countItem(BLOOD.get())==1 && p.getMainHandItem().getCount()==1 && new ItemStack(BLOOD.get()).getMaxStackSize()==64,"bottle accounting");
        h.succeed();
    }
    @GameTest(template="empty") public static void tonicAndInk(GameTestHelper h) {
        var w=h.getLevel();
        for (var list:List.of(List.of(CINNABAR.get(),CINNABAR.get(),Items.CHARCOAL,BLOOD.get()),
                List.of(RICE.get(),VELVET.get(),Items.BOWL,BLOOD.get()))) {
            var grid=CraftingInput.of(2,2,list.stream().map(ItemStack::new).toList());
            var recipe=w.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,w).orElseThrow().value();
            var out=recipe.assemble(grid,w.registryAccess()); var rest=recipe.getRemainingItems(grid);
            h.assertTrue(rest.stream().filter(s->!s.isEmpty()).count()==1 && rest.get(3).is(Items.GLASS_BOTTLE),"craft bottle only");
            h.assertTrue(list.contains(Items.BOWL)?out.is(SOUP.get()) && out.getCount()==1:out.is(Fuzhou.INK.get()) && out.getCount()==2,"output");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void tonicStages(GameTestHelper h) {
        var p=player(h);var w=h.getLevel();
        for(int i=0;i<3;i++) CorpsePoison.infect(p);
        String timer=ID+".poisonEnd";long end=w.getGameTime()+347;p.getPersistentData().putLong(timer,end);
        var soup=new ItemStack(SOUP.get(),3);
        h.assertTrue(soup.getMaxStackSize()==16,"soup stack");
        for (int i=1;i>=0;i--) {
            var rest=soup.finishUsingItem(w,p);
            h.assertTrue(rest==soup && p.getEffect(CorpsePoison.POISON).getAmplifier()==i && p.getPersistentData().getLong(timer)==end,"disease timer");
        }
        h.assertTrue(soup.finishUsingItem(w,p).is(Items.BOWL) && p.getInventory().countItem(Items.BOWL)==2 && !p.hasEffect(CorpsePoison.POISON),"final bowl or stage");
        h.assertTrue(p.getEffect(MobEffects.REGENERATION).getAmplifier()==1 && p.getEffect(MobEffects.REGENERATION).getDuration()==200
                && p.getEffect(MobEffects.ABSORPTION).getDuration()==1200,"soup benefits");h.succeed();
    }
    @GameTest(template="empty") public static void kitchen(GameTestHelper h) {
        String wheat="minecraft:wheat",rice="glutinous_rice",sugar="minecraft:sugar",berry="minecraft:sweet_berries";
        for (String meat:List.of("minecraft:porkchop","minecraft:chicken","minecraft:beef","venison")) {
            var bao=craft(h,3,meat,wheat,wheat);var dum=craft(h,2,wheat,meat,wheat,"minecraft:carrot");
            h.assertTrue(bao.is(item("baozi")) && bao.getCount()==3 && dum.is(Economy.DUMPLING.get()) && dum.getCount()==4,"meat "+meat);
        }
        var balls=craft(h,2,"minecraft:bowl",rice,rice,sugar);var cake=craft(h,2,sugar,rice,rice,rice);
        var skewer=craft(h,3,berry,berry,berry,sugar,"minecraft:stick","");
        h.assertTrue(balls.is(item("tangyuan")) && balls.getCount()==1 && balls.finishUsingItem(h.getLevel(),player(h)).is(Items.BOWL),"tangyuan");
        h.assertTrue(cake.is(item("nian_gao")) && cake.getCount()==2 && skewer.is(item("tanghulu")) && skewer.getCount()==2,"sweets");
        for(String hide : List.of("deer_hide","crocodile_hide")) {
            var leather=craft(h,1,hide);h.assertTrue(leather.is(Items.LEATHER) && leather.getCount()==2,"hide conversion");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void cooking(GameTestHelper h) {
        var w=h.getLevel();
        for (String raw:List.of("venison","raw_crocodile")) {
            var in=new SingleRecipeInput(new ItemStack(item(raw)));
            var expected=item(raw.equals("venison")?"cooked_venison":"cooked_crocodile");
            var rm=w.getRecipeManager();
            h.assertTrue(rm.getRecipeFor(RecipeType.SMELTING,in,w).orElseThrow().value().assemble(in,w.registryAccess()).is(expected),"smelt");
            h.assertTrue(rm.getRecipeFor(RecipeType.SMOKING,in,w).orElseThrow().value().assemble(in,w.registryAccess()).is(expected),"smoke");
            h.assertTrue(rm.getRecipeFor(RecipeType.CAMPFIRE_COOKING,in,w).orElseThrow().value().assemble(in,w.registryAccess()).is(expected),"campfire");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void foodValues(GameTestHelper h) {
        String[] names={"sticky_rice_bowl","dumpling","mantou","baozi","tangyuan","nian_gao","tanghulu","cooked_venison","cooked_crocodile","venison","raw_crocodile","tonic_soup"};
        int[] hunger={5,6,5,7,5,6,4,8,6,2,2,10};double[] saturation={6,7.2,6,8.4,6,7.2,4.8,12.8,7.2,1.2,.8,12};
        var p=player(h);
        for(int i=0;i<names.length;i++) {
            var food=new ItemStack(item(names[i])).getFoodProperties(p);
            h.assertTrue(food.nutrition()==hunger[i] && Math.abs(food.saturation()-saturation[i])<.001,names[i]);
            if (i==10) h.assertTrue(food.effects().size()==1 && food.effects().getFirst().probability()==.3f
                    && food.effects().getFirst().effect().getEffect()==MobEffects.POISON && food.effects().getFirst().effect().getDuration()==160,"raw poison");
            if (i==8) h.assertTrue(food.effects().isEmpty(),"cooked poison");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void predator(GameTestHelper h) {
        var croc=h.spawn(CROC.get(),P);var deer=h.spawn(DEER.get(),P.east());var wild=h.spawn(Fuzhou.DOG.get(),P.west());
        h.assertFalse(croc.prey(wild) || croc.prey(h.spawn(EntityType.COW,P.south())),"non-prey");
        deer.setPos(croc.position().add(8,0,0)); h.assertTrue(croc.prey(deer),"land range");
        deer.setPos(croc.position().add(8.01,0,0));h.assertFalse(croc.prey(deer),"land range exceeded");
        deer.setPos(croc.position().add(2.51,0,0)); h.assertFalse(croc.doHurtTarget(deer),"bite beyond range");
        deer.setPos(croc.position().add(2.5,0,0)); h.assertTrue(croc.doHurtTarget(deer),"bite");
        h.assertTrue(Math.abs(croc.distanceTo(deer)-1.5)<.001 && deer.getHealth()==7,"normal damage and pull "+deer.getHealth()+" / "+croc.distanceTo(deer));
        deer.invulnerableTime=0;
        h.assertFalse(croc.doHurtTarget(deer),"instant repeat");
        var tag=croc.saveWithoutId(new CompoundTag());h.assertTrue(tag.getLong("NextBite")==h.getLevel().getGameTime()+40,"interval");
        croc.load(tag); h.assertFalse(croc.doHurtTarget(deer),"reload bypassed bite cooldown"); h.succeed();
    }
    @GameTest(template="empty") public static void shoreTimeout(GameTestHelper h) {
        var croc=h.spawn(CROC.get(),P);var deer=h.spawn(DEER.get(),P.east());var tag=croc.saveWithoutId(new CompoundTag());
        tag.putInt("Ashore",1200);croc.load(tag);h.assertTrue(croc.prey(deer),"at sixty seconds");
        croc.setTarget(deer);croc.customServerAiStep();
        h.assertTrue(croc.getTarget()==null && !croc.canAttack(deer) && croc.isAlive(),"ashore timeout");
        croc.setLastHurtByMob(deer);h.assertTrue(croc.canAttack(deer),"retaliation"); h.succeed();
    }
    @GameTest(template="empty") public static void swimmingRange(GameTestHelper h) {
        h.setBlock(P.below(),Blocks.STONE);h.setBlock(P,Blocks.WATER);
        var croc=h.spawn(CROC.get(),P); croc.setNoGravity(true);croc.setNoAi(true);
        var deer=h.spawn(DEER.get(),P.east());deer.setNoGravity(true);deer.setNoAi(true);
        h.runAfterDelay(3,()->{
            deer.setPos(croc.position().add(10,0,0)); h.assertTrue(croc.isInWater() && croc.prey(deer),"water boundary");
            deer.setPos(croc.position().add(10.01,0,0)); h.assertFalse(croc.prey(deer),"beyond water range");h.succeed();
        });
    }
    @GameTest(template="empty",batch="wild_pets") public static void protectionRadius(GameTestHelper h) {
        var owner=join(h,"ReedBank");var stranger=join(h,"Boatman");
        try {
            var pet=h.spawn(Fuzhou.DOG.get(),P);var other=h.spawn(EntityType.WOLF,P.west());var croc=h.spawn(CROC.get(),P.east());
            owner.setPos(croc.position().add(1,0,0));pet.tame(owner);other.tame(stranger);
            h.assertTrue(croc.prey(owner) && croc.prey(pet),"without gear");
            GarmentTests.wear(owner,Garments.CROCODILE,2);
            h.assertTrue(!croc.prey(owner) && croc.prey(pet),"two pieces");
            GarmentTests.wear(owner,Garments.CROCODILE,4);pet.setPos(owner.position().add(-8,0,0));
            h.assertTrue(!croc.prey(pet) && croc.prey(other),"only own pet");
            pet.setPos(owner.position().add(-8.01,0,0));h.assertTrue(croc.prey(pet),"outside eight");
            pet.setPos(owner.position());croc.setLastHurtByMob(pet);
            h.assertTrue(croc.canAttack(pet) && !croc.canAttack(owner),"pet initiated");
            croc.setLastHurtByMob(owner);h.assertTrue(croc.canAttack(owner) && !croc.canAttack(pet),"owner initiated");
        } finally { KingPartyTests.leave(stranger,owner); }
        h.succeed();
    }

    private static void habitatStrip(GameTestHelper h,int waterStarts) {
        for (int x=0;x<10;x++) for (int z=0;z<23;z++) {
            h.setBlock(new BlockPos(x,0,z),Blocks.STONE);
            h.setBlock(new BlockPos(x,1,z),z>=waterStarts ? Blocks.WATER : Blocks.GRASS_BLOCK);
        }
    }
    @GameTest(template="sightline",batch="croc_bank",timeoutTicks=230)
    public static void returnsToRiver(GameTestHelper h) {
        habitatStrip(h,10);
        var croc=h.spawn(CROC.get(),P);
        var save=croc.saveWithoutId(new CompoundTag());save.putInt("Ashore",1200);croc.load(save);
        var start=croc.position();
        h.succeedWhen(()->{
            h.assertTrue(croc.isInWater() && croc.position().distanceTo(start)>4,"crocodile did not return to river at "+croc.position().subtract(start)+" nav="+croc.getNavigation().isDone());
            h.assertTrue(croc.saveWithoutId(new CompoundTag()).getInt("Ashore")==0,"shore clock");
        });
    }
    private static void hunt(GameTestHelper h,boolean water) {
        habitatStrip(h,water?0:23);
        var croc=h.spawn(CROC.get(),water ? P.below() : P);
        var deer=h.spawn(DEER.get(),P.south(water?9:7));deer.setNoAi(true);deer.setNoGravity(true);
        var start=croc.position();var before=deer.position();
        croc.getRandom().setSeed(758);croc.setYRot(0);
        h.succeedWhen(()->{
            h.assertTrue(croc.getTarget()==deer && deer.getHealth()<12 && croc.position().distanceTo(start)>4,
                    "live pursuit "+croc.position()+" prey health "+deer.getHealth());
            h.assertTrue(before.distanceTo(deer.position())>.88,"bite did not pull");
        });
    }
    @GameTest(template="sightline",batch="croc_swim",timeoutTicks=220)
    public static void huntsByWater(GameTestHelper h) { hunt(h,true); }
    @GameTest(template="sightline",batch="croc_land",timeoutTicks=220)
    public static void huntsByLand(GameTestHelper h) { hunt(h,false); }
    @GameTest(template="sightline",batch="dog_patrol",timeoutTicks=230)
    public static void guardingInAction(GameTestHelper h) {
        habitatStrip(h,23);
        var keeper=join(h,"WatchKeeper");var dog=h.spawn(Fuzhou.DOG.get(),P);
        try {
            dog.tame(keeper);keeper.setShiftKeyDown(true);dog.mobInteract(keeper,MAIN_HAND);
            h.assertTrue(dog.guarding() && !dog.isOrderedToSit(),"guard command");
        } finally { KingPartyTests.leave(keeper); }
        dog.getRandom().setSeed(441);
        var zombie=h.spawn(EntityType.HUSK,P.south(11));zombie.setNoAi(true);
        h.succeedWhen(()->{
            h.assertTrue(dog.guarding() && dog.getTarget()==zombie && zombie.getHealth()<20,"watchdog did not intercept "+dog.position()+" target="+dog.getTarget()+" sitting="+dog.isInSittingPose()+" hp="+zombie.getHealth());
            Sealing.bind(zombie);
            h.assertFalse(dog.doHurtTarget(zombie),"watchdog bit through a seal");
        });
    }
    @GameTest(template="empty",batch="wild_drop_tables") public static void hideAndVelvet(GameTestHelper h) {
        var w=h.getLevel();var p=player(h);var buck=stag(h,true);var croc=h.spawn(CROC.get(),P.east());
        var blade=new ItemStack(Items.IRON_SWORD);p.setItemInHand(MAIN_HAND,blade);
        var looting=w.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.LOOTING);
        for(int variant=0;variant<5;variant++) {
            Mob target=variant==4?croc:buck;
            if (variant==1) blade.enchant(looting,3);
            if (variant==2) buck.onSheared(p,Items.SHEARS.getDefaultInstance(),w,buck.blockPosition());
            if (variant==3) target=stag(h,false);
            var table=w.getServer().reloadableRegistries().getLootTable(target.getLootTable());
            var params=new LootParams.Builder(w).withParameter(LootContextParams.THIS_ENTITY,target)
                    .withParameter(LootContextParams.ORIGIN,target.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE,w.damageSources().playerAttack(p))
                    .withParameter(LootContextParams.ATTACKING_ENTITY,p).withParameter(LootContextParams.DIRECT_ATTACKING_ENTITY,p)
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER,p).create(LootContextParamSets.ENTITY);
            Random random=new Random(9174);int bonus=0;
            Item hide=variant==4?HIDE.get():item("deer_hide"), meat=item(variant==4?"raw_crocodile":"venison");
            for (int roll=0;roll<1024;roll++) {
                int meatN=0,hideN=0,extra=0;
                for (var stack:table.getRandomItems(params,random.nextLong())) {
                    if(stack.is(hide)) hideN+=stack.getCount();
                    else if(stack.is(meat)) meatN+=stack.getCount();
                    else if(stack.is(variant==4?HEAD.get().asItem():VELVET.get())) extra+=stack.getCount();
                    else h.fail("unexpected loot "+stack);
                }
                h.assertTrue(meatN>=1 && meatN<=3 && hideN>=1 && hideN<=2 && extra<=1,"loot counts");bonus+=extra;
            }
            double chance=new double[]{.3,.6,0,0,.8}[variant];
            h.assertTrue(chance==0 ? bonus==0 : Math.abs(bonus/1024.0-chance)<.05,"variant "+variant+" count "+bonus);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void wallTrophy(GameTestHelper h) {
        for(var face:Direction.Plane.HORIZONTAL) {
            var wall=P.relative(face.getOpposite()); h.setBlock(wall,Blocks.STONE);
            var trophy=HEAD.get().defaultBlockState().setValue(CrocodileHead.FACE,face);h.setBlock(P,trophy);
            h.assertTrue(trophy.canSurvive(h.getLevel(),h.absolutePos(P)) && trophy.getPistonPushReaction()==PushReaction.DESTROY,"support "+face);
            h.setBlock(wall,Blocks.AIR);h.assertTrue(h.getBlockState(P).isAir(),"floating trophy");
        }
        var loot=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(2));
        h.assertTrue(count(loot,HEAD.get().asItem())==4,"exactly four heads");h.succeed();
    }
}
