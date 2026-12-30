package dev.somnium.boss;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import dev.somnium.Somnium;
import dev.somnium.journal.Journal;
import dev.somnium.travel.SomniumSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * O bloco dono da luta de um mini-chefe: quem lutou, quando ela acaba e o que cada um ganha. A luta nunca vai para o disco:
 * um servidor que cai no meio volta com o chefe por acordar.
 */
public abstract class BossHost extends BlockEntity {
    public enum State implements StringRepresentable {
        READY, FIGHTING, RESTING;

        static final Codec<State> CODEC = StringRepresentable.fromEnum(State::values);

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final int LEAVE_TICKS = 200, REST_TICKS = 24_000;

    /** O nome do chefe, na página do Diário e nas tabelas de prêmio, e o começo das mensagens dele. */
    private final String boss, messages;
    protected State state = State.READY;
    /** Quem pisou na arena durante esta luta. */
    protected final Set<UUID> fighters = new HashSet<>();
    protected final VictoryRewards rewards = new VictoryRewards();
    private long restUntil;
    private int away;

    protected BossHost(BlockEntityType<?> type, BlockPos pos, BlockState blockState, String boss, String messages) {
        super(type, pos, blockState);
        this.boss = boss;
        this.messages = messages;
    }

    public State state() { return state; }

    public boolean isFighting() { return state == State.FIGHTING; }

    /** Quem está vivo na arena, também no Criativo. */
    public abstract List<ServerPlayer> players();

    /** @return se é a primeira vitória dele */
    protected abstract boolean markVictory(SomniumSavedData data, UUID player);

    /** A conquista de vencer este chefe. */
    protected abstract void celebrate(ServerPlayer player);

    protected static ResourceKey<LootTable> table(String name) { return ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("gameplay/" + name)); }

    // shortcut: a página e o prêmio do Duplo chegam com a Casa do Lago; tirar isto quando todo chefe tiver os seus.
    private boolean inJournal() { return Journal.page(boss) != null; }

    /** Diz por que a luta não pode começar agora, se não pode. */
    protected boolean refuses(ServerLevel level, ServerPlayer player) {
        String why = state == State.RESTING ? "resting" : level.getDifficulty() == Difficulty.PEACEFUL ? "peaceful" : null;
        if (why != null) player.sendOverlayMessage(Component.translatable(messages + "." + why));
        return why != null;
    }

    protected void begin() {
        state = State.FIGHTING;
        away = 0;
        fighters.clear();
        setChanged();
    }

    /** @return se alguém venceu este chefe pela primeira vez */
    protected boolean win(ServerLevel level) {
        restUntil = level.getGameTime() + REST_TICKS;
        boolean first = false;
        for (UUID id : fighters) first |= reward(level, id);
        if (inJournal()) Journal.won(level, fighters, boss);
        return first;
    }

    private boolean reward(ServerLevel level, UUID id) {
        boolean first = markVictory(SomniumSavedData.get(level.getServer()), id);
        if (inJournal()) rewards.add(level, id, table(boss + (first ? "_first" : "_again")));
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
        if (player == null) return first;
        if (inJournal()) player.sendSystemMessage(Component.translatable(messages + ".reward"));
        celebrate(player);
        return first;
    }

    /** @return se havia no baú algo para este jogador; vai tudo para ele */
    public boolean claim(ServerPlayer player) {
        if (isFighting() || !(level instanceof ServerLevel) || !rewards.give(player)) return false;
        celebrate(player); // quem estava fora na vitória ganha aqui
        setChanged();
        return true;
    }

    protected void lose(ServerLevel level) { if (inJournal()) Journal.lost(level, fighters, boss); }

    protected void tickRest(ServerLevel level) {
        if (state != State.RESTING || level.getGameTime() < restUntil) return;
        state = State.READY;
        setChanged();
    }

    /** Conta como lutador quem está na arena fora do Criativo. */
    protected void enlist() {
        for (ServerPlayer player : players()) if (!player.isCreative()) {
            fighters.add(player.getUUID());
            if (inJournal()) Journal.fight(player, Journal.page(boss));
        }
    }

    /** @return se a luta acaba sem vencedor: a arena ficou vazia tempo demais, ou o mundo ficou pacífico */
    protected boolean isAbandoned(ServerLevel level, boolean empty) {
        away = empty ? away + 1 : 0;
        return away >= LEAVE_TICKS || level.getDifficulty() == Difficulty.PEACEFUL;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("state", State.CODEC, isFighting() ? State.READY : state);
        output.putLong("rest_until", restUntil);
        rewards.save(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        state = input.read("state", State.CODEC).orElse(State.READY);
        restUntil = input.getLongOr("rest_until", 0);
        rewards.load(input);
    }
}
