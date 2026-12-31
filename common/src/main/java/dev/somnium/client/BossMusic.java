package dev.somnium.client;

import dev.somnium.Somnium;
import java.util.stream.Stream;

import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.MusicBoxBlockEntity;
import dev.somnium.boss.bogeyman.RoomLayout;
import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.waker.Waker;
import dev.somnium.mixin.client.ClientLevelAccessor;
import dev.somnium.mixin.client.LevelEventHandlerAccessor;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.Music;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Cada chefe tem faixa própria. O jogo só faz isso para o Dragão, no End. */
public final class BossMusic {
    public static final Music WEAVER = track("music.boss"), BOGEYMAN = track("music.bogeyman"), WAKER = track("music.waker"), SANDMAN = track("music.sandman"), WATCHMAKER = track("music.watchmaker"), DOUBLE = track("music.the_double"), AWAKENED = track("music.awakened_weaver");
    /** Na Torre, com ele dormindo. */
    public static final Music TOWER = new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SomniumSounds.of("music.dawn_tower")), 600, 1800, true);
    /** No Casarão, fora da luta. */
    public static final Music MANOR = new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SomniumSounds.of("music.manor")), 300, 600, true);
    /** No Castelo, com ele dormindo. */
    public static final Music CASTLE = new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SomniumSounds.of("music.sand_castle")), 600, 1800, true);
    /** Na Catedral não há música: só um tique-taque que nunca completa, que emenda em si mesmo. */
    public static final Music CATHEDRAL = track("music.still_cathedral");
    /** Na Casa do Lago, em cima e embaixo. */
    public static final Music LAKE = new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SomniumSounds.of("music.mirror_house")), 600, 1800, true);
    private static final double LAKE_REACH = 32, TOWER_REACH = 28, CASTLE_REACH = 42, CATHEDRAL_REACH = 42;
    /** Os cantos da casa a partir da caixa de música do Quarto, que na planta fica em 24, 19, 29. O jardim fica de fora. */
    private static final Vec3i MANOR_LOW = new Vec3i(-23, -19, -24), MANOR_HIGH = new Vec3i(23, 39, 15);
    private static final int MANOR_CHUNKS = 3;

    private BossMusic() {}

    private static Music track(String sound) { return new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SomniumSounds.of(sound)), 0, 0, true); }

    public static @Nullable Music pick(Minecraft mc, @Nullable Music normal) { 
        if (Hush.on(mc.player)) return null;
        Music fight = fight(mc);
        if (fight == null && isNear(mc, Waker.class, TOWER_REACH)) return TOWER;
        if (fight == null && isNear(mc, Sandman.class, CASTLE_REACH)) return CASTLE;
        if (fight == null && isNear(mc, dev.somnium.boss.watchmaker.Watchmaker.class, CATHEDRAL_REACH)) return CATHEDRAL;
        if (fight == null && isNear(mc, dev.somnium.boss.mirror.TheDouble.class, LAKE_REACH)) return LAKE;
        AABB manor = fight == null ? manor(mc) : null;
        if (manor != null) {
            // Quem ficou nos outros cômodos não vê a barra, mas a luta é na mesma casa.
            for (var entity : mc.level.entitiesForRendering()) if (entity instanceof Bogeyman) return BOGEYMAN;
            if (!isSongPlaying(mc, manor)) return MANOR;
            mc.getMusicManager().stopPlaying(MANOR); // a caixinha toca este mesmo tema, e os dois juntos se atropelam
            return null;
        }
        return choose(normal, fight, Stream.of(WEAVER, BOGEYMAN, WAKER, SANDMAN, WATCHMAKER, DOUBLE, AWAKENED, TOWER, CASTLE, CATHEDRAL, LAKE).anyMatch(mc.getMusicManager()::isPlayingMusic));
    }

    /** A barra diz que há luta; quem está à vista diz com quem. */
    private static @Nullable Music fight(Minecraft mc) {
        if (mc.level == null || !mc.gui.hud.getBossOverlay().shouldPlayMusic()) return null;
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof dev.somnium.boss.NightmareWeaver boss && boss.isAwake()) return AWAKENED;
            if (entity instanceof Bogeyman) return BOGEYMAN;
            if (entity instanceof Waker boss && boss.act() != Waker.Act.SLEEP) return WAKER;
            if (entity instanceof Sandman boss && boss.act() != Sandman.Act.SLEEP && boss.act() != Sandman.Act.REST) return SANDMAN;
            if (entity instanceof dev.somnium.boss.mirror.TheDouble boss && boss.act() != dev.somnium.boss.mirror.TheDouble.Act.MIRROR && boss.act() != dev.somnium.boss.mirror.TheDouble.Act.REST) return DOUBLE;
            if (entity instanceof dev.somnium.boss.watchmaker.Watchmaker boss && boss.act() != dev.somnium.boss.watchmaker.Watchmaker.Act.WORK && boss.act() != dev.somnium.boss.watchmaker.Watchmaker.Act.REST) return WATCHMAKER;
        }
        return mc.level.dimension() == Somnium.INSOMNIA_PLANE ? WEAVER : null;
    }

    /** O chefe dorme no alto do lugar dele, e o jogo o mostra a quem está em qualquer andar. */
    private static boolean isNear(Minecraft mc, Class<?> boss, double reach) {
        if (mc.level == null || mc.player == null) return false;
        for (var entity : mc.level.entitiesForRendering()) if (boss.isInstance(entity) && entity.position().subtract(mc.player.position()).horizontalDistance() < reach) return true;
        return false;
    }

    /** A casa em que o jogador está. O cliente não conhece construções, mas toda casa tem a caixa de música do Quarto, sempre no mesmo ponto. */
    private static @Nullable AABB manor(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.level.dimension() != Somnium.INSOMNIA_PLANE) return null;
        ChunkPos here = mc.player.chunkPosition();
        for (int x = -MANOR_CHUNKS; x <= MANOR_CHUNKS; x++) for (int z = -MANOR_CHUNKS; z <= MANOR_CHUNKS; z++)
            for (var entity : mc.level.getChunk(here.x() + x, here.z() + z).getBlockEntities().values()) {
                if (!(entity instanceof MusicBoxBlockEntity box)) continue;
                AABB house = AABB.encapsulatingFullBlocks(RoomLayout.at(box.getBlockPos(), box.facing(), MANOR_LOW), RoomLayout.at(box.getBlockPos(), box.facing(), MANOR_HIGH));
                if (house.contains(mc.player.position())) return house;
            }
        return null;
    }

    private static boolean isSongPlaying(Minecraft mc, AABB house) {
        var songs = ((LevelEventHandlerAccessor) ((ClientLevelAccessor) mc.level).somnium$events()).somnium$songs();
        return songs.entrySet().stream().anyMatch(song -> house.contains(Vec3.atCenterOf(song.getKey())) && mc.getSoundManager().isActive(song.getValue()));
    }

    /** Terminada a luta, a música do lugar entra cortando a do chefe, que senão tocaria até o fim. */
    public static @Nullable Music choose(@Nullable Music normal, @Nullable Music fight, boolean bossTrackPlaying) {
        if (fight != null) return fight;
        return normal != null && bossTrackPlaying ? new Music(normal.sound(), normal.minDelay(), normal.maxDelay(), true) : normal;
    }
}
