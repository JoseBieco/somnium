package dev.somnium.entity;

import java.util.Comparator;
import java.util.Map;

import com.google.common.collect.MapMaker;
import dev.somnium.Somnium;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A Coruja no ombro: pia quando um hostil do mod chega perto, mesmo escondido, e olha para ele. */
public final class OwlWatch {
    public static final double REACH = 12;
    private static final int EVERY = 10, AGAIN = 100;
    private static final TagKey<EntityType<?>> ONEIRIC = TagKey.create(Registries.ENTITY_TYPE, Somnium.id("oneiric"));
    /** De cada jogador: a última criatura avisada e quando. */
    private static final Map<Player, int[]> WARNED = new MapMaker().weakKeys().makeMap();

    private OwlWatch() {}

    public static void tick(ServerPlayer player) {
        if (((OwlPerch) player).somnium$owls() == 0) return;
        // Agachar e pular a solta: sozinho, agachar é o que se faz para não ser ouvido.
        if (player.isShiftKeyDown() && player.getLastClientInput().jump()) {
            ((OwlPerch) player).somnium$release();
            return;
        }
        if (player.tickCount % EVERY != 0) return;
        Mob threat = threat(player);
        if (threat == null) return;
        int[] last = WARNED.computeIfAbsent(player, key -> new int[] {-1, -AGAIN});
        if (last[0] == threat.getId() && player.tickCount - last[1] < AGAIN * 3 || player.tickCount - last[1] < AGAIN && player.tickCount >= last[1]) return;
        last[0] = threat.getId();
        last[1] = player.tickCount;
        Vec3 from = player.getEyePosition().add(threat.position().subtract(player.position()).normalize().scale(2));
        player.level().playSound(null, from.x, from.y, from.z, SomniumSounds.of("entity.pillow_owl.warn"), SoundSource.NEUTRAL, 1, 1);
    }

    /** O hostil do mod mais próximo que ainda não está em paz com ele. */
    public static @Nullable Mob threat(Player player) {
        return player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(REACH), mob -> mob.isAlive() && mob.is(ONEIRIC) && mob.getType().getCategory() == MobCategory.MONSTER
            && mob.distanceTo(player) <= REACH && !(mob instanceof TruceMob truce && player instanceof ServerPlayer && !truce.isPrey(player))).stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }
}
