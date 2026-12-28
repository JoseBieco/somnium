package dev.somnium.entity;

import java.util.function.Consumer;
import java.util.function.Predicate;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.phys.Vec3;

/** Ouve bloco quebrado e colocado por jogador. Agachar não abafa isso. */
final class NoiseEar implements GameEventListener {
    private final PositionSource source;
    private final int radius;
    private final Predicate<Player> minds;
    private final Consumer<Vec3> heard;

    NoiseEar(Mob mob, double radius, Predicate<Player> minds, Consumer<Vec3> heard) {
        source = new EntityPositionSource(mob, mob.getEyeHeight());
        this.radius = (int) radius;
        this.minds = minds;
        this.heard = heard;
    }

    @Override
    public PositionSource getListenerSource() { return source; }

    @Override
    public int getListenerRadius() { return radius; }

    @Override
    public boolean handleGameEvent(ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 where) {
        if (!event.is(GameEvent.BLOCK_PLACE) && !event.is(GameEvent.BLOCK_DESTROY) || !(context.sourceEntity() instanceof Player player) || !minds.test(player)) return false;
        heard.accept(where);
        return true;
    }
}
