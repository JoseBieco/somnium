package dev.somnium.falseawakening;

import dev.somnium.Somnium;
import dev.somnium.boss.VictoryRewards;
import dev.somnium.journal.Journal;
import dev.somnium.journal.JournalWatch;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.registry.SomniumTriggers;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import dev.somnium.travel.SafeSpot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** Dono dos três quartos de uma Clareira falsa: sorteia os erros, abre as portas e devolve tudo ao começo quando fica vazio. */
public class FalseHeartBlockEntity extends BlockEntity {
    public static final ResourceKey<LootTable> PRIZE = ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("gameplay/false_clearing"));
    public static final int ROOMS = 3, DOOR_TICKS = 2400, EMPTY_TICKS = 200;
    /** O piso dos quartos, contado do gramado, e a distância de um quarto ao outro. */
    public static final int FLOOR = -14, STEP = 10;
    private static final int FLICKER_TICKS = 30, ASK_TICKS = 200, HELD_TICKS = 6, DARK_TICKS = 50, HUSH_TICKS = 60, REACH = 24, HUSH_REACH = 26, HUSH_TOP = 30;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Consertados nesta visita: não voltam a errar nos quartos seguintes. */
    private final Set<Odd> fixed = EnumSet.noneOf(Odd.class);
    private final int[] waited = new int[ROOMS];
    private final int[] flicker = new int[ROOMS];
    private final Map<UUID, Long> asked = new HashMap<>();
    private final Map<UUID, Long> touched = new HashMap<>();
    /** Quem já tirou o prêmio desta Clareira. */
    private final Set<UUID> paid = new HashSet<>();
    /** Quem chegou ao corredor com tudo resolvido: o baú o espera, mesmo que os quartos recomecem. */
    private final Set<UUID> earned = new HashSet<>();
    /** Quem estava no corredor ou na escada no tick anterior. */
    private final Set<UUID> leaving = new HashSet<>();
    private boolean built, visited;
    private int empty;

    public FalseHeartBlockEntity(BlockPos pos, BlockState state) { super(SomniumBlocks.FALSE_HEART_ENTITY, pos, state); }

    /** O dono do lugar em que {@code pos} está. */
    public static Optional<FalseHeartBlockEntity> near(ServerLevel level, BlockPos pos) {
        for (int x = pos.getX() - REACH >> 4; x <= pos.getX() + REACH >> 4; x++) for (int z = pos.getZ() - REACH >> 4; z <= pos.getZ() + REACH >> 4; z++) {
            if (!level.hasChunk(x, z)) continue;
            for (BlockEntity entity : level.getChunk(x, z).getBlockEntities().values()) if (entity instanceof FalseHeartBlockEntity heart && heart.owns(pos)) return Optional.of(heart);
        }
        return Optional.empty();
    }

    private Rotation turn() {
        return switch (getBlockState().getValue(FalseHeartBlock.FACING)) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** A partir do gramado sob o arco, com o sul do lado de quem chega. */
    public BlockPos at(int x, int y, int z) { return worldPosition.offset(new BlockPos(x, y + 1, z).rotate(turn())); }

    /** A partir do piso, no meio do quarto. */
    public BlockPos in(int room, BlockPos spot) { return at(spot.getX(), FLOOR + spot.getY(), STEP - STEP * room + spot.getZ()); }

    private BlockPos local(BlockPos pos) {
        Rotation turn = turn(), back = turn == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : turn == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : turn;
        return pos.subtract(worldPosition.above()).rotate(back);
    }

    private boolean owns(BlockPos pos) {
        BlockPos at = local(pos);
        return Math.abs(at.getX()) <= REACH && Math.abs(at.getZ()) <= REACH && at.getY() >= FLOOR - 1 && at.getY() <= 8;
    }

    /** Quartos, corredor e escada. */
    private boolean isInside(BlockPos pos) {
        BlockPos at = local(pos);
        int x = at.getX(), y = at.getY(), z = at.getZ();
        return y >= FLOOR && (y < FLOOR + 5 && Math.abs(x) <= 5 && z >= -20 && z <= 15 || x >= -8 && x <= -6 && y <= 0 && z >= -18 && z <= -4);
    }

    /** @return -1 fora dos três quartos */
    private int room(BlockPos pos) {
        if (!isInside(pos)) return -1;
        BlockPos at = local(pos);
        int z = at.getZ();
        // A escada sobe por trás da parede do terceiro quarto.
        return z < -15 || at.getX() < -5 ? -1 : Math.min(ROOMS - 1, (15 - z) / STEP);
    }

    private List<ServerPlayer> dreamers(ServerLevel level) { return level.getPlayers(player -> player.isAlive() && !player.isSpectator() && isInside(player.blockPosition())); }

    /** Os objetos errados de um quarto, lidos do mundo. */
    public Set<Odd> wrong(int room) {
        Set<Odd> found = EnumSet.noneOf(Odd.class);
        for (Odd odd : Odd.values()) {
            BlockState state = level.getBlockState(in(room, odd.spots.getFirst()));
            if (state.getBlock() instanceof OddBlock && state.getValue(OddBlock.WRONG)) found.add(odd);
        }
        return found;
    }

    public boolean isOpen(int room) {
        BlockState door = level.getBlockState(door(room));
        return !door.is(SomniumBlocks.FALSE_DOOR) || door.getValue(DoorBlock.OPEN);
    }

    public BlockPos door(int room) { return in(room, new BlockPos(0, 1, -5)); }

    /** O arco falso trouxe alguém: ele "acorda" ao lado da cama do primeiro quarto. Nada do que diz para onde ele volta é tocado. */
    public void fall(ServerPlayer player) {
        ServerLevel level = player.level();
        // Resolvidos e vazios, os quartos ainda esperariam o reinício.
        if (!visited || isOpen(ROOMS - 1) && dreamers(level).isEmpty()) begin(level);
        move(player, in(0, new BlockPos(2, 1, 3)), 135);
        level.playSound(null, player.blockPosition(), SomniumSounds.of("block.false_awakening.wake"), SoundSource.BLOCKS, 0.8F, 1);
        Journal.Page page = Journal.page("false_clearing");
        if (Journal.state(player.getStats(), page) == Journal.State.UNKNOWN) JournalWatch.fell(player, page);
    }

    /** Saiu pelo fim, pela escada ou pelo arco. Quem cavou até ali sem cair no truque, ou sem resolver os quartos, não acordou de nada. */
    public void exit(ServerPlayer player) { if ((earned.contains(player.getUUID()) || paid.contains(player.getUUID())) && Journal.state(player.getStats(), Journal.page("false_clearing")) != Journal.State.UNKNOWN) SomniumTriggers.DREAM_EXIT.trigger(player); }

    private void move(ServerPlayer player, BlockPos to, float yaw) {
        player.stopRiding();
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, DARK_TICKS, 0, false, false, false));
        Vec3 feet = SafeSpot.near(player.level(), to).orElseGet(() -> clear(player.level(), to));
        player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), yaw + turn().ordinal() * 90, 0, true);
        player.resetFallDistance();
    }

    /** O que se construiu ali fica, a menos que não sobre onde pôr os pés. */
    private Vec3 clear(ServerLevel level, BlockPos feet) {
        level.destroyBlock(feet, true);
        level.destroyBlock(feet.above(), true);
        BlockPos floor = feet.below();
        if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) level.setBlockAndUpdate(floor, (floor.getY() < worldPosition.getY() ? Blocks.OAK_PLANKS : SomniumBlocks.DREAM_GRASS_BLOCK).defaultBlockState());
        return Vec3.atBottomCenterOf(feet);
    }

    /** Um erro no primeiro quarto, dois no segundo, três no terceiro, sem repetir. */
    private void begin(ServerLevel level) {
        reset(level);
        visited = true;
        List<Odd> order = new ArrayList<>(List.of(Odd.values()));
        Collections.shuffle(order, new java.util.Random(level.getRandom().nextLong()));
        for (int room = 0, next = 0; room < ROOMS; room++) for (int i = 0; i <= room; i++) set(level, room, order.get(next++), true);
        setChanged();
    }

    private void reset(ServerLevel level) {
        built = true;
        visited = false;
        empty = 0;
        fixed.clear();
        asked.clear();
        for (int room = 0; room < ROOMS; room++) {
            waited[room] = flicker[room] = 0;
            for (Odd odd : Odd.values()) set(level, room, odd, false);
            shut(level, door(room));
            light(level, room, true);
        }
        shut(level, in(0, new BlockPos(0, 1, 5))); // a porta por onde ninguém entrou
        lid(level, false);
        setChanged();
    }

    private void shut(ServerLevel level, BlockPos pos) {
        BlockState door = SomniumBlocks.FALSE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, turn().rotate(Direction.NORTH));
        level.setBlock(pos, door, QUIET);
        level.setBlock(pos.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), QUIET);
    }

    private void set(ServerLevel level, int room, Odd odd, boolean wrong) {
        BlockState state = SomniumBlocks.ODD.get(odd).defaultBlockState().setValue(OddBlock.FACING, turn().rotate(odd.facing)).setValue(OddBlock.WRONG, wrong).setValue(OddBlock.PHASE, odd == Odd.WINDOW ? room : 0);
        for (int part = 0; part < odd.spots.size(); part++) level.setBlock(in(room, odd.spots.get(part)), state.setValue(OddBlock.PART, part), QUIET);
    }

    private void light(ServerLevel level, int room, boolean lit) {
        BlockPos lamp = in(room, new BlockPos(0, 5, 0));
        BlockState state = level.getBlockState(lamp);
        if (state.is(Blocks.REDSTONE_LAMP) && state.getValue(BlockStateProperties.LIT) != lit) level.setBlock(lamp, state.setValue(BlockStateProperties.LIT, lit), QUIET);
    }

    /** A escada sai sob o gramado, e só se abre para quem chegou ao fim. */
    private void lid(ServerLevel level, boolean open) {
        for (int x = -8; x <= -7; x++) for (int z = -7; z <= -5; z++) {
            BlockPos pos = at(x, 0, z);
            BlockState state = level.getBlockState(pos);
            if (open ? state.is(SomniumBlocks.DREAM_GRASS_BLOCK) || state.is(SomniumBlocks.DREAM_DIRT) : state.isAir()) level.setBlockAndUpdate(pos, (open ? Blocks.AIR : SomniumBlocks.DREAM_GRASS_BLOCK).defaultBlockState());
        }
    }

    /** Com o botão preso, o jogo repete o toque a cada 4 ticks, e o segundo desfaria o primeiro. */
    boolean isHeld(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long before = touched.put(player.getUUID(), now);
        return before != null && now - before < HELD_TICKS;
    }

    public void touch(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.level();
        int room = room(pos);
        BlockState state = level.getBlockState(pos);
        if (room < 0 || !(state.getBlock() instanceof OddBlock block)) return;
        Odd odd = block.odd();
        if (state.getValue(OddBlock.WRONG)) {
            fixed.add(odd);
            set(level, room, odd, false);
            level.playSound(null, pos, SomniumSounds.of("block.false_awakening.fix"), SoundSource.BLOCKS, 1, 1);
            if (wrong(room).isEmpty()) open(level, room);
        } else if (odd == Odd.BED) lieDown(player);
        else if (!isOpen(room)) miss(level, room, odd);
        setChanged();
    }

    /** O primeiro toque na cama pergunta; o segundo devolve ao gramado. */
    private void lieDown(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long before = asked.put(player.getUUID(), now);
        if (before == null || now - before > ASK_TICKS) {
            player.sendOverlayMessage(Component.translatable("somnium.false_awakening.lie_down"));
            return;
        }
        asked.remove(player.getUUID());
        move(player, at(0, 1, 8), 180);
    }

    /** As luzes piscam, e o que falta achar muda de lugar. */
    private void miss(ServerLevel level, int room, Odd touched) {
        Set<Odd> now = wrong(room);
        List<Odd> free = new ArrayList<>(List.of(Odd.values()));
        free.removeAll(fixed);
        free.remove(touched);
        for (int other = 0; other < ROOMS; other++) if (other != room) free.removeAll(wrong(other));
        Collections.shuffle(free, new java.util.Random(level.getRandom().nextLong()));
        // Só fica onde estava o que não tem outro objeto livre para onde ir.
        free.sort(Comparator.comparing(now::contains));
        now.forEach(odd -> set(level, room, odd, false));
        free.stream().limit(now.size()).forEach(odd -> set(level, room, odd, true));
        flicker[room] = FLICKER_TICKS;
        level.playSound(null, in(room, new BlockPos(0, 4, 0)), SomniumSounds.of("block.false_awakening.miss"), SoundSource.BLOCKS, 0.8F, 1);
    }

    /** @return se havia no baú algo para este jogador */
    boolean claim(ServerPlayer player) {
        if (!isOpen(ROOMS - 1) && !earned.contains(player.getUUID()) || !paid.add(player.getUUID())) return false;
        ServerLevel level = player.level();
        VictoryRewards.roll(level, PRIZE).forEach(stack -> player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY));
        level.playSound(null, player.blockPosition(), SomniumSounds.of("block.dawn_chest.open"), SoundSource.BLOCKS, 1, 1);
        Journal.study(player, Journal.page("false_clearing"));
        setChanged();
        return true;
    }

    private void open(ServerLevel level, int room) {
        if (isOpen(room)) return;
        BlockPos door = door(room);
        for (BlockPos half : new BlockPos[] {door, door.above()}) level.setBlock(half, level.getBlockState(half).setValue(DoorBlock.OPEN, true), QUIET);
        level.playSound(null, door, SomniumSounds.of("block.false_awakening.open"), SoundSource.BLOCKS, 1, 1);
        if (room == ROOMS - 1) lid(level, true);
        setChanged();
    }

    public void tick(ServerLevel level) {
        if (!level.hasChunksAt(worldPosition.getX() - REACH, worldPosition.getZ() - REACH, worldPosition.getX() + REACH, worldPosition.getZ() + REACH)) return;
        if (!built) reset(level);
        if (level.getGameTime() % 20 == 0) hush(level);
        List<ServerPlayer> dreamers = dreamers(level);
        for (UUID id : leaving) if (level.getPlayerByUUID(id) instanceof ServerPlayer player && player.isAlive() && !isInside(player.blockPosition()) && local(player.blockPosition()).getY() > 0) exit(player);
        leaving.clear();
        for (ServerPlayer player : dreamers) if (room(player.blockPosition()) < 0) {
            leaving.add(player.getUUID());
            if (isOpen(ROOMS - 1) && !paid.contains(player.getUUID())) earned.add(player.getUUID());
        }
        if (dreamers.isEmpty()) {
            if (visited && ++empty >= EMPTY_TICKS) reset(level);
            return;
        }
        empty = 0;
        if (!visited) begin(level); // entrou cavando
        // Quem está no corredor ou na escada, por onde quer que tenha entrado, sempre pode subir.
        if (dreamers.stream().anyMatch(player -> room(player.blockPosition()) < 0)) lid(level, true);
        for (int room = 0; room < ROOMS; room++) {
            int here = room;
            var inside = dreamers.stream().filter(player -> room(player.blockPosition()) == here).toList();
            // Acende também o que ficou apagado se o servidor fechou no meio de um piscar.
            light(level, room, flicker[room] == 0 || --flicker[room] / 4 % 2 == 0);
            if (inside.isEmpty()) continue;
            // O relógio que anda para trás também anda depressa: dá para achá-lo de ouvido.
            if (level.getGameTime() % (wrong(room).contains(Odd.CLOCK) ? 8 : 20) == 0) level.playSound(null, in(room, Odd.CLOCK.spots.getFirst()), SomniumSounds.of("block.false_awakening.tick"), SoundSource.BLOCKS, 0.25F, 1);
            if (level.getGameTime() % 4 == 0) stir(level, room, inside);
            if (!isOpen(room) && ++waited[room] >= DOOR_TICKS) open(level, room);
        }
        if (level.getGameTime() % 20 == 0) setChanged();
    }

    /** Os olhos do retrato e as costas da pelúcia seguem o mais próximo; a coberta sobe e desce. */
    private void stir(ServerLevel level, int room, List<ServerPlayer> inside) {
        for (Odd odd : wrong(room)) {
            BlockPos pos = in(room, odd.spots.getFirst());
            Vec3 way = inside.stream().map(ServerPlayer::position).min(Comparator.comparingDouble(Vec3.atCenterOf(pos)::distanceToSqr)).orElseThrow().subtract(Vec3.atCenterOf(pos));
            BlockState state = level.getBlockState(pos), next = state;
            if (odd == Odd.PORTRAIT) {
                double side = way.dot(Vec3.atLowerCornerOf(state.getValue(OddBlock.FACING).getClockWise().getUnitVec3i()));
                next = state.setValue(OddBlock.PHASE, side > 1 ? 0 : side < -1 ? 2 : 1);
            } else if (odd == Odd.PLUSH) next = state.setValue(OddBlock.FACING, Direction.getApproximateNearest(-way.x, 0, -way.z));
            else if (odd == Odd.BED) {
                int breath = (int) (level.getGameTime() / 8 % 6);
                next = state.setValue(OddBlock.PHASE, Math.min(breath, 6 - breath));
            }
            if (next == state) continue;
            for (int part = 0; part < odd.spots.size(); part++) level.setBlock(in(room, odd.spots.get(part)), next.setValue(OddBlock.PART, part), QUIET);
        }
    }

    /** Na ilha não há som além do passo de quem anda, que volta atrasado. O efeito leva isso ao cliente. */
    private void hush(ServerLevel level) {
        for (ServerPlayer player : level.getPlayers(player -> {
            BlockPos at = local(player.blockPosition());
            return Math.hypot(at.getX(), at.getZ()) <= HUSH_REACH && at.getY() >= FLOOR - 1 && at.getY() <= HUSH_TOP;
        })) player.addEffect(new MobEffectInstance(SomniumEffects.HUSH, HUSH_TICKS, 0, true, false, false));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("built", built);
        output.putBoolean("visited", visited);
        output.putInt("empty", empty);
        output.store("paid", UUIDUtil.CODEC.listOf(), List.copyOf(paid));
        output.store("earned", UUIDUtil.CODEC.listOf(), List.copyOf(earned));
        output.putInt("fixed", fixed.stream().mapToInt(odd -> 1 << odd.ordinal()).sum());
        for (int room = 0; room < ROOMS; room++) output.putInt("waited_" + room, waited[room]);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        built = input.getBooleanOr("built", false);
        visited = input.getBooleanOr("visited", false);
        empty = input.getIntOr("empty", 0);
        paid.clear();
        paid.addAll(input.read("paid", UUIDUtil.CODEC.listOf()).orElse(List.of()));
        earned.clear();
        earned.addAll(input.read("earned", UUIDUtil.CODEC.listOf()).orElse(List.of()));
        int mask = input.getIntOr("fixed", 0);
        fixed.clear();
        for (Odd odd : Odd.values()) if ((mask >> odd.ordinal() & 1) == 1) fixed.add(odd);
        for (int room = 0; room < ROOMS; room++) waited[room] = input.getIntOr("waited_" + room, 0);
    }
}
