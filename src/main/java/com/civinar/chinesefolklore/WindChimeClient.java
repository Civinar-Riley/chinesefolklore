package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/** One budget per listener, including chimes played by other players. No level or block references. */
@EventBusSubscriber(modid=ID, value=Dist.CLIENT)
public final class WindChimeClient {
    private static final ResourceLocation CHIME = id("wind_chime");
    private static long nextStrike, nextBreeze;

    @SubscribeEvent public static void limit(PlaySoundEvent event) {
        var sound = event.getSound();
        if (sound == null || !CHIME.equals(sound.getLocation())) return;
        long now = Util.getMillis();
        boolean breeze = sound.getSource() == SoundSource.AMBIENT;
        if (now < (breeze ? nextBreeze : nextStrike)) {
            event.setSound(null);
            return;
        }
        // A random ambient sound must never silence the player's first deliberate click.
        if (!breeze) nextStrike = now + 950;
        nextBreeze = now + 6000;
    }
}
