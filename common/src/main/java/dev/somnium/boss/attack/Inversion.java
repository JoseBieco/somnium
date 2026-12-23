package dev.somnium.boss.attack;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverArena;
import dev.somnium.boss.WeaverAttack;
import dev.somnium.item.WakefulnessItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/** Joga todos da arena uns dez blocos para cima, de uma vez. */
public final class Inversion implements WeaverAttack {
    private static final int LIFT_TICKS = 40, LIFT_LEVEL = 5, DOTS = 24;

    @Override
    public void warn(NightmareWeaver boss, int tick) {
        boss.show(NightmareWeaver.Act.SPREAD);
        if (tick % 4 != 0 || !(boss.level() instanceof ServerLevel level)) return;
        // Um anel que sobe do piso inteiro.
        for (int i = 0; i < DOTS; i++) {
            double angle = i * Math.TAU / DOTS, radius = 3 + tick * 0.6;
            Vec3 dot = WeaverArena.above(boss.center(), 0.1).add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
            level.sendParticles(ParticleTypes.END_ROD, true, true, dot.x, dot.y, dot.z, 0, 0, 1, 0, 0.25);
        }
    }

    @Override
    public boolean run(NightmareWeaver boss, int tick) {
        if (boss.level() instanceof ServerLevel level)
            for (ServerPlayer player : WeaverArena.players(level, boss.center(), WeaverArena.REACH))
                if (!player.isCreative() && player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, LIFT_TICKS, LIFT_LEVEL), boss)) WakefulnessItems.softenNextFall(player);
        return false;
    }
}
