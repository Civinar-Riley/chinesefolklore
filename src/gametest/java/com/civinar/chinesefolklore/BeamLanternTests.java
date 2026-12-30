package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.P;
import static com.civinar.chinesefolklore.GardenDecorTests.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class BeamLanternTests {
    static List<PeachLantern> lanterns() {
        var all = new ArrayList<>(LightsTests.lamps());
        all.add(Nian.LANTERN.get());
        return List.copyOf(all);
    }
    @GameTest(template="empty") public static void allLanternsUnderAllBeams(GameTestHelper h) {
        var p = player(h);
        var w = h.getLevel();
        for (var wood : List.of("vermilion","peach","dark_oak")) for (var part : List.of("_carved_beam","_beam")) {
            var beam = BuiltInRegistries.BLOCK.get(id(wood+part));
            for (var face : Direction.Plane.HORIZONTAL) for (var lamp : lanterns()) {
                h.setBlock(P.above(),beam.defaultBlockState().setValue(GardenDecor.FACE,face));
                h.assertTrue(place(h,p,lamp,P.above(),Direction.DOWN),"Cannot hang " + lamp + " below " + beam + " facing " + face);
                var state = h.getBlockState(P);
                h.assertTrue(p.getMainHandItem().isEmpty() && state.is(lamp),"incorrect placement cost " + lamp);
                h.assertTrue(state.getValue(PeachLantern.SUPPORT)==PeachLantern.Mount.BEAM && PeachLantern.isLit(state),"missing hook or light " + state);
                w.destroyBlock(h.absolutePos(P.above()),false);
                h.assertTrue(h.getBlockState(P).isAir() && count(h,lamp)==1 && drops(h).size()==1,"recovery " + lamp);
                drops(h).forEach(Entity::discard);
            }
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void replaceCeilingAndBeamWhilePowered(GameTestHelper h) {
        var p = player(h);
        var beam = BuiltInRegistries.BLOCK.get(id("peach_beam"));
        for (var lamp : lanterns()) {
            h.setBlock(P.above(),Blocks.STONE);
            h.assertTrue(place(h,p,lamp,P.above(),Direction.DOWN),"ceiling placement " + lamp);
            h.useBlock(P,p);
            var off = lamp.defaultBlockState().setValue(PeachLantern.MANUAL,false);
            h.assertTrue(h.getBlockState(P).equals(off),"switch off " + lamp);
            h.setBlock(P.east(),Blocks.REDSTONE_BLOCK);
            h.setBlock(P.above(),beam);
            var hung = off.setValue(PeachLantern.SUPPORT,PeachLantern.Mount.BEAM);
            h.assertTrue(h.getBlockState(P).equals(hung.setValue(PeachLantern.POWERED,true)),"beam or power lost " + lamp);
            h.setBlock(P.east(),Blocks.AIR);
            h.assertTrue(h.getBlockState(P).equals(hung),"manual setting lost " + lamp);
            h.setBlock(P.above(),Blocks.DARK_OAK_PLANKS);
            h.assertTrue(h.getBlockState(P).equals(off) && drops(h).isEmpty(),"stale hook or duplicate drop " + lamp);
            h.getLevel().destroyBlock(h.absolutePos(P),false);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void legacyLanternSavesAndBeamTransforms(GameTestHelper h) {
        for (var lamp : lanterns()) for (var mount : PeachLantern.Mount.values()) {
            // Supply the original serialized property names independently of the new enum codec.
            String support = mount==PeachLantern.Mount.BEAM ? "beam" : mount.side.getSerializedName();
            for (boolean manual : List.of(false,true)) for (boolean powered : List.of(false,true)) {
                var tag = new CompoundTag();
                tag.putString("Name",BuiltInRegistries.BLOCK.getKey(lamp).toString());
                var props = new CompoundTag();
                props.putString("support",support);
                props.putString("manual",Boolean.toString(manual));
                props.putString("powered",Boolean.toString(powered));
                tag.put("Properties",props);
                var state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(),tag);
                h.assertTrue(state.is(lamp) && state.getValue(PeachLantern.SUPPORT)==mount && state.getValue(PeachLantern.MANUAL)==manual
                        && state.getValue(PeachLantern.POWERED)==powered && NbtUtils.writeBlockState(state).equals(tag),"save mismatch " + tag);
                if (mount==PeachLantern.Mount.BEAM) {
                    for (var r : Rotation.values()) h.assertTrue(state.rotate(r)==state,"rotated hook " + state);
                    for (var m : Mirror.values()) h.assertTrue(state.mirror(m)==state,"mirrored hook " + state);
                }
            }
        }
        h.succeed();
    }
}
