package dev.somnium.item;

import dev.somnium.registry.SomniumItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/** Quem move o jogador é o cliente ({@code CloudMovement}). Aqui o servidor só perdoa a queda de quem plana. */
public final class CloudMantle {
    public static final int GLIDE_TICKS = 60;

    private CloudMantle() {}

    public static boolean isWorn(LivingEntity entity) { return entity.getItemBySlot(EquipmentSlot.CHEST).is(SomniumItems.CLOUD_MANTLE); }

    /** Onde o pulo e o planar se recarregam. */
    public static boolean isSupported(LivingEntity entity) { return entity.onGround() || entity.isInWater() || entity.isInLava() || entity.onClimbable() || entity.isPassenger(); }

    /** @return os ticks planados neste salto */
    public static int tick(ServerPlayer player, int glided) {
        if (isSupported(player)) return 0;
        if (glided >= GLIDE_TICKS || player.fallDistance <= 0 || !player.getLastClientInput().jump() || !isWorn(player)) return glided;
        player.resetFallDistance();
        return glided + 1;
    }
}
