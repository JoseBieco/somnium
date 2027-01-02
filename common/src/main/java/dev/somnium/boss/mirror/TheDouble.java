package dev.somnium.boss.mirror;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.geckolib.animatable.manager.AnimatableManager;
import dev.somnium.boss.ArenaBoss;
import dev.somnium.boss.BossHost;
import dev.somnium.boss.mirror.DoubleRules.Attack;
import dev.somnium.boss.mirror.attack.Charge;
import dev.somnium.boss.mirror.attack.Guard;
import dev.somnium.boss.mirror.attack.Hand;
import dev.somnium.boss.mirror.attack.Shadow;
import dev.somnium.boss.mirror.attack.Shards;
import dev.somnium.boss.mirror.attack.Shot;
import dev.somnium.boss.mirror.attack.Swap;
import dev.somnium.boss.watchmaker.Echo;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O Duplo: repete quem está diante da moldura até tropeçar em algo que só existe do lado dele. Não veste nem segura nada:
 * quem o desenha olha para o jogador refletido. Nunca vai para o disco, como os outros chefes de arena.
 */
public class TheDouble extends ArenaBoss {
    /** O que o corpo mostra agora. A ordem vai pela rede. */
    public enum Act {
        /** Fora da luta. */
        MIRROR, REFLECT, STUMBLE, LEAD, CROSS, DAZED, WALK, READY, CHARGE, GUARD, AIM, SINK, STRIKE, REST;

        /** O corpo é o de quem ele reflete, do outro lado do vidro. */
        public boolean mirrors() { return this == MIRROR || this == REFLECT || this == STUMBLE || this == LEAD; }
    }

    private enum Phase { REFLECT, LEAD, CROSS, DUEL, BACK }

    private static final double CLOSE = 2.2, STRIDE = 0.2, SINKING = 0.35, SUNK = 2.1, BESIDE = 2.5, APART = 3, FROM_HIM = 5;
    private static final int CROSS_TICKS = 14, STUMBLE_TICKS = 12, LINGER_TICKS = 14, FAREWELL_TICKS = 110, SETTLE_TICKS = 40, TRIPPED_TICKS = 30, LAST_CALL = 40;
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(TheDouble.class, EntityDataSerializers.INT), REFLECTED = SynchedEntityData.defineId(TheDouble.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> FRAME = SynchedEntityData.defineId(TheDouble.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Direction> FRONT = SynchedEntityData.defineId(TheDouble.class, EntityDataSerializers.DIRECTION);

    private final DoubleRules.Sequence sequence = new DoubleRules.Sequence();
    private final List<Furniture> furniture = new ArrayList<>();
    /** Há quantos ticks cada um está rente à moldura. */
    private final Map<UUID, Integer> loiter = new HashMap<>();
    private @Nullable MirrorHubBlockEntity hub;
    private @Nullable ServerPlayer reflected;
    private Phase phase = Phase.REFLECT;
    private @Nullable Attack kind, last;
    private @Nullable DoubleAttack attack;
    private int phaseTick, attackTick, sinceAttack, stumbles, bumps, swaps, breaks, stunTicks, stumbleTicks, lingerTicks, restTicks, furnished;
    private boolean shoots, explained;
    private Vec3 crossTo = Vec3.ZERO;
    private double depth, depthO;

    public TheDouble(EntityType<? extends TheDouble> type, Level level) { super(type, level, BossEvent.BossBarColor.PURPLE); }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, DoubleRules.maxHealth(1)).add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 32);
    }

    static TheDouble behind(ServerLevel level, MirrorHubBlockEntity hub) {
        var boss = new TheDouble(SomniumEntities.THE_DOUBLE, level);
        boss.hub = hub;
        boss.entityData.set(FRAME, hub.getBlockPos());
        boss.entityData.set(FRONT, hub.layout().front());
        boss.setPos(hub.layout().at(0, -BESIDE));
        boss.setInvisible(true);
        if (hub.state() == BossHost.State.RESTING) boss.restTicks = FAREWELL_TICKS; // já se despediu
        level.addFreshEntity(boss);
        return boss;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ACT, 0);
        data.define(REFLECTED, -1);
        data.define(FRAME, BlockPos.ZERO);
        data.define(FRONT, Direction.SOUTH);
    }

    public Act act() { return Act.values()[entityData.get(ACT)]; }

    public void show(Act act) { entityData.set(ACT, act.ordinal()); }

    public MirrorLayout layout() { return new MirrorLayout(entityData.get(FRAME), entityData.get(FRONT)); }

    /** Quem ele reflete, visto deste lado da rede. */
    public @Nullable Entity reflected() { return level().getEntity(entityData.get(REFLECTED)); }

    public @Nullable MirrorHubBlockEntity hub() { return hub; }

    public @Nullable Attack attack() { return kind; }

    public int attackTick() { return attackTick; }

    public List<Furniture> furniture() { return List.copyOf(furniture); }

    public boolean isFighting() { return hub != null && hub.isFighting(); }

    public boolean isDueling() { return phase == Phase.DUEL; }

    /** Na Troca, quem está do lado dos móveis é o jogador. */
    public boolean isLeading() { return phase == Phase.LEAD; }

    public boolean isStunned() { return stunTicks > 0; }

    public int stumbles() { return stumbles; }

    public double floor() { return layout().center().y; }

    @Override
    public List<ServerPlayer> targets() { return hub == null ? List.of() : hub.hearers(); }

    private List<ServerPlayer> inside() { return hub == null ? List.of() : hub.fighters(); }

    /** Só persegue quem está na sala, e antes de todos quem está do mesmo lado do vidro que ele. */
    @Override
    public @Nullable ServerPlayer target() {
        int side = layout().side(position());
        return inside().stream().min(Comparator.<ServerPlayer, Boolean>comparing(player -> layout().side(player.position()) != side).thenComparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** O ponto do piso mais próximo deste, do lado em que ele está. */
    public Vec3 onSide(Vec3 spot) { return layout().clamp(spot, layout().side(position())); }

    private boolean reaches(LivingEntity who) { return hub != null && layout().isInside(who.position()) && who.getY() - floor() < DoubleRules.TOP; }

    public boolean strike(ServerLevel level, LivingEntity victim, Attack by) { return victim.hurtServer(level, damageSources().mobAttack(this), DoubleRules.damage(by)); }

    /** Uma linha de pontos no piso. */
    public void line(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to) {
        int dots = (int) (from.distanceTo(to) * 3) + 1;
        for (int i = 0; i <= dots; i++) {
            Vec3 at = from.lerp(to, (double) i / dots);
            signal(level, particle, at.x, floor() + 0.12, at.z, 1, 0, 0, 0, 0);
        }
    }

    /** Fora da luta, ele demora a tirar a mão da moldura. */
    void linger() { lingerTicks = LINGER_TICKS; }

    void wake(ServerLevel level, float health) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth(health);
        swaps = breaks = stunTicks = lingerTicks = 0;
        shoots = explained = false;
        last = null;
        setInvisible(false);
        startCycle(level);
        playSound(SomniumSounds.of("entity.the_double.wake"), 2, 1);
    }

    /** Fim da luta, por vitória ou não. */
    void settle() {
        endAttack();
        clearFurniture();
        loiter.clear();
        stunTicks = restTicks = 0;
        clearBar();
        phase = Phase.REFLECT;
        if (level() instanceof ServerLevel level) bringHome(level, hub.players());
        if (hub.state() == BossHost.State.RESTING) {
            show(Act.REST);
            ServerPlayer winner = nearest(hub.players());
            if (winner != null) face(winner.position(), 180);
            return;
        }
        setHealth(getMaxHealth());
        show(Act.MIRROR);
    }

    private void reflect(@Nullable ServerPlayer player) {
        reflected = player;
        entityData.set(REFLECTED, player == null ? -1 : player.getId());
    }

    private @Nullable ServerPlayer nearest(List<ServerPlayer> players) { return players.stream().min(Comparator.comparingDouble(player -> Math.abs(layout().across(player.position())))).orElse(null); }

    private static void mirror(TheDouble boss, Entity who) {
        MirrorLayout layout = boss.layout();
        boss.setPos(layout.mirror(who.position()));
        boss.setYRot(layout.mirrorYaw(who.getYRot()));
        boss.yBodyRot = boss.yHeadRot = boss.getYRot();
    }

    /** Quanto do corpo está sob o piso, na Sombra. Só para quem desenha. */
    public double depth(float partialTick) { return net.minecraft.util.Mth.lerp(partialTick, depthO, depth); }

    /** O cliente não espera o servidor: o reflexo de quem está à vista é o que se vê dele. */
    @Override
    public void tick() {
        super.tick();
        // O jogador se move no próprio cliente, e é lá que o puxão da Troca age.
        if (act() == Act.LEAD && reflected() instanceof Player player && player.isLocalInstanceAuthoritative() && !player.getAbilities().flying) player.setDeltaMovement(player.getDeltaMovement().add(drag(player.position())));
        if (!level().isClientSide()) return;
        depthO = depth;
        depth = Math.clamp(depth + (act() == Act.SINK ? SINKING : -2 * SINKING), 0, SUNK);
        if (act().mirrors() && reflected() != null) mirror(this, reflected());
        else calculateEntityAnimation(false);
    }

    /** Agora é ele quem guia: puxa para o móvel mais próximo. */
    public Vec3 drag(Vec3 from) {
        return level().getEntitiesOfClass(Furniture.class, getBoundingBox().inflate(2 * MirrorLayout.DEPTH + 2), Furniture::isStanding).stream().min(Comparator.comparingDouble(piece -> piece.distanceToSqr(from)))
            .map(piece -> piece.position().subtract(from).multiply(1, 0, 1).normalize().scale(DoubleRules.DRAG)).orElse(Vec3.ZERO);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (hub == null || hub.isRemoved()) { // o chunk saiu da memória
            discard();
            return;
        }
        if (!hub.isFighting()) {
            if (hub.state() == BossHost.State.RESTING) farewell(level);
            else idle();
            return;
        }
        updateBar(hub.players());
        if (stumbleTicks > 0) stumbleTicks--;
        phaseTick++;
        switch (phase) {
            case REFLECT -> reflecting(level);
            case LEAD -> leading(level);
            case CROSS -> {
                glide(crossTo, CROSS_TICKS + 1 - phaseTick);
                if (phaseTick >= CROSS_TICKS) enter(Phase.DUEL);
            }
            case DUEL -> dueling(level);
            case BACK -> {
                if (lostSight()) reflect(nearest(inside()));
                if (reflected != null) glide(layout().mirror(reflected.position()), CROSS_TICKS + 1 - phaseTick);
                if (phaseTick >= CROSS_TICKS) startCycle(level);
            }
        }
    }

    private void enter(Phase next) {
        phase = next;
        phaseTick = 0;
    }

    /** Sem ninguém diante da moldura, não há reflexo. */
    private void idle() {
        restTicks = 0;
        reflect(nearest(hub.players()));
        setInvisible(reflected == null);
        show(Act.MIRROR);
        if (lingerTicks > 0) {
            lingerTicks--;
            show(Act.CROSS); // a mão fica no vidro
        } else if (reflected != null) mirror(this, reflected);
    }

    /** Abre os olhos, e a luz o leva. */
    private void farewell(ServerLevel level) {
        show(Act.REST);
        if (restTicks < FAREWELL_TICKS && ++restTicks > FAREWELL_TICKS / 2) level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 3, 0.3, 0.7, 0.3, 0.02);
        setInvisible(restTicks >= FAREWELL_TICKS);
    }

    private boolean lostSight() { return reflected == null || !inside().contains(reflected); }

    /** Um reflexo novo, com móveis novos do lado dele. */
    private void startCycle(ServerLevel level) {
        endAttack();
        clearFurniture();
        enter(Phase.REFLECT);
        stumbles = bumps = stumbleTicks = 0;
        sinceAttack = DoubleRules.SHARDS_EVERY - DoubleRules.FIRST_SHARDS;
        bringHome(level, inside());
        reflect(nearest(inside()));
        if (reflected == null) return; // a arena ficou vazia: o fecho decide quando acaba
        mirror(this, reflected);
        show(Act.REFLECT);
        furnished = -layout().side(reflected.position());
        furnish(level);
        if (!explained) for (ServerPlayer player : hub.players()) player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.double.explain"));
        explained = true;
    }

    /** Três ou quatro peças espalhadas, longe de onde ele está para dar tempo de um ataque. No máximo um buraco. */
    private void furnish(ServerLevel level) {
        int count = 3 + random.nextInt(2);
        boolean hole = random.nextBoolean();
        for (int tries = 0; furniture.size() < count && tries < 200; tries++) {
            Vec3 spot = layout().at(random.nextDouble() * 20 - 10, furnished * (2.5 + random.nextDouble() * 8.5));
            if (spot.distanceTo(position().with(Direction.Axis.Y, spot.y)) < FROM_HIM || furniture.stream().anyMatch(piece -> piece.position().distanceTo(spot) < APART)) continue;
            furniture.add(Furniture.place(level, this, hole && furniture.isEmpty() ? SomniumEntities.MIRROR_HOLE : List.of(SomniumEntities.MIRROR_CHAIR, SomniumEntities.MIRROR_TABLE, SomniumEntities.MIRROR_LAMP).get(random.nextInt(3)), spot, random.nextFloat() * 360));
        }
        playSound(SomniumSounds.of("entity.the_double.furnish"), 1.5F, 1);
    }

    private void clearFurniture() {
        furniture.forEach(Entity::discard);
        furniture.clear();
    }

    private @Nullable Furniture touching(Entity who) { return furniture.stream().filter(piece -> piece.touches(who)).findFirst().orElse(null); }

    private void reflecting(ServerLevel level) {
        if (attack != null && lostSight() && targets().contains(reflected)) { // saiu pela porta: o que já foi anunciado segue
            continueAttack(level);
            return;
        }
        if (lostSight() || layout().side(reflected.position()) == furnished) { // ele sumiu, ou passou para o lado dos móveis
            startCycle(level);
            return;
        }
        mirror(this, reflected);
        show(stumbleTicks > 0 ? Act.STUMBLE : Act.REFLECT);
        Furniture hit = touching(this);
        if (hit != null) {
            stumbles += hit.isHole() ? DoubleRules.STUMBLES : 1;
            hit.fall();
            stumbleTicks = STUMBLE_TICKS;
            playSound(SomniumSounds.of("entity.the_double.stumble"), 2, 1);
            if (stumbles >= DoubleRules.STUMBLES) {
                shatter(level);
                return;
            }
            for (ServerPlayer player : hub.players()) player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.double.once"));
        }
        if (phaseTick >= DoubleRules.hint(breaks) && furniture.stream().noneMatch(piece -> piece.isStanding() && piece.isLit())) furniture.stream().filter(Furniture::isStanding).min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(piece -> {
            piece.light();
            playSound(SomniumSounds.of("entity.the_double.hint"), 1.5F, 1);
            for (ServerPlayer player : hub.players()) player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.double.hint"));
        });
        if (attack != null) {
            continueAttack(level);
            return;
        }
        sinceAttack++;
        boolean near = false;
        for (ServerPlayer player : inside()) near |= loiter.merge(player.getUUID(), 1, (before, one) -> Math.abs(layout().across(player.position())) < DoubleRules.NEAR ? before + one : 0) >= DoubleRules.LOITER;
        if (DoubleRules.isSwapDue(getHealth(), getMaxHealth(), swaps)) { // nenhum outro ataque passa na frente dela
            if (phaseTick >= SETTLE_TICKS) begin(Attack.SWAP);
        } else if (near && last != Attack.HAND && sinceAttack >= DoubleRules.PAUSE) begin(Attack.HAND);
        else if (sinceAttack >= DoubleRules.SHARDS_EVERY) begin(last == Attack.SHARDS ? Attack.HAND : Attack.SHARDS);
    }

    /** O vidro cede, e ele tropeça para o lado de quem reflete. */
    private void shatter(ServerLevel level) {
        endAttack();
        clearFurniture();
        loiter.clear();
        breaks++;
        int side = -layout().side(position());
        crossTo = layout().clamp(layout().at(layout().along(position()), side * BESIDE), side);
        enter(Phase.CROSS);
        stunTicks = DoubleRules.DAZE_TICKS;
        show(Act.CROSS);
        playSound(SomniumSounds.of("entity.the_double.break"), 3, 1);
        Vec3 pane = layout().at(layout().along(position()), 0);
        level.sendParticles(ParticleTypes.END_ROD, pane.x, pane.y + 1.5, pane.z, 60, 1.2, 1.2, 1.2, 0.15);
    }

    private void dueling(ServerLevel level) {
        if (stunTicks > 0) {
            stunTicks--;
            show(Act.DAZED);
            faceTarget();
            return;
        }
        if (attack != null) {
            continueAttack(level);
            return;
        }
        if (phaseTick >= DoubleRules.DUEL_TICKS) {
            enter(Phase.BACK);
            bringHome(level, inside());
            show(Act.CROSS);
            playSound(SomniumSounds.of("entity.the_double.return"), 2, 1);
            return;
        }
        sinceAttack++;
        ServerPlayer target = target();
        if (target == null) return;
        faceTarget();
        show(Act.WALK);
        if (distanceTo(target) > CLOSE) setPos(onSide(position().add(target.position().subtract(position()).multiply(1, 0, 1).normalize().scale(STRIDE))));
        if (sinceAttack >= DoubleRules.PAUSE && phaseTick < DoubleRules.DUEL_TICKS - LAST_CALL) begin(sequence.next(random::nextInt, next -> next != Attack.SHOT || shoots));
    }

    /** O golpe da Troca: os dois mudam de lado, e agora quem leva é ele. */
    public void lead(ServerLevel level) {
        if (lostSight()) return; // saiu a tempo, mas ela volta
        cross(level, reflected);
        swaps++;
        enter(Phase.LEAD);
        bumps = 0;
        show(Act.LEAD);
        furniture.forEach(piece -> piece.loosen(true));
        reflected.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.double.lead"));
    }

    /** O outro lado não tem porta: ninguém fica lá quando a luta acaba ou recomeça. */
    private void bringHome(ServerLevel level, List<ServerPlayer> players) { for (ServerPlayer player : players) if (layout().side(player.position()) < 0) cross(level, player); }

    /** Leva alguém ao mesmo ponto do outro lado, olhando para o mesmo lugar; se algo o tapa, ao meio da sala. */
    private void cross(ServerLevel level, ServerPlayer player) {
        Vec3 there = layout().mirror(player.position());
        Vec3 to = level.noCollision(player, player.getDimensions(Pose.STANDING).makeBoundingBox(there)) ? there : layout().at(0, layout().side(there) * BESIDE);
        player.stopRiding();
        player.teleportTo(level, to.x, to.y, to.z, Set.of(), layout().mirrorYaw(player.getYRot()), player.getXRot(), true);
        player.resetFallDistance();
        playSound(SomniumSounds.of("entity.the_double.swap"), 2, 1);
    }

    private void leading(ServerLevel level) {
        if (lostSight() || layout().side(reflected.position()) != furnished) {
            startCycle(level);
            return;
        }
        mirror(this, reflected);
        Furniture hit = touching(reflected);
        if (hit != null) {
            hit.fall();
            bumps += hit.isHole() ? DoubleRules.STUMBLES : 1;
            playSound(SomniumSounds.of("entity.the_double.stumble"), 2, 1);
            reflected.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, TRIPPED_TICKS, 2, false, false, true));
        }
        if (bumps >= DoubleRules.STUMBLES || phaseTick >= DoubleRules.SWAP_TICKS) {
            startCycle(level); // e volta para o lado da porta
        }
    }

    /** Alguém derrubou um móvel com um golpe: na Troca, é o que o faz tropeçar. */
    void knocked(ServerLevel level) { if (phase == Phase.LEAD) shatter(level); }

    private static DoubleAttack create(Attack kind) {
        return switch (kind) {
            case HAND -> new Hand();
            case SHARDS -> new Shards();
            case SWAP -> new Swap();
            case CHARGE -> new Charge();
            case GUARD -> new Guard();
            case SHOT -> new Shot();
            case SHADOW -> new Shadow();
        };
    }

    /** Começa este ataque agora, no lugar do que estiver em curso. */
    public void begin(Attack next) {
        endAttack();
        kind = last = next;
        attack = create(next);
        attackTick = 0;
    }

    private void continueAttack(ServerLevel level) {
        DoubleAttack now = attack;
        int warning = DoubleRules.warning(kind);
        boolean on = true;
        if (attackTick < warning) now.warn(this, level, attackTick);
        else on = now.run(this, level, attackTick - warning);
        if (attack != now) return; // o próprio golpe mudou a luta
        if (!on) endAttack();
        attackTick++;
    }

    private void endAttack() {
        DoubleAttack ended = attack;
        attack = null;
        kind = null;
        sinceAttack = 0;
        if (ended != null) ended.stop(this);
    }

    public void stun(int ticks) {
        endAttack();
        stunTicks = Math.max(stunTicks, ticks);
    }

    /** Se quem golpeia está à frente dele. */
    private boolean isFacing(Entity who) { return Vec3.directionFromRotation(0, getYRot()).dot(who.position().subtract(position()).multiply(1, 0, 1)) > 0; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, damage);
        if (!isFighting() || !(source.getEntity() instanceof LivingEntity attacker) || attacker == this || !reaches(attacker)) return false;
        boolean near = source.getDirectEntity() == attacker;
        if (attacker instanceof ServerPlayer && source.getDirectEntity() instanceof Projectile) shoots = true;
        if (act() == Act.SINK) return false;
        if (act() == Act.GUARD && isFacing(attacker)) {
            playSound(SomniumSounds.of("entity.the_double.parry"), 2, 1);
            if (near) strike(level, attacker, Attack.GUARD);
            return false;
        }
        // No duelo os golpes dele não atravessam o vidro, e por isso os de quem ficou do outro lado mal o ferem.
        boolean behind = phase == Phase.REFLECT || phase == Phase.LEAD || layout().side(attacker.position()) != layout().side(position());
        boolean hurt = super.hurtServer(level, source, behind ? Echo.once(source, damage, damage * DoubleRules.REFLECTED) : damage);
        // Tudo o que se faz diante do vidro, ele faz também.
        if (hurt && behind && near && attacker == reflected && isFighting()) attacker.hurtServer(level, damageSources().mobAttack(this), DoubleRules.RETURNED);
        return hurt;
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
        playSound(SomniumSounds.of("entity.the_double.open"), 2, 1);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.the_double.hurt"); }

    /** O corpo é o de um jogador, sem GeckoLib. */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
}
