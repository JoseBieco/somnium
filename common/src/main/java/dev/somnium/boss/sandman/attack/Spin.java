package dev.somnium.boss.sandman.attack;

import java.util.HashMap;
import java.util.Map;

import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.sandman.SandmanAttack;
import dev.somnium.boss.sandman.SandmanRules;
import dev.somnium.boss.sandman.SandmanRules.Attack;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Girando: avança com o guarda-chuva aberto à frente. Ele vira devagar, e as costas ficam sem nada. */
public class Spin implements SandmanAttack {
    private static final int TICKS = 80, AGAIN = 20;
    private static final float TURN = 3;
    private static final double STEP = 0.17, REACH = 2.4, HIGH = 4;

    private final Map<Entity, Integer> struck = new HashMap<>();

    @Override
    public void warn(Sandman boss, ServerLevel level, int tick) {
        boss.show(Sandman.Act.OPEN);
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.sandman.open"), 1.5F, 1);
        boss.faceTarget();
    }

    @Override
    public boolean run(Sandman boss, ServerLevel level, int tick) {
        boss.show(Sandman.Act.SPIN);
        if (tick % 10 == 0) boss.playSound(SomniumSounds.of("entity.sandman.spin"), 1.2F, 1);
        var target = boss.target();
        if (target != null) {
            boss.face(target.position(), TURN);
            if (target.position().subtract(boss.position()).horizontalDistance() > 1.2) boss.setPos(boss.clamp(boss.position().add(Vec3.directionFromRotation(0, boss.getYRot()).scale(STEP))));
        }
        for (var player : boss.targets()) {
            Vec3 way = player.position().subtract(boss.position());
            if (way.horizontalDistance() > REACH || way.y > HIGH || !SandmanRules.isFacing(boss.getYRot(), way.x, way.z) || tick - struck.getOrDefault(player, -AGAIN) < AGAIN) continue;
            struck.put(player, tick);
            boss.strike(level, player, Attack.SPIN);
        }
        return tick + 1 < TICKS;
    }
}
