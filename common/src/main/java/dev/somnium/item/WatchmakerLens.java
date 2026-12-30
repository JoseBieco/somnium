package dev.somnium.item;

import dev.somnium.journal.JournalWatch;
import dev.somnium.registry.SomniumItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import org.jspecify.annotations.Nullable;

/** A Lente do Relojoeiro, na outra mão, diz quem está na mira. A tela é a de {@code LensOverlay}. */
public final class WatchmakerLens {
    private static final double REACH = 24;

    private WatchmakerLens() {}

    public static @Nullable LivingEntity target(Player player) {
        if (!player.getOffhandItem().is(SomniumItems.WATCHMAKER_LENS)) return null;
        return ProjectileUtil.getHitResultOnViewVector(player, seen -> seen instanceof LivingEntity && seen.isAlive() && seen.isPickable() && !seen.isInvisibleTo(player) && !JournalWatch.isDisguised((LivingEntity) seen), REACH) instanceof EntityHitResult hit ? (LivingEntity) hit.getEntity() : null;
    }
}
