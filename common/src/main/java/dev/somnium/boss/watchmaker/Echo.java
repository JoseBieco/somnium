package dev.somnium.boss.watchmaker;

import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Repete os últimos ticks de um jogador, com a cara dele. Só existe no servidor: para o cliente é um Manequim do jogo, que já sabe
 * mostrar a aparência de qualquer jogador.
 */
public class Echo extends Mannequin {
    private static final double REACH = 4, BESIDE = 1.5;

    private final List<Memory.Moment> moments;
    private final @Nullable Watchmaker boss;
    /** O jogador volta ao ponto em que o Eco começa: um passo para o lado, para não lhe tapar a vista. */
    private final Vec3 aside;
    private int at;

    private Echo(Level level, List<Memory.Moment> moments, @Nullable Watchmaker boss) {
        super(EntityTypes.MANNEQUIN, level);
        this.moments = moments;
        this.boss = boss;
        aside = Vec3.directionFromRotation(0, moments.getFirst().yaw() + 90).scale(BESIDE);
        noPhysics = true;
        setNoGravity(true);
        setSilent(true);
        setGlowingTag(true);
    }

    public static Echo of(ServerLevel level, ServerPlayer player, List<Memory.Moment> moments, Watchmaker boss) {
        var echo = new Echo(level, moments, boss);
        echo.entityData.set(DATA_PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
        echo.entityData.set(DATA_PLAYER_MODE_CUSTOMISATION, player.getEntityData().get(DATA_PLAYER_MODE_CUSTOMISATION));
        echo.setMainArm(player.getMainArm());
        for (EquipmentSlot slot : EquipmentSlot.values()) if (slot != EquipmentSlot.BODY && slot != EquipmentSlot.SADDLE) echo.setItemSlot(slot, player.getItemBySlot(slot).copy());
        echo.follow(moments.getFirst());
        level.addFreshEntity(echo);
        return echo;
    }

    private void follow(Memory.Moment moment) {
        snapTo(moment.at().x + aside.x, moment.at().y, moment.at().z + aside.z, moment.yaw(), moment.pitch());
        yBodyRot = yHeadRot = moment.yaw();
        setPose(moment.sneaking() ? Pose.CROUCHING : Pose.STANDING);
    }

    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel level)) return;
        if (at >= moments.size() || boss == null || boss.isRemoved() || !boss.isFighting()) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1, getZ(), 30, 0.3, 0.6, 0.3, 0.05);
            discard();
            return;
        }
        Memory.Moment moment = moments.get(at++);
        follow(moment);
        super.tick();
        if (at % 4 == 0) level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1, getZ(), 2, 0.3, 0.6, 0.3, 0);
        for (Memory.Blow blow : moment.blows()) {
            swing(InteractionHand.MAIN_HAND, getMainHandItem().getAttackAnimation(), true);
            if (blow.far() || getBoundingBox().inflate(REACH).intersects(boss.getBoundingBox())) boss.echoed(level, this, blow.damage() * WatchmakerRules.ECHO);
        }
    }

    @Override
    public void aiStep() {}

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

    @Override
    public boolean isPickable() { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) { return false; }
}
