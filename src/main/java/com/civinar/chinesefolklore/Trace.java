package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.BitSet;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** A bounded raster is sufficient for coverage. Strokes and undo history stay client-side. */
record Trace(int menuId, int pattern, byte[] ink) implements CustomPacketPayload {
    static final int W = 54, H = 100;
    static final Type<Trace> TYPE = new Type<>(id("trace"));
    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(TYPE, StreamCodec.composite(ByteBufCodecs.VAR_INT, Trace::menuId,
                ByteBufCodecs.VAR_INT, Trace::pattern, ByteBufCodecs.byteArray((W * H + 7) / 8), Trace::ink, Trace::new),
                (packet, context) -> {
                    var player = context.player();
                    if (player.containerMenu instanceof FuzhouMenu menu && menu.containerId == packet.menuId
                            && menu.stillValid(player) && !player.isSpectator() && packet.pattern == menu.pattern()) {
                        menu.submit(BitSet.valueOf(packet.ink));
                    }
                });
    }
    @Override public Type<Trace> type() { return TYPE; }
    static final BitSet SEAL = draw(new int[][]{
            {9,19,17,9,26,18,35,9,44,19}, {10,27,43,27,37,35}, {19,22,19,41,36,41},
            {28,28,28,54,15,63,39,63,28,54}, {11,47,44,47}, {27,63,27,88,20,82},
            {18,71,9,81}, {36,71,45,81}});
    static final BitSet BLAST = draw(new int[][]{
            {9,14,44,14}, {17,8,17,24}, {36,8,36,24}, {26,20,14,41,27,41,19,56,41,33,28,33,35,20},
            {11,56,18,64}, {44,56,36,64}, {27,54,27,69,10,86}, {27,69,44,86}, {21,89,33,89}});
    static final BitSet REVEAL = draw(new int[][]{
            {9,14,27,8,44,14},{27,8,27,25},{11,24,43,24},{8,43,27,30,46,43,27,56,8,43},
            {27,35,34,43,27,51,20,43,27,35},{27,57,27,85,20,80},{12,64,42,64},{16,71,9,85},{37,71,45,85}});
    static final BitSet WARD = draw(new int[][]{
            {9,14,20,20,27,8,34,20,45,14},{27,9,27,29},{7,41,27,26,47,41},{12,44,42,44},
            {17,44,17,66,37,66,37,44},{11,55,43,55},{27,40,27,90,20,84},{19,73,10,82},{35,73,44,82}});
    static final BitSet SWIFT = draw(new int[][]{
            {9,14,17,20,27,8,37,20,45,14},{27,9,27,27},{11,28,42,28,32,45,18,45,23,36},
            {9,53,44,53},{27,46,27,64,13,78,8,78},{27,64,42,81,47,76},{21,88,31,79},{14,61,7,66}});
    static final BitSet CLEANSE = draw(new int[][]{
            {9,14,18,20,27,9,36,20,45,14},{27,10,27,41},{12,28,42,28},{10,53,27,37,44,53},
            {17,51,37,51,27,63,27,87},{18,61,9,70,18,78},{36,61,45,70,36,78},{17,87,37,87}});
    static final BitSet GUARD = draw(new int[][]{
            {9,14,27,8,45,14},{27,8,27,25},{9,26,45,26,45,56,37,70,27,81,17,70,9,56,9,26},
            {17,37,37,37},{17,50,37,50},{27,33,27,66},{18,88,36,88}});
    static final BitSet THUNDER = draw(new int[][]{
            {9,14,45,14},{27,9,27,36},{8,33,8,22,46,22,46,33},{15,30,19,34},{39,30,35,34},
            {14,43,40,43,40,60,14,60,14,43},{14,51,40,51},{27,43,27,60,16,74,33,74,23,90},{41,68,45,78}});
    static BitSet guide(int pattern) {
        return switch (Pattern.ALL[pattern]) {
            case SEAL -> SEAL; case BLAST -> BLAST; case REVEAL -> REVEAL; case WARD -> WARD;
            case SWIFT -> SWIFT; case CLEANSE -> CLEANSE; case GUARD -> GUARD; case THUNDER -> THUNDER;
        };
    }
    private static BitSet draw(int[][] strokes) {
        var points = new BitSet(W * H);
        for (int[] s : strokes) for (int i = 2; i < s.length; i += 2) line(points, s[i-2], s[i-1], s[i], s[i+1]);
        return points;
    }
    static void line(BitSet points, int x, int y, int endX, int endY) {
        int dx = endX - x, dy = endY - y, steps = Math.max(1, Math.max(Math.abs(dx), Math.abs(dy)));
        for (int i = 0; i <= steps; i++) points.set(x + Math.round(dx * i / (float)steps) + W * (y + Math.round(dy * i / (float)steps)));
    }
    static boolean near(BitSet target, int index, int r) {
        int x = index % W, y = index / W;
        for (int j = Math.max(0, y-r); j <= Math.min(H-1, y+r); j++) {
            int first = target.nextSetBit(j * W + Math.max(0, x-r));
            if (first >= 0 && first <= j * W + Math.min(W-1, x+r)) return true;
        }
        return false;
    }
    static int coverage(BitSet goal, BitSet ink, int r) {
        return (int)(goal.stream().filter(p -> near(ink, p, r)).count() * 100 / goal.cardinality());
    }
    static boolean passes(int pattern, BitSet ink, int r) {
        BitSet goal = guide(pattern);
        return !ink.isEmpty() && ink.length() <= W * H && ink.cardinality() >= goal.cardinality() / 2
                && coverage(goal, ink, r) >= 85 && coverage(ink, goal, r) >= 85;
    }
}
