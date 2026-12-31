package dev.somnium.boss.watchmaker;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.ArenaBoss;
import dev.somnium.boss.watchmaker.WatchmakerRules.Attack;
import dev.somnium.boss.watchmaker.WatchmakerRules.Sign;
import dev.somnium.boss.watchmaker.attack.Drawers;
import dev.somnium.boss.watchmaker.attack.Glass;
import dev.somnium.boss.watchmaker.attack.Hammer;
import dev.somnium.boss.watchmaker.attack.Instant;
import dev.somnium.boss.watchmaker.attack.Pincer;
import dev.somnium.boss.watchmaker.attack.Springs;
import dev.somnium.boss.watchmaker.attack.Swing;
import dev.somnium.entity.NoiseRules;
import dev.somnium.mixin.AbstractArrowAccessor;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O Relojoeiro Cego: ataca o último lugar em que ouviu alguém. Nunca vai para o disco, como os outros chefes de arena. */
public class Watchmaker extends ArenaBoss {
    /** O que o corpo mostra agora. A ordem vai pela rede. */
    public enum Act {
        WORK, IDLE, WALK, PINCER, HAMMER, SPRINGS, PENDULUM, GLASS, INSTANT, DRAWERS, STUN, REST;

        private final RawAnimation once = RawAnimation.begin().thenPlayAndHold(name().toLowerCase(Locale.ROOT)), loop = RawAnimation.begin().thenLoop(name().toLowerCase(Locale.ROOT));

        RawAnimation animation() {
            return switch (this) {
                case WORK, IDLE, WALK, STUN -> loop;
                default -> once;
            };
        }
    }

    /** A lupa da frente: o que vem a seguir. A ordem vai pela rede. */
    public enum Lens {
        NONE, EAR, COIL, BOB, SUN, MOON, EYE, STILL, DRAWER;

        private final RawAnimation animation = RawAnimation.begin().thenPlayAndHold("lens_" + name().toLowerCase(Locale.ROOT));

        static Lens of(Attack attack) {
            return switch (attack) {
                case PINCER, HAMMER -> EAR;
                case SPRINGS -> COIL;
                case PENDULUM -> BOB;
                case GLASS -> SUN;
                case INSTANT -> STILL;
                case DRAWERS -> DRAWER;
            };
        }
    }

    private static final double CLOSE = 2.6, STRIDE = 0.17;
    private static final int TINKER_EVERY = 70, FAREWELL_TICKS = 110, GHOST_DELAY = 20;
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Watchmaker.class, EntityDataSerializers.INT), LENS = SynchedEntityData.defineId(Watchmaker.class, EntityDataSerializers.INT);

    private final WatchmakerRules.Sequence sequence = new WatchmakerRules.Sequence();
    private final Memory memory = new Memory();
    private final Set<Integer> landed = new HashSet<>();
    private @Nullable WatchHubBlockEntity hub;
    private @Nullable GreatPendulum pendulum;
    private @Nullable Attack kind, last;
    private @Nullable WatchmakerAttack attack;
    private int attackTick, sinceAttack, stunTicks, restTicks;
    private Vec3 heard = Vec3.ZERO, heardStep = Vec3.ZERO;

    private @Nullable LateHour ghost;
    private @Nullable Attack ghostKind;
    private @Nullable WatchmakerAttack ghostAttack;
    private int ghostTick;
    private boolean echoing;

    public Watchmaker(EntityType<? extends Watchmaker> type, Level level) { super(type, level, BossEvent.BossBarColor.WHITE); }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, WatchmakerRules.maxHealth(1)).add(Attributes.ARMOR, 14).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 32);
    }

    static Watchmaker atWork(ServerLevel level, WatchHubBlockEntity hub) {
        var boss = new Watchmaker(SomniumEntities.BLIND_WATCHMAKER, level);
        boss.hub = hub;
        boss.goToBench();
        if (hub.state() == WatchHubBlockEntity.State.RESTING) { // já se despediu
            boss.restTicks = FAREWELL_TICKS;
            boss.setInvisible(true);
        }
        level.addFreshEntity(boss);
        boss.pendulum = GreatPendulum.hang(level, boss);
        return boss;
    }

    private void goToBench() {
        Vec3 bench = hub.bench();
        snapTo(bench.x, bench.y, bench.z, hub.front().toYRot(), 0);
        yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ACT, 0);
        data.define(LENS, 0);
    }

    public Act act() { return Act.values()[entityData.get(ACT)]; }

    /** No Eco dele, quem faz o gesto é o Eco. */
    public void show(Act act) {
        if (echoing && ghost != null) ghost.show(act);
        else entityData.set(ACT, act.ordinal());
    }

    public Lens lens() { return Lens.values()[entityData.get(LENS)]; }

    private void turnLens(Lens lens) {
        if (lens() == lens) return;
        entityData.set(LENS, lens.ordinal());
        if (lens != Lens.NONE) playSound(SomniumSounds.of("entity.watchmaker.lens"), 1, 1);
    }

    /** Mostra o sinal do piso em que nada cai. */
    public void turnLens(Sign sign) { turnLens(Lens.values()[Lens.SUN.ordinal() + sign.ordinal()]); }

    public @Nullable WatchHubBlockEntity hub() { return hub; }

    public @Nullable GreatPendulum pendulum() { return pendulum; }

    public @Nullable Attack attack() { return kind; }

    public int attackTick() { return attackTick; }

    public boolean isStunned() { return stunTicks > 0; }

    public boolean isEchoing() { return echoing; }

    public boolean hasGhost() { return ghost != null; }

    public boolean isFighting() { return hub != null && hub.isFighting(); }

    public double floor() { return center().y; }

    public Vec3 center() { return hub.center(); }

    public Vec3 clamp(Vec3 spot) { return RoseLayout.clamp(hub.getBlockPos(), spot); }

    public Vec3 onFloor(Vec3 spot) { return RoseLayout.onFloor(hub.getBlockPos(), spot); }

    /** O sinal do bloco sob os pés: é o que a pessoa vê, também nos blocos que a divisa corta. */
    public Sign signUnder(Entity who) {
        BlockPos way = who.blockPosition().subtract(hub.getBlockPos());
        return WatchmakerRules.sign(way.getX(), way.getZ());
    }

    /** Quem se move e aparece neste ataque: ele ou o Eco dele. */
    public Entity body() { return echoing && ghost != null ? ghost : this; }

    /** Leva o corpo do ataque até lá, para chegar em {@code ticks}. */
    public void slide(Vec3 to, int ticks) {
        Entity body = body();
        if (ticks > 0) body.setPos(body.position().add(to.subtract(body.position()).scale(1.0 / ticks)));
    }

    public void turnTo(Vec3 spot) {
        if (!echoing) face(spot);
        else if (ghost != null && spot.subtract(ghost.position()).horizontalDistance() > 0.1) ghost.setYRot((float) Math.toDegrees(Math.atan2(spot.z - ghost.getZ(), spot.x - ghost.getX())) - 90);
    }

    @Override
    public List<ServerPlayer> targets() { return hub == null ? List.of() : hub.fighters(); }

    /** O último lugar em que ouviu alguém. */
    public Vec3 heard() { return heard; }

    /** Para onde ia, por tick, quem fez esse barulho. */
    public Vec3 heardStep() { return heardStep; }

    public void hear(Vec3 where) { hear(where, Vec3.ZERO); }

    private void hear(Vec3 where, Vec3 step) {
        heard = onFloor(where);
        heardStep = step.multiply(1, 0, 1);
    }

    /** De todos os que fazem barulho ao alcance, o mais próximo. */
    private void listen(ServerLevel level) {
        for (AbstractArrow arrow : level.getEntitiesOfClass(AbstractArrow.class, new AABB(center(), center()).inflate(RoseLayout.INSIDE, WatchmakerRules.TOP, RoseLayout.INSIDE), arrow -> ((AbstractArrowAccessor) arrow).somnium$isInGround())) if (landed.add(arrow.getId())) hear(arrow.position());
        targets().stream().filter(player -> distanceTo(player) <= NoiseRules.radius(player)).min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(player -> hear(player.position(), player.getKnownMovement()));
    }

    /** Se este jogador está onde ele alcança. De fora, ou alto demais, ninguém o fere. */
    boolean reaches(LivingEntity who) { return hub != null && RoseLayout.isInside(hub.getBlockPos(), who.position()) && who.getY() - floor() < WatchmakerRules.TOP; }

    public boolean strike(ServerLevel level, LivingEntity victim, Attack by) { return strike(level, victim, by, echoing); }

    public boolean strike(ServerLevel level, LivingEntity victim, Attack by, boolean echo) { return victim.hurtServer(level, damageSources().mobAttack(this), WatchmakerRules.damage(by) * (echo ? WatchmakerRules.ECHO : 1)); }

    public void ring(ServerLevel level, ParticleOptions particle, Vec3 middle, double radius) {
        int dots = (int) (radius * 9);
        for (int i = 0; i < dots; i++) {
            double angle = Math.PI * 2 * i / dots;
            signal(level, particle, middle.x + Math.cos(angle) * radius, floor() + 0.12, middle.z + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }
    }

    void wake(float health) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth(health);
        sinceAttack = stunTicks = 0;
        memory.clear();
        landed.clear();
        hear(center());
        show(Act.IDLE);
        playSound(SomniumSounds.of("entity.watchmaker.wake"), 2, 1);
    }

    /** Fim da luta, por vitória ou não. */
    void settle() {
        endAttack();
        endGhost();
        stunTicks = restTicks = 0;
        clearBar();
        if (hub.state() == WatchHubBlockEntity.State.RESTING) {
            show(Act.REST);
            return;
        }
        setHealth(getMaxHealth());
        goToBench();
        show(Act.WORK);
    }

    public void stun(int ticks) {
        endAttack();
        stunTicks = Math.max(stunTicks, ticks);
        playSound(SomniumSounds.of("entity.watchmaker.stun"), 1.5F, 1);
    }

    /** Desfaz os últimos ticks dele, e nunca lhe tira vida. Da metade em diante, deixa um Eco repetindo o último ataque. */
    void turnBack(ServerLevel level) {
        endAttack();
        if (!memory.isEmpty()) {
            Memory.Moment then = memory.oldest();
            setHealth(Math.max(getHealth(), then.health()));
            endGhost();
            if (WatchmakerRules.isLate(getHealth(), getMaxHealth()) && last != null) {
                ghost = LateHour.of(level, this, position(), getYRot());
                ghostKind = last;
                ghostAttack = create(last);
                ghostTick = -GHOST_DELAY;
            }
            setPos(then.at());
        }
        memory.clear();
        playSound(SomniumSounds.of("entity.watchmaker.turn"), 3, 1);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (hub == null || hub.isRemoved()) { // o chunk saiu da memória; ao voltar, ele está na bancada
            discard();
            return;
        }
        if (!hub.isFighting()) {
            if (hub.state() == WatchHubBlockEntity.State.RESTING) farewell(level);
            else {
                if (act() == Act.REST) goToBench();
                show(Act.WORK);
                setInvisible(false);
                if (level.getGameTime() % TINKER_EVERY == 0) playSound(SomniumSounds.of("entity.watchmaker.tinker"), 1, 1);
            }
            return;
        }
        updateBar(hub.players());
        memory.record(position(), getYRot(), 0, getHealth(), false);
        listen(level);
        haunt(level);
        if (stunTicks > 0) {
            stunTicks--;
            show(Act.STUN);
            return;
        }
        sinceAttack++;
        if (attack != null) continueAttack(level);
        else {
            stroll();
            if (!targets().isEmpty() && sinceAttack >= WatchmakerRules.pause(getHealth(), getMaxHealth())) begin(sequence.next(random::nextInt, next -> fits(level, next)));
        }
    }

    private boolean fits(ServerLevel level, Attack next) {
        boolean busy = ghost != null || !level.getEntities(this, new AABB(center(), center()).inflate(RoseLayout.INSIDE, WatchmakerRules.TOP, RoseLayout.INSIDE), prop -> prop instanceof FloorSpring || prop instanceof DrawerWatch).isEmpty();
        return WatchmakerRules.fits(next, hub.turnTick(), busy) && (next != Attack.GLASS || ghostKind != Attack.GLASS);
    }

    /** Ergue as lupas, pergunta as horas, e a luz da manhã o leva. */
    private void farewell(ServerLevel level) {
        show(Act.REST);
        if (restTicks < FAREWELL_TICKS && ++restTicks > FAREWELL_TICKS / 2) level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2, getZ(), 4, 0.8, 1.4, 0.8, 0.02);
        setInvisible(restTicks >= FAREWELL_TICKS);
    }

    /** Vai até onde ouviu alguém. */
    private void stroll() {
        if (ghostKind != Attack.GLASS) turnLens(Lens.NONE); // o sinal do vitral do Eco dele ainda vale
        Vec3 way = clamp(heard).subtract(position()).multiply(1, 0, 1);
        face(heard);
        show(way.length() <= CLOSE ? Act.IDLE : Act.WALK);
        if (way.length() > CLOSE) setPos(clamp(position().add(way.normalize().scale(STRIDE))));
    }

    private static WatchmakerAttack create(Attack kind) {
        return switch (kind) {
            case PINCER -> new Pincer();
            case HAMMER -> new Hammer();
            case SPRINGS -> new Springs();
            case PENDULUM -> new Swing();
            case GLASS -> new Glass();
            case INSTANT -> new Instant();
            case DRAWERS -> new Drawers();
        };
    }

    /** Começa este ataque agora, no lugar do que estiver em curso. */
    public void begin(Attack next) {
        endAttack();
        kind = next;
        // O pêndulo é um só, e Instante nunca sai junto de outro: esses o Eco dele não repete.
        if (next != Attack.PENDULUM && next != Attack.INSTANT) last = next;
        attack = create(next);
        attackTick = 0;
        turnLens(Lens.of(next));
    }

    private void continueAttack(ServerLevel level) {
        WatchmakerAttack now = attack;
        if (!step(level, kind, now, attackTick) && attack == now) endAttack();
        attackTick++;
    }

    private boolean step(ServerLevel level, Attack kind, WatchmakerAttack now, int tick) {
        int warning = WatchmakerRules.warning(kind);
        if (tick >= warning) return now.run(this, level, tick - warning);
        now.warn(this, level, tick);
        return true;
    }

    private void endAttack() {
        WatchmakerAttack ended = attack;
        attack = null;
        kind = null;
        sinceAttack = 0;
        if (ended != null) ended.stop(this);
    }

    /** O Eco dele repete o ataque ao lado dele. */
    private void haunt(ServerLevel level) {
        if (ghost == null) return;
        echoing = true;
        boolean on = ghostTick < 0 || step(level, ghostKind, ghostAttack, ghostTick);
        echoing = false;
        ghostTick++;
        if (!on) endGhost();
    }

    private void endGhost() {
        if (ghost == null) return;
        echoing = true;
        ghostAttack.stop(this);
        echoing = false;
        ghost.discard();
        ghost = null;
        ghostKind = null;
        ghostAttack = null;
    }

    /** O golpe do Eco de um jogador. Não gasta a trégua entre golpes, que é de quem está lutando. */
    void echoed(ServerLevel level, Echo echo, float damage) {
        if (!isFighting()) return;
        hurtAside(level, damageSources().mobAttack(echo), damage);
    }

    private void hurtAside(ServerLevel level, DamageSource source, float damage) {
        int rest = damageCooldownTime;
        float hit = lastHurt;
        damageCooldownTime = 0;
        super.hurtServer(level, source, damage);
        damageCooldownTime = rest;
        lastHurt = hit;
    }

    /** Um reloginho dele, chutado de volta. */
    public void burst(ServerLevel level, ServerPlayer kicker) {
        if (!isFighting()) return;
        hurtAside(level, damageSources().explosion(this, kicker), WatchmakerRules.OWN_BURST);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, damage);
        if (!isFighting() || !(source.getEntity() instanceof LivingEntity attacker) || attacker == this || !reaches(attacker)) return false;
        boolean hurt = super.hurtServer(level, source, damage);
        if (!hurt || !isFighting()) return hurt;
        // Só quem ele pode ferir o chama: um lobo não serve de isca.
        if (!(attacker instanceof ServerPlayer player)) return true;
        // O Eco do Relógio de Eco faz barulho onde está: engana o ouvido dele.
        if (source.getDirectEntity() instanceof Echo echo) {
            hear(echo.position());
            return true;
        }
        hear(player.position());
        hub.remember(player, new Memory.Blow(damage, source.getDirectEntity() != attacker, this));
        return true;
    }

    /** Só o que passa por cima de tudo, como /kill, o tira do mundo. */
    @Override
    public void die(DamageSource source) {
        if (hub == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            super.die(source);
            return;
        }
        setHealth(1);
        if (level() instanceof ServerLevel level) hub.onDefeated(level);
        playSound(SomniumSounds.of("entity.watchmaker.ask"), 2, 1);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.watchmaker.hurt"); }

    @Override
    protected int transitionTicks() { return 3; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(this.<Watchmaker>movement(boss -> boss.act().animation()));
        controllers.add(new AnimationController<Watchmaker>("lens", 2, test -> test.setAndContinue(lens().animation)));
    }
}
