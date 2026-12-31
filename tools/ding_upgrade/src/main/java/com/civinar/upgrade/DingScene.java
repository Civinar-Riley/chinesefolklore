package com.civinar.upgrade;

import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** A fixed camera and a pair of plinths for the two-phase burn, built in the old save. */
final class DingScene {
    static final BlockPos ROUND = new BlockPos(1, -59, 20);
    static final BlockPos SQUARE = new BlockPos(-1, -59, 20);

    private static void put(ServerLevel world, int x, int y, int z, String block) {
        var id = ResourceLocation.fromNamespaceAndPath("chinese_folklore", block);
        world.setBlockAndUpdate(new BlockPos(x, -60 + y, z), BuiltInRegistries.BLOCK.getOptional(id).orElseThrow().defaultBlockState());
    }

    static void build(ServerLevel world) {
        for (int x = -6; x <= 6; x++) {
            for (int z = 15; z <= 24; z++) put(world, x, -1, z, z == 22 ? "polished_bluestone" : "bluestone");
            for (int y = 0; y <= 5; y++) put(world, x, y, 24, y == 0 ? "blue_bricks" : "lime_wall");
            put(world, x, 0, 23, "blue_bricks");
            put(world, x, 3, 23, "dark_oak_carved_beam");
            if (Math.abs(x) == 3 || x == 0) {
                for (int y = 0; y <= 2; y++) put(world, x, y, 23, "vermilion_pillar");
            }
        }
        for (int s : new int[]{-1, 1}) {
            put(world, s, 0, 20, "cloud_stone_bricks");
            put(world, 3 * s, 3, 22, "peach_planks");
            put(world, 3 * s, 2, 22, "peach_lantern");
        }
    }

    static void view(ServerPlayer player) {
        player.setGameMode(GameType.SPECTATOR);
        player.connection.teleport(.5, -57.7 - player.getEyeHeight(), 17.3, 0, 12);
    }

    static void capture(Minecraft mc, String name) throws Exception {
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(new File(name + ".png"));
        }
    }
}
