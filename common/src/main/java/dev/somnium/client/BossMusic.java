package dev.somnium.client;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.Music;
import org.jspecify.annotations.Nullable;

/** A luta com o Tecelão tem faixa própria. O jogo só faz isso para o Dragão, no End. */
public final class BossMusic {
    private BossMusic() {}

    public static Music track() { return new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SomniumSounds.of("music.boss")), 0, 0, true); }

    public static @Nullable Music pick(Minecraft mc, @Nullable Music normal) {
        boolean fighting = mc.level != null && mc.level.dimension() == Somnium.INSOMNIA_PLANE && mc.gui.hud.getBossOverlay().shouldPlayMusic();
        return choose(normal, fighting, mc.getMusicManager().isPlayingMusic(track()));
    }

    /** Terminada a luta, a música do lugar entra cortando a do chefe, que senão tocaria até o fim. */
    public static @Nullable Music choose(@Nullable Music normal, boolean fighting, boolean bossTrackPlaying) {
        if (fighting) return track();
        return normal != null && bossTrackPlaying ? new Music(normal.sound(), normal.minDelay(), normal.maxDelay(), true) : normal;
    }
}
