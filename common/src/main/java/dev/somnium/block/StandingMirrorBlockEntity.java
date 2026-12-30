package dev.somnium.block;

import java.util.ArrayDeque;
import java.util.Deque;

import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Lembra, só no cliente, onde estava quem ele vê. Nada disto vai para o disco nem para a rede. */
public class StandingMirrorBlockEntity extends BlockEntity {
    /** Quanto o reflexo demora, em ticks. */
    public static final int DELAY = 8;
    public static final double REACH = 6;

    /** @param across para o lado e @param ahead para a frente do espelho, em blocos */
    public record Glimpse(Player player, float across, float ahead, float body, float head, float pitch, float walk, float pace, boolean sneaking) {}

    private final Deque<Glimpse> seen = new ArrayDeque<>();

    public StandingMirrorBlockEntity(BlockPos pos, BlockState state) { super(SomniumBlocks.STANDING_MIRROR_ENTITY, pos, state); }

    public float yaw() { return getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot(); }

    /** Quem está mais perto e do lado do vidro. */
    public void watch(Level level) {
        Vec3 middle = Vec3.atCenterOf(worldPosition);
        Player player = null;
        double nearest = REACH;
        for (Player other : level.players()) {
            double away = other.position().add(0, 0.5, 0).distanceTo(middle);
            if (away >= nearest || other.isSpectator() || other.isInvisible() || local(other).z <= 0) continue;
            nearest = away;
            player = other;
        }
        if (player == null || !seen.isEmpty() && seen.getLast().player != player) seen.clear();
        if (player == null) return;
        Vec3 at = local(player);
        seen.addLast(new Glimpse(player, (float) at.x, (float) at.z, player.yBodyRot - yaw(), player.getYHeadRot() - player.yBodyRot, player.getXRot(), player.walkAnimation.position(), player.walkAnimation.speed(), player.getPose() == Pose.CROUCHING));
        while (seen.size() > DELAY) seen.removeFirst();
    }

    /** O Forge pergunta isto antes de desenhar: o vidro ocupa também o bloco de cima. */
    public AABB getRenderBoundingBox() { return new AABB(worldPosition).expandTowards(0, 1, 0); }

    private Vec3 local(Player player) { return player.position().subtract(Vec3.atBottomCenterOf(worldPosition)).yRot((float) Math.toRadians(yaw())); }

    /** Como ele estava há {@link #DELAY} ticks; nada enquanto o espelho ainda não o viu por tanto tempo. */
    public @Nullable Glimpse late() { return seen.size() < DELAY ? null : seen.getFirst(); }
}
