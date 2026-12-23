package dev.somnium.client;

import dev.somnium.enchantment.SomniumEnchantments;
import dev.somnium.entity.CrawlingPhantom;
import dev.somnium.item.WakefulnessItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** O contorno que só quem usa Lucidez, ou o elmo de Vigília contra o Tecelão, vê. */
public final class LucidityOutline {
    private static final double RANGE_PER_LEVEL = 8;

    private LucidityOutline() {}

    public static boolean shows(@Nullable Player viewer, Entity entity) {
        if (viewer != null && WakefulnessItems.marksReal(viewer, entity)) return true;
        if (viewer == null || !(entity instanceof Mob) || !entity.isInvisible() && !(entity instanceof CrawlingPhantom phantom && phantom.isCamouflaged())) return false;
        double range = RANGE_PER_LEVEL * SomniumEnchantments.level(viewer, EquipmentSlot.HEAD, SomniumEnchantments.LUCIDITY);
        return viewer.distanceToSqr(entity) <= range * range && range > 0;
    }
}
