package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import static com.civinar.chinesefolklore.RitualWeapons.*;
import static net.minecraft.world.InteractionHand.*;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class RitualWeaponTests {
    private static ItemStack consecrated(Item item) {
        var s=new ItemStack(item); s.set(Rites.BLESSED.get(),true); return s;
    }
    private static Offerings right(GameTestHelper h) {
        return (Offerings)h.getLevel().getBlockEntity(h.absolutePos(P.east()));
    }
    @GameTest(template="empty") public static void recipes(GameTestHelper h) {
        String c="copper_coin",s="minecraft:stick",p="peach_planks",g="minecraft:glass_pane",i="minecraft:copper_ingot";
        var wood=craft(h,3,"",p,"","",p,"","",s,"red_cord");
        var coins=craft(h,3,c,c,c,c,c,c,"",s,"");
        var mirror=craft(h,3,i,g,i,g,p,g,i,g,i);
        var thread=craft(h,2,"minecraft:gold_nugget","minecraft:string");
        h.assertTrue(wood.is(PEACH.get()) && coins.is(COINS.get()) && mirror.is(MIRROR.get()) && thread.is(GOLD_THREAD.get())
                && thread.getCount()==4 && !blessed(wood) && !blessed(coins) && !blessed(mirror),"recipes");
        h.assertTrue(wood.getMaxDamage()==250 && coins.getMaxDamage()==300 && mirror.getMaxDamage()==120
                && wood.getEnchantmentValue()==15 && coins.getEnchantmentValue()==12,"durability and enchantability");
        h.succeed();
    }
    private static void bless(GameTestHelper h,RitualMenu.Tool tool) {
        var p=player(h); var w=h.getLevel(); long now=w.getGameTime(); var ding=setup(h);
        var s=new ItemStack(tool.type.get());s.setDamageValue(65);
        right(h).items.set(0,s);
        boolean wood=tool==RitualMenu.Tool.PEACH;
        if (wood) { tray(h).items.set(1,ItemStack.EMPTY); tray(h).items.set(2,ItemStack.EMPTY); }
        if (tool==RitualMenu.Tool.MIRROR) tray(h).items.set(2,new ItemStack(Fuzhou.INK.get()));
        var menu=new RitualMenu(1,p.getInventory(),h.absolutePos(P));
        h.assertTrue(menu.tool()==tool && menu.duration()==100 && menu.clickMenuButton(p,3) && !menu.clickMenuButton(p,5),"wrong tool or time");
        menu.advance(now+99);
        h.assertTrue(!blessed(s) && ding.available(w)==4,"premature payment");
        menu.advance(now+100);menu.advance(now+120);
        h.assertTrue(blessed(s) && right(h).items.get(0)==s && s.getDamageValue()==65 && !menu.clickMenuButton(p,3),"changed tool or repeated");
        h.assertTrue(tray(h).items.stream().allMatch(ItemStack::isEmpty) && ding.available(w)==(wood?3:1) && ding.ashes()==1,"wrong cost");
        h.succeed();
    }
    @GameTest(template="empty") public static void peachBlessing(GameTestHelper h) { bless(h,RitualMenu.Tool.PEACH); }
    @GameTest(template="empty") public static void coinBlessing(GameTestHelper h) { bless(h,RitualMenu.Tool.COINS); }
    @GameTest(template="empty") public static void mirrorBlessing(GameTestHelper h) { bless(h,RitualMenu.Tool.MIRROR); }
    @GameTest(template="empty") public static void bellBlessing(GameTestHelper h) { bless(h,RitualMenu.Tool.BELL_RITE); }
    @GameTest(template="empty") public static void substitution(GameTestHelper h) {
        var p=player(h); var w=h.getLevel(); var ding=setup(h);var s=new ItemStack(MIRROR.get());
        right(h).items.set(1,s); var menu=new RitualMenu(1,p.getInventory(),h.absolutePos(P));
        h.assertFalse(menu.clickMenuButton(p,3),"seal substituted for ink");
        tray(h).items.set(2,new ItemStack(Fuzhou.INK.get()));
        h.assertTrue(menu.clickMenuButton(p,3),"start");
        var other=s.copy(); right(h).items.set(1,other);menu.advance(w.getGameTime()+100);
        h.assertTrue(!blessed(s) && !blessed(other) && ding.available(w)==4 && tray(h).items.stream().noneMatch(ItemStack::isEmpty),"replaced during ritual");
        h.succeed();
    }
    private static void materials(GameTestHelper h) {
        tray(h).items.set(0,new ItemStack(CINNABAR.get()));tray(h).items.set(1,new ItemStack(CINNABAR.get()));
        tray(h).items.set(2,new ItemStack(GOLD_THREAD.get()));
        right(h).items.set(1,new ItemStack(CorpseKing.PLATE.get()));right(h).items.set(2,new ItemStack(CorpseKing.PLATE.get()));
    }
    @GameTest(template="empty") public static void temper(GameTestHelper h) {
        var p=player(h); var w=h.getLevel();setup(h);h.setBlock(P.north(2),Blocks.AIR);
        long now=w.getGameTime();var blade=consecrated(PEACH.get()); var title=Component.literal("照夜");
        blade.set(DataComponents.CUSTOM_NAME,title);blade.setDamageValue(150);
        var sharp=w.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SHARPNESS);
        blade.enchant(sharp,3);right(h).items.set(0,blade);materials(h);
        var m=new RitualMenu(2,p.getInventory(),h.absolutePos(P));
        h.assertTrue(m.tool()==RitualMenu.Tool.TEMPER && m.duration()==200 && m.clickMenuButton(p,3),"temper without incense");
        m.advance(now+199);h.assertFalse(tempered(blade),"early");m.advance(now+200);
        h.assertTrue(tempered(blade) && blade.getDamageValue()==300 && blade.getHoverName().getString().equals("照夜") && blade.getEnchantmentLevel(sharp)==3,"lost components");
        h.assertTrue(tray(h).items.stream().allMatch(ItemStack::isEmpty) && right(h).items.get(1).isEmpty() && right(h).items.get(2).isEmpty(),"wrong payment");
        materials(h);h.assertFalse(m.clickMenuButton(p,3) || tray(h).items.stream().anyMatch(ItemStack::isEmpty),"tempered twice");
        for (int damage:new int[]{175,50,0}) {
            blade=repair(p,blade,PLANKS.get().asItem());
            h.assertTrue(tempered(blade) && blade.getDamageValue()==damage && blade.getEnchantmentLevel(sharp)==3,"125-durability anvil repair "+damage);
        }
        h.succeed();
    }
    private static ItemStack repair(Player p,ItemStack stack,Item material) {
        var menu=new AnvilMenu(0,p.getInventory()); menu.getSlot(0).set(stack);menu.getSlot(1).set(new ItemStack(material));
        return menu.getSlot(2).getItem().copy();
    }
    @GameTest(template="empty") public static void repairs(GameTestHelper h) {
        var p=player(h);
        for (var item:List.of(PEACH.get(),COINS.get(),MIRROR.get(),Rites.BELL.get())) {
            var s=consecrated(item);s.setDamageValue(90);
            var fixed=repair(p,s,item==PEACH.get()?PLANKS.get().asItem():item==COINS.get()?Fuzhou.COIN.get():Items.COPPER_INGOT);
            h.assertTrue(fixed.is(item) && blessed(fixed) && fixed.getDamageValue()==90-s.getMaxDamage()/4,"repair "+item);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void melee(GameTestHelper h) {
        var wood=new ItemStack(PEACH.get());var coins=new ItemStack(COINS.get());
        var ghost=h.spawn(WanderingGhost.TYPE.get(),P); var cow=h.spawn(EntityType.COW,P);
        for (var mob:List.of(h.spawn(EntityType.ZOMBIE,P),h.spawn(Fuzhou.QING.get(),P),h.spawn(CorpseKing.TYPE.get(),P))) {
            var blade=wood.copy();var money=coins.copy();
            h.assertTrue(bonus(blade,mob)==2 && bonus(blade,ghost)==0 && bonus(money,mob)==0,"dormant");
            blade.set(Rites.BLESSED.get(),true);money.set(Rites.BLESSED.get(),true);
            h.assertTrue(bonus(blade,mob)==6 && bonus(money,mob)==4 && bonus(blade,ghost)==2 && bonus(money,ghost)==6,"blessed");
            strengthen(blade);h.assertTrue(bonus(blade,mob)==8 && bonus(blade,ghost)==2 && bonus(blade,cow)==0 && bonus(money,cow)==0,"no stacking");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void waveTargets(GameTestHelper h) {
        var w=h.getLevel(); var p=player(h); var s=consecrated(COINS.get());p.setItemInHand(MAIN_HAND,s);
        var sealed=h.spawn(EntityType.HUSK,P.south());Sealing.bind(sealed);
        var escort=h.spawn(EntityType.HUSK,P.north());Sealing.bind(escort);new Escort().add(player(h),escort,w.getGameTime());
        var curing=h.spawn(EntityType.ZOMBIE_VILLAGER,P.west());var tag=curing.saveWithoutId(new CompoundTag());tag.putInt("ConversionTime",300);curing.load(tag);
        var ghost=h.spawn(WanderingGhost.TYPE.get(),P.east(2));var normal=h.spawn(EntityType.HUSK,P.south(3));
        h.assertTrue(curing.isConverting() && !lockable(p,curing) && !lockable(p,sealed) && !lockable(p,escort) && !lockable(p,ghost),"auto-target protections");
        ghost.reveal(50);h.assertTrue(wave(w,p,MAIN_HAND) && ghost.getHealth()==12 && normal.getHealth()==20 && s.getDamageValue()==1,"nearest revealed");
        for (int i=0;i<239;i++) p.getCooldowns().tick();
        h.assertTrue(!wave(w,p,MAIN_HAND) && s.getDamageValue()==1,"cooldown");p.getCooldowns().tick();ghost.discard();
        h.assertTrue(wave(w,p,MAIN_HAND) && normal.getHealth()==12 && s.getDamageValue()==2,"second wave");h.succeed();
    }
    @GameTest(template="empty") public static void noFallback(GameTestHelper h) {
        var w=h.getLevel();var p=player(h);var sword=consecrated(COINS.get());var mirror=consecrated(MIRROR.get());
        p.setItemInHand(MAIN_HAND,sword);p.setItemInHand(OFF_HAND,mirror);p.setShiftKeyDown(false);
        h.assertFalse(wave(w,p,MAIN_HAND) || p.getCooldowns().isOnCooldown(COINS.get()) || sword.isDamaged(),"paid on miss");
        p.getCooldowns().addCooldown(COINS.get(),100);
        h.assertTrue(MIRROR.get().use(w,p,OFF_HAND).getResult()==InteractionResult.FAIL && !mirror.isDamaged(),"passive fallback");
        p.setShiftKeyDown(true);
        h.assertTrue(COINS.get().use(w,p,MAIN_HAND).getResult()==InteractionResult.PASS && MIRROR.get().use(w,p,OFF_HAND).getResult().consumesAction()
                && mirror.getDamageValue()==1 && !sword.isDamaged(),"sneak priority");
        for (int i=0;i<199;i++) p.getCooldowns().tick();
        h.assertFalse(flash(w,p,OFF_HAND),"short mirror cooldown");p.getCooldowns().tick();
        h.assertTrue(flash(w,p,OFF_HAND) && mirror.getDamageValue()==2,"mirror ready");h.succeed();
    }
    @GameTest(template="sightline") public static void sight(GameTestHelper h) {
        var p=player(h);var z=h.spawn(EntityType.HUSK,P.south(3));var v=new Vec3(0,0,1);
        h.assertTrue(cone(v,new Vec3(0,0,5),5) && cone(v,new Vec3(3,0,3),5) && !cone(v,new Vec3(3.01,0,3),5)
                && !cone(v,new Vec3(0,0,5.01),5) && !cone(v,new Vec3(0,0,-1),5),"cone");
        z.setPos(p.position().add(0,0,10));h.assertTrue(lockable(p,z),"range");z.setPos(p.position().add(0,0,10.01));h.assertFalse(lockable(p,z),"beyond range");
        z.setPos(p.position().add(0,0,3));p.setYRot(0);p.setXRot(0);p.setItemInHand(MAIN_HAND,consecrated(MIRROR.get()));
        for (int i=0;i<4;i++) h.setBlock(P.south().above(i),Blocks.STONE);
        h.assertTrue(!lockable(p,z) && flash(h.getLevel(),p,MAIN_HAND) && !z.hasEffect(MobEffects.GLOWING),"wall");h.succeed();
    }
    @GameTest(template="empty") public static void revelation(GameTestHelper h) {
        var p=player(h);p.setYRot(0);p.setXRot(0);var w=h.getLevel();var mirror=new ItemStack(MIRROR.get());p.setItemInHand(MAIN_HAND,mirror);
        var doll=h.spawn(PaperDoll.TYPE.get(),P.south(3));var ghost=h.spawn(WanderingGhost.TYPE.get(),P.south(2));
        var husk=h.spawn(EntityType.HUSK,P.south(3).east());var back=h.spawn(EntityType.HUSK,P.north());
        h.assertFalse(flash(w,p,MAIN_HAND) || mirror.isDamaged() || ghost.revealed(),"unblessed");
        mirror.set(Rites.BLESSED.get(),true);h.assertTrue(flash(w,p,MAIN_HAND) && doll.fighting() && ghost.revealed() && !back.hasEffect(MobEffects.GLOWING),"reveal");
        h.assertTrue(husk.getEffect(MobEffects.GLOWING).getDuration()==300 && husk.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getDuration()==60
                && ghost.saveWithoutId(new CompoundTag()).getLong("RevealUntil")==w.getGameTime()+300,"durations");h.succeed();
    }
    private static int reflected(Player p,Mob source,boolean melee) {
        int count=0;
        p.getRandom().setSeed(8127L);
        for (int i=0;i<128;i++) {
            p.setHealth(20); p.invulnerableTime=0;
            source.setHealth(source.getMaxHealth()); source.invulnerableTime=0;
            p.hurt(melee?p.damageSources().mobAttack(source):p.damageSources().thorns(source),2);
            if (source.getHealth()<source.getMaxHealth()) count++;
        }
        return count;
    }
    @GameTest(template="empty") public static void passiveMirror(GameTestHelper h) {
        var p=player(h);var husk=h.spawn(EntityType.HUSK,P.south());var cow=h.spawn(EntityType.COW,P.north());
        var mirror=new ItemStack(MIRROR.get());p.setItemInHand(OFF_HAND,mirror);
        h.assertTrue(reflected(p,husk,true)==0,"unblessed reflection");
        mirror.set(Rites.BLESSED.get(),true);p.getCooldowns().addCooldown(MIRROR.get(),100);
        h.assertTrue(reflected(p,cow,true)==0 && reflected(p,husk,false)==0,"reflected non-zombie or thorns");
        int off=reflected(p,husk,true);
        p.setItemInHand(OFF_HAND,ItemStack.EMPTY);p.setItemInHand(MAIN_HAND,mirror);
        int main=reflected(p,husk,true);
        h.assertTrue(off>12 && off<55 && main>12 && main<55 && !mirror.isDamaged(),"passive reflection "+off+"/"+main);
        var king=h.spawn(CorpseKing.TYPE.get(),P.east());king.setHealth(90);
        h.assertTrue(king.begin(CorpseKing.Move.QUAKE,p.position(),h.getLevel().getGameTime()) && reflected(p,king,true)==0,"reflected quake");
        h.succeed();
    }
    @GameTest(template="empty") public static void stopKing(GameTestHelper h) {
        var w=h.getLevel();var p=player(h);p.setYRot(0);p.setXRot(0);long now=w.getGameTime();
        p.setItemInHand(OFF_HAND,consecrated(MIRROR.get()));
        for (var move:CorpseKing.Move.values()) {
            if (move==CorpseKing.Move.IDLE) continue;
            var k=h.spawn(CorpseKing.TYPE.get(),P.south(3));k.setHealth(80);
            h.assertTrue(k.begin(move,p.position(),now),"begin "+move);
            p.getCooldowns().removeCooldown(MIRROR.get());
            h.assertTrue(flash(w,p,OFF_HAND) && k.restrained()==move.interruptible() && !k.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"interrupt "+move);
            if (move.interruptible()) h.assertTrue(k.cooldown(move)==now+move.cooldown && !k.canStart(CorpseKing.Move.PUNCH,now+39)
                    && k.canStart(CorpseKing.Move.PUNCH,now+40),"interrupt timers");
            k.discard();
        }
        h.succeed();
    }
    private static WallMirror.Mount mount(GameTestHelper h,Player p,ItemStack stack) {
        var w=h.getLevel();var at=h.absolutePos(P);h.setBlock(P.north(),Blocks.STONE);
        p.setPos(at.getCenter().add(0,0,3)); p.setItemInHand(OFF_HAND,stack);
        var ctx=new UseOnContext(p,OFF_HAND,new BlockHitResult(at.getCenter().add(0,0,-.5),Direction.SOUTH,at.north(),false));
        h.assertTrue(MIRROR.get().useOn(ctx)==InteractionResult.PASS,"non-sneak placement");
        p.setShiftKeyDown(true);
        h.assertTrue(MIRROR.get().useOn(ctx).consumesAction() && p.getOffhandItem().isEmpty() && !p.getCooldowns().isOnCooldown(MIRROR.get()),"mount");
        return (WallMirror.Mount)w.getBlockEntity(at);
    }
    @GameTest(template="empty") public static void onWall(GameTestHelper h) {
        var w=h.getLevel();var p=player(h);var s=consecrated(MIRROR.get());s.setDamageValue(71);s.set(DataComponents.CUSTOM_NAME,Component.literal("望月"));
        var original=s.copy(); var m=mount(h,p,s); var at=h.absolutePos(P);var state=m.getBlockState();
        h.assertTrue(state.getValue(WallMirror.LIT) && state.getValue(WallMirror.FACE)==Direction.SOUTH,"facing");
        var copy=new WallMirror.Mount(at,state);copy.loadWithComponents(m.saveWithFullMetadata(w.registryAccess()),w.registryAccess());
        h.assertTrue(ItemStack.matches(copy.stack,original),"reload");
        var z=h.spawn(EntityType.HUSK,P.south(3));var k=h.spawn(CorpseKing.TYPE.get(),P.south(2));
        h.assertTrue(m.shinesOn(z) && !m.shinesOn(k) && IncenseAura.radius(m,z,w.getGameTime())==8,"repulsion");
        Sealing.bind(z);h.assertFalse(m.shinesOn(z),"repelled sealed");
        h.setBlock(P.north(),Blocks.AIR);h.assertBlockNotPresent(WallMirror.BLOCK.get(),P);
        var loot=w.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(1));
        h.assertTrue(loot.size()==1 && ItemStack.matches(loot.getFirst().getItem(),original),"single preserved drop");h.succeed();
    }
    @GameTest(template="empty") public static void unlit(GameTestHelper h) {
        var m=mount(h,player(h),new ItemStack(MIRROR.get()));var g=h.spawn(WanderingGhost.TYPE.get(),P.south(3));
        h.assertFalse(m.shinesOn(g) || m.getBlockState().getValue(WallMirror.LIT),"decoration repelled");h.succeed();
    }
    @GameTest(template="sightline",timeoutTicks=150) public static void afterglow(GameTestHelper h) {
        var w=h.getLevel();var m=mount(h,player(h),consecrated(MIRROR.get()));var g=h.spawn(WanderingGhost.TYPE.get(),P.south(3));
        g.setNoAi(true);g.setNoGravity(true);var at=m.getBlockPos().getCenter();
        g.setPos(at.add(0,-1,8));h.assertTrue(m.shinesOn(g),"8 blocks");g.setPos(at.add(0,-1,8.01));h.assertFalse(m.shinesOn(g),"range");
        g.setPos(at.add(0,-1,-2));h.assertFalse(m.shinesOn(g),"behind");g.setPos(at.add(0,-1,3));
        h.runAfterDelay(8,()->{
            h.assertTrue(g.revealed() && !m.stack.isDamaged(),"continuous revelation");
            var last=g.saveWithoutId(new CompoundTag());long end=last.getLong("RevealUntil");
            h.assertTrue(Math.abs(end-w.getGameTime()-100)<=1 && last.getLong("HideAt")==end+240,"five seconds plus twelve");
            g.setPos(at.add(0,-1,-2));
            h.runAfterDelay(98,()->h.assertTrue(g.revealed(),"early fade"));
            h.runAfterDelay(101,()->{ h.assertFalse(g.revealed() || g.isInvisible(),"late fade");h.succeed(); });
        });
    }
}
