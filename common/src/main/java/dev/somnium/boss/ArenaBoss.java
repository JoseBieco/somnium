package dev.somnium.boss;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import dev.somnium.entity.NightmareMonster;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Um chefe preso à arena dele, que um {@link BossHost} cria e apaga: nada além dele mesmo o move. */
public abstract class ArenaBoss extends NightmareMonster {
    private static final float TURN = 20;

    private final ServerBossEvent bar;

    protected ArenaBoss(EntityType<? extends ArenaBoss> type, Level level, BossEvent.BossBarColor color) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        bar = new ServerBossEvent(UUID.randomUUID(), getDisplayName(), color, BossEvent.BossBarOverlay.PROGRESS);
        bar.setPlayBossMusic(true);
    }

    /** Quem ele pode ferir. */
    public abstract List<ServerPlayer> targets();

    public @Nullable ServerPlayer target() { return targets().stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null); }

    public void faceTarget() {
        if (target() != null) face(target().position());
    }

    public void face(Vec3 spot) { face(spot, TURN); }

    /** @param most quantos graus ele pode virar neste tick */
    public void face(Vec3 spot, float most) {
        double dx = spot.x - getX(), dz = spot.z - getZ();
        if (dx * dx + dz * dz < 0.01) return;
        setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, most));
        yBodyRot = yHeadRot = getYRot();
    }

    /** Desliza até lá, para chegar em {@code ticks}. */
    public void glide(Vec3 to, int ticks) {
        if (ticks > 0) setPos(position().add(to.subtract(position()).scale(1.0 / ticks)));
    }

    protected void updateBar(List<ServerPlayer> here) {
        bar.setProgress(getHealth() / getMaxHealth());
        for (ServerPlayer player : List.copyOf(bar.getPlayers())) if (!here.contains(player)) bar.removePlayer(player);
        here.forEach(bar::addPlayer);
    }

    protected void clearBar() { bar.removeAllPlayers(); }

    /** Partícula que é aviso, não enfeite: aparece mesmo com as partículas do jogo no mínimo. */
    public static void signal(ServerLevel level, ParticleOptions particle, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        level.sendParticles(particle, true, true, x, y, z, count, dx, dy, dz, speed);
    }

    @Override
    protected void registerGoals() {}

    /** Só se move por conta própria: vara de pescar, explosão e Levitação não o tiram do lugar. */
    @Override
    public void travel(Vec3 input) {}

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    protected boolean canRide(Entity vehicle) { return false; }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) { return false; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        clearBar();
    }
}
