package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Finish dismantling unloaded sections when their chunks return, without loading those chunks. */
@EventBusSubscriber(modid=ID)
public final class PendingStorageRemoval extends SavedData {
    static final Factory<PendingStorageRemoval> FACTORY=new Factory<>(PendingStorageRemoval::new,PendingStorageRemoval::load);
    static final String KEY=ID+"_pending_storage_removal";
    private final Map<Long,Map<BlockPos,BlockState>> waiting=new LinkedHashMap<>();
    private final Set<Long> queued=new LinkedHashSet<>();
    static void keep(ServerLevel w,BlockPos p,BlockState s) {
        var data=w.getDataStorage().computeIfAbsent(FACTORY,KEY);data.keep(p,s);
    }
    void keep(BlockPos p,BlockState s) {
        long chunk=new ChunkPos(p).toLong();waiting.computeIfAbsent(chunk,k->new LinkedHashMap<>()).put(p.immutable(),s);queued.add(chunk);setDirty();
    }
    boolean contains(BlockPos p,BlockState s) {var parts=waiting.get(new ChunkPos(p).toLong());return parts!=null && parts.get(p)==s;}
    static boolean pending(ServerLevel w,BlockPos p,BlockState s) {
        var data=w.getDataStorage().get(FACTORY,KEY);return data!=null && data.contains(p,s);
    }
    @SubscribeEvent public static void chunkLoaded(ChunkEvent.Load e) {
        if(e.getLevel() instanceof ServerLevel w) {
            long chunk=e.getChunk().getPos().toLong();
            // Chunk loading can be asynchronous. Only enqueue bookkeeping on the server thread.
            w.getServer().execute(()->{var data=w.getDataStorage().get(FACTORY,KEY);if(data!=null && data.waiting.containsKey(chunk))data.queued.add(chunk);});
        }
    }
    @SubscribeEvent public static void tick(LevelTickEvent.Post e) {
        if(e.getLevel() instanceof ServerLevel w) {var data=w.getDataStorage().get(FACTORY,KEY);if(data!=null && !data.queued.isEmpty())data.retry(w);}
    }
    void retry(ServerLevel w) {
        var chunks=new ArrayList<>(queued);queued.clear();
        for(long chunk:chunks) {
            var parts=waiting.get(chunk);if(parts==null || parts.isEmpty() || !w.hasChunkAt(parts.keySet().iterator().next()))continue;
            waiting.remove(chunk);setDirty();
            for(var entry:parts.entrySet())if(w.getBlockState(entry.getKey())==entry.getValue())w.removeBlock(entry.getKey(),false);
        }
    }
    @Override public CompoundTag save(CompoundTag root,HolderLookup.Provider r) {
        root.putInt("Version",1);var list=new ListTag();
        for(var parts:waiting.values())for(var entry:parts.entrySet()) {
            var s=entry.getValue();var tag=new CompoundTag();tag.putLong("Pos",entry.getKey().asLong());tag.putString("Block",BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString());
            tag.putString("Facing",s.getValue(StorageFurniture.FACE).getName());
            int part=s.getBlock() instanceof CanopyBed?s.getValue(CanopyBed.PART):s.getBlock() instanceof OfferingTable?s.getValue(OfferingTable.PART):s.getValue(StorageFurniture.PART);
            tag.putInt("Part",part);list.add(tag);
        }root.put("Pending",list);return root;
    }
    static PendingStorageRemoval load(CompoundTag root,HolderLookup.Provider r) {
        var data=new PendingStorageRemoval();
        for(var value:root.getList("Pending",Tag.TAG_COMPOUND)) {
            var tag=(CompoundTag)value;var key=ResourceLocation.tryParse(tag.getString("Block"));var facing=Direction.byName(tag.getString("Facing"));int part=tag.getInt("Part");
            if(key==null || facing==null || !facing.getAxis().isHorizontal() || part<0)continue;
            var b=BuiltInRegistries.BLOCK.get(key);
            if(b instanceof StorageFurniture && part<4)data.keep(BlockPos.of(tag.getLong("Pos")),b.defaultBlockState().setValue(StorageFurniture.FACE,facing).setValue(StorageFurniture.PART,part));
            else if(b instanceof CanopyBed && part<18)data.keep(BlockPos.of(tag.getLong("Pos")),b.defaultBlockState().setValue(CanopyBed.FACE,facing).setValue(CanopyBed.PART,part));
            else if(b instanceof OfferingTable table && part<3 && (table.altar || part>0))data.keep(BlockPos.of(tag.getLong("Pos")),b.defaultBlockState().setValue(OfferingTable.FACE,facing).setValue(OfferingTable.PART,part));
        }return data;
    }
}
