package dev.somnium.boss.watchmaker;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.BossProp;
import dev.somnium.boss.watchmaker.WatchmakerRules.Attack;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Um reloginho das gavetas: cai, tiquetaqueia e estoura. Um golpe o chuta, e perto dele o estouro fere o dono. */
public class DrawerWatch extends BossProp<Watchmaker> {
    public static final double RADIUS = 2.5;
    public static final int FUSE = 60;
    private static final double FALL = 0.5, KICK = 0.75, DRAG = 0.9, BUMP = 1.6;
    private static final int RING_EVERY = 5, HURRY = 20;
    private static final RawAnimation TICK = RawAnimation.begin().thenLoop("tick");

    private @Nullable ServerPlayer kicker;
    private Vec3 slide = Vec3.ZERO;
    private int fuse = FUSE;
    private boolean echo;

    public DrawerWatch(EntityType<? extends DrawerWatch> type, Level level) { super(type, level); }

    public static DrawerWatch drop(ServerLevel level, Watchmaker boss, Vec3 from) {
        var watch = new DrawerWatch(SomniumEntities.DRAWER_WATCH, level);
        watch.boss = boss;
        watch.echo = boss.isEchoing();
        watch.setPos(from);
        level.addFreshEntity(watch);
        return watch;
    }

    @Override
    protected void act(ServerLevel level, Watchmaker boss) {
        if (!boss.isFighting()) {
            discard();
            return;
        }
        double floor = boss.floor();
        if (getY() > floor) {
            setPos(getX(), Math.max(floor, getY() - FALL), getZ());
            return;
        }
        if (slide.lengthSqr() > 1.0E-3) {
            setPos(boss.onFloor(position().add(slide)));
            slide = slide.scale(DRAG);
            // Chutado contra ele, estoura ali mesmo.
            if (kicker != null && position().subtract(boss.position()).horizontalDistance() < BUMP) fuse = 1;
        }
        if (fuse % (fuse < HURRY ? RING_EVERY : RING_EVERY * 2) == 0) boss.ring(level, ParticleTypes.WAX_ON, position(), RADIUS);
        if (fuse % (fuse < HURRY ? RING_EVERY : RING_EVERY * 2) == 0) playSound(SomniumSounds.of("entity.watchmaker.tick"), 0.6F, 1.4F);
        if (--fuse > 0) return;
        playSound(SomniumSounds.of("entity.watchmaker.burst"), 1.5F, 1);
        Watchmaker.signal(level, ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.5, getZ(), 25, 0.5, 0.4, 0.5, 0.4);
        for (var player : boss.targets()) if (player.position().subtract(position()).horizontalDistance() <= RADIUS && player.getY() - floor < WatchmakerRules.TOP) boss.strike(level, player, Attack.DRAWERS, echo);
        if (kicker != null && boss.position().subtract(position()).horizontalDistance() <= RADIUS) boss.burst(level, kicker);
        discard();
    }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!(source.getEntity() instanceof ServerPlayer player) || boss == null) return false;
        kicker = player;
        Vec3 look = player.getLookAngle().multiply(1, 0, 1);
        slide = (look.lengthSqr() < 1.0E-3 ? position().subtract(player.position()).multiply(1, 0, 1) : look).normalize().scale(KICK);
        playSound(SomniumSounds.of("entity.watchmaker.kick"), 1, 1);
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<DrawerWatch>("tick", 0, test -> test.setAndContinue(TICK))); }
}
