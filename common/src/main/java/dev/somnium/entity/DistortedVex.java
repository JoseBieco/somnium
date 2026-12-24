package dev.somnium.entity;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverArena;
import dev.somnium.registry.SomniumSounds;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.EntitySpawnReason;

/** Vex sem dono, sem prazo e sem espada. Sinos e ametista o derrubam. */
public class DistortedVex extends Vex implements GeoEntity {
    public static final int STUN_TICKS = 60;
    private static final double CHIME_RADIUS = 8;
    private static final EntityDataAccessor<Boolean> STUNNED = SynchedEntityData.defineId(DistortedVex.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly"), CHARGE = RawAnimation.begin().thenLoop("charge"),
        STUN = RawAnimation.begin().thenLoop("stunned"), DEATH = RawAnimation.begin().thenPlayAndHold("death");

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private int stunTicks;
    private @Nullable NightmareWeaver boss;

    public DistortedVex(EntityType<? extends DistortedVex> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() { return Vex.createAttributes().add(Attributes.ATTACK_DAMAGE, 6); }

    /** Um Fragmento de Ametista foi usado. Falso se não há Vex Distorcido por perto; aí nada é gasto. */
    public static boolean chime(Level level, Player player, ItemStack shard) {
        var near = level.getEntitiesOfClass(DistortedVex.class, player.getBoundingBox().inflate(CHIME_RADIUS), vex -> vex.isAlive() && vex.distanceTo(player) <= CHIME_RADIUS);
        if (near.isEmpty()) return false;
        if (level instanceof ServerLevel server) {
            for (DistortedVex vex : near) vex.stun(server, STUN_TICKS);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2, 1);
        }
        shard.consume(1, player);
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(STUNNED, false);
    }

    public boolean isStunned() { return entityData.get(STUNNED); }

    public void stun(ServerLevel level, int ticks) {
        stunTicks = ticks;
        entityData.set(STUNNED, true);
        setIsCharging(false);
        setDeltaMovement(Vec3.ZERO);
        ((Solidify) this).somnium$solidify(ticks);
        // Emparedado, ele continua fantasma: com gravidade, atravessaria o chão até o vazio.
        setNoGravity(!((Solidify) this).somnium$isSolid());
    }

    /** Passa a servir o Tecelão: não sai de perto dele, não vai para o disco e some com ele. */
    public void serve(NightmareWeaver boss) {
        this.boss = boss;
        setBoundOrigin(boss.center().above(4));
    }

    public boolean serves(NightmareWeaver boss) { return this.boss == boss; }

    @Override
    public boolean shouldBeSaved() { return boss == null && super.shouldBeSaved(); }

    @Override
    public void tick() {
        if (boss != null && !level().isClientSide()) {
            if (boss.isRemoved() || !boss.isAlive()) {
                discard();
                return;
            }
            double away = WeaverArena.distance(boss.center(), position());
            if (away > WeaverArena.INNER) {
                Vec3 middle = Vec3.atBottomCenterOf(boss.center());
                setPos(middle.x + (getX() - middle.x) * WeaverArena.INNER / away, getY(), middle.z + (getZ() - middle.z) * WeaverArena.INNER / away);
            }
        }
        super.tick(); // o Vex religa o voo aqui
        if (level().isClientSide() || stunTicks == 0) return;
        if (--stunTicks == 0) entityData.set(STUNNED, false);
        else setNoGravity(!((Solidify) this).somnium$isSolid());
    }

    @Override
    protected boolean isImmobile() { return super.isImmobile() || isStunned(); }

    /** O da Torre vaga em volta de onde nasceu; sem isto iria embora aos poucos, atravessando as paredes. */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        if (reason == EntitySpawnReason.STRUCTURE) setBoundOrigin(blockPosition());
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    protected SoundEvent getAmbientSound() { return SomniumSounds.of("entity.distorted_vex.ambient"); }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.distorted_vex.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return SomniumSounds.of("entity.distorted_vex.death"); }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<DistortedVex>("move", 3, test -> test.setAndContinue(isDeadOrDying() ? DEATH : isStunned() ? STUN : isCharging() ? CHARGE : FLY)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }

    @Override
    public void move(MoverType type, Vec3 step) { super.move(type, boss != null ? step : NightLightWard.steer(this, type, step)); } // o Abajur não vale na luta do Tecelão

    @Override
    public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) { return super.checkSpawnRules(level, reason) && (reason != EntitySpawnReason.NATURAL || NightLightWard.allowsSpawn(this, level)); }
}
