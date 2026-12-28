package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import com.mojang.logging.LogUtils;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** One candidate per server tick across all shrines. Only confirm plausible starts, never load full terrain. */
@EventBusSubscriber(modid = ID)
public final class ShrineClue {
    private record Candidate(ChunkPos chunk, RandomSpreadStructurePlacement placement) {
        BlockPos target() { return placement.getLocatePos(chunk); }
    }
    private static final TicketType<UUID> LOOKUP = TicketType.create(ID + ":shrine_clue", UUID::compareTo, 200);
    private static final int RADIUS = ChunkLevel.byStatus(FullChunkStatus.FULL) - ChunkLevel.byStatus(ChunkStatus.STRUCTURE_STARTS);
    private static final Queue<ShrineClue> pending = new ArrayDeque<>();
    private final Queue<Candidate> candidates = new ArrayDeque<>();
    private final Structure mortuary;
    private final Consumer<BlockPos> reply;

    private ShrineClue(Structure mortuary, Consumer<BlockPos> reply) {
        this.mortuary = mortuary;
        this.reply = reply;
    }
    // Save the winning draw before scheduling. A disconnect resumes the lookup without a second payment or roll.
    private static final String OUTSTANDING = "pendingShrineClues";
    static void award(ServerLevel world, Player player, BlockPos shrine, IntConsumer report) {
        var knowledge = Handbook.knowledge(player);
        var requests = knowledge.getCompound(OUTSTANDING);
        String key = UUID.randomUUID().toString();
        requests.putLong(key, shrine.asLong());
        knowledge.put(OUTSTANDING, requests);
        deliver(world, player.getUUID(), key, shrine, report);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer player)) return;
        var requests = Handbook.knowledge(player).getCompound(OUTSTANDING);
        for (String key : Set.copyOf(requests.getAllKeys())) {
            deliver(player.server.overworld(), player.getUUID(), key, BlockPos.of(requests.getLong(key)), ignored -> {});
        }
    }
    private static void deliver(ServerLevel world, UUID playerId, String key, BlockPos shrine, IntConsumer report) {
        find(world, shrine, target -> {
            var player = world.getServer().getPlayerList().getPlayer(playerId);
            if (player == null) return;
            var knowledge = Handbook.knowledge(player);
            var requests = knowledge.getCompound(OUTSTANDING);
            if (!requests.contains(key)) return;
            requests.remove(key);
            if (requests.isEmpty()) knowledge.remove(OUTSTANDING);
            if (target == null) { report.accept(-1); return; }
            knowledge.putLong("mortuaryClue", target.asLong());
            int direction = Shrine.bearing(shrine, target);
            report.accept(direction);
            player.displayClientMessage(Shrine.label("clue", Shrine.label("dir" + direction)), false);
        });
    }
    private static void find(ServerLevel world, BlockPos shrine, Consumer<BlockPos> reply) {
        var structure = world.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(id("mortuary"));
        if (world.dimension() != Level.OVERWORLD || !world.getServer().getWorldData().worldGenOptions().generateStructures() || structure.isEmpty()) {
            reply.accept(null);
            return;
        }
        var search = new ShrineClue(structure.get().value(), reply);
        var state = world.getChunkSource().getGeneratorState();
        var origin = new ChunkPos(shrine);
        var options = new ArrayList<Candidate>();
        for (var placement : state.getPlacementsForStructure(structure.get())) {
            if (!(placement instanceof RandomSpreadStructurePlacement spread) || spread.spacing() <= 0) continue;
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                var pos = spread.getPotentialStructureChunk(state.getLevelSeed(), origin.x+x*spread.spacing(), origin.z+z*spread.spacing());
                if (spread.isStructureChunk(state, pos.x, pos.z)) options.add(new Candidate(pos, spread));
            }
        }
        options.sort(Comparator.comparingDouble(c -> shrine.distSqr(c.target())));
        search.candidates.addAll(options);
        pending.add(search);
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post e) {
        var next = pending.poll();
        if (next != null) next.step(e.getServer().overworld());
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e) { pending.clear(); }
    private void step(ServerLevel world) {
        var candidate = candidates.poll();
        if (candidate == null) { reply.accept(null); return; }
        var pos = candidate.chunk();
        var check = world.structureManager().checkStructurePresence(pos, mortuary, candidate.placement(), false);
        switch (check) {
            case START_NOT_PRESENT -> pending.add(this);
            case START_PRESENT -> reply.accept(candidate.target());
            case CHUNK_LOAD_NEEDED -> {
                var chunks = world.getChunkSource();
                // Vanilla's one-tick ticket can expire before a remote start becomes available.
                var request = UUID.randomUUID();
                chunks.addRegionTicket(LOOKUP, pos, RADIUS, request);
                // On the server thread getChunkFuture waits for generation. The worker entry point
                // schedules the request back on the chunk executor without blocking either thread.
                CompletableFuture.supplyAsync(() -> chunks.getChunkFuture(pos.x,pos.z,ChunkStatus.STRUCTURE_STARTS,true), Util.backgroundExecutor())
                        .thenCompose(f -> f).whenCompleteAsync((result, error) -> {
                            chunks.removeRegionTicket(LOOKUP, pos, RADIUS, request);
                            if (error != null) LogUtils.getLogger().warn("Could not check mortuary at {}", pos, error);
                            var chunk = result == null ? null : result.orElse(null);
                            var start = chunk == null ? null : chunk.getStartForStructure(mortuary);
                            if (start != null && start.isValid()) reply.accept(candidate.target());
                            else pending.add(this);
                        }, world.getServer());
            }
        }
    }
}
