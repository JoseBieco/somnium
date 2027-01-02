package dev.somnium.boss;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import dev.somnium.journal.Journal;
import dev.somnium.Somnium;
import dev.somnium.block.DialStoneBlock;
import dev.somnium.boss.awake.DarkDial;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.registry.SomniumTriggers;
import dev.somnium.travel.SomniumSavedData;
import dev.somnium.worldgen.structure.DialPiece;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Dono da luta. O Tecelão não é salvo: se sumir sem morrer, renasce daqui com a vida que tinha. */
public class WeaverAltarBlockEntity extends BlockEntity {
    public enum State implements StringRepresentable {
        SLEEPING, FIGHTING, REFORMING;

        static final Codec<State> CODEC = StringRepresentable.fromEnum(State::values);

        @Override
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    public static final int LEAVE_TICKS = 200, REFORM_TICKS = 1200, LINE_TICKS = 80, LINES = 5;
    private static final float HEAL_PER_TICK = 0.0025F; // 5% por segundo
    private static final int PULSE_TICKS = 50, GLITTER_TICKS = 10;
    private static final float PLUSH_AGAIN = 0.25F;
    static final int ALL_HOURS = 0xFFF;
    private static final double HINT_REACH = 6;
    public static final ResourceKey<LootTable> FIRST_VICTORY = ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("gameplay/weaver_first")), NEXT_VICTORY = ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("gameplay/weaver_again")),
        FIRST_AWAKENED = ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("gameplay/awakened_weaver_first")), NEXT_AWAKENED = ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("gameplay/awakened_weaver_again"));
    private static final Codec<Map<UUID, List<ItemStack>>> REWARDS = Codec.unboundedMap(UUIDUtil.STRING_CODEC, ItemStack.CODEC.listOf());

    private State state = State.SLEEPING;
    private boolean charged;
    /** Se a luta, a de agora ou a que espera, é a do Desperto. */
    private boolean awake;
    /** Quantos pesadelos emprestados já terminaram: um deles pela metade recomeça. */
    private int borrows;
    private float health, maxHealth;
    private int away, reformTicks;
    /** Quem ainda ouve o texto do fim. */
    private final Set<UUID> listeners = new HashSet<>();
    private int told;
    /** Último tick do mundo em que rodou; 0 se nunca. Com a área descarregada só este altar para, o mundo não. */
    private long lastTick;
    /** Muda a cada vez que o programa abre. A espera até alguém voltar a um servidor religado não é abandono. */
    private static final long SESSION = new java.util.Random().nextLong();
    private final Set<UUID> participants = new HashSet<>();
    /** O que cada um ainda não veio buscar. */
    private final Map<UUID, List<ItemStack>> rewards = new HashMap<>();
    private @Nullable NightmareWeaver boss;
    /** Nulo até conferir: o chunk pode ter sido salvo aceso. */
    private @Nullable Integer lit;

    public WeaverAltarBlockEntity(BlockPos pos, BlockState blockState) { super(SomniumBlocks.WEAVER_ALTAR_ENTITY, pos, blockState); }

    /** O altar da arena cujo piso tem este centro. Um altar sem dado salvo, da 0.4.0, ganha o seu aqui. */
    public static @Nullable WeaverAltarBlockEntity at(ServerLevel level, BlockPos center) { return level.getBlockEntity(center.above()) instanceof WeaverAltarBlockEntity altar ? altar : null; }

    private BlockPos center() { return worldPosition.below(); }

    public State state() { return state; }

    public boolean isAwake() { return awake; }

    public boolean isCharged() { return charged; }

    public float health() { return health; }

    public float maxHealth() { return maxHealth; }

    public Set<UUID> participants() { return participants; }

    public @Nullable NightmareWeaver boss() { return boss; }

    private boolean canAnyoneOpenHisEyes(ServerLevel level) {
        var data = SomniumSavedData.get(level.getServer());
        return WeaverArena.players(level, center(), WeaverArena.PRESENCE).stream().anyMatch(player -> player.isCreative() || data.missingBosses(player.getUUID()) == 0);
    }

    /** Tocado agachado, com a Ampulheta na mão: para quem já venceu todos, ele abre os olhos. Basta uma pessoa do grupo. */
    public void touchCrouching(ServerLevel level, ServerPlayer player, ItemStack held) {
        if (state == State.SLEEPING && !rewards.containsKey(player.getUUID()) && level.getDifficulty() != Difficulty.PEACEFUL) {
            if (!canAnyoneOpenHisEyes(level)) {
                player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.weaver_altar.missing", SomniumSavedData.get(level.getServer()).missingBosses(player.getUUID())));
                return;
            }
            if (!awake) health = maxHealth = 0; // é outra luta
            awake = true;
        }
        touch(level, player, held, true);
    }

    /** Um jogador tocou o altar com {@code held} na mão. */
    public void touch(ServerLevel level, ServerPlayer player, ItemStack held) { touch(level, player, held, false); }

    private void touch(ServerLevel level, ServerPlayer player, ItemStack held, boolean crouching) {
        if (state == State.FIGHTING && boss != null && boss.borrowed() instanceof dev.somnium.boss.awake.SandTide && dev.somnium.boss.awake.SandTide.wash(level, player)) return;
        List<ItemStack> waiting = rewards.remove(player.getUUID());
        if (waiting != null) {
            for (ItemStack stack : waiting) player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
            level.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1, 0.7F);
            triggers(player); // quem estava fora na vitória ganha aqui
            setChanged();
            return;
        }
        if (state == State.FIGHTING) return;
        if (state == State.REFORMING) {
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.weaver_altar.reforming"));
            return;
        }
        ItemStack hourglass = held.is(SomniumItems.DREAM_HOURGLASS) ? held : player.getItemInHand(InteractionHand.OFF_HAND);
        if (!charged && !hourglass.is(SomniumItems.DREAM_HOURGLASS)) {
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.weaver_altar.needs_hourglass"));
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.weaver_altar.peaceful"));
            return;
        }
        if (!charged) {
            hourglass.consume(1, player);
            charged = true;
            SomniumTriggers.ALTAR_WOKEN.trigger(player);
            level.playSound(null, worldPosition, SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.BLOCKS, 2, 0.7F);
        }
        if (awake && (!crouching && health >= maxHealth || !canAnyoneOpenHisEyes(level))) { // descansou e o tocaram em pé, ou quem o chamou não está mais aqui
            awake = false;
            health = maxHealth = 0;
        }
        wake(level);
    }

    private void wake(ServerLevel level) {
        if (health >= maxHealth) { // descansou por inteiro, ou nunca lutou: a luta é nova
            int players = WeaverArena.players(level, center(), WeaverArena.PRESENCE).size();
            maxHealth = health = awake ? AwakenedRules.maxHealth(players) : FightRules.maxHealth(players);
            participants.clear();
        }
        borrows = Math.min(borrows, AwakenedRules.done(health, maxHealth)); // o que ele curou volta
        state = State.FIGHTING;
        away = 0;
        for (BlockPos pos : DialPiece.cocoon(center())) {
            if (!level.getBlockState(pos).is(SomniumBlocks.WEAVER_COCOON)) continue;
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(level.getBlockState(pos)));
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        level.playSound(null, worldPosition, SomniumSounds.of("entity.nightmare_weaver.wake"), SoundSource.HOSTILE, 4, 1);
        create(level);
        setChanged();
    }

    private void create(ServerLevel level) {
        boss = NightmareWeaver.wake(level, center(), health, maxHealth, awake);
        boss.belongTo(this);
        if (awake) boss.resume(borrows);
    }

    private void sleep() {
        if (state == State.FIGHTING && level instanceof ServerLevel server) Journal.lost(server, participants, page());
        if (boss != null) boss.discard();
        boss = null;
        state = State.SLEEPING;
        setChanged();
    }

    /** O Tecelão morreu de verdade. */
    public void onDefeated(ServerLevel level, NightmareWeaver dead) {
        if (state != State.FIGHTING) return;
        participants.addAll(dead.attackers());
        for (UUID id : participants) reward(level, id);
        Journal.won(level, participants, "nightmare_weaver");
        if (awake) Journal.won(level, participants, Journal.AWAKENED);
        state = State.REFORMING;
        charged = awake = false;
        health = maxHealth = 0;
        reformTicks = told = 0;
        boss = null;
        setChanged();
    }

    /** Acende ou apaga horas, ponteiros e engrenagem. Falso se parte da arena não está carregada. */
    public static boolean light(ServerLevel level, BlockPos center, boolean lit) { return light(level, center, lit ? ALL_HOURS : 0); }

    /** @param hours as horas acesas, um bit para cada; os ponteiros e a engrenagem, só com todas */
    private static boolean light(ServerLevel level, BlockPos center, int hours) {
        int radius = DialPiece.RADIUS;
        if (!level.hasChunksAt(center.getX() - radius, center.getZ() - radius, center.getX() + radius, center.getZ() + radius)) return false;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, DialPiece.HOUR_HEIGHT, radius))) {
            BlockState state = level.getBlockState(pos);
            if (!state.is(SomniumBlocks.DIAL_STONE) || state.getValue(DialStoneBlock.PART) < DialStoneBlock.HOUR) continue;
            int hour = Math.floorMod(Math.round((float) (Math.atan2(pos.getZ() - center.getZ(), pos.getX() - center.getX()) * DarkDial.HOURS / Math.TAU)), DarkDial.HOURS);
            boolean lit = state.getValue(DialStoneBlock.PART) == DialStoneBlock.HOUR ? (hours >> hour & 1) == 1 : hours == ALL_HOURS;
            if (state.getValue(DialStoneBlock.LIT) != lit) level.setBlock(pos, state.setValue(DialStoneBlock.LIT, lit), Block.UPDATE_CLIENTS);
        }
        return true;
    }

    private void reward(ServerLevel level, UUID id) {
        var data = SomniumSavedData.get(level.getServer());
        var mine = rewards.computeIfAbsent(id, player -> new ArrayList<>());
        mine.addAll(roll(level, data.markVictory(id) ? FIRST_VICTORY : NEXT_VICTORY));
        if (awake) {
            boolean first = data.markAwakenedVictory(id);
            mine.addAll(roll(level, NEXT_VICTORY));
            mine.addAll(roll(level, first ? FIRST_AWAKENED : NEXT_AWAKENED));
            if (first) listeners.add(id);
        }
        if (data.markWeaverPlush(id) || level.getRandom().nextFloat() < PLUSH_AGAIN) mine.add(new ItemStack(SomniumBlocks.WEAVER_PLUSH));
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
        if (player == null) return;
        player.sendSystemMessage(Component.translatable("somnium_insomnia_plane.weaver_altar.reward"));
        triggers(player);
    }

    private static List<ItemStack> roll(ServerLevel level, ResourceKey<LootTable> table) { return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY)); }

    private static void triggers(ServerPlayer player) {
        SomniumTriggers.WEAVER_DEFEATED.trigger(player);
        Journal.beatAll(player);
    }

    private String page() { return awake ? Journal.AWAKENED : "nightmare_weaver"; }

    /** O texto do fim, uma linha de cada vez, para quem o venceu de olhos abertos pela primeira vez. Sem ninguém deles por perto, espera. */
    private void epilogue(ServerLevel level) {
        if (listeners.isEmpty()) return;
        var near = WeaverArena.players(level, center(), WeaverArena.PRESENCE).stream().filter(player -> listeners.contains(player.getUUID())).toList();
        if (near.isEmpty()) return;
        setChanged();
        if (++told % LINE_TICKS != 0) return;
        for (ServerPlayer player : near) player.sendSystemMessage(Component.translatable("somnium_insomnia_plane.weaver.end." + told / LINE_TICKS).withStyle(ChatFormatting.ITALIC, ChatFormatting.GOLD));
        if (told >= LINES * LINE_TICKS) listeners.clear();
    }

    /** Se alguém que lutou ainda não tinha vencido. */
    boolean isFirstVictory(ServerLevel level, NightmareWeaver dead) {
        var data = SomniumSavedData.get(level.getServer());
        return java.util.stream.Stream.concat(participants.stream(), dead.attackers().stream()).anyMatch(id -> awake ? !data.hasBeatenAwakened(id) : !data.hasBeatenWeaver(id));
    }

    public void tick(ServerLevel level) {
        long now = level.getGameTime();
        int missed = lastTick == 0 ? 0 : (int) Math.clamp(now - lastTick - 1, 0, REFORM_TICKS);
        lastTick = now;
        if (!rewards.isEmpty() && level.getGameTime() % GLITTER_TICKS == 0) level.sendParticles(ParticleTypes.WAX_ON, worldPosition.getX() + 0.5, worldPosition.getY() + 1.3, worldPosition.getZ() + 0.5, 4, 0.4, 0.3, 0.4, 0);
        int wanted = state == State.FIGHTING && boss != null ? boss.hours() : 0;
        if ((lit == null || lit != wanted) && light(level, center(), wanted)) lit = wanted;
        epilogue(level);
        switch (state) {
            case FIGHTING -> fight(level, missed);
            case REFORMING -> {
                setChanged();
                reformTicks += 1 + missed;
                if (reformTicks >= REFORM_TICKS && placeCocoon(level)) state = State.SLEEPING;
            }
            case SLEEPING -> {
                placeCocoon(level);
                heal(1 + missed);
                if (level.getGameTime() % PULSE_TICKS == 0) pulse(level);
            }
        }
    }

    private void heal(int ticks) {
        if (health >= maxHealth) return;
        health = Math.min(maxHealth, health + maxHealth * HEAL_PER_TICK * ticks);
        setChanged();
    }

    private void fight(ServerLevel level, int missed) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            sleep();
            return;
        }
        if (away + missed >= LEAVE_TICKS) { // foram todos embora e a área descarregou
            sleep();
            heal(away + missed - LEAVE_TICKS);
            return;
        }
        if (boss == null || boss.isRemoved()) create(level);
        health = boss.getHealth();
        borrows = boss.finished();
        participants.addAll(boss.attackers());
        for (ServerPlayer player : WeaverArena.players(level, center(), WeaverArena.REACH)) {
            participants.add(player.getUUID());
            Journal.fight(player, Journal.page(page()));
        }
        away = WeaverArena.players(level, center(), WeaverArena.PRESENCE).isEmpty() ? away + missed + 1 : 0;
        setChanged();
        if (away >= LEAVE_TICKS) sleep();
    }

    /** @return se o casulo está de pé. Com alguém no lugar, espera, senão o sufocaria */
    private boolean placeCocoon(ServerLevel level) {
        if (level.getBlockState(center().above(DialPiece.COCOON_MIDDLE)).is(SomniumBlocks.WEAVER_COCOON)) return true;
        AABB space = new AABB(center().above(DialPiece.COCOON_MIDDLE)).inflate(2, 4, 2);
        if (!level.getEntitiesOfClass(Player.class, space, player -> !player.isSpectator()).isEmpty()) return false;
        for (BlockPos pos : DialPiece.cocoon(center())) level.setBlock(pos, SomniumBlocks.WEAVER_COCOON.defaultBlockState(), Block.UPDATE_ALL);
        return true;
    }

    private void pulse(ServerLevel level) {
        Vec3 heart = Vec3.atCenterOf(center().above(DialPiece.COCOON_MIDDLE));
        level.sendParticles(ParticleTypes.WITCH, heart.x, heart.y, heart.z, 12, 1.2, 2, 1.2, 0);
        level.playSound(null, heart.x, heart.y, heart.z, WeaverSounds.HEARTBEAT, SoundSource.HOSTILE, 1.5F, 1);
        var data = SomniumSavedData.get(level.getServer());
        for (ServerPlayer player : WeaverArena.players(level, center(), HINT_REACH)) if (data.missingBosses(player.getUUID()) == 0) {
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.weaver_altar.can_wake"));
            level.sendParticles(ParticleTypes.WAX_ON, heart.x, heart.y, heart.z, 12, 1.2, 2, 1.2, 0);
        }
        if (charged) level.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, 6, 0.25, 0.1, 0.25, 0.02);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("state", State.CODEC, state);
        output.putBoolean("charged", charged);
        output.putBoolean("awake", awake);
        output.putInt("borrows", borrows);
        output.putFloat("health", health);
        output.putFloat("max_health", maxHealth);
        output.putInt("reform_ticks", reformTicks);
        output.putInt("away", away);
        output.putInt("told", told);
        output.store("listeners", UUIDUtil.CODEC_SET, listeners);
        output.putLong("last_tick", lastTick);
        output.putLong("session", SESSION);
        output.store("participants", UUIDUtil.CODEC_SET, participants);
        output.store("rewards", REWARDS, rewards);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        state = input.read("state", State.CODEC).orElse(State.SLEEPING);
        charged = input.getBooleanOr("charged", false);
        awake = input.getBooleanOr("awake", false);
        borrows = input.getIntOr("borrows", 0);
        health = input.getFloatOr("health", 0);
        maxHealth = input.getFloatOr("max_health", 0);
        reformTicks = input.getIntOr("reform_ticks", 0);
        away = input.getIntOr("away", 0);
        told = input.getIntOr("told", 0);
        listeners.clear();
        listeners.addAll(input.read("listeners", UUIDUtil.CODEC_SET).orElse(Set.of()));
        lastTick = input.getLongOr("session", 0) == SESSION ? input.getLongOr("last_tick", 0) : 0;
        rewards.clear();
        input.read("rewards", REWARDS).orElse(Map.of()).forEach((id, items) -> rewards.put(id, new ArrayList<>(items)));
        participants.clear();
        participants.addAll(input.read("participants", UUIDUtil.CODEC_SET).orElse(Set.of()));
    }
}
