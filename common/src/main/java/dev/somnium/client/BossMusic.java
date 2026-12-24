package dev.somnium.client;

import dev.somnium.Somnium;
import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.Music;
import org.jspecify.annotations.Nullable;

/** Cada chefe tem faixa própria. O jogo só faz isso para o Dragão, no End. */
public final class BossMusic {
    public static final Music WEAVER = track("music.boss"), BOGEYMAN = track("music.bogeyman");

    private BossMusic() {}

    private static Music track(String sound) { return new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SomniumSounds.of(sound)), 0, 0, true); }

    public static @Nullable Music pick(Minecraft mc, @Nullable Music normal) { return choose(normal, fight(mc), mc.getMusicManager().isPlayingMusic(WEAVER) || mc.getMusicManager().isPlayingMusic(BOGEYMAN)); }

    /** A barra diz que há luta; quem está à vista diz com quem. */
    private static @Nullable Music fight(Minecraft mc) {
        if (mc.level == null || !mc.gui.hud.getBossOverlay().shouldPlayMusic()) return null;
        for (var entity : mc.level.entitiesForRendering()) if (entity instanceof Bogeyman) return BOGEYMAN;
        return mc.level.dimension() == Somnium.INSOMNIA_PLANE ? WEAVER : null;
    }

    /** Terminada a luta, a música do lugar entra cortando a do chefe, que senão tocaria até o fim. */
    public static @Nullable Music choose(@Nullable Music normal, @Nullable Music fight, boolean bossTrackPlaying) {
        if (fight != null) return fight;
        return normal != null && bossTrackPlaying ? new Music(normal.sound(), normal.minDelay(), normal.maxDelay(), true) : normal;
    }
}
