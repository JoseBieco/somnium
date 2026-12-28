package dev.somnium.boss.waker.attack;

import dev.somnium.registry.SomniumSounds;
import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerAttack;
import dev.somnium.boss.waker.WakerRules;
import dev.somnium.boss.waker.WakerRules.Attack;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Badaladas: as horas do piso se acendem numa ordem e batem na mesma ordem. A fatia que já bateu é segura. */
public class Hours implements WakerAttack {
    private static final int LIGHT_EVERY = 3, STRIKE_EVERY = 7, HOURS = 12;

    private int first, step;

    @Override
    public void warn(Waker boss, ServerLevel level, int tick) {
        boss.show(Waker.Act.HOURS);
        boss.glide(boss.center(), WakerRules.warning(Attack.HOURS) - tick);
        if (tick == 0) {
            first = boss.getRandom().nextInt(HOURS);
            step = WakerRules.STEPS[boss.getRandom().nextInt(WakerRules.STEPS.length)];
        }
        if (tick % LIGHT_EVERY == 0 && tick / LIGHT_EVERY < HOURS) {
            int hour = WakerRules.hourAt(first, step, tick / LIGHT_EVERY);
            fill(boss, level, hour, ParticleTypes.END_ROD, 6);
            level.playSound(null, boss.blockPosition(), SomniumSounds.of("entity.waker.hour"), SoundSource.HOSTILE, 1.5F, 0.6F + tick * 0.03F);
        }
    }

    @Override
    public boolean run(Waker boss, ServerLevel level, int tick) {
        int index = tick / STRIKE_EVERY, hour = WakerRules.hourAt(first, step, index);
        if (tick % STRIKE_EVERY == 0) fill(boss, level, hour, ParticleTypes.WAX_ON, 6); // a próxima, um instante antes
        if (tick % STRIKE_EVERY == STRIKE_EVERY - 1) {
            fill(boss, level, hour, ParticleTypes.CLOUD, 5);
            level.playSound(null, boss.blockPosition(), SomniumSounds.of("entity.waker.strike"), SoundSource.HOSTILE, 1.5F, 1);
            for (var player : boss.targets()) {
                Vec3 out = player.position().subtract(boss.center());
                if (WakerRules.hour(out.x, out.z) == hour && (out.y < 3 || player.onGround())) boss.strike(level, player, Attack.HOURS);
            }
        }
        return tick + 1 < STRIKE_EVERY * HOURS;
    }

    private static void fill(Waker boss, ServerLevel level, int hour, ParticleOptions particle, int each) {
        double angle = Math.toRadians(hour * 30);
        for (int far = 2; far <= 12; far += 2) Waker.signal(level, particle, boss.center().x + Math.sin(angle) * far, boss.floor() + 0.2, boss.center().z - Math.cos(angle) * far, each, far * 0.12, 0.1, far * 0.12, 0);
    }
}
