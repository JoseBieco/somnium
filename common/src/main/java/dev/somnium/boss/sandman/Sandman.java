package dev.somnium.boss.sandman;

import java.util.List;
import java.util.Locale;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.ArenaBoss;
import dev.somnium.boss.sandman.SandmanRules.Attack;
import dev.somnium.boss.sandman.attack.Bury;
import dev.somnium.boss.sandman.attack.Castles;
import dev.somnium.boss.sandman.attack.Handful;
import dev.somnium.boss.sandman.attack.Lullaby;
import dev.somnium.boss.sandman.attack.Lunge;
import dev.somnium.boss.sandman.attack.Sheep;
import dev.somnium.boss.sandman.attack.Spin;
import dev.somnium.boss.sandman.attack.Tide;
import dev.somnium.boss.sandman.attack.Whirl;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** João Pestana. Nunca vai para o disco: a Ampulheta guarda a luta e o cria, dormindo em pé. Não morre: vencido, senta e dorme. */
public class Sandman extends ArenaBoss {
    /** O que o corpo mostra agora. A ordem vai pela rede. */
    public enum Act {
        SLEEP, IDLE, WALK, GLIDE, HANDFUL, LUNGE, OPEN, SPIN, CASTLES, TIDE, WHIRL, SHEEP, SING, BURY, STUN, REST;

        private final RawAnimation once = RawAnimation.begin().thenPlayAndHold(name().toLowerCase(Locale.ROOT)), loop = RawAnimation.begin().thenLoop(name().toLowerCase(Locale.ROOT));

        RawAnimation animation() {
            return switch (this) {
                case SLEEP, IDLE, WALK, GLIDE, SPIN, SING, STUN -> loop;
                default -> once;
            };
        }
    }

    private static final double CLOSE = 2.6, FAR = 9, STRIDE = 0.2, SOAR = 0.36;
    private static final int SNORE_EVERY = 90;
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Sandman.class, EntityDataSerializers.INT);

    private final SandmanRules.Sequence sequence = new SandmanRules.Sequence();
    private @Nullable SandHubBlockEntity hub;
    private @Nullable Attack kind;
    private @Nullable SandmanAttack attack;
    private int attackTick, sinceAttack, stunTicks, buries, songHits;

    public Sandman(EntityType<? extends Sandman> type, Level level) { super(type, level, BossEvent.BossBarColor.YELLOW); }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, SandmanRules.maxHealth(1)).add(Attributes.ARMOR, 14).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 32);
    }

    static Sandman asleep(ServerLevel level, SandHubBlockEntity hub) {
        var boss = new Sandman(SomniumEntities.SANDMAN, level);
        boss.hub = hub;
        boss.goToBed();
        level.addFreshEntity(boss);
        return boss;
    }

    private void goToBed() {
        Vec3 bed = hub.bed();
        snapTo(bed.x, bed.y, bed.z, hub.gate().toYRot(), 0);
        yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ACT, 0);
    }

    public Act act() { return Act.values()[entityData.get(ACT)]; }

    public void show(Act act) { entityData.set(ACT, act.ordinal()); }

    public @Nullable SandHubBlockEntity hub() { return hub; }

    public @Nullable Attack attack() { return kind; }

    /** Quantos ticks passaram desde que o aviso ficou visível para todos; negativo antes disso. */
    public int attackTick() { return attackTick; }

    public boolean isStunned() { return stunTicks > 0; }

    public boolean isFighting() { return hub != null && hub.isFighting(); }

    public double floor() { return center().y; }

    public Vec3 center() { return hub.center(); }

    public Vec3 clamp(Vec3 spot) { return CourtLayout.clamp(hub.getBlockPos(), spot); }

    @Override
    public List<ServerPlayer> targets() { return hub == null ? List.of() : hub.hearers(); }

    /** Só persegue quem está no pátio. */
    @Override
    public @Nullable ServerPlayer target() { return hub == null ? null : hub.fighters().stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null); }

    /** @return se o golpe entrou: o escudo o segura, e o cochilo tem um limite */
    public boolean strike(ServerLevel level, LivingEntity victim, Attack by) {
        float damage = SandmanRules.damage(by);
        if (victim instanceof ServerPlayer player && hub != null) damage = hub.eyes(player).limit(damage, SandmanRules.scale(level.getDifficulty() == Difficulty.HARD));
        return damage > 0 && victim.hurtServer(level, damageSources().mobAttack(this), damage);
    }

    public void strikeWithSand(ServerLevel level, ServerPlayer player, Attack by) {
        if (strike(level, player, by)) hub.grain(level, player);
    }

    /** O aviso no chão. Antes da hora, só quem tem os olhos limpos o recebe. */
    public void mark(ServerLevel level, ParticleOptions particle, double x, double z, int count, double spread) {
        double y = floor() + 0.12;
        if (attackTick > 0) signal(level, particle, x, y, z, count, spread, 0, spread, 0);
        else for (ServerPlayer player : targets()) if (hub.eyes(player).isClear()) level.sendParticles(player, particle, true, true, x, y, z, count, spread, 0, spread, 0);
    }

    public void ring(ServerLevel level, ParticleOptions particle, Vec3 middle, double radius) {
        int dots = (int) (radius * 9);
        for (int i = 0; i < dots; i++) {
            double angle = Math.PI * 2 * i / dots;
            mark(level, particle, middle.x + Math.cos(angle) * radius, middle.z + Math.sin(angle) * radius, 1, 0);
        }
    }

    void wake(float health) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth(health);
        sinceAttack = stunTicks = buries = 0;
        show(Act.IDLE);
        playSound(SomniumSounds.of("entity.sandman.wake"), 2, 1);
    }

    void sleep() {
        endAttack();
        stunTicks = 0;
        setHealth(getMaxHealth());
        goToBed();
        clearBar();
        show(hub.state() == SandHubBlockEntity.State.RESTING ? Act.REST : Act.SLEEP);
    }

    public void stun(int ticks) {
        endAttack();
        stunTicks = Math.max(stunTicks, ticks);
        playSound(SomniumSounds.of("entity.sandman.stun"), 1.5F, 1);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (hub == null || hub.isRemoved()) { // o chunk saiu da memória; ao voltar, ele está dormindo
            discard();
            return;
        }
        if (!hub.isFighting()) {
            show(hub.state() == SandHubBlockEntity.State.RESTING ? Act.REST : Act.SLEEP);
            if (level.getGameTime() % SNORE_EVERY == 0) playSound(SomniumSounds.of("entity.sandman.snore"), 1, 1);
            return;
        }
        updateBar(hub.players());
        if (stunTicks > 0) {
            stunTicks--;
            show(Act.STUN);
            return;
        }
        sinceAttack++;
        if (attack == null || attackTick < 0) stroll();
        if (attack != null) continueAttack(level);
        else if (target() != null && sinceAttack >= SandmanRules.pause(getHealth(), getMaxHealth()) - SandmanRules.EARLY) begin(choose(level));
    }

    private Attack choose(ServerLevel level) {
        if (buries < SandmanRules.buriesDue(getHealth(), getMaxHealth())) {
            buries++;
            return Attack.BURY;
        }
        Attack next = sequence.next(random::nextInt);
        return next == Attack.TIDE && !CourtLayout.hasHighGround(level, hub.getBlockPos(), target().position()) ? sequence.next(random::nextInt) : next;
    }

    /** De longe, abre o guarda-chuva e vem planando. */
    private void stroll() {
        ServerPlayer target = target();
        if (target == null) {
            show(Act.IDLE);
            return;
        }
        face(target.position());
        Vec3 way = target.position().subtract(position()).multiply(1, 0, 1);
        double far = way.length();
        show(far <= CLOSE ? Act.IDLE : far > FAR || act() == Act.GLIDE && far > FAR / 2 ? Act.GLIDE : Act.WALK);
        if (far > CLOSE) setPos(clamp(position().add(way.normalize().scale(act() == Act.GLIDE ? SOAR : STRIDE))));
    }

    /** Começa este ataque agora, no lugar do que estiver em curso. */
    public void begin(Attack next) {
        endAttack();
        kind = next;
        songHits = 0;
        attack = switch (next) {
            case HANDFUL -> new Handful();
            case LUNGE -> new Lunge();
            case SPIN -> new Spin();
            case CASTLES -> new Castles();
            case TIDE -> new Tide();
            case WHIRL -> new Whirl();
            case SHEEP -> new Sheep();
            case LULLABY -> new Lullaby();
            case BURY -> new Bury();
        };
        attackTick = -SandmanRules.EARLY;
    }

    private void continueAttack(ServerLevel level) {
        int warning = SandmanRules.warning(kind), tick = attackTick;
        SandmanAttack now = attack;
        if (tick < warning) now.mark(this, level, tick);
        if (tick >= 0 && tick < warning) now.warn(this, level, tick);
        else if (tick >= warning && !now.run(this, level, tick - warning) && attack == now) endAttack();
        attackTick++;
    }

    private void endAttack() {
        SandmanAttack ended = attack;
        attack = null;
        kind = null;
        sinceAttack = 0;
        if (ended != null) ended.stop(this);
    }

    private boolean isSpinning() { return kind == Attack.SPIN && attackTick > SandmanRules.warning(Attack.SPIN); }

    private boolean isSinging() { return kind == Attack.LULLABY && attackTick >= 0; }

    /** Qualquer sino cala a Cantiga. */
    public void hearBell() { if (isSinging()) hush(); }

    private void hush() {
        playSound(SomniumSounds.of("entity.sandman.hush"), 1.5F, 1);
        stun(SandmanRules.HUSHED_TICKS);
    }

    /** Aberto e girando, o guarda-chuva cobre tudo que vem da frente. */
    private boolean isCovered(Vec3 from) { return isSpinning() && SandmanRules.isFacing(getYRot(), from.x - getX(), from.z - getZ()); }

    @Override
    public ProjectileDeflection deflection(Projectile projectile) {
        if (level().isClientSide() || !isCovered(projectile.position())) return super.deflection(projectile);
        playSound(SomniumSounds.of("entity.sandman.block"), 1.5F, 1);
        return (thrown, by, random, at) -> {
            thrown.setDeltaMovement(thrown.getDeltaMovement().scale(-1));
            thrown.setYRot(thrown.getYRot() + 180);
            thrown.needsSync = true;
        };
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, damage);
        // De fora do pátio, ou alto demais, ele não pode revidar.
        if (!isFighting() || !(source.getEntity() instanceof LivingEntity attacker) || attacker == this || !CourtLayout.isInside(hub.getBlockPos(), attacker.position()) || attacker.getY() - floor() > SandmanRules.TOP) return false;
        Entity direct = source.getDirectEntity() == null ? attacker : source.getDirectEntity();
        if (isCovered(direct.position())) {
            playSound(SomniumSounds.of("entity.sandman.block"), 1.5F, 1);
            return false;
        }
        boolean clear = attacker instanceof ServerPlayer player && hub.eyes(player).isClear();
        boolean hurt = super.hurtServer(level, source, dev.somnium.boss.watchmaker.Echo.once(source, damage, SandmanRules.dealt(damage, clear)));
        if (!hurt || !isFighting()) return hurt;
        if (clear) level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2, getZ(), 12, 0.5, 0.6, 0.5, 0.2);
        if (isSpinning()) {
            playSound(SomniumSounds.of("entity.sandman.tear"), 2, 1);
            stun(SandmanRules.TORN_TICKS);
        } else if (isSinging() && ++songHits >= SandmanRules.HUSH_HITS) hush();
        return true;
    }

    /** O último grão caiu. Só o que passa por cima de tudo, como /kill, o tira do mundo. */
    @Override
    public void die(DamageSource source) {
        if (hub == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            super.die(source);
            return;
        }
        setHealth(1);
        if (level() instanceof ServerLevel level) hub.onDefeated(level);
        playSound(SomniumSounds.of("entity.sandman.yawn"), 2, 1);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.sandman.hurt"); }

    @Override
    protected int transitionTicks() { return 3; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(this.<Sandman>movement(boss -> boss.act().animation())); }
}
