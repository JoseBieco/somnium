package dev.somnium.block;

import java.util.Map;
import java.util.WeakHashMap;

import dev.somnium.item.WakefulnessItems;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Quem fica parado sobre Pedra de Insônia natural fica lento. */
public final class InsomniaStillness {
    private static final int TICKS = 60;
    private static final double MOVED = 0.1;
    private static final Map<ServerPlayer, Still> STILL = new WeakHashMap<>();

    private record Still(double x, double z, int ticks) {}

    private InsomniaStillness() {}

    public static void tick(ServerPlayer player) {
        if (player.isSpectator() || WakefulnessItems.wearsBoots(player) || !player.level().getBlockState(player.getOnPos()).is(SomniumBlocks.INSOMNIA_STONE)) {
            STILL.remove(player);
            return;
        }
        Still still = STILL.get(player);
        if (still == null || Math.hypot(player.getX() - still.x, player.getZ() - still.z) >= MOVED) still = new Still(player.getX(), player.getZ(), 0);
        int ticks = still.ticks + 1;
        if (ticks >= TICKS) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, TICKS));
            ticks = 0;
        }
        STILL.put(player, new Still(still.x, still.z, ticks));
    }
}
