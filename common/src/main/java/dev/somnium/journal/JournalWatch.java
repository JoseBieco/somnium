package dev.somnium.journal;

import java.util.Map;
import java.util.UUID;

import com.google.common.collect.MapMaker;
import dev.somnium.Somnium;
import dev.somnium.entity.BarkEye;
import dev.somnium.entity.CrawlingPhantom;
import dev.somnium.entity.ParalysisSentinel;
import dev.somnium.entity.SleeplessRam;
import dev.somnium.travel.Clearing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Repara no que o jogador olha e em onde ele está. */
public final class JournalWatch {
    public static final double REACH = 24;
    private static final int EVERY = 10, LOOKS = 3;
    private static final double MIN_COS = Math.cos(Math.toRadians(10)), CLEARING = 28;
    private static final Map<Player, Gaze> GAZES = new MapMaker().weakKeys().makeMap();

    private static final class Gaze {
        private @Nullable UUID at;
        private Journal.@Nullable Page page;
        private int looks;
        private Journal.@Nullable Page place;
    }

    private JournalWatch() {}

    public static void tick(ServerPlayer player) {
        if (player.isSpectator() || player.tickCount % EVERY != 0) return;
        look(player);
        visit(player);
    }

    /** A terceira conferência seguida na mesma criatura, 20 ticks depois da primeira, conta uma vez. */
    public static void look(ServerPlayer player) {
        Gaze gaze = GAZES.computeIfAbsent(player, key -> new Gaze());
        Mob mob = watched(player);
        if (mob == null) {
            // Quem já contou não conta de novo só porque os olhos se desviaram.
            if (gaze.looks < LOOKS) gaze.looks = 0;
            return;
        }
        // Até contar vale a espécie: num rebanho, a mira passa de um para outro.
        Journal.Page page = Journal.page(mob.getType());
        if (page != gaze.page || gaze.looks == LOOKS && !mob.getUUID().equals(gaze.at)) gaze.looks = 0;
        gaze.page = page;
        gaze.at = mob.getUUID();
        if (gaze.looks < LOOKS && ++gaze.looks == LOOKS) Journal.saw(player, page);
    }

    private static @Nullable Mob watched(ServerPlayer player) {
        Vec3 eye = player.getEyePosition(), look = player.getViewVector(1);
        Mob best = null;
        double nearest = -1;
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(REACH), mob -> mob.isAlive() && !mob.isInvisibleTo(player) && Journal.page(mob.getType()) != null && !isDisguised(mob))) {
            Vec3 way = mob.getBoundingBox().getCenter().subtract(eye);
            double distance = way.length(), cos = way.dot(look) / distance;
            // De perto, um chefe enche a tela sem que o centro dele esteja na mira.
            if (distance > REACH || cos <= nearest || cos < MIN_COS && mob.getBoundingBox().clip(eye, eye.add(look.scale(REACH))).isEmpty()) continue;
            if (player.level().clip(new ClipContext(eye, eye.add(way), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) continue;
            nearest = cos;
            best = mob;
        }
        return best;
    }

    /** Nem o Diário nem a Lente podem avisar que a estátua é uma Sentinela. Vale nos dois lados. */
    public static boolean isDisguised(LivingEntity mob) {
        return switch (mob) {
            case ParalysisSentinel sentinel -> sentinel.isDisguised();
            case BarkEye eye -> !eye.isOpen();
            case CrawlingPhantom phantom -> phantom.isCamouflaged();
            case SleeplessRam ram -> !ram.isRevealed();
            default -> false;
        };
    }

    /** Conta ao entrar, não enquanto fica. */
    public static void visit(ServerPlayer player) {
        Gaze gaze = GAZES.computeIfAbsent(player, key -> new Gaze());
        Journal.Page place = place(player, player.blockPosition());
        if (place == gaze.place) return;
        gaze.place = place;
        if (place == null) return;
        Journal.saw(player, place);
        // Nenhum dos dois tem baú: estar ali é tudo o que há para ver.
        if (place.name().equals("clearing") || place.name().equals("broken_dial")) Journal.study(player, place);
    }

    /** O arco falso abriu a página: é a visita que ele já faz, e não outra. */
    public static void fell(ServerPlayer player, Journal.Page place) {
        GAZES.computeIfAbsent(player, key -> new Gaze()).place = place;
        Journal.saw(player, place);
    }

    /** Abrir um recipiente de um lugar o estuda, mesmo que outro jogador já o tenha esvaziado. */
    public static void onOpen(ServerPlayer player, @Nullable MenuProvider menu) {
        if (player.isSpectator() || !(menu instanceof RandomizableContainerBlockEntity chest)) return;
        Journal.Page place = place(player, chest.getBlockPos());
        // Os baús dos quartos falsos são cenário; quem estuda aquele lugar é o do fim.
        if (place != null && !place.name().equals("false_clearing")) Journal.study(player, place);
    }

    public static void onTouch(ServerPlayer player, Entity entity) {
        if (player.isSpectator()) return;
        Journal.Page page = Journal.page(entity.getType());
        if (page != null && page.friendly()) Journal.study(player, page);
    }

    private static Journal.@Nullable Page place(ServerPlayer player, BlockPos pos) {
        var level = player.level();
        if (level.dimension() == Somnium.INSOMNIA_PLANE && pos.closerToCenterThan(Clearing.ARRIVAL, CLEARING)) return Journal.page("clearing");
        var start = level.structureManager().getStructureWithPieceAt(pos, structure -> structure.unwrapKey().filter(key -> key.identifier().getNamespace().equals(Somnium.MOD_ID)).isPresent());
        if (start == null) return null;
        var id = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(start.getStructure());
        Journal.Page page = id == null ? null : Journal.page(id.getPath());
        // O Diário não entrega o truque: a página da Clareira falsa só vale para quem já caiu nele.
        return page != null && page.name().equals("false_clearing") && Journal.state(player.getStats(), page) == Journal.State.UNKNOWN ? null : page;
    }
}
