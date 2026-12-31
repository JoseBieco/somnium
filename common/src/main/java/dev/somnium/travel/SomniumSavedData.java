package dev.somnium.travel;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.somnium.Somnium;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Dados de viagem do mundo inteiro, por jogador. */
public class SomniumSavedData extends SavedData {
    /** Cama pela qual o jogador entrou no Plano. */
    public record ReturnPoint(ResourceKey<Level> dimension, BlockPos bed) {
        static final Codec<ReturnPoint> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(ReturnPoint::dimension),
            BlockPos.CODEC.fieldOf("bed").forGetter(ReturnPoint::bed)
        ).apply(i, ReturnPoint::new));
    }

    public static final Codec<SomniumSavedData> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.unboundedMap(UUIDUtil.STRING_CODEC, ReturnPoint.CODEC).optionalFieldOf("return_points", Map.of()).forGetter(d -> d.returnPoints),
        Codec.unboundedMap(UUIDUtil.STRING_CODEC, BlockPos.CODEC).optionalFieldOf("last_beds", Map.of()).forGetter(d -> d.lastBeds),
        Codec.unboundedMap(UUIDUtil.STRING_CODEC, BlockPos.CODEC).optionalFieldOf("wake_beds", Map.of()).forGetter(d -> d.wakeBeds),
        Codec.BOOL.optionalFieldOf("clearing_placed", false).forGetter(d -> d.clearingPlaced),
        UUIDUtil.CODEC_SET.optionalFieldOf("weaver_victors", Set.of()).forGetter(d -> d.weaverVictors),
        UUIDUtil.CODEC_SET.optionalFieldOf("bogeyman_victors", Set.of()).forGetter(d -> d.bogeymanVictors),
        UUIDUtil.CODEC_SET.optionalFieldOf("waker_victors", Set.of()).forGetter(d -> d.wakerVictors),
        UUIDUtil.CODEC_SET.optionalFieldOf("weaver_plushes", Set.of()).forGetter(d -> d.weaverPlushes),
        UUIDUtil.CODEC_SET.optionalFieldOf("sandman_victors", Set.of()).forGetter(d -> d.sandmanVictors),
        UUIDUtil.CODEC_SET.optionalFieldOf("watchmaker_victors", Set.of()).forGetter(d -> d.watchmakerVictors),
        UUIDUtil.CODEC_SET.optionalFieldOf("double_victors", Set.of()).forGetter(d -> d.doubleVictors),
        UUIDUtil.CODEC_SET.optionalFieldOf("awakened_victors", Set.of()).forGetter(d -> d.awakenedVictors)
    ).apply(i, SomniumSavedData::new));

    // O jogo exige um tipo de conversão; o de armazenamento de comandos aceita qualquer conteúdo sem alterá-lo.
    public static final SavedDataType<SomniumSavedData> TYPE =
        new SavedDataType<>(Somnium.id("travel"), SomniumSavedData::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final Map<UUID, ReturnPoint> returnPoints;
    private final Map<UUID, BlockPos> lastBeds, wakeBeds;
    private boolean clearingPlaced;
    /** Quem já venceu cada chefe. */
    private final Set<UUID> weaverVictors, bogeymanVictors, wakerVictors, sandmanVictors, watchmakerVictors, doubleVictors, awakenedVictors;
    /** Quem já ganhou a pelúcia do Tecelão: quem o venceu antes de ela existir ganha na próxima. */
    private final Set<UUID> weaverPlushes;

    public SomniumSavedData() { this(Map.of(), Map.of(), Map.of(), false, Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), Set.of()); }

    private SomniumSavedData(Map<UUID, ReturnPoint> returnPoints, Map<UUID, BlockPos> lastBeds, Map<UUID, BlockPos> wakeBeds, boolean clearingPlaced, Set<UUID> weaverVictors, Set<UUID> bogeymanVictors, Set<UUID> wakerVictors, Set<UUID> weaverPlushes, Set<UUID> sandmanVictors, Set<UUID> watchmakerVictors, Set<UUID> doubleVictors, Set<UUID> awakenedVictors) {
        this.returnPoints = new HashMap<>(returnPoints);
        this.lastBeds = new HashMap<>(lastBeds);
        this.wakeBeds = new HashMap<>(wakeBeds);
        this.clearingPlaced = clearingPlaced;
        this.weaverVictors = new HashSet<>(weaverVictors);
        this.bogeymanVictors = new HashSet<>(bogeymanVictors);
        this.wakerVictors = new HashSet<>(wakerVictors);
        this.weaverPlushes = new HashSet<>(weaverPlushes);
        this.sandmanVictors = new HashSet<>(sandmanVictors);
        this.watchmakerVictors = new HashSet<>(watchmakerVictors);
        this.doubleVictors = new HashSet<>(doubleVictors);
        this.awakenedVictors = new HashSet<>(awakenedVictors);
    }

    public static SomniumSavedData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public Optional<ReturnPoint> returnPoint(UUID player) { return Optional.ofNullable(returnPoints.get(player)); }

    public void setReturnPoint(UUID player, ReturnPoint point) {
        returnPoints.put(player, point);
        setDirty();
    }

    public Optional<BlockPos> lastBed(UUID player) { return Optional.ofNullable(lastBeds.get(player)); }

    public void setLastBed(UUID player, BlockPos bed) {
        lastBeds.put(player, bed.immutable());
        setDirty();
    }

    /** A Cama em que ele chega na próxima vez, por ter sido acordado pelo Despertador. */
    public void setWakeBed(UUID player, BlockPos bed) {
        wakeBeds.put(player, bed.immutable());
        setDirty();
    }

    /** Vale uma vez só. */
    public Optional<BlockPos> takeWakeBed(UUID player) {
        BlockPos bed = wakeBeds.remove(player);
        if (bed != null) setDirty();
        return Optional.ofNullable(bed);
    }

    /** Quantos dos seis esta pessoa ainda não venceu. */
    public int missingBosses(UUID player) { return (int) java.util.stream.Stream.of(weaverVictors, bogeymanVictors, wakerVictors, sandmanVictors, watchmakerVictors, doubleVictors).filter(victors -> !victors.contains(player)).count(); }

    public boolean hasBeatenWeaver(UUID player) { return weaverVictors.contains(player); }

    /** @return se é a primeira vitória dele */
    public boolean markVictory(UUID player) {
        setDirty();
        return weaverVictors.add(player);
    }

    /** @return se é a primeira pelúcia dele */
    public boolean markWeaverPlush(UUID player) {
        setDirty();
        return weaverPlushes.add(player);
    }

    public boolean hasBeatenBogeyman(UUID player) { return bogeymanVictors.contains(player); }

    /** @return se é a primeira vitória dele */
    public boolean markBogeymanVictory(UUID player) {
        setDirty();
        return bogeymanVictors.add(player);
    }

    public boolean hasBeatenWaker(UUID player) { return wakerVictors.contains(player); }

    /** @return se é a primeira vitória dele */
    public boolean markWakerVictory(UUID player) {
        setDirty();
        return wakerVictors.add(player);
    }

    public boolean hasBeatenSandman(UUID player) { return sandmanVictors.contains(player); }

    /** @return se é a primeira vitória dele */
    public boolean markSandmanVictory(UUID player) {
        setDirty();
        return sandmanVictors.add(player);
    }

    public boolean hasBeatenWatchmaker(UUID player) { return watchmakerVictors.contains(player); }

    public boolean hasBeatenDouble(UUID player) { return doubleVictors.contains(player); }

    /** @return se é a primeira vitória dele */
    public boolean markDoubleVictory(UUID player) {
        setDirty();
        return doubleVictors.add(player);
    }

    /** @return se é a primeira vitória dele */
    public boolean markWatchmakerVictory(UUID player) {
        setDirty();
        return watchmakerVictors.add(player);
    }

    public boolean hasBeatenAwakened(UUID player) { return awakenedVictors.contains(player); }

    /** @return se é a primeira vitória dele */
    public boolean markAwakenedVictory(UUID player) {
        setDirty();
        return awakenedVictors.add(player);
    }

    public boolean isClearingPlaced() { return clearingPlaced; }

    public void markClearingPlaced() {
        clearingPlaced = true;
        setDirty();
    }
}
