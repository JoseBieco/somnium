package dev.somnium.boss.mirror;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.BossProp;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Um móvel, ou um buraco no piso, que só existe de um lado da moldura. Não segura ninguém: derruba quem não o vê. */
public class Furniture extends BossProp<TheDouble> {
    private static final double REACH = 0.95, LOW = 0.9;
    private static final int GONE_TICKS = 24;
    /** {@code LOOSE}: na Troca, um golpe o derruba. */
    private static final EntityDataAccessor<Boolean> FALLEN = SynchedEntityData.defineId(Furniture.class, EntityDataSerializers.BOOLEAN), LOOSE = SynchedEntityData.defineId(Furniture.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation STILL = RawAnimation.begin().thenLoop("still"), FALL = RawAnimation.begin().thenPlayAndHold("fall");

    private int gone;

    public Furniture(EntityType<? extends Furniture> type, Level level) { super(type, level); }

    static Furniture place(ServerLevel level, TheDouble boss, EntityType<Furniture> type, Vec3 spot, float yaw) {
        var piece = new Furniture(type, level);
        piece.boss = boss;
        piece.snapTo(spot.x, spot.y, spot.z, yaw, 0);
        level.addFreshEntity(piece);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, spot.x, spot.y + 0.6, spot.z, 16, 0.3, 0.4, 0.3, 0.02);
        return piece;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(FALLEN, false);
        data.define(LOOSE, false);
    }

    public boolean isHole() { return getType() == SomniumEntities.MIRROR_HOLE; }

    public boolean isStanding() { return !entityData.get(FALLEN); }

    public boolean isLit() { return isCurrentlyGlowing(); }

    void light() { setGlowingTag(true); }

    void loosen(boolean loose) { entityData.set(LOOSE, loose); }

    boolean touches(Entity who) {
        Vec3 way = who.position().subtract(position());
        return isStanding() && way.horizontalDistance() < REACH && way.y < LOW;
    }

    void fall() {
        entityData.set(FALLEN, true);
        setGlowingTag(false);
        playSound(SomniumSounds.of(isHole() ? "entity.mirror_furniture.crack" : "entity.mirror_furniture.fall"), 1.5F, 1);
    }

    @Override
    protected void act(ServerLevel level, TheDouble boss) { if (!boss.isFighting() || !isStanding() && ++gone > GONE_TICKS) discard(); }

    @Override
    public boolean isPickable() { return entityData.get(LOOSE) && isStanding() && !isHole(); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!isPickable() || boss == null || !(source.getEntity() instanceof ServerPlayer player) || !boss.targets().contains(player)) return false;
        fall();
        boss.knocked(level);
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<Furniture>("state", 0, test -> test.setAndContinue(isStanding() ? STILL : FALL))); }
}
