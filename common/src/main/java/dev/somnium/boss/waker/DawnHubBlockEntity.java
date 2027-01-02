package dev.somnium.boss.waker;

import dev.somnium.registry.SomniumSounds;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import dev.somnium.block.DawnHubBlock;
import dev.somnium.entity.Updraft;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.travel.DreamTransitions;
import dev.somnium.travel.SomniumSavedData;
import dev.somnium.block.DawnChestBlock;
import dev.somnium.boss.BossHost;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.registry.SomniumTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O miolo do mostrador do mirante: dono da luta, do elevador e de quem já ouviu o Toque. */
public class DawnHubBlockEntity extends BossHost {
    public static final int FIRST_EXPERIENCE = 800, NEXT_EXPERIENCE = 250;
    private static final int WAKING_TICKS = 60, GLITTER_TICKS = 10;
    /** Entre o aviso e o golpe que o acorda: nem o mesmo golpe, nem um de outro dia. */
    private static final int SOONEST = 10, LATEST = 200;
    /** De onde sai cada coluna de ar do torreão, a partir do fundo. */
    private static final int[] DRAFTS = {1, 23, 29};
    private static final int NEAR = 16;
    private static final double HEARING = 32;

    private long poked = -LATEST;
    private boolean reached;
    private @Nullable Waker boss;
    /** Quantos Toques cada um já ouviu nesta luta. */
    private final Map<UUID, Integer> marks = new HashMap<>();
    private final Set<UUID> explained = new HashSet<>();

    public DawnHubBlockEntity(BlockPos pos, BlockState blockState) { super(SomniumBlocks.DAWN_HUB_ENTITY, pos, blockState, "waker", "somnium_insomnia_plane.waker"); }

    public @Nullable Waker boss() { return boss; }

    public int marks(UUID player) { return marks.getOrDefault(player, 0); }

    public Direction facing() { return getBlockState().getValue(DawnHubBlock.FACING); }

    public Vec3 center() { return TowerLayout.center(worldPosition); }

    @Override
    public List<ServerPlayer> players() {
        return level instanceof ServerLevel server ? server.getPlayers(player -> player.isAlive() && !player.isSpectator() && TowerLayout.isInside(worldPosition, player.position())) : List.of();
    }

    public List<ServerPlayer> fighters() { return players().stream().filter(player -> !player.isCreative()).toList(); }

    /** Quem ouve o Toque: todos os desta luta que ainda estão por perto, também na escada ou num buraco do piso. */
    private List<ServerPlayer> hearers(ServerLevel level) {
        return level.getPlayers(player -> fighters.contains(player.getUUID()) && player.isAlive() && !player.isCreative() && !player.isSpectator() && player.position().closerThan(center(), HEARING));
    }

    /** Um golpe num sino enquanto ele dorme: o primeiro pergunta, o segundo acorda. */
    void poke(ServerLevel level, ServerPlayer player) {
        if (!TowerLayout.isInside(worldPosition, player.position())) return; // a vida dele conta quem está no mirante
        if (refuses(level, player)) return;
        long since = level.getGameTime() - poked;
        if (since < SOONEST) return;
        if (since >= LATEST) level.playSound(null, worldPosition, SomniumSounds.of("entity.waker.mute"), SoundSource.HOSTILE, 1.5F, 1.2F);
        if (since >= LATEST) {
            poked = level.getGameTime();
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.waker.sure"));
            return;
        }
        poked = level.getGameTime() - LATEST;
        begin();
        marks.clear();
        explained.clear();
        boss.wake(WakerRules.maxHealth(fighters().size()));
    }

    /** O primeiro Toque que cada um ouve na luta diz o que fazer. */
    void explainRing(ServerLevel level) { for (ServerPlayer player : hearers(level)) if (explained.add(player.getUUID())) player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.waker.both_bells")); }

    /** Ninguém calou o Toque: cada olho abre um pouco, e no terceiro a pessoa acorda. */
    void mark(ServerLevel level) {
        for (ServerPlayer player : hearers(level)) {
            int heard = marks.merge(player.getUUID(), 1, Integer::sum);
            if (heard < WakerRules.MARKS) {
                player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.waker.mark", heard, WakerRules.MARKS));
                continue;
            }
            marks.remove(player.getUUID());
            player.removeEffect(SomniumEffects.WAKING);
            SomniumTriggers.WOKEN.trigger(player);
            SomniumSavedData.get(level.getServer()).setWakeBed(player.getUUID(), TowerLayout.at(worldPosition, facing(), TowerLayout.BED));
            DreamTransitions.leave(player);
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.waker.woken"));
        }
    }

    void onDefeated(ServerLevel level) {
        for (ServerPlayer player : players()) player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.waker.defeated"));
        level.playSound(null, worldPosition, SomniumSounds.of("entity.waker.yawn"), SoundSource.HOSTILE, 2, 0.8F);
        ExperienceOrb.award(level, center().add(0, 1, 0), win(level) ? FIRST_EXPERIENCE : NEXT_EXPERIENCE);
        reset(State.RESTING);
        fighters.clear();
    }

    @Override
    protected boolean markVictory(SomniumSavedData data, UUID player) { return data.markWakerVictory(player); }

    @Override
    protected void celebrate(ServerPlayer player) { SomniumTriggers.WAKER_DEFEATED.trigger(player); }

    @Override
    public boolean claim(ServerPlayer player) {
        if (!super.claim(player)) return false;
        level.playSound(null, chest(), SomniumSounds.of("block.dawn_chest.open"), SoundSource.BLOCKS, 1.5F, 1);
        return true;
    }

    private BlockPos chest() { return TowerLayout.at(worldPosition, facing(), TowerLayout.CHEST); }

    /** A tampa fica aberta enquanto alguém não veio buscar a parte dele. */
    private void tendChest(ServerLevel level) {
        BlockPos chest = chest();
        BlockState state = level.getBlockState(chest);
        if (!state.is(SomniumBlocks.DAWN_CHEST)) return;
        boolean open = !rewards.isEmpty() && !isFighting();
        if (state.getValue(DawnChestBlock.OPEN) != open) level.setBlockAndUpdate(chest, state.setValue(DawnChestBlock.OPEN, open));
        if (open && level.getGameTime() % GLITTER_TICKS == 0) level.sendParticles(ParticleTypes.WAX_ON, chest.getX() + 0.5, chest.getY() + 1, chest.getZ() + 0.5, 4, 0.3, 0.2, 0.3, 0);
    }

    private void reset(State next) {
        if (isFighting() && next == State.READY && level instanceof ServerLevel server) lose(server);
        state = next;
        if (level instanceof ServerLevel server) hearers(server).forEach(player -> player.removeEffect(SomniumEffects.WAKING));
        marks.clear();
        poked = -LATEST;
        if (boss != null && !boss.isRemoved()) boss.sleep();
        setChanged();
    }

    public void tick(ServerLevel level) {
        if (!level.hasChunksAt(worldPosition.getX() - NEAR, worldPosition.getZ() - NEAR, worldPosition.getX() + NEAR, worldPosition.getZ() + NEAR)) return;
        if (boss == null || boss.isRemoved()) {
            boss = null;
            if (isFighting()) reset(State.READY);
            boss = Waker.asleep(level, this);
        }
        if (!reached && !players().isEmpty()) {
            reached = true;
            Vec3 shaft = Vec3.atBottomCenterOf(TowerLayout.at(worldPosition, facing(), TowerLayout.SHAFT));
            for (int up : DRAFTS) Updraft.spawn(level, shaft.add(0, up, 0), Updraft.PERMANENT);
            setChanged();
        }
        tickRest(level);
        tendChest(level);
        if (!isFighting()) return;
        enlist();
        hearers(level).forEach(this::showMarks);
        if (isAbandoned(level, fighters().isEmpty())) reset(State.READY);
    }

    /** O olho na tela segue um efeito curto, renovado aqui: some sozinho para quem sai. */
    private void showMarks(ServerPlayer player) {
        int heard = marks(player.getUUID());
        if (heard == 0) return;
        var now = player.getEffect(SomniumEffects.WAKING);
        if (now == null || now.getAmplifier() != heard - 1 || now.endsWithin(WAKING_TICKS / 2)) player.addEffect(new MobEffectInstance(SomniumEffects.WAKING, WAKING_TICKS, heard - 1, true, false, false));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("reached", reached);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        reached = input.getBooleanOr("reached", false);
    }
}
