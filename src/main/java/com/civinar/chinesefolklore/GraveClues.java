package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** One bounded structure-start request at a time. Never generates full terrain for a clue. */
@EventBusSubscriber(modid=ID)
public final class GraveClues {
    private record Candidate(ChunkPos chunk,RandomSpreadStructurePlacement spread,Structure structure,String key) {}
    private record Search(ServerLevel world,UUID player,BlockPos origin,Queue<Candidate> candidates) {}
    private static final Queue<Search> pending=new ArrayDeque<>();
    private static final Set<UUID> searching=new HashSet<>();
    private static final TicketType<UUID> TICKET=TicketType.create(ID+":grave_clue",UUID::compareTo,200);
    private static final int RADIUS=ChunkLevel.byStatus(FullChunkStatus.FULL)-ChunkLevel.byStatus(ChunkStatus.STRUCTURE_STARTS);
    private static boolean busy;
    static boolean request(ServerPlayer p) {
        var w=p.serverLevel();if(w.dimension()!=Level.OVERWORLD || !searching.add(p.getUUID()))return false;
        var known=Handbook.knowledge(p);if(w.getGameTime()<known.getLong("GraveClueAfter")) {searching.remove(p.getUUID());return false;}
        known.putLong("GraveClueAfter",w.getGameTime()+200);
        var state=w.getChunkSource().getGeneratorState();var registry=w.registryAccess().registryOrThrow(Registries.STRUCTURE);var options=new ArrayList<Candidate>();var origin=p.chunkPosition();
        for(String name:List.of("lonely_grave","small_cemetery")) {
            var holder=registry.getHolder(id(name));if(holder.isEmpty())continue;
            for(var placement:state.getPlacementsForStructure(holder.get()))if(placement instanceof RandomSpreadStructurePlacement spread && spread.spacing()>0)
                for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++) {
                    var chunk=spread.getPotentialStructureChunk(state.getLevelSeed(),origin.x+x*spread.spacing(),origin.z+z*spread.spacing());
                    String key=GraveSites.key(name,chunk);var site=GraveSites.get(w).sites.get(key);
                    if((site==null || !site.done) && spread.isStructureChunk(state,chunk.x,chunk.z))options.add(new Candidate(chunk,spread,holder.get().value(),key));
                }
        }
        options.sort(Comparator.comparingDouble(c->p.blockPosition().distSqr(c.spread.getLocatePos(c.chunk))));
        pending.add(new Search(w,p.getUUID(),p.blockPosition(),new ArrayDeque<>(options)));p.displayClientMessage(GraveSites.text("searching"),true);return true;
    }
    private static void found(Search q,Candidate c) {
        busy=false;var p=q.world.getServer().getPlayerList().getPlayer(q.player);
        if(c!=null) {var s=GraveSites.get(q.world).sites.get(c.key);if(s!=null && s.done) {pending.add(q);return;}}
        searching.remove(q.player);if(p==null)return;
        if(c==null) {p.displayClientMessage(GraveSites.text("no_clue"),false);return;}
        var at=c.spread.getLocatePos(c.chunk);var known=Handbook.knowledge(p);known.putLong("graveClue",at.asLong());known.putString("graveClueKey",c.key);
        p.displayClientMessage(GraveSites.text("clue",Shrine.label("dir"+Shrine.bearing(q.origin,at))),false);
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post e) {
        if(busy)return;var q=pending.poll();if(q==null)return;var c=q.candidates.poll();if(c==null) {found(q,null);return;}
        var site=GraveSites.get(q.world).sites.get(c.key);if(site!=null && site.done) {pending.add(q);return;}
        var check=q.world.structureManager().checkStructurePresence(c.chunk,c.structure,c.spread,false);
        switch(check) {
            case START_NOT_PRESENT->pending.add(q);
            case START_PRESENT->found(q,c);
            case CHUNK_LOAD_NEEDED->{
                busy=true;var chunks=q.world.getChunkSource();var request=UUID.randomUUID();chunks.addRegionTicket(TICKET,c.chunk,RADIUS,request);
                CompletableFuture.supplyAsync(()->chunks.getChunkFuture(c.chunk.x,c.chunk.z,ChunkStatus.STRUCTURE_STARTS,true),Util.backgroundExecutor()).thenCompose(f->f).whenCompleteAsync((result,error)->{
                    chunks.removeRegionTicket(TICKET,c.chunk,RADIUS,request);busy=false;
                    var chunk=result==null?null:result.orElse(null);var start=chunk==null?null:chunk.getStartForStructure(c.structure);
                    if(error==null && start!=null && start.isValid())found(q,c);else pending.add(q);
                },q.world.getServer());
            }
        }
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent e) {pending.clear();searching.clear();busy=false;}
}
