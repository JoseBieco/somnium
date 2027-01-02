package dev.somnium.boss.sandman;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import dev.somnium.block.SandFountainBlock;
import dev.somnium.block.SandHubBlock;
import dev.somnium.boss.BossHost;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.entity.Updraft;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.registry.SomniumTriggers;
import dev.somnium.block.SandPailBlock;
import dev.somnium.travel.SomniumSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A Ampulheta do Pátio: dona da luta, dos olhos de cada um e das quatro fontes. */
public class SandHubBlockEntity extends BossHost {
    public static final int FIRST_EXPERIENCE = 800, NEXT_EXPERIENCE = 250;
    /** Entre a pergunta e a segunda virada: nem o mesmo clique, nem um de outro dia. */
    private static final int SOONEST = 10, LATEST = 200;
    private static final int EFFECT_TICKS = 40, NEAR = 17, DIG_GAP = 10, GLITTER_TICKS = 10;
    private static final double HEARING = 32, BELOW = 1;

    /** Quem cava o quê: quando começou e quando foi o último toque. */
    private record Dig(BlockPos fountain, long since, long last) {}

    private final Map<UUID, SandyEyes> eyes = new HashMap<>();
    private final Map<UUID, Dig> digs = new HashMap<>();
    private long asked = -LATEST;
    private @Nullable Sandman boss;
    /** Alguém já chegou ao pátio: o atalho está aberto. */
    private boolean reached;

    public SandHubBlockEntity(BlockPos pos, BlockState blockState) { super(SomniumBlocks.SAND_HUB_ENTITY, pos, blockState, "sandman", "somnium_insomnia_plane.sandman"); }

    public @Nullable Sandman boss() { return boss; }

    /** Para que lado fica o portão. */
    public Direction gate() { return getBlockState().getValue(SandHubBlock.FACING); }

    public Vec3 center() { return CourtLayout.center(worldPosition); }

    Vec3 bed() { return CourtLayout.bed(worldPosition, gate()); }

    public SandyEyes eyes(ServerPlayer player) { return eyes.computeIfAbsent(player.getUUID(), id -> new SandyEyes()); }

    @Override
    public List<ServerPlayer> players() {
        return level instanceof ServerLevel server ? server.getPlayers(player -> player.isAlive() && !player.isSpectator() && CourtLayout.isInside(worldPosition, player.position())) : List.of();
    }

    public List<ServerPlayer> fighters() { return players().stream().filter(player -> !player.isCreative()).toList(); }

    /** Todos os desta luta que ainda estão por perto: quem sai pelo portão no último instante não escapa do que já foi anunciado. */
    public List<ServerPlayer> hearers() {
        return level instanceof ServerLevel server ? server.getPlayers(player -> fighters.contains(player.getUUID()) && player.isAlive() && !player.isCreative() && !player.isSpectator() && player.getY() > center().y - BELOW && player.position().closerThan(center(), HEARING)) : List.of();
    }

    /** Vira a Ampulheta: a primeira vez pergunta, a segunda o acorda. */
    public void turn(ServerLevel level, ServerPlayer player) {
        if (isFighting() || boss == null || !CourtLayout.isInside(worldPosition, player.position()) || refuses(level, player)) return;
        long since = level.getGameTime() - asked;
        if (since < SOONEST) return;
        level.playSound(null, worldPosition, SomniumSounds.of("block.sand_hub.turn"), SoundSource.BLOCKS, 1.5F, 1);
        if (since >= LATEST) {
            asked = level.getGameTime();
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.sandman.sure"));
            return;
        }
        asked = level.getGameTime() - LATEST;
        begin();
        eyes.clear();
        boss.wake(SandmanRules.maxHealth(fighters().size()));
    }

    /** Um grão a mais nos olhos dele; o quinto o faz cochilar. */
    public void grain(ServerLevel level, ServerPlayer player) {
        if (!isFighting() || player.isCreative()) return;
        if (!eyes(player).add()) return;
        level.playSound(null, player.blockPosition(), SomniumSounds.of("entity.sandman.nap"), SoundSource.PLAYERS, 1, 1);
        player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.sandman.nap"));
        show(player, SomniumEffects.NAP, 0, eyes(player).nap());
    }

    /** O toque de um amigo. */
    public static void rouse(ServerLevel level, ServerPlayer friend, ServerPlayer sleeper) {
        if (friend == sleeper || !sleeper.hasEffect(SomniumEffects.NAP)) return;
        for (Sandman boss : level.getEntitiesOfClass(Sandman.class, sleeper.getBoundingBox().inflate(HEARING * 2))) if (boss.hub() != null) boss.hub().eyes(sleeper).wake();
        sleeper.removeEffect(SomniumEffects.NAP);
    }

    /** Lava o rosto numa das fontes, ou cava até ela se estiver soterrada. */
    public void useFountain(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack held) {
        if (!isFighting()) return;
        BlockState fountain = level.getBlockState(pos);
        switch (fountain.getValue(SandFountainBlock.WATER)) {
            case DRY -> player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.sand_fountain.dry"));
            case BURIED -> dig(level, pos, player, held);
            case FULL -> {
                int washed = eyes(player).wash();
                if (washed == 0) return;
                player.removeEffect(SomniumEffects.SAND);
                SandFountainBlock.set(level, pos, SandFountainBlock.Water.DRY);
                restart(level, pos, fountain.getBlock(), SandmanRules.FOUNTAIN_TICKS);
                level.playSound(null, pos, SomniumSounds.of("block.sand_fountain.wash"), SoundSource.BLOCKS, 1.5F, 1);
                level.sendParticles(ParticleTypes.SPLASH, player.getX(), player.getEyeY(), player.getZ(), 30, 0.3, 0.2, 0.3, 0.1);
                if (washed == SandmanRules.CLEAR_SIGHT_GRAINS) SomniumTriggers.CLEAR_SIGHT.trigger(player);
                if (washed >= SandmanRules.CLEAR_GRAINS) player.addEffect(new MobEffectInstance(SomniumEffects.CLEAR_EYES, SandmanRules.CLEAR_TICKS, 0, true, true, true));
            }
        }
    }

    /** Conta do zero: o jogo ignora um segundo agendamento do mesmo bloco no mesmo lugar. */
    public static void restart(ServerLevel level, BlockPos pos, Block block, int ticks) {
        level.getBlockTicks().clearArea(new BoundingBox(pos));
        level.scheduleTick(pos, block, ticks);
    }

    /** O jogo repete o uso enquanto o botão fica apertado: a cova anda com o tempo entre o primeiro toque e o de agora. */
    private void dig(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack held) {
        long now = level.getGameTime();
        Dig dig = digs.get(player.getUUID());
        if (dig == null || !dig.fountain.equals(pos) || now - dig.last > DIG_GAP) dig = new Dig(pos, now, now);
        digs.put(player.getUUID(), new Dig(pos, dig.since, now));
        level.playSound(null, pos, SomniumSounds.of("block.sand_fountain.dig"), SoundSource.BLOCKS, 1, 0.9F + (now - dig.since) * 0.01F);
        level.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0);
        if (now - dig.since < (held.is(ItemTags.SHOVELS) ? SandmanRules.SHOVEL_TICKS : SandmanRules.DIG_TICKS)) return;
        digs.remove(player.getUUID());
        SandFountainBlock.set(level, pos, SandFountainBlock.Water.FULL);
        level.playSound(null, pos, SomniumSounds.of("block.sand_fountain.wash"), SoundSource.BLOCKS, 1.5F, 0.8F);
    }

    public void bury(ServerLevel level) {
        for (BlockPos pos : CourtLayout.fountains(worldPosition)) {
            SandFountainBlock.set(level, pos, SandFountainBlock.Water.BURIED);
            level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.8, 0.3, 0.8, 0.02);
        }
        for (ServerPlayer player : hearers()) player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.sandman.buried"));
    }

    void onDefeated(ServerLevel level) {
        for (ServerPlayer player : players()) player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.sandman.defeated"));
        ExperienceOrb.award(level, center().add(0, 1, 0), win(level) ? FIRST_EXPERIENCE : NEXT_EXPERIENCE);
        reset(State.RESTING);
        fighters.clear();
    }

    @Override
    protected boolean markVictory(SomniumSavedData data, UUID player) { return data.markSandmanVictory(player); }

    @Override
    protected void celebrate(ServerPlayer player) { SomniumTriggers.SANDMAN_DEFEATED.trigger(player); }

    private BlockPos pail() { return worldPosition.relative(gate().getOpposite(), CourtLayout.PAIL); }

    @Override
    public boolean claim(ServerPlayer player) {
        if (!super.claim(player)) return false;
        level.playSound(null, pail(), SomniumSounds.of("block.sand_pail.open"), SoundSource.BLOCKS, 1.5F, 1);
        return true;
    }

    /** O baldinho fica tombado enquanto alguém não veio buscar a parte dele. */
    private void tendPail(ServerLevel level) {
        BlockPos pail = pail();
        BlockState state = level.getBlockState(pail);
        if (!state.is(SomniumBlocks.SAND_PAIL)) return;
        boolean open = !rewards.isEmpty() && !isFighting();
        if (state.getValue(SandPailBlock.OPEN) != open) level.setBlockAndUpdate(pail, state.setValue(SandPailBlock.OPEN, open));
        if (open && level.getGameTime() % GLITTER_TICKS == 0) level.sendParticles(ParticleTypes.WAX_ON, pail.getX() + 0.5, pail.getY() + 1, pail.getZ() + 0.5, 4, 0.6, 0.3, 0.6, 0);
    }

    private void reset(State next) {
        if (!(level instanceof ServerLevel server)) return;
        if (isFighting() && next == State.READY) lose(server);
        for (UUID id : eyes.keySet()) if (server.getPlayerByUUID(id) instanceof ServerPlayer player) for (var effect : List.of(SomniumEffects.SAND, SomniumEffects.NAP, SomniumEffects.CLEAR_EYES)) player.removeEffect(effect);
        eyes.clear();
        digs.clear();
        asked = -LATEST;
        state = next;
        for (BlockPos pos : CourtLayout.fountains(worldPosition)) SandFountainBlock.set(server, pos, SandFountainBlock.Water.FULL);
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-NEAR, 0, -NEAR), worldPosition.offset(NEAR, 3, NEAR))) if (server.getBlockState(pos).is(SomniumBlocks.SAND_SPIRE)) server.removeBlock(pos, false);
        if (boss != null && !boss.isRemoved()) boss.sleep();
        setChanged();
    }

    public void tick(ServerLevel level) {
        if (!level.hasChunksAt(worldPosition.getX() - NEAR, worldPosition.getZ() - NEAR, worldPosition.getX() + NEAR, worldPosition.getZ() + NEAR)) return;
        if (boss == null || boss.isRemoved()) {
            boss = null;
            // Um servidor que caiu no meio da luta deixou as fontes como estavam.
            if (state != State.RESTING) reset(State.READY);
            boss = Sandman.asleep(level, this);
        }
        if (!reached && !players().isEmpty()) openShortcut(level);
        tickRest(level);
        tendPail(level);
        if (!isFighting()) return;
        enlist();
        eyes.keySet().removeIf(id -> level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player && player.isDeadOrDying());
        hearers().forEach(this::tend);
        if (isAbandoned(level, fighters().isEmpty())) reset(State.READY);
    }

    private void openShortcut(ServerLevel level) {
        reached = true;
        setChanged();
        BlockPos shaft = CourtLayout.shaft(worldPosition, gate());
        // Um pátio sem castelo não tem atalho. A coluna começa enterrada, para o topo dela ficar logo acima do terraço.
        if (level.getBlockState(shaft).is(SomniumBlocks.DENSE_CLOUD)) Updraft.spawn(level, Vec3.atBottomCenterOf(shaft.above(14)).subtract(0, Updraft.HEIGHT, 0), Updraft.PERMANENT);
    }

    /** Os olhos de cada um chegam à tela por efeitos curtos, renovados aqui: somem sozinhos para quem vai embora. */
    private void tend(ServerPlayer player) {
        SandyEyes mine = eyes(player);
        boolean asleep = mine.isNapping();
        mine.tick(player.getLastClientInput().jump(), WakefulnessItems.wearsHelmet(player));
        if (asleep && !mine.isNapping()) player.removeEffect(SomniumEffects.NAP);
        if (mine.grains() == 0) player.removeEffect(SomniumEffects.SAND);
        else show(player, SomniumEffects.SAND, mine.grains() - 1, EFFECT_TICKS);
    }

    private static void show(ServerPlayer player, Holder<MobEffect> effect, int level, int ticks) {
        var now = player.getEffect(effect);
        if (now != null && now.getAmplifier() == level && !now.endsWithin(EFFECT_TICKS / 2)) return;
        if (now != null && now.getAmplifier() > level) player.removeEffect(effect); // o jogo guardaria o mais forte
        player.addEffect(new MobEffectInstance(effect, ticks, level, true, false, false));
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
