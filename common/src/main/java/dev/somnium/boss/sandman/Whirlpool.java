package dev.somnium.boss.sandman;

import java.util.HashMap;
import java.util.Map;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.BossProp;
import dev.somnium.boss.sandman.SandmanRules.Attack;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O buraco do Redemoinho. O jogador se move no próprio cliente, e é lá que o puxão age. */
public class Whirlpool extends BossProp<Sandman> {
    public static final double RADIUS = 6, MOUTH = 1.4;
    private static final double PULL = 0.055, TALL = 1.6, SPIRE_TOP = 2.5;
    private static final int LIFE_TICKS = 60, AGAIN = 30;
    private static final RawAnimation TURN = RawAnimation.begin().thenLoop("turn");

    private final Map<Entity, Integer> struck = new HashMap<>();

    public Whirlpool(EntityType<? extends Whirlpool> type, Level level) { super(type, level); }

    public static void open(ServerLevel level, Sandman boss, Vec3 spot) {
        var hole = new Whirlpool(SomniumEntities.WHIRLPOOL, level);
        hole.boss = boss;
        hole.setPos(spot.x, boss.floor(), spot.z);
        level.addFreshEntity(hole);
    }

    @Override
    public void tick() {
        super.tick();
        for (Player player : level().getEntitiesOfClass(Player.class, new AABB(position(), position()).inflate(RADIUS, TALL, RADIUS), this::reaches)) if (player.isLocalInstanceAuthoritative()) player.setDeltaMovement(player.getDeltaMovement().add(pull(player.position())));
    }

    /** Ele pode se abrir sob uma torre de areia, e a luz de dentro dela o deixaria preto. */
    @Override
    public Vec3 getLightProbePosition(float partialTick) { return position().add(0, SPIRE_TOP, 0); }

    private boolean reaches(Player player) { return !player.isSpectator() && !player.getAbilities().flying && player.position().subtract(position()).horizontalDistance() <= RADIUS; }

    /** Quanto a velocidade de quem está ali muda a cada tick. */
    public Vec3 pull(Vec3 from) {
        Vec3 way = position().subtract(from).multiply(1, 0, 1);
        return way.length() < 0.3 || way.length() > RADIUS ? Vec3.ZERO : way.normalize().scale(PULL);
    }

    @Override
    protected void act(ServerLevel level, Sandman boss) {
        if (tickCount > LIFE_TICKS || !boss.isFighting()) {
            discard();
            return;
        }
        for (var player : boss.targets()) {
            Vec3 way = player.position().subtract(position());
            if (way.horizontalDistance() > MOUTH || way.y > TALL || tickCount - struck.getOrDefault(player, -AGAIN) < AGAIN) continue;
            struck.put(player, tickCount);
            boss.strikeWithSand(level, player, Attack.WHIRL);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<Whirlpool>("turn", 0, test -> test.setAndContinue(TURN))); }
}
