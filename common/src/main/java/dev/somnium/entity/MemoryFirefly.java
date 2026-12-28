package dev.somnium.entity;

import java.util.OptionalDouble;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.somnium.Somnium;
import dev.somnium.journal.Journal;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Um bando inteiro em uma entidade só. Guia quem leva um Relógio na mão secundária. */
public class MemoryFirefly extends Mob implements GeoEntity {
    public static final TagKey<Structure> TARGETS = TagKey.create(Registries.STRUCTURE, Somnium.id("firefly_targets"));
    private static final double FOLLOW_RANGE = 12, LEAD = 8, SPEED = 0.3, WANDER = 3;
    private static final int LOOK_INTERVAL = 10, SEARCH_INTERVAL = 200;
    private static final RawAnimation SWARM = RawAnimation.begin().thenLoop("swarm");

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private @Nullable Player follower;
    private @Nullable BlockPos structure;
    private @Nullable Vec3 home;
    private long nextSearch;

    public MemoryFirefly(EntityType<? extends MemoryFirefly> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if ((tickCount + getId()) % LOOK_INTERVAL == 0) follower = findFollower(level);
        Vec3 goal = follower == null ? null : guideTo(level, follower);
        // Nada clica nele: estuda-se seguindo.
        if (goal != null && follower instanceof ServerPlayer player) Journal.study(player, Journal.page("memory_firefly"));
        if (goal == null) {
            if (home == null) home = position();
            double angle = tickCount * 0.02 + getId();
            goal = home.add(Math.cos(angle) * WANDER, Math.sin(angle * 1.7), Math.sin(angle) * WANDER);
        } else home = null;
        Vec3 step = goal.subtract(position());
        setDeltaMovement(step.length() > SPEED ? step.normalize().scale(SPEED) : step);
    }

    private @Nullable Player findFollower(ServerLevel level) {
        return level.getNearestPlayer(getX(), getY(), getZ(), FOLLOW_RANGE, entity -> entity instanceof Player player && !player.isSpectator() && player.getOffhandItem().is(Items.CLOCK));
    }

    /** Um ponto à frente do jogador, no rumo do destino. O bando espera ali até ele chegar perto. */
    private @Nullable Vec3 guideTo(ServerLevel level, Player player) {
        if (level.dimension() != Somnium.INSOMNIA_PLANE || player.isRemoved() || player.level() != level) return null;
        double toPortal = Math.hypot(player.getX(), player.getZ());
        if (toPortal < FireflyGuide.NEAR_PORTAL) searchStructure(level, player);
        double x = 0.5, z = 0.5;
        switch (FireflyGuide.pick(toPortal, structure == null ? OptionalDouble.empty() : OptionalDouble.of(Math.hypot(structure.getX() - player.getX(), structure.getZ() - player.getZ())))) {
            case NONE -> { return null; }
            case STRUCTURE -> { x = structure.getX() + 0.5; z = structure.getZ() + 0.5; }
            case PORTAL -> {}
        }
        double dx = x - player.getX(), dz = z - player.getZ(), distance = Math.hypot(dx, dz), lead = distance < 1.0E-3 ? 0 : Math.min(LEAD, distance) / distance;
        x = player.getX() + dx * lead;
        z = player.getZ() + dz * lead;
        // Passa por cima de um morro baixo em vez de sumir dentro dele.
        double eyes = player.getEyeY(), ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) + 1;
        return new Vec3(x, ground > eyes && ground < eyes + 6 ? ground : eyes, z);
    }

    private void searchStructure(ServerLevel level, Player player) {
        if (level.getGameTime() < nextSearch) return;
        nextSearch = level.getGameTime() + SEARCH_INTERVAL;
        var targets = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(TARGETS);
        // O raio conta células do espaçamento da estrutura, não chunks.
        structure = targets.isEmpty() || targets.get().size() == 0 ? null : level.findNearestMapStructure(TARGETS, player.blockPosition(), 1, false);
    }

    @Override
    public void travel(Vec3 input) { move(MoverType.SELF, getDeltaMovement()); }

    // Intocável

    /** Só o comando kill e o vazio removem. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurtServer(level, source, damage);
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void pushEntities() {}

    @Override
    public void push(double x, double y, double z) {}

    @Override
    public void push(Entity entity) {}

    @Override
    public boolean isPickable() { return false; }

    @Override
    public boolean isAttackable() { return false; }

    @Override
    public boolean canBeHitByProjectile() { return false; }

    @Override
    public boolean ignoreExplosion(Explosion explosion) { return true; }

    @Override
    public PushReaction getPistonPushReaction() { return PushReaction.IGNORE_ENTITY; }

    @Override
    protected SoundEvent getAmbientSound() { return SomniumSounds.of("entity.memory_firefly.ambient"); }

    @Override
    protected float getSoundVolume() { return 0.3F; }

    @Override
    public boolean isIgnoringBlockTriggers() { return true; }

    @Override
    protected void checkFallDamage(boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<MemoryFirefly>("move", 0, test -> test.setAndContinue(SWARM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }
}
