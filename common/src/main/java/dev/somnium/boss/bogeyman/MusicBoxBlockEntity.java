package dev.somnium.boss.bogeyman;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import dev.somnium.Somnium;
import dev.somnium.block.GiantLampBlock;
import dev.somnium.block.MusicBoxBlock;
import dev.somnium.entity.PatchedBear;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.registry.SomniumTriggers;
import dev.somnium.travel.SomniumSavedData;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Prediction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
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

/** Dona da luta. Nada do que ela cria vai para o disco: um servidor que cai no meio volta com o quarto como era. */
public class MusicBoxBlockEntity extends BlockEntity {
    public enum State implements StringRepresentable {
        READY, FIGHTING, RESTING;

        static final Codec<State> CODEC = StringRepresentable.fromEnum(State::values);

        @Override
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    public static final int LEAVE_TICKS = 200, REST_TICKS = 24_000, LAMPS_LEFT = 2, COURAGE_TICKS = 100;
    private static final int GLITTER_TICKS = 10;
    public static final ResourceKey<LootTable> FIRST_VICTORY = ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("gameplay/bogeyman_first")), NEXT_VICTORY = ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("gameplay/bogeyman_again"));
    private static final Codec<Map<UUID, List<ItemStack>>> REWARDS = Codec.unboundedMap(UUIDUtil.STRING_CODEC, ItemStack.CODEC.listOf());

    private State state = State.READY;
    private long restUntil;
    private int away;
    private @Nullable Bogeyman boss;
    /** O baú, os três armários na ordem de {@link RoomLayout#WARDROBES}, e a cama. */
    private List<Hideout> hideouts = List.of();
    /** Falso até arrumar o quarto: o chunk pode ter sido salvo no meio da luta. */
    private boolean tidy, golden;
    /** Quem pisou no quarto durante esta luta. */
    private final Set<UUID> fighters = new HashSet<>();
    /** O que cada um ainda não tirou do baú. */
    private final Map<UUID, List<ItemStack>> rewards = new HashMap<>();

    public MusicBoxBlockEntity(BlockPos pos, BlockState blockState) { super(SomniumBlocks.MUSIC_BOX_ENTITY, pos, blockState); }

    public State state() { return state; }

    public @Nullable Bogeyman boss() { return boss; }

    public List<Hideout> hideouts() { return hideouts; }

    public Direction facing() { return getBlockState().getValue(MusicBoxBlock.FACING); }

    /** O bloco do meio do piso. */
    public BlockPos center() { return RoomLayout.center(worldPosition, facing()); }

    public BlockPos at(Vec3i offset) { return RoomLayout.at(center(), facing(), offset); }

    /** Quem está vivo dentro do quarto, também no Criativo. */
    public List<ServerPlayer> players() {
        if (!(level instanceof ServerLevel server)) return List.of();
        BlockPos center = center();
        return server.getPlayers(player -> player.isAlive() && !player.isSpectator() && RoomLayout.isInside(center, player.position()));
    }

    public List<BlockPos> lampsLit() {
        return RoomLayout.LAMPS.stream().map(this::at).filter(pos -> level.getBlockState(pos).is(SomniumBlocks.GIANT_LAMP) && level.getBlockState(pos).getValue(GiantLampBlock.LIT)).toList();
    }

    public List<BlockPos> lampsDark() {
        var lit = lampsLit();
        return RoomLayout.LAMPS.stream().map(this::at).filter(pos -> !lit.contains(pos)).toList();
    }

    public int litLamps() { return lampsLit().size(); }

    public void wind(ServerLevel level, ServerPlayer player) {
        if (state == State.FIGHTING) return;
        if (state == State.RESTING) {
            player.sendOverlayMessage(Component.translatable("somnium.music_box.resting"));
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            player.sendOverlayMessage(Component.translatable("somnium.music_box.peaceful"));
            return;
        }
        BlockPos center = center();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RoomLayout.HALF, 1, -RoomLayout.HALF), center.offset(RoomLayout.HALF, RoomLayout.HEIGHT, RoomLayout.HALF))) putOut(level, pos);
        List<Vec3i> dark = new ArrayList<>(RoomLayout.LAMPS);
        Collections.shuffle(dark, new java.util.Random(level.getRandom().nextLong()));
        for (int i = 0; i < dark.size(); i++) GiantLampBlock.set(level, at(dark.get(i)), i < LAMPS_LEFT);
        level.playSound(null, worldPosition, SomniumSounds.of("block.music_box.wind"), SoundSource.BLOCKS, 2, 1);
        state = State.FIGHTING;
        away = 0;
        furnish(level);
        fighters.clear();
        boss = Bogeyman.start(level, this, BogeymanRules.maxHealth(players().size()));
        setChanged();
    }

    /** Se há aqui uma luz que um jogador pôs. As do quarto e as que nada quebra não contam. */
    static boolean isPlayerLight(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getLightEmission() > 0 && !state.is(SomniumBlocks.GIANT_LAMP) && (state.getBlock() instanceof LiquidBlock || state.getDestroySpeed(level, pos) >= 0);
    }

    /** Ela cai como item. Lava só apaga. */
    static void putOut(ServerLevel level, BlockPos pos) {
        if (!isPlayerLight(level, pos)) return;
        if (level.getBlockState(pos).getBlock() instanceof LiquidBlock) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        else dropWhole(level, pos);
    }

    /** Quebra como Toque Suave: o que é do jogador volta inteiro. */
    static void dropWhole(ServerLevel level, BlockPos pos) {
        var tool = new ItemStack(Items.NETHERITE_PICKAXE);
        tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        Block.dropResources(level.getBlockState(pos), level, pos, level.getBlockEntity(pos), null, tool);
        level.destroyBlock(pos, false);
    }

    /** Repõe o que sumiu, por /kill por exemplo. */
    private void furnish(ServerLevel level) {
        if (hideouts.size() == RoomLayout.WARDROBES.size() + 2 && hideouts.stream().noneMatch(Hideout::isRemoved)) return;
        hideouts.forEach(Hideout::discard);
        hideouts = new ArrayList<>();
        hideouts.add(Hideout.create(level, this, Hideout.Kind.CHEST, RoomLayout.chestCells(), Direction.SOUTH));
        for (Vec3i wardrobe : RoomLayout.WARDROBES) hideouts.add(Hideout.create(level, this, Hideout.Kind.WARDROBE, RoomLayout.wardrobeCells(wardrobe), RoomLayout.wardrobeFront(wardrobe)));
        hideouts.add(Hideout.create(level, this, Hideout.Kind.BED, RoomLayout.bedCells(), Direction.SOUTH));
    }

    public void onDefeated(ServerLevel level) {
        if (state != State.FIGHTING) return;
        boss = null; // a animação de morte termina sozinha
        for (UUID id : fighters) reward(level, id);
        fighters.clear();
        restUntil = level.getGameTime() + REST_TICKS;
        reset(level, State.RESTING);
    }

    private void reset(ServerLevel level, State next) {
        if (boss != null) boss.discard();
        boss = null;
        state = next;
        hideouts.forEach(Hideout::open);
        golden = false;
        for (Vec3i lamp : RoomLayout.LAMPS) {
            GiantLampBlock.set(level, at(lamp), true);
            GiantLampBlock.gild(level, at(lamp), false);
        }
        setChanged();
    }

    public void tick(ServerLevel level) {
        BlockPos center = center();
        if (!tidy) {
            int edge = RoomLayout.HALF + 1;
            if (!level.hasChunksAt(center.getX() - edge, center.getZ() - edge, center.getX() + edge, center.getZ() + edge)) return;
            tidy = true;
            if (state != State.FIGHTING) reset(level, state);
        }
        furnish(level);
        if (state == State.RESTING && level.getGameTime() >= restUntil) {
            state = State.READY;
            setChanged();
        }
        if (!rewards.isEmpty() && state != State.FIGHTING && level.getGameTime() % GLITTER_TICKS == 0) {
            Vec3 lid = hideouts.getFirst().position().add(0, 2.6, 0);
            level.sendParticles(ParticleTypes.WAX_ON, lid.x, lid.y, lid.z, 6, 1.2, 0.3, 0.7, 0);
        }
        if (state != State.FIGHTING) return;
        for (ServerPlayer player : players()) if (!player.isCreative()) fighters.add(player.getUUID());
        encourage(level);
        // Um só ajuda, por mais que tragam.
        level.getEntitiesOfClass(PatchedBear.class, new AABB(center).inflate(RoomLayout.HALF, RoomLayout.HEIGHT, RoomLayout.HALF), bear -> bear.isMended() && RoomLayout.isInside(center, bear.position()))
            .stream().min(java.util.Comparator.comparingInt(PatchedBear::getId)).ifPresent(bear -> bear.join(this));
        away = players().isEmpty() ? away + 1 : 0;
        if (away >= LEAVE_TICKS || level.getDifficulty() == Difficulty.PEACEFUL || boss == null || boss.isRemoved()) reset(level, State.READY);
    }

    /** Com os seis abajures acesos, ninguém no quarto tem medo. Passa um pouco depois do primeiro que se apagar. */
    private void encourage(ServerLevel level) {
        boolean all = litLamps() == RoomLayout.LAMPS.size();
        if (all != golden) {
            golden = all;
            for (Vec3i lamp : RoomLayout.LAMPS) GiantLampBlock.gild(level, at(lamp), all);
            if (all) level.playSound(null, center().above(2), SomniumSounds.of("block.giant_lamp.chorus"), SoundSource.BLOCKS, 3, 1);
        }
        if (!all) return;
        for (ServerPlayer player : players()) {
            var now = player.getEffect(SomniumEffects.COURAGE);
            if (now == null || now.endsWithin(COURAGE_TICKS - 20)) player.addEffect(new MobEffectInstance(SomniumEffects.COURAGE, COURAGE_TICKS, 0, true, false, true));
        }
    }

    private void reward(ServerLevel level, UUID id) {
        var table = SomniumSavedData.get(level.getServer()).markBogeymanVictory(id) ? FIRST_VICTORY : NEXT_VICTORY;
        var loot = level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY));
        rewards.computeIfAbsent(id, player -> new ArrayList<>()).addAll(loot);
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
        if (player == null) return;
        player.sendSystemMessage(Component.translatable("somnium.music_box.reward"));
        SomniumTriggers.BOGEYMAN_DEFEATED.trigger(player);
    }

    /** Se quem lutou ainda não o tinha vencido. */
    boolean isFirstVictory(ServerLevel level) { return fighters.stream().anyMatch(id -> !SomniumSavedData.get(level.getServer()).hasBeatenBogeyman(id)); }

    /** @return se havia no baú algo para este jogador; vai tudo para ele */
    boolean claim(ServerPlayer player) {
        if (state == State.FIGHTING || !(level instanceof ServerLevel server)) return false;
        List<ItemStack> waiting = rewards.remove(player.getUUID());
        if (waiting == null) return false;
        for (ItemStack stack : waiting) player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
        hideouts.getFirst().show(Hideout.Mood.BURST);
        server.playSound(null, hideouts.getFirst().blockPosition(), SomniumSounds.of("entity.hideout.lid"), SoundSource.BLOCKS, 1.5F, 1);
        SomniumTriggers.BOGEYMAN_DEFEATED.trigger(player); // quem estava fora na vitória ganha aqui
        setChanged();
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("state", State.CODEC, state == State.FIGHTING ? State.READY : state);
        output.putLong("rest_until", restUntil);
        output.store("rewards", REWARDS, rewards);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        state = input.read("state", State.CODEC).orElse(State.READY);
        restUntil = input.getLongOr("rest_until", 0);
        rewards.clear();
        input.read("rewards", REWARDS).orElse(Map.of()).forEach((id, items) -> rewards.put(id, new ArrayList<>(items)));
    }
}
