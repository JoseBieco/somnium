package dev.somnium.boss.awake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import dev.somnium.boss.AwakenedRules;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverArena;
import dev.somnium.boss.watchmaker.Memory;
import dev.somnium.boss.watchmaker.WatchHubBlockEntity;
import dev.somnium.boss.watchmaker.WatchmakerRules;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Do Relojoeiro: uma Volta. Duas engrenagens quebradas a travam; senão, os últimos segundos se desfazem para os dois lados, e fica o Eco de cada um. */
public final class BackTurn implements Borrowed {
    private static final int GEARS = 3;
    private static final double GEAR_RING = 8, HAND = 11;

    private final Map<UUID, Memory> memories = new HashMap<>();
    private final Memory his = new Memory();
    private final List<BorrowedPiece> gears = new ArrayList<>();
    private boolean over;

    @Override
    public void hurt(ServerPlayer by, Memory.Blow blow) { if (!over) memories.computeIfAbsent(by.getUUID(), id -> new Memory()).blow(blow); }

    @Override
    public void tick(NightmareWeaver boss, ServerLevel level, int tick) {
        if (over) return;
        if (tick == 0) {
            for (int i = 0; i < GEARS; i++) {
                double angle = (i + 0.25) * Math.TAU / GEARS;
                gears.add(BorrowedPiece.raise(SomniumEntities.WEAVER_GEAR, level, boss, WeaverArena.above(boss.center(), 0).add(Math.cos(angle) * GEAR_RING, 0, Math.sin(angle) * GEAR_RING)));
            }
            boss.playSound(SomniumSounds.of("entity.watchmaker.rise"), 4, 1);
        }
        for (ServerPlayer player : boss.inside()) memories.computeIfAbsent(player.getUUID(), id -> new Memory()).record(player.position(), player.getYRot(), player.getXRot(), player.getHealth(), player.isCrouching());
        his.record(boss.position(), 0, 0, boss.getHealth(), false);
        // Um ponteiro de luz corre o Mostrador ao contrário: dá uma volta, e o tempo vai com ele.
        double angle = -Math.TAU * tick / WatchmakerRules.TURN_WARNING;
        for (double out = 2; out <= HAND; out += 0.75) {
            Vec3 at = WeaverArena.above(boss.center(), 0.15).add(Math.cos(angle) * out, 0, Math.sin(angle) * out);
            level.sendParticles(ParticleTypes.WAX_ON, true, true, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        if (tick < WatchmakerRules.TURN_WARNING) return;
        stop(boss, level);
        for (ServerPlayer player : boss.inside()) {
            Memory memory = memories.get(player.getUUID());
            if (memory != null && !memory.isEmpty()) WatchHubBlockEntity.turnBack(level, player, memory, null);
        }
        boss.setHealth(AwakenedRules.turnedBack(boss.getHealth(), his.oldest().health(), boss.getMaxHealth()));
        boss.playSound(SomniumSounds.of("entity.watchmaker.turn"), 4, 1);
    }

    @Override
    public void broke(NightmareWeaver boss, ServerLevel level) {
        if (over || gears.stream().filter(BorrowedPiece::isBroken).count() < WatchmakerRules.GEARS_TO_JAM) return;
        stop(boss, level);
        boss.playSound(SomniumSounds.of("entity.watchmaker.jam"), 4, 1);
        for (ServerPlayer player : boss.inside()) player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.watchmaker.jammed"));
        boss.open(WatchmakerRules.JAM_TICKS, WeaverArena.above(boss.center(), 1), false);
    }

    @Override
    public void stop(NightmareWeaver boss, ServerLevel level) {
        over = true;
        for (BorrowedPiece gear : gears) gear.vanish(level);
    }
}
