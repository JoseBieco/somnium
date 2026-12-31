package dev.somnium.boss.mirror.attack;

import dev.somnium.boss.mirror.DoubleAttack;
import dev.somnium.boss.mirror.DoubleRules;
import dev.somnium.boss.mirror.DoubleRules.Attack;
import dev.somnium.boss.mirror.GlassHand;
import dev.somnium.boss.mirror.MirrorLayout;
import dev.somnium.boss.mirror.TheDouble;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Mão pelo vidro: sai da moldura diante de quem ele reflete e agarra quem estiver rente a ela. */
public class Hand implements DoubleAttack {
    private static final int REST = 14, HOLD_TICKS = 24;
    private static final double WIDE = 1.6;

    private Vec3 spot = Vec3.ZERO;
    private @Nullable GlassHand hand;

    @Override
    public void warn(TheDouble boss, ServerLevel level, int tick) {
        MirrorLayout layout = boss.layout();
        if (hand == null) {
            ServerPlayer near = boss.targets().stream().min(java.util.Comparator.comparingDouble(player -> Math.abs(layout.across(player.position())))).orElse(null);
            int side = -layout.side(boss.position());
            spot = layout.at(near == null ? 0 : layout.along(near.position()), 0);
            hand = GlassHand.reach(level, boss, spot.add(0, 1.1, 0), layout.at(0, side).subtract(layout.center()));
            boss.playSound(SomniumSounds.of("entity.the_double.reach"), 1.5F, 1);
        }
        for (int side : new int[] {-1, 1}) boss.line(level, ParticleTypes.WAX_ON, layout.at(layout.along(spot) - WIDE, side * DoubleRules.NEAR), layout.at(layout.along(spot) + WIDE, side * DoubleRules.NEAR));
    }

    @Override
    public boolean run(TheDouble boss, ServerLevel level, int tick) {
        if (tick > 0) return tick < REST;
        if (hand != null) hand.grab();
        MirrorLayout layout = boss.layout();
        level.playSound(null, spot.x, spot.y + 1, spot.z, SomniumSounds.of("entity.the_double.grab"), boss.getSoundSource(), 1.5F, 1);
        for (var player : boss.targets()) {
            Vec3 at = player.position();
            if (Math.abs(layout.across(at)) > DoubleRules.NEAR || Math.abs(layout.along(at) - layout.along(spot)) > WIDE || at.y - boss.floor() > DoubleRules.TOP || !boss.strike(level, player, Attack.HAND)) continue;
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, HOLD_TICKS, 5, false, false, false));
        }
        return true;
    }

    @Override
    public void stop(TheDouble boss) { if (hand != null) hand.discard(); }
}
