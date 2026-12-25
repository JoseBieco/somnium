package dev.somnium.boss.waker;

import dev.somnium.registry.SomniumSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.waker.WakerRules.Attack;
import dev.somnium.boss.waker.attack.CuckooShot;
import dev.somnium.boss.waker.attack.Gears;
import dev.somnium.boss.waker.attack.Hammer;
import dev.somnium.boss.waker.attack.Hands;
import dev.somnium.boss.waker.attack.Hours;
import dev.somnium.boss.waker.attack.Snooze;
import dev.somnium.boss.waker.attack.Spring;
import dev.somnium.boss.waker.attack.Wind;
import dev.somnium.entity.NightmareMonster;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O Despertador. Nunca vai para o disco: o miolo do mostrador guarda a luta e o cria, dormindo. Não morre: quando a corda acaba, volta a dormir. */
public class Waker extends NightmareMonster {
    /** O que o corpo mostra agora. A ordem vai pela rede. */
    public enum Act {
        SLEEP, IDLE, WALK, HAMMER, SPRING, CUCKOO, HANDS, GEARS, HOURS, WIND, SNOOZE, RING, STUN;

        private final RawAnimation once = RawAnimation.begin().thenPlayAndHold(name().toLowerCase(Locale.ROOT)), loop = RawAnimation.begin().thenLoop(name().toLowerCase(Locale.ROOT));

        RawAnimation animation() {
            return switch (this) {
                case HAMMER, SPRING, CUCKOO, GEARS -> once;
                default -> loop;
            };
        }

        /** Com o corpo no chão e os sinos ao alcance da espada. */
        boolean isLow() { return this == SLEEP || this == SNOOZE || this == RING || this == STUN; }
    }

    public static final int SNORE_EVERY = 80;
    private static final byte PULSE_EVENT = 70;
    private static final EntityDimensions STANDING = EntityDimensions.scalable(1.9F, 3.2F), LOW = EntityDimensions.scalable(1.9F, 1.5F); // baixa, para o corpo não tapar os sinos
    private static final double CLOSE = 3, STRIDE = 0.24;
    /** Anda só na primeira parte de cada pulso: dá para ver o compasso nos passos. */
    private static final int STEP_TICKS = 9;
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Waker.class, EntityDataSerializers.INT);

    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), getDisplayName(), BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.PROGRESS);
    private final WakerRules.Sequence sequence = new WakerRules.Sequence();
    private final Set<WakerPart.Kind> silenced = EnumSet.noneOf(WakerPart.Kind.class);
    private List<WakerPart> parts = List.of();
    private @Nullable DawnHubBlockEntity hub;
    private @Nullable Attack kind;
    private @Nullable WakerAttack attack;
    private int attackTick, sinceAttack, sincePulse, sinceRing, ringTick = -1, stunTicks, hasteTicks, snoozes, lastPulse, actSince;
    private boolean delayed, explained;

    public Waker(EntityType<? extends Waker> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        bar.setPlayBossMusic(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, WakerRules.maxHealth(1)).add(Attributes.ARMOR, 16).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 32);
    }

    static Waker asleep(ServerLevel level, DawnHubBlockEntity hub) {
        var boss = new Waker(SomniumEntities.WAKER, level);
        boss.hub = hub;
        boss.snapTo(hub.center().x, hub.center().y, hub.center().z, hub.facing().toYRot(), 0);
        boss.yBodyRot = boss.yHeadRot = boss.getYRot();
        level.addFreshEntity(boss);
        return boss;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ACT, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if (!ACT.equals(data)) return;
        actSince = tickCount;
        refreshDimensions();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) { return isLow() ? LOW : STANDING; }

    public Act act() { return Act.values()[entityData.get(ACT)]; }

    public void show(Act act) { entityData.set(ACT, act.ordinal()); }

    public boolean isLow() { return act().isLow(); }

    public @Nullable Attack attack() { return kind; }

    /** Quantos ticks do ataque já passaram; 0 logo que ele começa. */
    public int attackTick() { return attackTick; }

    public boolean isStunned() { return stunTicks > 0; }

    public boolean isRinging() { return ringTick >= 0; }

    public int ringTick() { return ringTick; }

    boolean isStillRinging(WakerPart.Kind part) { return part.isBell() && isRinging() && !silenced.contains(part); }

    public boolean isOnBeat() { return WakerRules.onBeat(sincePulse, period()); }

    private int period() { return WakerRules.pulse(getHealth(), getMaxHealth()); }

    public List<WakerPart> parts() { return parts; }

    public double floor() { return center().y; }

    public Vec3 center() { return hub.center(); }

    /** O ponto do piso mais próximo deste em que ele cabe. */
    public Vec3 clamp(Vec3 spot) { return TowerLayout.clamp(hub.getBlockPos(), new Vec3(spot.x, floor(), spot.z), TowerLayout.BOSS_RADIUS); }

    /** Quem ele pode ferir. */
    public List<ServerPlayer> targets() { return hub == null ? List.of() : hub.fighters(); }

    public @Nullable ServerPlayer target() { return targets().stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null); }

    public void strike(ServerLevel level, LivingEntity victim, Attack by) { victim.hurtServer(level, damageSources().mobAttack(this), WakerRules.damage(by)); }

    public void faceTarget() {
        if (target() != null) face(target().position());
    }

    public void face(Vec3 spot) {
        double dx = spot.x - getX(), dz = spot.z - getZ();
        if (dx * dx + dz * dz < 0.01) return;
        setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, 20));
        yBodyRot = yHeadRot = getYRot();
    }

    /** Desliza até lá, para chegar em {@code ticks}. */
    public void glide(Vec3 to, int ticks) {
        if (ticks > 0) setPos(position().add(to.subtract(position()).scale(1.0 / ticks)));
    }

    public void land() { setPos(getX(), floor(), getZ()); }

    /** O primeiro som da luta: levanta e começa a contar. */
    void wake(float health) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth(health);
        attackTick = sinceAttack = sincePulse = sinceRing = stunTicks = hasteTicks = snoozes = 0;
        ringTick = -1;
        explained = false;
        show(Act.IDLE);
        playSound(SomniumSounds.of("entity.waker.wake"), 2, 1);
    }

    /** Volta para o meio e dorme. */
    void sleep() {
        endAttack();
        ringTick = -1;
        stunTicks = hasteTicks = 0;
        setHealth(getMaxHealth());
        setPos(center());
        setYRot(hub.facing().toYRot());
        yBodyRot = yHeadRot = getYRot();
        bar.removeAllPlayers();
        show(Act.SLEEP);
    }

    public void stun(int ticks) {
        endAttack();
        if (isRinging()) endRing();
        stunTicks = Math.max(stunTicks, ticks);
        land();
        playSound(SomniumSounds.of("entity.waker.stun"), 1.5F, 1);
    }

    public void haste(int ticks) { hasteTicks = ticks; }

    @Override
    protected void registerGoals() {}

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (hub == null || hub.isRemoved()) { // o chunk saiu da memória; ao voltar, ele está dormindo
            discard();
            return;
        }
        if (parts.stream().anyMatch(Entity::isRemoved) || parts.isEmpty()) {
            parts.forEach(Entity::discard);
            parts = new ArrayList<>();
            for (var part : WakerPart.Kind.values()) parts.add(WakerPart.of(level, this, part));
        }
        if (!hub.isFighting()) {
            show(Act.SLEEP);
            if (level.getGameTime() % SNORE_EVERY == 0) playSound(SomniumSounds.of("entity.waker.snore"), 1, 1);
            return;
        }
        updateBar();
        if (++sincePulse >= period()) {
            sincePulse = 0;
            level.broadcastEntityEvent(this, PULSE_EVENT);
            playSound(SomniumSounds.of("entity.waker.pulse"), 1.5F, 1);
        }
        if (stunTicks > 0) {
            stunTicks--;
            show(Act.STUN);
            return;
        }
        if (isRinging()) {
            ring(level);
            return;
        }
        sinceRing++;
        sinceAttack++;
        if (attack != null) {
            continueAttack(level);
            if (hasteTicks > 0) {
                hasteTicks--;
                if (attack != null) continueAttack(level);
            }
        } else if (sinceRing >= WakerRules.RING_EVERY) startRing();
        else hunt();
    }

    private void hunt() {
        ServerPlayer target = target();
        if (target == null) {
            show(Act.IDLE);
            return;
        }
        face(target.position());
        Vec3 way = target.position().subtract(position()).multiply(1, 0, 1);
        boolean walks = way.length() > CLOSE;
        show(walks ? Act.WALK : Act.IDLE);
        if (walks && sincePulse < STEP_TICKS) setPos(clamp(position().add(way.normalize().scale(STRIDE))));
        if (sincePulse != 0 || sinceAttack < (hasteTicks > 0 ? 0 : WakerRules.pause(getHealth(), getMaxHealth()))) return;
        if (snoozes < WakerRules.snoozesDue(getHealth(), getMaxHealth())) {
            snoozes++;
            begin(Attack.SNOOZE);
        } else begin(sequence.next(random::nextInt));
    }

    /** Começa este ataque agora, no lugar do que estiver em curso. */
    public void begin(Attack next) {
        endAttack();
        kind = next;
        attack = switch (next) {
            case HAMMER -> new Hammer();
            case SPRING -> new Spring();
            case CUCKOO -> new CuckooShot();
            case HANDS -> new Hands();
            case GEARS -> new Gears();
            case HOURS -> new Hours();
            case WIND -> new Wind();
            case SNOOZE -> new Snooze();
        };
        attackTick = 0;
    }

    private void continueAttack(ServerLevel level) {
        int warning = WakerRules.warning(kind), tick = attackTick++;
        WakerAttack now = attack;
        if (tick < warning) now.warn(this, level, tick);
        else if (!now.run(this, level, tick - warning) && attack == now) endAttack();
    }

    private void endAttack() {
        WakerAttack ended = attack;
        attack = null;
        kind = null;
        sinceAttack = 0;
        if (ended != null) ended.stop(this);
    }

    /** O Toque: agacha e toca cada vez mais alto, até os dois sinos serem calados ou o tempo acabar. */
    public void startRing() {
        endAttack();
        ringTick = 0;
        delayed = false;
        silenced.clear();
        if (!explained && level() instanceof ServerLevel level) hub.explainRing(level);
        explained = true;
    }

    private void ring(ServerLevel level) {
        show(Act.RING);
        if (ringTick < 20) faceTarget(); // de lado, um sino taparia o outro
        int left = WakerRules.RING_TICKS - ringTick;
        if (ringTick % (left > 60 ? 10 : left > 25 ? 5 : 2) == 0) playSound(SomniumSounds.of("entity.waker.ring"), 3, 1.2F - left * 0.003F);
        for (var part : parts) if (part.kind().isBell()) signal(level, silenced.contains(part.kind()) ? ParticleTypes.SMOKE : ParticleTypes.NOTE, part.getX(), part.getY() + 0.9, part.getZ(), 1, 0.2, 0.1, 0.2, 1);
        if (++ringTick < WakerRules.RING_TICKS) return;
        endRing();
        playSound(SomniumSounds.of("entity.waker.alarm"), 3, 1);
        hub.mark(level);
    }

    private void endRing() {
        ringTick = -1;
        sinceRing = sinceAttack = 0;
    }

    /** @return se o Sino de Mão atrasou este Toque; só uma vez em cada um */
    public boolean hearHandBell() {
        if (!isRinging() || delayed) return false;
        delayed = true;
        ringTick = Math.max(0, ringTick - WakerRules.BELL_DELAY);
        return true;
    }

    private void updateBar() {
        bar.setProgress(getHealth() / getMaxHealth());
        List<ServerPlayer> here = hub.players();
        for (ServerPlayer player : List.copyOf(bar.getPlayers())) if (!here.contains(player)) bar.removePlayer(player);
        here.forEach(bar::addPlayer);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return hurt(level, source, damage, null); }

    boolean hurtPart(ServerLevel level, DamageSource source, float damage, WakerPart.Kind part) { return hurt(level, source, damage, part); }

    private boolean hurt(ServerLevel level, DamageSource source, float damage, WakerPart.@Nullable Kind part) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, damage);
        if (hub == null || !(source.getEntity() instanceof LivingEntity attacker) || attacker == this) return false;
        boolean bell = part != null && part.isBell();
        if (!hub.isFighting()) {
            if (bell && attacker instanceof ServerPlayer player) hub.poke(level, player);
            return bell;
        }
        // De fora do parapeito ele não pode revidar.
        if (!TowerLayout.isInside(hub.getBlockPos(), attacker.position())) return false;
        if (bell && isRinging() && silenced.add(part)) {
            playSound(SomniumSounds.of("entity.waker.mute"), 2, 1);
            if (silenced.contains(WakerPart.Kind.LEFT_BELL) && silenced.contains(WakerPart.Kind.RIGHT_BELL)) {
                endRing();
                stun(WakerRules.STUN_TICKS);
            }
        }
        if (bell && kind == Attack.SNOOZE) stun(WakerRules.STUN_TICKS / 4);
        boolean key = part == WakerPart.Kind.KEY, beat = isOnBeat();
        if (key && kind == Attack.WIND) stun(WakerRules.STUN_TICKS * 3 / 4);
        float health = getHealth();
        boolean hurt = super.hurtServer(level, source, WakerRules.dealt(damage, beat, key));
        if (hurt && (beat || key) && getHealth() < health) {
            playSound(SomniumSounds.of("entity.waker.beat"), 2, 1);
            level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2, getZ(), 12, 0.6, 0.6, 0.6, 0.2);
        }
        return hurt || bell;
    }

    /** A corda acabou. Só o que passa por cima de tudo, como /kill, o tira do mundo. */
    @Override
    public void die(DamageSource source) {
        if (hub == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            super.die(source);
            return;
        }
        setHealth(1);
        if (level() instanceof ServerLevel level) hub.onDefeated(level);
    }

    /** Partícula que é aviso, não enfeite: aparece mesmo com as partículas do jogo no mínimo. */
    public static void signal(ServerLevel level, ParticleOptions particle, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        level.sendParticles(particle, true, true, x, y, z, count, dx, dy, dz, speed);
    }

    /** Há quantos ticks o corpo mostra o que mostra agora, no cliente. */
    public float actAge(float partialTick) { return tickCount - actSince + partialTick; }

    /** Ticks desde o último pulso, no cliente. */
    public float pulseAge(float partialTick) { return tickCount - lastPulse + partialTick; }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == PULSE_EVENT) lastPulse = tickCount;
        else super.handleEntityEvent(event);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.waker.hurt"); }

    /** Só se move por conta própria: vara de pescar, explosão e Levitação não o tiram do lugar. */
    @Override
    public void travel(Vec3 input) {}

    /** Acordado e em luta: só então as peças dele ferem. */
    boolean isFighting() { return hub != null && hub.isFighting(); }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    protected boolean canRide(Entity vehicle) { return false; }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) { return false; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        bar.removeAllPlayers();
    }

    /** Curta: a pancada na tela tem de cair junto com a do servidor. */
    @Override
    protected int transitionTicks() { return 1; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(this.<Waker>movement(boss -> boss.act().animation())); }
}
