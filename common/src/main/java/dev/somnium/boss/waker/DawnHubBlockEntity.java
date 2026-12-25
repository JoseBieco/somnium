package dev.somnium.boss.waker;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import dev.somnium.block.DawnHubBlock;
import dev.somnium.entity.Updraft;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.travel.DreamTransitions;
import dev.somnium.travel.SomniumSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O miolo do mostrador do mirante: dono da luta, do elevador e de quem já ouviu o Toque. */
public class DawnHubBlockEntity extends BlockEntity {
    public enum State implements StringRepresentable {
        READY, FIGHTING, RESTING;

        static final Codec<State> CODEC = StringRepresentable.fromEnum(State::values);

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final int LEAVE_TICKS = 200, REST_TICKS = 24_000;
    /** Entre o aviso e o golpe que o acorda: nem o mesmo golpe, nem um de outro dia. */
    private static final int SOONEST = 10, LATEST = 200;
    /** De onde sai cada coluna de ar do torreão, a partir do fundo. */
    private static final int[] DRAFTS = {1, 23, 29};
    private static final int NEAR = 16;

    private State state = State.READY;
    private long restUntil, poked = -LATEST;
    private int away;
    private boolean reached;
    private @Nullable Waker boss;
    /** Quantos Toques cada um já ouviu nesta luta. */
    private final Map<UUID, Integer> marks = new HashMap<>();

    public DawnHubBlockEntity(BlockPos pos, BlockState blockState) { super(SomniumBlocks.DAWN_HUB_ENTITY, pos, blockState); }

    public State state() { return state; }

    public boolean isFighting() { return state == State.FIGHTING; }

    public @Nullable Waker boss() { return boss; }

    public int marks(UUID player) { return marks.getOrDefault(player, 0); }

    public Direction facing() { return getBlockState().getValue(DawnHubBlock.FACING); }

    public Vec3 center() { return TowerLayout.center(worldPosition); }

    /** Quem está vivo no mirante, também no Criativo. */
    public List<ServerPlayer> players() {
        return level instanceof ServerLevel server ? server.getPlayers(player -> player.isAlive() && !player.isSpectator() && TowerLayout.isInside(worldPosition, player.position())) : List.of();
    }

    public List<ServerPlayer> fighters() { return players().stream().filter(player -> !player.isCreative()).toList(); }

    /** Um golpe num sino enquanto ele dorme: o primeiro pergunta, o segundo acorda. */
    void poke(ServerLevel level, ServerPlayer player) {
        if (state == State.RESTING) {
            player.sendOverlayMessage(Component.translatable("somnium.waker.resting"));
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            player.sendOverlayMessage(Component.translatable("somnium.waker.peaceful"));
            return;
        }
        long since = level.getGameTime() - poked;
        if (since < SOONEST) return;
        level.playSound(null, worldPosition, SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.5F, since < LATEST ? 1.4F : 0.8F);
        if (since >= LATEST) {
            poked = level.getGameTime();
            player.sendOverlayMessage(Component.translatable("somnium.waker.sure"));
            return;
        }
        poked = level.getGameTime() - LATEST;
        state = State.FIGHTING;
        away = 0;
        marks.clear();
        boss.wake(WakerRules.maxHealth(fighters().size()));
        setChanged();
    }

    /** Ninguém calou o Toque: cada olho abre um pouco, e no terceiro a pessoa acorda. */
    void mark(ServerLevel level) {
        for (ServerPlayer player : fighters()) {
            int heard = marks.merge(player.getUUID(), 1, Integer::sum);
            if (heard < WakerRules.MARKS) {
                player.sendOverlayMessage(Component.translatable("somnium.waker.mark", heard, WakerRules.MARKS));
                continue;
            }
            marks.remove(player.getUUID());
            SomniumSavedData.get(level.getServer()).setWakeBed(player.getUUID(), TowerLayout.at(worldPosition, facing(), TowerLayout.BED));
            DreamTransitions.leave(player);
            player.sendOverlayMessage(Component.translatable("somnium.waker.woken"));
        }
    }

    void onDefeated(ServerLevel level) {
        restUntil = level.getGameTime() + REST_TICKS;
        for (ServerPlayer player : players()) player.sendOverlayMessage(Component.translatable("somnium.waker.defeated"));
        reset(State.RESTING);
    }

    private void reset(State next) {
        state = next;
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
        if (state == State.RESTING && level.getGameTime() >= restUntil) {
            state = State.READY;
            setChanged();
        }
        if (!isFighting()) return;
        away = fighters().isEmpty() ? away + 1 : 0;
        if (away >= LEAVE_TICKS || level.getDifficulty() == Difficulty.PEACEFUL) reset(State.READY);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("state", State.CODEC, isFighting() ? State.READY : state);
        output.putLong("rest_until", restUntil);
        output.putBoolean("reached", reached);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        state = input.read("state", State.CODEC).orElse(State.READY);
        restUntil = input.getLongOr("rest_until", 0);
        reached = input.getBooleanOr("reached", false);
    }
}
