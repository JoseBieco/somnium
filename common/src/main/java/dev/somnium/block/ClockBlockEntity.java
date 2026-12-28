package dev.somnium.block;

import dev.somnium.Somnium;
import dev.somnium.boss.waker.Waker;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/** A hora de um Mostrador ou de um Despertador de Mesa. Os da Torre nascem parados e só andam enquanto o Despertador está acordado. */
public class ClockBlockEntity extends BlockEntity {
    /** Minutos numa volta do ponteiro curto. */
    public static final int TURN = 720;
    private static final int RUNNING = -1, LOOK_EVERY = 20, SPIN_TICKS = 480;
    private static final double FAR = 40, HIGH = 80;

    /** Largura do mostrador, em blocos; 0 é a do próprio bloco. Os da Torre são maiores que o Mostrador. */
    private float span;
    private int stopped = RUNNING;
    private boolean woken;

    public ClockBlockEntity(BlockPos pos, BlockState state) { super(SomniumBlocks.CLOCK_ENTITY, pos, state); }

    public float span() { return span; }

    /** Só no cliente: a luta não precisa avisar cada relógio. */
    public void tick(Level level) {
        if (stopped == RUNNING || level.getGameTime() % LOOK_EVERY != 0) return;
        woken = !level.getEntitiesOfClass(Waker.class, new AABB(worldPosition).inflate(FAR, HIGH, FAR), boss -> boss.act() != Waker.Act.SLEEP).isEmpty();
    }

    /** Em minutos, de 0 a {@link #TURN}. No Plano o Mostrador gira sem parar; só o Despertador de Mesa sabe que horas são lá fora. */
    public float minutes(float partialTick) {
        if (stopped != RUNNING && !woken) return stopped;
        if (level.dimension() == Somnium.INSOMNIA_PLANE && !getBlockState().is(SomniumBlocks.ALARM_CLOCK)) return (level.getGameTime() % SPIN_TICKS + partialTick) * TURN / SPIN_TICKS;
        return worldMinutes(level.getOverworldClockTime());
    }

    /** O dia do mundo começa às seis. */
    public static float worldMinutes(long time) { return (Math.floorMod(time, 12_000) * 0.06F + 360) % TURN; }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (span > 0) output.putFloat("span", span);
        if (stopped != RUNNING) output.putInt("stopped", stopped);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        span = input.getFloatOr("span", 0);
        stopped = input.getIntOr("stopped", RUNNING);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) { return saveCustomOnly(registries); }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
