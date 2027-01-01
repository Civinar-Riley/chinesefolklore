package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Refresh old saved joints once their chunks are ready, without moving blocks or loading neighbours. */
@EventBusSubscriber(modid=ID)
public final class ArchitectureConnections {
    private static final Map<ServerLevel,Set<Long>> PENDING=new ConcurrentHashMap<>();
    private static boolean joint(BlockState state) {
        return state.getBlock() instanceof TimberSupport || state.getBlock() instanceof TimberBeam
                || state.getBlock() instanceof JoinedRun run && run.part.equals("ridge");
    }
    @SubscribeEvent public static void loaded(ChunkEvent.Load event) {
        if(event.getLevel() instanceof ServerLevel w && event.getChunk() instanceof LevelChunk)
            PENDING.compute(w,(key,pending)->{
                if(pending==null)pending=new HashSet<>();pending.add(event.getChunk().getPos().toLong());return pending;
            });
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) {PENDING.clear();}
    @SubscribeEvent public static void tick(LevelTickEvent.Post event) {
        if(!(event.getLevel() instanceof ServerLevel w))return;
        var chunks=PENDING.remove(w);if(chunks==null)return;
        for(long packed:chunks) {
            var pos=new ChunkPos(packed);var chunk=w.getChunkSource().getChunkNow(pos.x,pos.z);
            if(chunk==null)continue;
            refresh(w,chunk,null);
            // The first chunk of a pair may have loaded while its neighbour was absent.
            for(var side:Direction.Plane.HORIZONTAL) {
                var adjacent=w.getChunkSource().getChunkNow(pos.x+side.getStepX(),pos.z+side.getStepZ());
                if(adjacent!=null)refresh(w,adjacent,side.getOpposite());
            }
        }
    }
    static int refresh(ServerLevel w,LevelChunk chunk,Direction edge) {
        int changed=0;var sections=chunk.getSections();var origin=chunk.getPos().getWorldPosition();
        for(int index=0;index<sections.length;index++) {
            var section=sections[index];if(!section.maybeHas(ArchitectureConnections::joint))continue;
            int x0=edge==Direction.EAST?15:0,x1=edge==Direction.WEST?0:15;
            int z0=edge==Direction.SOUTH?15:0,z1=edge==Direction.NORTH?0:15;
            for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++)for(int y=0;y<16;y++) {
                if(!joint(section.getBlockState(x,y,z)))continue;
                var p=origin.offset(x,chunk.getMinBuildHeight()+index*16+y,z);
                var state=w.getBlockState(p);var updated=state;
                for(var side:Direction.values()) {
                    var next=p.relative(side);
                    if(w.getChunkSource().getChunkNow(next.getX()>>4,next.getZ()>>4)!=null)
                        updated=updated.updateShape(side,w.getBlockState(next),w,p,next);
                }
                if(updated!=state) {w.setBlock(p,updated,Block.UPDATE_ALL);changed++;}
            }
        }return changed;
    }
}
