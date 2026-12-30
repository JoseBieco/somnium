package dev.somnium.boss.watchmaker;

import java.util.Comparator;
import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import dev.somnium.mixin.LivingEntityAccessor;
import dev.somnium.item.DreamHourglass;
import dev.somnium.registry.SomniumTriggers;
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
 * Repete os últimos ticks de um jogador, com a cara dele: na Volta do Relojoeiro, contra ele; pelo Relógio de Eco, contra quem ele atacou. Só existe no servidor: para o cliente é um Manequim do jogo, que já sabe
 * mostrar a aparência de qualquer jogador.
 */
public class Echo extends Mannequin {
    private static final double REACH = 4, BESIDE = 1.5;

    private final ServerPlayer owner;
    private final List<Memory.Moment> moments;
    /** Na Volta. */
    private final @Nullable Watchmaker boss;
    /** O jogador volta ao ponto em que o Eco começa: um passo para o lado, para não lhe tapar a vista. */
    private final Vec3 aside;
    private int at;

    private Echo(ServerPlayer owner, List<Memory.Moment> moments, @Nullable Watchmaker boss) {
        super(EntityTypes.MANNEQUIN, owner.level());
        this.owner = owner;
        this.moments = moments;
        this.boss = boss;
        aside = Vec3.directionFromRotation(0, moments.getFirst().yaw() + 90).scale(BESIDE);
        noPhysics = true;
        setNoGravity(true);
        setSilent(true);
        setGlowingTag(true);
    }

    public static Echo of(ServerLevel level, ServerPlayer player, List<Memory.Moment> moments, @Nullable Watchmaker boss) {
        var echo = new Echo(player, moments, boss);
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
        if (at >= moments.size() || (boss == null ? owner.isRemoved() || !owner.isAlive() || owner.level() != level : boss.isRemoved() || !boss.isFighting())) {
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
            if (boss == null) repeat(level, blow);
            else if (blow.far() || reaches(boss)) boss.echoed(level, this, blow.damage() * WatchmakerRules.ECHO);
        }
    }

    private boolean reaches(LivingEntity target) { return getBoundingBox().inflate(REACH).intersects(target.getBoundingBox()); }

    /** Em quem o jogador acertou; se já caiu ou saiu do alcance, no monstro mais próximo que persegue o dono: os outros podem estar em trégua. */
    private void repeat(ServerLevel level, Memory.Blow blow) {
        LivingEntity target = blow.victim();
        if (!target.isAlive() || target.level() != level || !blow.far() && !reaches(target))
            target = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(REACH), other -> other instanceof Enemy && other.isAlive() && other instanceof Mob mob && mob.getTarget() == owner).stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (target == null) return;
        // O golpe do Eco não gasta a pausa entre os golpes do dono.
        int rest = target.damageCooldownTime;
        float hit = ((LivingEntityAccessor) target).somnium$lastHurt();
        target.damageCooldownTime = 0;
        target.hurtServer(level, new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.PLAYER_ATTACK), this, owner), blow.damage() * (target.is(DreamHourglass.BOSSES) ? WatchmakerRules.ECHO / 2 : WatchmakerRules.ECHO));
        target.damageCooldownTime = rest;
        ((LivingEntityAccessor) target).somnium$setLastHurt(hit);
    }

    /** O golpe gravado já passou pelas contas de quem o levou, como o redutor do Tecelão no ar: não passa duas vezes. */
    public static float once(DamageSource source, float raw, float scaled) { return source.getDirectEntity() instanceof Echo ? raw : scaled; }

    public void onKill(LivingEntity victim) { if (victim.is(DreamHourglass.BOSSES)) SomniumTriggers.DEJA_VU.trigger(owner); }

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
