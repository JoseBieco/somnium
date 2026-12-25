package dev.somnium.client;

import dev.somnium.Somnium;
import java.util.stream.Stream;

import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.waker.Waker;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.Music;
import org.jspecify.annotations.Nullable;

/** Cada chefe tem faixa própria. O jogo só faz isso para o Dragão, no End. */
public final class BossMusic {
    public static final Music WEAVER = track("music.boss"), BOGEYMAN = track("music.bogeyman"), WAKER = track("music.waker");
    /** Na Torre, com ele dormindo. */
    public static final Music TOWER = new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SomniumSounds.of("music.dawn_tower")), 600, 1800, true);
    private static final double TOWER_REACH = 28;

    private BossMusic() {}

    private static Music track(String sound) { return new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SomniumSounds.of(sound)), 0, 0, true); }

    public static @Nullable Music pick(Minecraft mc, @Nullable Music normal) { 
        if (Hush.on(mc.player)) return null;
        Music fight = fight(mc);
        if (fight == null && isAtTower(mc)) return TOWER;
        return choose(normal, fight, Stream.of(WEAVER, BOGEYMAN, WAKER, TOWER).anyMatch(mc.getMusicManager()::isPlayingMusic));
    }

    /** A barra diz que há luta; quem está à vista diz com quem. */
    private static @Nullable Music fight(Minecraft mc) {
        if (mc.level == null || !mc.gui.hud.getBossOverlay().shouldPlayMusic()) return null;
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof Bogeyman) return BOGEYMAN;
            if (entity instanceof Waker boss && boss.act() != Waker.Act.SLEEP) return WAKER;
        }
        return mc.level.dimension() == Somnium.INSOMNIA_PLANE ? WEAVER : null;
    }

    /** Ele dorme no alto da Torre, e o jogo o mostra a quem está em qualquer andar. */
    private static boolean isAtTower(Minecraft mc) {
        if (mc.level == null || mc.player == null) return false;
        for (var entity : mc.level.entitiesForRendering()) if (entity instanceof Waker boss && boss.position().subtract(mc.player.position()).horizontalDistance() < TOWER_REACH) return true;
        return false;
    }

    /** Terminada a luta, a música do lugar entra cortando a do chefe, que senão tocaria até o fim. */
    public static @Nullable Music choose(@Nullable Music normal, @Nullable Music fight, boolean bossTrackPlaying) {
        if (fight != null) return fight;
        return normal != null && bossTrackPlaying ? new Music(normal.sound(), normal.minDelay(), normal.maxDelay(), true) : normal;
    }
}
