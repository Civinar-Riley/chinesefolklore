package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class PaperDollTests {
    private static PaperDoll doll(GameTestHelper h) { return h.spawn(PaperDoll.TYPE.get(),P); }
    // The little empty room has barrier walls. Leave 18 clear blocks north of this figure.
    private static PaperDoll corridor(GameTestHelper h) { return h.spawn(PaperDoll.TYPE.get(),P.south(14)); }
    private static Player witness(GameTestHelper h,PaperDoll doll,double range,float yaw) {
        var p=player(h);
        p.setPos(doll.position().add(0,0,-range));
        p.setYRot(yaw);
        p.setXRot(0);
        return p;
    }
    @GameTest(template="empty") public static void identity(GameTestHelper h) {
        var d=doll(h);
        h.assertTrue(d.getMaxHealth()==16 && d.getAttributeValue(Attributes.ATTACK_DAMAGE)==5 && d.getArmorValue()==0,"stats");
        h.assertTrue(d.getType().is(Prayer.SPIRITS) && d.getType().is(Revelation.SPIRITS) && Charm.damage(d)==20
                && !Sealing.zombie(d) && !Sealing.bind(d) && !d.getType().is(Escort.ALLOWED),"spirit, not escortable");
        h.succeed();
    }
    @GameTest(template="sightline") public static void turnTaking(GameTestHelper h) {
        var d=corridor(h); var first=witness(h,d,4,0); var other=witness(h,d,5,180);
        var players=List.of(first,other);
        d.observe(players,0);
        first.setYRot(180); other.setYRot(0);
        d.observe(players,5); d.observe(players,15);
        h.assertTrue(d.still() && d.getTarget()==null,"second watcher");
        other.setYRot(180);
        d.observe(players,20); d.observe(players,29);
        h.assertTrue(d.still(),"moved before half a second");
        d.observe(players,30);
        h.assertTrue(!d.still() && d.getTarget()==first && !d.fighting(),"nearest player");
        d.setDeltaMovement(.3,0,.1); other.setYRot(0); d.observe(players,35);
        h.assertTrue(d.still() && d.getTarget()==null && d.getDeltaMovement().lengthSqr()==0,"movement after turning around");
        h.succeed();
    }
    @GameTest(template="empty") public static void sightCone(GameTestHelper h) {
        var d=doll(h); var p=witness(h,d,4,45);
        p.setPos(p.getX(),d.getEyeY()-p.getEyeHeight(),p.getZ());
        var players=List.of(p);
        d.observe(players,0); d.observe(players,10);
        h.assertTrue(d.still(),"45 degree edge");
        p.setYRot(45.1f); d.observe(players,15); d.observe(players,25);
        h.assertFalse(d.still(),"outside horizontal cone");
        p.setYRot(-44); d.observe(players,30);
        h.assertTrue(d.still(),"opposite edge");
        p.setYRot(0); p.setXRot(-55); d.observe(players,35); d.observe(players,45);
        h.assertFalse(d.still(),"outside vertical cone");
        h.succeed();
    }
    @GameTest(template="empty") public static void wallBlocksGaze(GameTestHelper h) {
        var d=doll(h); var p=witness(h,d,4,0);
        var barrier=P.north(2).above();
        h.setBlock(barrier,Blocks.STONE);
        d.observe(List.of(p),0); d.observe(List.of(p),10);
        h.assertFalse(d.still(),"wall did not block sight");
        h.setBlock(barrier,Blocks.AIR);
        d.observe(List.of(p),15);
        h.assertTrue(d.still(),"clear sight");
        h.succeed();
    }
    @GameTest(template="sightline") public static void witnessRange(GameTestHelper h) {
        var d=corridor(h); var p=witness(h,d,4,180); var other=witness(h,d,16,0);
        var players=List.of(p,other);
        d.observe(players,0); d.observe(players,10);
        h.assertTrue(d.still(),"16 blocks included");
        other.setPos(d.position().add(0,0,-16.01)); d.observe(players,15); d.observe(players,25);
        h.assertFalse(d.still(),"out of range");
        other.setPos(d.position().add(0,0,-4)); other.setHealth(0);
        var spectator=h.makeMockPlayer(GameType.SPECTATOR); spectator.setPos(d.position());
        d.observe(List.of(p,other,spectator),30);
        h.assertFalse(d.still() || d.fighting(),"dead or spectator");
        h.succeed();
    }
    @GameTest(template="sightline") public static void proximity(GameTestHelper h) {
        var d=corridor(h); var p=witness(h,d,3.01f,0); var other=witness(h,d,5,0);
        var players=List.of(other,p);
        d.observe(players,5);
        h.assertTrue(!d.fighting() && d.still(),"early ambush");
        p.setPos(d.position().add(0,0,-3)); d.observe(players,10);
        h.assertTrue(d.fighting() && d.getTarget()==p,"three blocks even if watched");
        d.observe(List.of(other),15);
        h.assertFalse(d.still() || d.checkDue(20-d.getId()),"watch after unmasking");
        h.succeed();
    }
    @GameTest(template="empty") public static void staggeredChecks(GameTestHelper h) {
        var d=doll(h); var e=doll(h);
        int a=0,b=0;
        for (int i=0;i<100;i++) {
            if (d.checkDue(i)) a++;
            if (e.checkDue(i)) b++;
            h.assertFalse(d.checkDue(i) && e.checkDue(i),"two adjacent IDs sampled together");
        }
        h.assertTrue(a==20 && b==20,"one scan every five ticks");
        d.unmask();
        for (int i=0;i<100;i++) h.assertFalse(d.checkDue(i),"combat scan");
        h.succeed();
    }
    @GameTest(template="empty") public static void paperRevelation(GameTestHelper h) {
        var d=doll(h); var far=doll(h); var p=player(h);
        d.setPos(p.position().add(12,0,0)); far.setPos(p.position().add(12.01,0,0));
        var charm=Revelation.CHARM.get(); p.setItemInHand(MAIN_HAND,new ItemStack(charm,2));
        charm.use(h.getLevel(),p,MAIN_HAND);
        h.assertTrue(d.fighting() && d.getEffect(MobEffects.GLOWING).getDuration()==400 && !far.fighting()
                && p.getMainHandItem().getCount()==1 && p.getCooldowns().isOnCooldown(charm),"revelation radius");
        d.removeEffect(MobEffects.GLOWING);
        var nbt=new CompoundTag(); d.addAdditionalSaveData(nbt); far.readAdditionalSaveData(nbt);
        far.observe(List.of(witness(h,far,4,0)),0);
        h.assertTrue(far.fighting() && !far.still(),"returned to disguise on load");
        h.succeed();
    }
    @GameTest(template="empty") public static void flammable(GameTestHelper h) {
        var d=doll(h);
        d.hurt(d.damageSources().inFire(),3);
        h.assertTrue(d.getHealth()==10,"fire damage");
        d.invulnerableTime=0; d.hurt(d.damageSources().explosion(null,null),3);
        h.assertTrue(d.getHealth()==7,"ordinary explosion counted twice");
        h.succeed();
    }
    // The festival item is a later milestone. Supply its damage type on the test classpath only.
    @GameTest(template="empty") public static void firecrackerTag(GameTestHelper h) {
        var d=doll(h);
        var registry=h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE);
        var firecracker=registry.getHolder(id("firecracker")).orElseThrow();
        d.hurt(new net.minecraft.world.damagesource.DamageSource(firecracker),3);
        h.assertTrue(d.getHealth()==10,"firecracker damage");
        h.succeed();
    }
    @GameTest(template="empty") public static void ward(GameTestHelper h) {
        var d=doll(h); var pos=P.east(2);
        h.setBlock(pos.below(),Blocks.STONE);
        h.setBlock(pos,HouseWard.POSTED.get().defaultBlockState().setValue(HouseWard.FACE,Direction.UP));
        var ward=h.getLevel().getBlockEntity(h.absolutePos(pos));
        h.assertTrue(IncenseAura.radius(ward,d,0)==6,"ward radius");
        d.unmask();
        h.assertTrue(IncenseAura.radius(ward,d,0)==6,"combat ward");
        h.succeed();
    }
    @GameTest(template="empty") public static void handmade(GameTestHelper h) {
        var paper=Items.PAPER; var block=PaperFigure.FIGURE.get();
        GraveTests.craft(h,3,block.asItem(),1,paper,paper,Items.STICK,paper,Items.RED_DYE,paper,Items.STICK,paper,paper);
        var w=h.getLevel(); var p=player(h); var pos=h.absolutePos(P);
        h.setBlock(P.below(),Blocks.STONE);
        var state=block.defaultBlockState().setValue(PaperFigure.FACE,Direction.WEST);
        w.setBlock(pos,state,3); block.setPlacedBy(w,pos,state,p,new ItemStack(block));
        var upper=w.getBlockState(pos.above());
        h.assertTrue(upper==state.setValue(PaperFigure.HALF,DoubleBlockHalf.UPPER) && !upper.hasBlockEntity()
                && !state.hasBlockEntity() && !state.isRandomlyTicking(),"static figure");
        var charm=Revelation.CHARM.get(); p.setItemInHand(MAIN_HAND,new ItemStack(charm)); charm.use(w,p,MAIN_HAND);
        h.assertTrue(w.getBlockState(pos)==state && w.getBlockState(pos.above())==upper && !p.getMainHandItem().isEmpty()
                && w.getEntitiesOfClass(PaperDoll.class,new AABB(pos).inflate(2)).isEmpty(),"safe figure");
        h.succeed();
    }
    @GameTest(template="empty") public static void singleDrop(GameTestHelper h) {
        var w=h.getLevel(); var block=PaperFigure.FIGURE.get(); var pos=h.absolutePos(P);
        var box=new AABB(pos).inflate(2);
        for (var at:List.of(pos.above(),pos,pos.below())) {
            h.setBlock(P.below(),Blocks.STONE);
            DoublePlantBlock.placeAt(w,block.defaultBlockState(),pos,3);
            w.destroyBlock(at,true);
            var drops=w.getEntitiesOfClass(ItemEntity.class,box,it->it.getItem().is(block.asItem()));
            h.assertTrue(w.isEmptyBlock(pos) && w.isEmptyBlock(pos.above()) && drops.stream().mapToInt(it->it.getItem().getCount()).sum()==1,"drop at "+at);
            drops.forEach(ItemEntity::discard);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void templateDisplays(GameTestHelper h) {
        for (String site:List.of("west","gallery","pond")) for (String suffix:List.of("","_rear"))
            checkSite(h,"mortuary/"+site+suffix,4,!site.equals("pond"));
        for (int n:new int[]{1,3,4,5}) for (String suffix:List.of("","_coffin","_barrel","_coffin_barrel"))
            checkSite(h,(n==1 ? "lonely_grave/" : "small_cemetery/")+n+suffix,n==1?1:4,false);
        h.succeed();
    }
    private static void checkSite(GameTestHelper h,String name,int total,boolean ambush) {
        var site=h.getLevel().getStructureManager().get(id(name)).orElseThrow();
        var entities=site.save(new CompoundTag()).getList("entities",10);
        h.assertTrue(entities.size()==(ambush?1:0),"ambush "+name);
        if (ambush) {
            var mob=entities.getCompound(0).getCompound("nbt");
            h.assertTrue(mob.getString("id").equals(id("hostile_paper_doll").toString()) && mob.getBoolean("PersistenceRequired"),"mob "+name);
        }
        var pieces=site.filterBlocks(BlockPos.ZERO,new StructurePlaceSettings(),PaperFigure.FIGURE.get());
        h.assertTrue(pieces.size()==2*(total-entities.size()),"figure count "+name);
        for (var piece:pieces) if (piece.state().getValue(PaperFigure.HALF)==DoubleBlockHalf.LOWER)
            h.assertTrue(pieces.stream().anyMatch(top->top.pos().equals(piece.pos().above()) &&
                    top.state()==piece.state().setValue(PaperFigure.HALF,DoubleBlockHalf.UPPER)),"unpaired "+name);
    }
}
