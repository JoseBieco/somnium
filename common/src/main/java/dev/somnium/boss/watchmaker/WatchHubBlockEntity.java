package dev.somnium.boss.watchmaker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import dev.somnium.block.RoseGlassBlock;
import dev.somnium.block.WatchDrawerBlock;
import dev.somnium.block.WatchHubBlock;
import dev.somnium.boss.BossHost;
import dev.somnium.entity.Updraft;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.registry.SomniumTriggers;
import dev.somnium.travel.SomniumSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O relógio de bolso da rosácea: dono da luta, da Volta e do que cada um fez nos últimos 100 ticks. */
public class WatchHubBlockEntity extends BossHost {
    public static final int FIRST_EXPERIENCE = 1000, NEXT_EXPERIENCE = 300;
    /** Duas colunas de ar, uma sobre a outra: juntas passam um pouco do patamar. */
    private static final int[] DRAFTS = {1, 12};
    /** Quem volta no ar desce devagar por tanto tempo. */
    private static final int SOFT_LANDING = 100;
    /** Entre a pergunta e a segunda corda: nem o mesmo clique, nem um de outro dia. */
    private static final int SOONEST = 10, LATEST = 200;
    private static final int GLITTER_TICKS = 10;

    private final Map<UUID, Memory> memories = new HashMap<>();
    /** Quem já leu nesta luta o que fazer com a Volta. */
    private final Set<UUID> told = new HashSet<>();
    private final List<MasterGear> gears = new ArrayList<>();
    private long asked = -LATEST;
    private int turnTick;
    /** Alguém já chegou à rosácea: o atalho está aberto. */
    private boolean reached;
    private @Nullable Watchmaker boss;

    public WatchHubBlockEntity(BlockPos pos, BlockState blockState) { super(SomniumBlocks.WATCH_HUB_ENTITY, pos, blockState, "blind_watchmaker", "somnium_insomnia_plane.watchmaker"); }

    public @Nullable Watchmaker boss() { return boss; }

    public List<MasterGear> gears() { return List.copyOf(gears); }

    /** Para que lado fica a chegada. */
    public Direction front() { return getBlockState().getValue(WatchHubBlock.FACING); }

    public Vec3 center() { return RoseLayout.center(worldPosition); }

    public Vec3 bench() { return RoseLayout.bench(worldPosition, front()); }

    public int turnTick() { return turnTick; }

    /** Adianta ou atrasa a próxima Volta. */
    public void setTurnTick(int tick) { turnTick = tick; }

    @Override
    public List<ServerPlayer> players() {
        return level instanceof ServerLevel server ? server.getPlayers(player -> player.isAlive() && !player.isSpectator() && RoseLayout.isInside(worldPosition, player.position())) : List.of();
    }

    public List<ServerPlayer> fighters() { return players().stream().filter(player -> !player.isCreative()).toList(); }

    /** Dá corda: a primeira vez pergunta, a segunda o interrompe. */
    public void wind(ServerLevel level, ServerPlayer player) {
        // Na borda do que já existia, a catedral pode ter nascido sem a gaveta.
        if (!level.getBlockState(drawer()).is(SomniumBlocks.WATCH_DRAWER) && claim(player)) return;
        if (isFighting() || boss == null || !RoseLayout.isInside(worldPosition, player.position()) || refuses(level, player)) return;
        long since = level.getGameTime() - asked;
        if (since < SOONEST) return;
        level.playSound(null, worldPosition, SomniumSounds.of("block.watch_hub.wind"), SoundSource.BLOCKS, 1.5F, 1);
        if (since >= LATEST) {
            asked = level.getGameTime();
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.watchmaker.sure"));
            return;
        }
        asked = level.getGameTime() - LATEST;
        begin();
        turnTick = 0;
        boss.wake(WatchmakerRules.maxHealth(fighters().size()));
    }

    /** O golpe entra na memória de quem o deu, para o Eco repetir. */
    void remember(ServerPlayer player, Memory.Blow blow) { memories.computeIfAbsent(player.getUUID(), id -> new Memory()).blow(blow); }

    void gearBroke(ServerLevel level) {
        long broken = gears.stream().filter(gear -> gear.state() == MasterGear.State.BROKEN).count();
        if (broken < WatchmakerRules.GEARS_TO_JAM) return;
        turnTick = 0;
        stopGears();
        level.playSound(null, worldPosition, SomniumSounds.of("entity.watchmaker.jam"), SoundSource.HOSTILE, 3, 1);
        for (ServerPlayer player : players()) player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.watchmaker.jammed"));
        boss.stun(WatchmakerRules.JAM_TICKS);
    }

    private void stopGears() { for (MasterGear gear : gears) if (gear.state() == MasterGear.State.TURN) gear.set(MasterGear.State.STILL); }

    /** O pêndulo grande sobe durante o aviso; quando chega ao alto, o tempo volta. */
    private void tickTurn(ServerLevel level) {
        turnTick++;
        if (!WatchmakerRules.isTurnComing(turnTick)) return;
        int since = turnTick - (WatchmakerRules.TURN_EVERY - WatchmakerRules.TURN_WARNING);
        if (since == 0) {
            gears.forEach(gear -> gear.set(MasterGear.State.TURN));
            level.playSound(null, worldPosition, SomniumSounds.of("entity.watchmaker.rise"), SoundSource.HOSTILE, 3, 1);
            for (ServerPlayer player : fighters()) if (told.add(player.getUUID())) player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.watchmaker.turn"));
        }
        boss.pendulum().hold(center().add(0, RoseLayout.PIVOT, 0), GreatPendulum.SWING * since / WatchmakerRules.TURN_WARNING);
        if (!WatchmakerRules.isTurnDue(turnTick)) return;
        turnTick = 0;
        stopGears();
        turnBack(level);
    }

    /** Os dois lados voltam ao que eram; ninguém perde vida com isso, e o que foi gasto fica gasto. */
    private void turnBack(ServerLevel level) {
        // Ninguém volta para cima de uma mola armada depois, nem para o lado de um reloginho.
        level.getEntities((Entity) null, new AABB(center(), center()).inflate(RoseLayout.INSIDE, RoseLayout.PIVOT, RoseLayout.INSIDE), prop -> prop instanceof FloorSpring || prop instanceof DrawerWatch).forEach(Entity::discard);
        for (ServerPlayer player : fighters()) {
            Memory memory = memories.get(player.getUUID());
            if (memory == null || memory.isEmpty()) continue;
            turnBack(level, player, memory, boss);
        }
        memories.clear();
        boss.turnBack(level);
    }

    /** Devolve {@code player} ao começo do que está em {@code memory}, e deixa o Eco dele repetindo o resto. @param boss nulo se o Eco é contra quem ele feriu */
    public static void turnBack(ServerLevel level, ServerPlayer player, Memory memory, @Nullable Watchmaker boss) {
        Memory.Moment then = memory.oldest();
        Echo.of(level, player, memory.all(), boss);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(), 40, 0.4, 0.8, 0.4, 0.1);
        player.setHealth(Math.max(player.getHealth(), then.health()));
        if (level.noCollision(player, player.getDimensions(Pose.STANDING).makeBoundingBox(then.at()))) {
            player.stopRiding();
            player.teleportTo(level, then.at().x, then.at().y, then.at().z, Set.of(), then.yaw(), then.pitch(), true);
            player.resetFallDistance();
            if (level.noCollision(player, player.getBoundingBox().move(0, -1, 0))) player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SOFT_LANDING, 0, false, false, true));
        }
    }

    /** Acende ou apaga os três sinais do piso. */
    public void light(boolean on) {
        if (!(level instanceof ServerLevel server)) return;
        int half = RoseLayout.HALF;
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-half, -1, -half), worldPosition.offset(half, -1, half))) {
            BlockState state = server.getBlockState(pos);
            if (state.is(SomniumBlocks.ROSE_GLASS) && state.getValue(RoseGlassBlock.LIT) != on) server.setBlock(pos, state.setValue(RoseGlassBlock.LIT, on), Block.UPDATE_CLIENTS);
        }
    }

    void onDefeated(ServerLevel level) {
        for (ServerPlayer player : players()) player.sendSystemMessage(Component.translatable("somnium_insomnia_plane.watchmaker.defeated"));
        ExperienceOrb.award(level, center().add(0, 1, 0), win(level) ? FIRST_EXPERIENCE : NEXT_EXPERIENCE);
        reset(State.RESTING);
        fighters.clear();
    }

    @Override
    protected boolean markVictory(SomniumSavedData data, UUID player) { return data.markWatchmakerVictory(player); }

    @Override
    protected void celebrate(ServerPlayer player) { SomniumTriggers.WATCHMAKER_DEFEATED.trigger(player); }

    private BlockPos drawer() { return worldPosition.relative(front().getOpposite(), RoseLayout.DRAWER); }

    @Override
    public boolean claim(ServerPlayer player) {
        if (!super.claim(player)) return false;
        level.playSound(null, drawer(), net.minecraft.sounds.SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 1, 0.8F);
        return true;
    }

    /** A gaveta fica aberta enquanto alguém não veio buscar a parte dele. */
    private void tendDrawer(ServerLevel level) {
        BlockPos drawer = drawer();
        BlockState state = level.getBlockState(drawer);
        if (!state.is(SomniumBlocks.WATCH_DRAWER)) return;
        boolean open = !rewards.isEmpty() && !isFighting();
        if (state.getValue(WatchDrawerBlock.OPEN) != open) level.setBlockAndUpdate(drawer, state.setValue(WatchDrawerBlock.OPEN, open));
        Vec3 mouth = Vec3.atCenterOf(drawer).relative(front(), 0.7);
        if (open && level.getGameTime() % GLITTER_TICKS == 0) level.sendParticles(ParticleTypes.WAX_ON, mouth.x, mouth.y, mouth.z, 3, 0.2, 0.2, 0.2, 0);
    }

    private void reset(State next) {
        if (!(level instanceof ServerLevel server)) return;
        if (isFighting() && next == State.READY) lose(server);
        memories.clear();
        told.clear();
        asked = -LATEST;
        turnTick = 0;
        state = next;
        gears.forEach(gear -> gear.set(MasterGear.State.STILL));
        if (boss != null && !boss.isRemoved()) boss.settle();
        light(false);
        setChanged();
    }

    private void openShortcut(ServerLevel level) {
        reached = true;
        setChanged();
        BlockPos shaft = RoseLayout.shaft(worldPosition, front());
        // Uma rosácea sem catedral não tem atalho.
        if (level.getBlockState(shaft).is(SomniumBlocks.SUSPENDED_DUST)) for (int up : DRAFTS) Updraft.spawn(level, Vec3.atBottomCenterOf(shaft).add(0, up, 0), Updraft.PERMANENT);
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

    public void tick(ServerLevel level) {
        int near = RoseLayout.HALF + 2;
        if (!level.hasChunksAt(worldPosition.getX() - near, worldPosition.getZ() - near, worldPosition.getX() + near, worldPosition.getZ() + near)) return;
        if (boss == null || boss.isRemoved()) {
            boss = null;
            gears.clear();
            // Um servidor que caiu no meio da luta deixou o piso aceso.
            if (state != State.RESTING) reset(State.READY);
            boss = Watchmaker.atWork(level, this);
            for (Vec3 spot : RoseLayout.gears(worldPosition, front())) gears.add(MasterGear.raise(level, boss, spot));
        }
        if (!reached && !players().isEmpty()) openShortcut(level);
        tickRest(level);
        tendDrawer(level);
        if (!isFighting()) return;
        enlist();
        List<ServerPlayer> here = fighters();
        // Quem saiu recomeça do primeiro passo aqui dentro.
        memories.keySet().removeIf(id -> here.stream().noneMatch(player -> player.getUUID().equals(id)));
        for (ServerPlayer player : here) memories.computeIfAbsent(player.getUUID(), id -> new Memory()).record(player.position(), player.getYRot(), player.getXRot(), player.getHealth(), player.isShiftKeyDown());
        tickTurn(level);
        if (isAbandoned(level, here.isEmpty())) reset(State.READY);
    }
}
