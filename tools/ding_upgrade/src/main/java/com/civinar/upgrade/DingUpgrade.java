package com.civinar.upgrade;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The mod under test is a release JAR. Its Java classes are never on the compile class path. */
@Mod("ding_upgrade")
@EventBusSubscriber(modid = "ding_upgrade")
public final class DingUpgrade {
    private static final String WORLD = "ding_fixture";
    private static final String STAGE = System.getProperty("ding.stage");
    private static final boolean SEED = "seed".equals(STAGE);
    private static final boolean RESTART = "restart".equals(STAGE);
    private static final boolean COOLED = "cooled".equals(STAGE);
    private static final int LIFE = 12000;
    private static final BlockPos LIT = new BlockPos(-2, -60, 8), UNLIT = new BlockPos(2, -60, 8);
    private static final BlockPos DISTANT = new BlockPos(327, -60, 327);
    private static final BlockPos BARREL = new BlockPos(0, -60, 8);
    private static final String[] STORED = {"sealing_talisman", "explosive_talisman", "house_ward",
            "cleanse_talisman", "guard_talisman", "swift_talisman", "revelation_talisman", "thunder_talisman",
            "reveal_scroll", "ward_scroll", "swift_scroll", "cleanse_scroll", "guard_scroll", "thunder_scroll",
            "peach_sword", "coin_sword", "taoist_whisk"};
    private static final List<Vessel> VESSELS = fixtures();

    private record Vessel(BlockPos pos, int capacity, int ash, int sticks, int lit, Direction front) {
        String name() { return capacity == 3 ? "round_bronze_ding" : "square_bronze_ding"; }
        boolean legacy() { return front == null; }
    }

    private static List<Vessel> fixtures() {
        var cases = new ArrayList<Vessel>();
        for (int cap : new int[]{3, 4}) {
            for (int ash = 0; ash <= cap; ash++) {
                for (int count = 0; count <= (ash == 0 ? 0 : cap); count++) {
                    for (int lit = 0; lit <= count; lit++) {
                        int i = cases.size();
                        cases.add(new Vessel(new BlockPos(i % 10 * 2 - 9, -60, i / 10 * 2 - 12), cap, ash, count, lit, null));
                    }
                }
            }
        }
        require(cases.size() == 92, "incomplete legacy matrix");
        int x = -7;
        for (var side : Direction.Plane.HORIZONTAL) {
            for (int cap : new int[]{3, 4}) {
                cases.add(new Vessel(new BlockPos(x, -60, 10), cap, 1, cap, cap - 1, side));
                x += 2;
            }
        }
        return List.copyOf(cases);
    }

    private static void require(boolean ok, String reason) {
        if (!ok) throw new IllegalStateException(STAGE + " " + reason);
    }
    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath("chinese_folklore", name);
    }
    private static Item item(String name) { return BuiltInRegistries.ITEM.getOptional(id(name)).orElseThrow(); }
    private static void use(ServerPlayer p, BlockPos clicked, Item item) {
        var stack = new ItemStack(item);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(clicked.above().getBottomCenter(), Direction.UP, clicked, false);
        var result = p.gameMode.useItemOn(p, p.serverLevel(), stack, InteractionHand.MAIN_HAND, hit);
        require(result.consumesAction() && (item == Items.FLINT_AND_STEEL ? stack.getDamageValue() == 1 : stack.isEmpty()),
                "interaction / payment " + item + " at " + clicked + " result=" + result);
    }
    private static void place(ServerPlayer p, Vessel v) {
        p.setYRot((v.legacy() ? Direction.WEST : v.front.getOpposite()).toYRot());
        use(p, v.pos.below(), item(v.name()));
        for (int i = 0; i < v.ash; i++) use(p, v.pos, item("incense_ash"));
        for (int i = 0; i < v.sticks; i++) {
            use(p, v.pos, item("incense"));
            if (i + 1 == v.lit) use(p, v.pos, Items.FLINT_AND_STEEL);
        }
    }
    private static ItemStack sample(String name) {
        var stack = new ItemStack(item(name));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("fixture-" + name));
        if (stack.isDamageableItem()) stack.setDamageValue(7);
        else stack.setCount(Math.min(3, stack.getMaxStackSize()));
        return stack;
    }
    private static void populate(ServerPlayer player) {
        var w = player.serverLevel();
        player.connection.teleport(0.5, -60, 17.5, 0, 0);
        if (SEED) {
            w.setDayTime(4500);
            DingScene.build(w);
            place(player, new Vessel(DingScene.ROUND, 3, 1, 1, 1, null));
            place(player, new Vessel(DingScene.SQUARE, 4, 1, 2, 2, null));
            // This chunk stays outside spawn and the player's view through both expiry times.
            loadDistant(w);
            place(player, new Vessel(DISTANT, 3, 1, 2, 1, null));
            place(player, new Vessel(DISTANT.east(2), 4, 1, 4, 3, null));
            use(player, DISTANT.south(2).below(), item("incense"));
            use(player, DISTANT.south(2), Items.FLINT_AND_STEEL);

            w.setBlockAndUpdate(BARREL, Blocks.BARREL.defaultBlockState());
            var barrel = (Container) w.getBlockEntity(BARREL);
            for (int i = 0; i < STORED.length; i++) barrel.setItem(i, sample(STORED[i]));
            use(player, LIT.below(), item("incense"));
            use(player, LIT, Items.FLINT_AND_STEEL);
            use(player, UNLIT.below(), item("incense"));
        } else {
            for (var pos : List.of(DingScene.ROUND, DingScene.SQUARE)) {
                use(player, pos, item("incense"));
                use(player, pos, Items.FLINT_AND_STEEL);
                use(player, pos, item("incense")); // remains unlit after both batches burn down
            }
        }
        for (var v : VESSELS) if (SEED == v.legacy()) place(player, v);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void check(ServerLevel w, BlockPos pos, String name, int ash, int sticks,
                              Direction front, Map<BlockPos, BlockState> expected, long... expires) {
        int lit = expires.length;
        var state = w.getBlockState(pos);
        require(BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(id(name)), "at " + pos + " found " + state);
        var props = NbtUtils.writeBlockState(state).getCompound("Properties");
        require(props.getString("sticks").equals(Integer.toString(sticks)) && props.getString("burning").equals(Integer.toString(lit))
                && props.getString("ash_layer").equals(Boolean.toString(ash > 0))
                && (front == null ? !props.contains("facing") : props.getString("facing").equals(front.getName())),
                "state at " + pos + " found " + state + " expected " + List.of(ash, sticks, lit) + " facing=" + front);
        var tag = Objects.requireNonNull(w.getBlockEntity(pos)).saveCustomOnly(w.registryAccess());
        long[] times = tag.getLongArray("Expires");
        require(tag.contains("Ash") && tag.getInt("Ash") == ash && tag.getInt("Count") == sticks && Arrays.equals(times, expires),
                "data at " + pos + " found " + tag + " expected expiry=" + Arrays.toString(expires));
        expected.put(pos, state);
    }

    private enum Moment { LEGACY, BOTH, SECOND, SPENT }
    private static long oldEnd, newEnd;

    private static void checkDrop(ServerLevel w, BlockPos pos, boolean spent) {
        var drops = w.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
        require(spent ? drops.size() == 1 && drops.getFirst().getItem().is(item("incense_ash"))
                && drops.getFirst().getItem().getCount() == 1 : drops.isEmpty(), "floor drops at " + pos + " " + drops);
    }

    private static void verifyDistant(ServerLevel w, boolean spent) {
        Map<BlockPos, BlockState> distant = new HashMap<>();
        var loose = DISTANT.south(2);
        if (!spent) {
            check(w, DISTANT, "round_bronze_ding", 1, 2, null, distant, oldEnd);
            check(w, DISTANT.east(2), "square_bronze_ding", 1, 4, null, distant, oldEnd, oldEnd, oldEnd);
            check(w, loose, "incense", 0, 1, null, distant, oldEnd);
        } else {
            check(w, DISTANT, "round_bronze_ding", 2, 1, Direction.NORTH, distant);
            check(w, DISTANT.east(2), "square_bronze_ding", 4, 1, Direction.NORTH, distant);
            require(w.isEmptyBlock(loose) && w.getBlockEntity(loose) == null, "distant ground incense remains");
            checkDrop(w, loose, true);
        }
        System.out.printf("DING_DISTANT stage=%s tick=%d spent=%s%n", STAGE, w.getGameTime(), spent);
    }

    private static void checkRefill(ServerLevel w, Map<BlockPos, BlockState> states, Moment moment) {
        var front = SEED ? null : Direction.NORTH;
        switch (moment) {
            case LEGACY -> {
                check(w, DingScene.ROUND, "round_bronze_ding", 1, 1, front, states, oldEnd);
                check(w, DingScene.SQUARE, "square_bronze_ding", 1, 2, front, states, oldEnd, oldEnd);
            }
            case BOTH -> {
                check(w, DingScene.ROUND, "round_bronze_ding", 1, 3, front, states, oldEnd, newEnd);
                check(w, DingScene.SQUARE, "square_bronze_ding", 1, 4, front, states, oldEnd, oldEnd, newEnd);
            }
            case SECOND -> {
                check(w, DingScene.ROUND, "round_bronze_ding", 2, 2, front, states, newEnd);
                check(w, DingScene.SQUARE, "square_bronze_ding", 3, 2, front, states, newEnd);
            }
            case SPENT -> {
                check(w, DingScene.ROUND, "round_bronze_ding", 3, 1, front, states);
                check(w, DingScene.SQUARE, "square_bronze_ding", 4, 1, front, states);
            }
        }
    }

    private record Snapshot(Moment moment, Map<BlockPos, BlockState> states) {}
    private static Snapshot verify(ServerLevel w, Moment moment) {
        boolean oldOut = moment == Moment.SECOND || moment == Moment.SPENT;
        var states = new LinkedHashMap<BlockPos, BlockState>();
        for (var v : VESSELS) {
            if (!v.legacy() && moment == Moment.LEGACY) continue;
            int spent = (v.legacy() ? oldOut : moment == Moment.SPENT) ? v.lit : 0;
            var front = SEED ? null : v.legacy() ? Direction.NORTH : v.front;
            long[] deadlines = new long[v.lit - spent];
            Arrays.fill(deadlines, v.legacy() ? oldEnd : newEnd);
            check(w, v.pos, v.name(), Math.min(v.capacity, v.ash + spent), v.sticks - spent, front, states, deadlines);
        }
        checkRefill(w, states, moment);
        check(w, UNLIT, "incense", 0, 1, null, states);
        if (oldOut) {
            require(w.isEmptyBlock(LIT) && w.getBlockEntity(LIT) == null, "spent ground incense remains");
            states.put(LIT, w.getBlockState(LIT));
        } else check(w, LIT, "incense", 0, 1, null, states, oldEnd);
        checkDrop(w, LIT, oldOut);
        var barrel = (Container) w.getBlockEntity(BARREL);
        for (int i = 0; i < barrel.getContainerSize(); i++) {
            var wanted = i < STORED.length ? sample(STORED[i]) : ItemStack.EMPTY;
            require(ItemStack.matches(barrel.getItem(i), wanted), "barrel slot " + i + " found " + barrel.getItem(i));
        }
        System.out.printf("DING_SERVER stage=%s tick=%d vessels=%d oldEnd=%d newEnd=%d moment=%s stored=%d%n",
                STAGE, w.getGameTime(), states.size() - 2, oldEnd, newEnd, moment, STORED.length);
        return new Snapshot(moment, Map.copyOf(states));
    }

    // Only immutable snapshots cross from the integrated server to the client.
    private static volatile Snapshot expected;
    private static volatile boolean ready;
    private static volatile Moment seen;
    private static boolean opened, initialized, finished;
    private static int ticks, wait, stable;
    private static long visitStart, loadedAt, releasedAt;
    private static final Path seedMarker = Path.of("seed.ok"), upgradeMarker = Path.of("upgrade.ok");

    private static void loadDistant(ServerLevel w) {
        require(!w.hasChunkAt(DISTANT), "distant chunk loaded before visit");
        w.setChunkForced(DISTANT.getX() >> 4, DISTANT.getZ() >> 4, true);
        visitStart = w.getGameTime();
    }

    @SubscribeEvent public static void server(ServerTickEvent.Post event) {
        if (!ready || finished) return;
        var server = event.getServer();
        var w = server.overworld();
        long now = w.getGameTime();
        if (!initialized) {
            initialized = true;
            var player = server.getPlayerList().getPlayers().getFirst();
            if (!SEED) {
                require(!w.hasChunkAt(DISTANT), "distant chunk unexpectedly loaded");
                require(COOLED ? now > newEnd : now < oldEnd, "unexpected save time " + now);
            }
            if (COOLED) loadDistant(w);
            else if (RESTART) {
                DingScene.view(player);
                expected = verify(w, Moment.BOTH);
            } else {
                if (SEED) oldEnd = now + LIFE;
                else {
                    verify(w, Moment.LEGACY);
                    newEnd = now + LIFE;
                }
                populate(player);
                if (!SEED) {
                    expected = verify(w, Moment.BOTH);
                    finished = true;
                }
            }
            return;
        }
        if (visitStart != 0) {
            require(now - visitStart < 600, "distant chunk did not complete its load/unload cycle");
            if (releasedAt != 0) {
                if (now - releasedAt < 40 || w.hasChunkAt(DISTANT) || w.areEntitiesLoaded(ChunkPos.asLong(DISTANT))) return;
                System.out.printf("DING_UNLOADED stage=%s tick=%d%n", STAGE, now);
                expected = verify(w, SEED ? Moment.LEGACY : Moment.SPENT);
                finished = true;
                return;
            }
            if (!w.areEntitiesLoaded(ChunkPos.asLong(DISTANT)) || !w.isPositionEntityTicking(DISTANT)) return;
            if (loadedAt == 0) loadedAt = now;
            if (now - loadedAt < 20) return;
            System.out.printf("DING_VISIT stage=%s loadTicks=%d activeTicks=%d%n", STAGE, loadedAt - visitStart, now - loadedAt);
            verifyDistant(w, !SEED);
            w.setChunkForced(DISTANT.getX() >> 4, DISTANT.getZ() >> 4, false);
            releasedAt = now;
            return;
        }
        // Run actual scheduled ticks, pausing the sprint so the client can see each group expire.
        Moment acknowledged = seen;
        if (acknowledged != null) {
            long end = acknowledged == Moment.BOTH ? oldEnd : newEnd;
            require(now < end - 1, "too late to observe " + end);
            seen = null;
            server.tickRateManager().requestGameToSprint(Math.toIntExact(end - now + 1));
        }
        if (now == oldEnd - 1) verify(w, Moment.BOTH);
        if (now == oldEnd) expected = verify(w, Moment.SECOND);
        if (now == newEnd - 1) verify(w, Moment.SECOND);
        if (now == newEnd) {
            verify(w, Moment.SPENT);
            loadDistant(w);
        }
    }

    private static void open(Minecraft mc, TitleScreen title) throws Exception {
        require(!Files.exists(Path.of(STAGE + ".ok")), "stage already completed");
        mc.options.hideGui = true;
        mc.options.fov().set(47);
        if (SEED) {
            require(!Files.exists(Path.of("saves", WORLD)), "refusing to replace an existing world");
            var rules = new GameRules();
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            var settings = new LevelSettings(WORLD, GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(271228, false, false),
                    r -> r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(), title);
        } else {
            oldEnd = Long.parseLong(Files.readString(seedMarker));
            if (RESTART || COOLED) newEnd = Long.parseLong(Files.readString(upgradeMarker));
            if (COOLED) require(Files.isRegularFile(Path.of("restart.ok")), "missing previous restart");
            require(Files.isRegularFile(Path.of("saves", WORLD, "level.dat")), "missing test save");
            mc.createWorldOpenFlows().openWorld(WORLD, () -> { throw new IllegalStateException("failed to open test save"); });
        }
    }

    @SubscribeEvent public static void client(ClientTickEvent.Post event) throws Exception {
        var mc = Minecraft.getInstance();
        if (!opened && mc.screen instanceof TitleScreen title && mc.getOverlay() == null) {
            opened = true;
            open(mc, title);
            return;
        }
        if (!opened) return;
        require(++wait < 3600, "timed out at " + mc.screen + " ready=" + ready + " seen=" + seen);
        if (mc.player == null || mc.level == null || mc.screen != null || mc.getSingleplayerServer() == null) return;
        if (++ticks == ("upgrade".equals(STAGE) ? 140 : 40)) ready = true;
        var snapshot = expected;
        if (snapshot == null) return;
        for (var e : snapshot.states.entrySet()) {
            if (!mc.level.hasChunkAt(e.getKey()) || mc.level.getBlockState(e.getKey()) != e.getValue()) {
                stable = 0;
                if (wait > 3200) throw new IllegalStateException("client at " + e.getKey() + " found "
                        + mc.level.getBlockState(e.getKey()) + " expected " + e.getValue());
                return;
            }
        }
        if (RESTART && ++stable < 28) return;
        System.out.printf("DING_CLIENT stage=%s moment=%s synced=%d%n", STAGE, snapshot.moment, snapshot.states.size());
        expected = null;
        stable = 0;
        if (RESTART) {
            DingScene.capture(mc, snapshot.moment.name());
            if (snapshot.moment != Moment.SPENT) {
                seen = snapshot.moment;
                return;
            }
        }
        Files.writeString(Path.of(STAGE + ".ok"), Long.toString(SEED ? oldEnd : newEnd), StandardOpenOption.CREATE_NEW);
        System.out.println("DING_OK " + STAGE + " save=" + WORLD);
        mc.stop();
    }
}
