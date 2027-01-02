package dev.somnium.boss.mirror;

import java.util.List;
import java.util.UUID;

import dev.somnium.block.MirrorHubBlock;
import dev.somnium.boss.BossHost;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.registry.SomniumTriggers;
import dev.somnium.travel.SomniumSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O fecho da moldura: dono da luta com O Duplo. */
public class MirrorHubBlockEntity extends BossHost {
    public static final int FIRST_EXPERIENCE = 800, NEXT_EXPERIENCE = 250;
    /** Entre os dois toques: nem o mesmo clique, nem um de outro dia. */
    private static final int SOONEST = 10, LATEST = 200;
    private static final double HEARING = 24;
    private static final int GLITTER_TICKS = 10;

    private long asked = -LATEST;
    private @Nullable TheDouble boss;

    public MirrorHubBlockEntity(BlockPos pos, BlockState blockState) { super(SomniumBlocks.MIRROR_HUB_ENTITY, pos, blockState, "the_double", "somnium_insomnia_plane.double"); }

    public @Nullable TheDouble boss() { return boss; }

    public MirrorLayout layout() { return new MirrorLayout(worldPosition, getBlockState().getValue(MirrorHubBlock.FACING)); }

    @Override
    public List<ServerPlayer> players() {
        if (!(level instanceof ServerLevel server)) return List.of();
        MirrorLayout layout = layout();
        return server.getPlayers(player -> player.isAlive() && !player.isSpectator() && layout.isInside(player.position()));
    }

    public List<ServerPlayer> fighters() { return players().stream().filter(player -> !player.isCreative()).toList(); }

    /** Todos os desta luta que ainda estão por perto: quem sai pela porta no último instante não escapa do que já foi anunciado. */
    public List<ServerPlayer> hearers() {
        return level instanceof ServerLevel server ? server.getPlayers(player -> fighters.contains(player.getUUID()) && player.isAlive() && !player.isCreative() && !player.isSpectator() && player.position().closerThan(layout().center(), HEARING)) : List.of();
    }

    /** Toca a moldura: da primeira vez, o reflexo demora a tirar a mão; da segunda, ele não tira. */
    public void touch(ServerLevel level, ServerPlayer player) {
        if (claim(player)) {
            level.playSound(null, worldPosition, SomniumSounds.of("block.dawn_chest.open"), SoundSource.BLOCKS, 1, 1.2F);
            return;
        }
        if (isFighting() || boss == null || !layout().isInside(player.position()) || refuses(level, player)) return;
        long since = level.getGameTime() - asked;
        if (since < SOONEST) return;
        level.playSound(null, worldPosition, SomniumSounds.of("block.mirror_hub.touch"), SoundSource.BLOCKS, 1.5F, 1);
        if (since >= LATEST) {
            asked = level.getGameTime();
            boss.linger();
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.double.sure"));
            return;
        }
        asked = level.getGameTime() - LATEST;
        begin();
        boss.wake(level, DoubleRules.maxHealth(fighters().size()));
    }

    void onDefeated(ServerLevel level) {
        for (ServerPlayer player : players()) player.sendSystemMessage(Component.translatable("somnium_insomnia_plane.double.defeated"));
        // Do lado da porta, que é onde todos ficam no fim.
        Vec3 spot = layout().side(boss.position()) < 0 ? layout().mirror(boss.position()) : boss.position();
        ExperienceOrb.award(level, spot.add(0, 1, 0), win(level) ? FIRST_EXPERIENCE : NEXT_EXPERIENCE);
        reset(State.RESTING);
        fighters.clear();
    }

    @Override
    protected boolean markVictory(SomniumSavedData data, UUID player) { return data.markDoubleVictory(player); }

    @Override
    protected void celebrate(ServerPlayer player) { SomniumTriggers.DOUBLE_DEFEATED.trigger(player); }

    private void reset(State next) {
        if (!(level instanceof ServerLevel server)) return;
        if (isFighting() && next == State.READY) lose(server);
        asked = -LATEST;
        state = next;
        if (boss != null && !boss.isRemoved()) boss.settle();
        setChanged();
    }

    public void tick(ServerLevel level) {
        int near = MirrorLayout.DEPTH + 2;
        if (!level.hasChunksAt(worldPosition.getX() - near, worldPosition.getZ() - near, worldPosition.getX() + near, worldPosition.getZ() + near)) return;
        if (boss == null || boss.isRemoved()) {
            boss = null;
            if (state != State.RESTING) reset(State.READY);
            boss = TheDouble.behind(level, this);
        }
        tickRest(level);
        if (!isFighting()) {
            // há prêmio à espera de alguém
            if (!rewards.isEmpty() && level.getGameTime() % GLITTER_TICKS == 0) level.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, 3, 0.4, 0.2, 0.4, 0.01);
            return;
        }
        enlist();
        if (isAbandoned(level, fighters().isEmpty())) reset(State.READY);
    }
}
