package dev.somnium.boss.awake;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverArena;
import dev.somnium.entity.PlayerImage;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** O Duplo de quem luta. Desta vez do mesmo lado, e de olhos abertos: fica até o fim da luta. */
public class AllyDouble extends PlayerImage {
    private static final double STRIDE = 0.24, REACH = 4, NEAREST = 3, FARTHEST = 13, BESIDE = 2.5;
    private static final int REST = 40;
    private static final float BLOW = 4, SHARD = 1.5F;

    private final NightmareWeaver boss;
    private int rest = REST;

    private AllyDouble(ServerPlayer owner, NightmareWeaver boss) {
        super(owner);
        this.boss = boss;
        noPhysics = true;
        setNoGravity(true);
    }

    public static AllyDouble cross(ServerLevel level, ServerPlayer owner, NightmareWeaver boss) {
        var ally = new AllyDouble(owner, boss);
        Vec3 at = ally.onDial(owner.position().add(Vec3.directionFromRotation(0, owner.getYRot() + 90).scale(BESIDE)));
        ally.snapTo(at.x, at.y, at.z, owner.getYRot(), 0);
        level.addFreshEntity(ally);
        ally.shatter(level);
        return ally;
    }

    /** O ponto do piso mais próximo deste, longe do altar e dos pilares. */
    private Vec3 onDial(Vec3 spot) {
        Vec3 middle = WeaverArena.above(boss.center(), 0), out = spot.subtract(middle).multiply(1, 0, 1);
        double far = out.length();
        return far < 0.01 ? middle.add(NEAREST, 0, 0) : middle.add(out.scale(Math.clamp(far, NEAREST, FARTHEST) / far));
    }

    private void shatter(ServerLevel level) {
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 40, 0.4, 0.8, 0.4, 0.08);
        level.playSound(null, getX(), getY(), getZ(), SomniumSounds.of("entity.the_double.emerge"), getSoundSource(), 2, 1);
    }

    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel level)) return;
        if (!isOwnerHere() || boss.isRemoved() || !boss.isAlive()) {
            shatter(level);
            discard();
            return;
        }
        Vec3 way = onDial(boss.position()).subtract(position());
        if (way.length() > 1.5) setPos(onDial(position().add(way.normalize().scale(STRIDE))));
        Vec3 look = boss.getBoundingBox().getCenter().subtract(getEyePosition());
        setYRot((float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90);
        yBodyRot = yHeadRot = getYRot();
        setXRot((float) (-Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG));
        super.tick();
        if (--rest > 0) return;
        rest = REST;
        swing(InteractionHand.MAIN_HAND, getMainHandItem().getAttackAnimation(), true);
        boolean near = getBoundingBox().inflate(REACH).intersects(boss.getBoundingBox());
        if (!near) { // um caco do espelho
            level.playSound(null, getX(), getY(), getZ(), SomniumSounds.of("entity.the_double.shards"), getSoundSource(), 1, 1);
            for (double at = 0.1; at < 1; at += 0.08) {
                Vec3 dot = getEyePosition().add(look.scale(at));
                level.sendParticles(ParticleTypes.END_ROD, true, true, dot.x, dot.y, dot.z, 1, 0, 0, 0, 0);
            }
        }
        strike(level, boss, near ? BLOW : SHARD);
    }

    @Override
    public void aiStep() {}
}
