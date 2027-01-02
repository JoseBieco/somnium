package dev.somnium.boss;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.AwakenedRules.Borrow;
import dev.somnium.boss.FightRules.Attack;
import dev.somnium.boss.attack.Call;
import dev.somnium.boss.attack.Clones;
import dev.somnium.boss.attack.Dive;
import dev.somnium.boss.attack.Inversion;
import dev.somnium.boss.attack.Needles;
import dev.somnium.boss.attack.Pockets;
import dev.somnium.boss.attack.Spiral;
import dev.somnium.boss.attack.Web;
import dev.somnium.boss.awake.AllyDouble;
import dev.somnium.boss.awake.BackTurn;
import dev.somnium.boss.awake.Borrowed;
import dev.somnium.boss.awake.DarkDial;
import dev.somnium.boss.awake.SandTide;
import dev.somnium.boss.awake.TwoBells;
import dev.somnium.boss.sandman.SandmanRules;
import dev.somnium.boss.watchmaker.Memory;
import dev.somnium.enchantment.SomniumEnchantments;
import dev.somnium.entity.NightmareMonster;
import dev.somnium.entity.ParalysisSentinel;
import dev.somnium.entity.PlayerImage;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.time.TimeZone;
import dev.somnium.time.TimeZones;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O Tecelão de Pesadelos. Nunca vai para o disco: o altar guarda a luta e o cria de novo.
 * Voa em rota calculada e atravessa blocos, então não tem como ficar preso.
 */
public class NightmareWeaver extends NightmareMonster {
    /** O que o corpo mostra agora. A ordem vai pela rede. */
    public enum Act {
        FLY, SPREAD, SCREAM, DIVE, HOVER, EXHAUSTED, TRANSITION;

        private final RawAnimation animation = RawAnimation.begin().thenLoop(name().toLowerCase(java.util.Locale.ROOT));
    }

    public static final double HALF_WIDTH = 1.25;
    private static final double ORBIT = 10, ORBIT_HEIGHT = 7, ORBIT_SPEED = 0.35, RETURN_SPEED = 0.7;
    private static final float WAKEFULNESS_BONUS = 1.25F, AWAKENING_BONUS = 1.25F, FLYING_DAMAGE = 0.25F;
    private static final int TRANSITION_TICKS = 40, REST_TICKS = 10, DEATH_TICKS = 60, CLOCK_TICKS = 20, CLONE_TICKS = 240, STUN_TICKS = 50, POCKET_TICKS = 160;
    /** Só projéteis: quem luta anda normal lá dentro. */
    private static final TimeZone POCKET = new TimeZone(4, 1, 0.15, Projectile.class::isInstance);
    private static final RawAnimation CLOCKWISE = RawAnimation.begin().thenLoop("gears_clockwise"), COUNTER = RawAnimation.begin().thenLoop("gears_counter");
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(NightmareWeaver.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(NightmareWeaver.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> AWAKE = SynchedEntityData.defineId(NightmareWeaver.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final FightRules.Sequence sequence = new FightRules.Sequence();
    private final Set<UUID> attackers = new HashSet<>();
    private @Nullable BlockPos center;
    private @Nullable WeaverAltarBlockEntity altar;
    private double angle;
    private int sinceAttack, attackTick, openTicks, transitionTicks;
    private @Nullable Vec3 anchor;
    private boolean exhausted;
    private int cloneTicks;
    private List<WeaverClone> clones = List.of();
    private int pocketTicks;
    private List<Vec3> pockets = List.of();
    private @Nullable Attack kind;
    private @Nullable WeaverAttack attack;
    /** Quantos pesadelos emprestados já começaram. */
    private int begun, borrowTick;
    private @Nullable Borrowed borrowed;
    private final Map<UUID, AllyDouble> allies = new HashMap<>();

    public NightmareWeaver(EntityType<? extends NightmareWeaver> type, Level level) {
        super(type, level);
        bar.setPlayBossMusic(true);
        noPhysics = true;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, FightRules.maxHealth(1)).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, WeaverArena.PRESENCE);
    }

    /** @param center o bloco do meio do piso, embaixo do altar */
    public static NightmareWeaver wake(ServerLevel level, BlockPos center, float health, float maxHealth) { return wake(level, center, health, maxHealth, false); }

    /** @param awake de olhos abertos */
    public static NightmareWeaver wake(ServerLevel level, BlockPos center, float health, float maxHealth, boolean awake) {
        var boss = new NightmareWeaver(SomniumEntities.NIGHTMARE_WEAVER, level);
        boss.center = center.immutable();
        boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(maxHealth);
        boss.setHealth(health);
        boss.setPhase(FightRules.phase(health, maxHealth));
        if (awake) boss.openEyes();
        boss.angle = level.getRandom().nextDouble() * Mth.TWO_PI;
        Vec3 start = WeaverArena.above(center, ORBIT_HEIGHT);
        boss.snapTo(start.x, start.y, start.z, 0, 0);
        level.addFreshEntity(boss);
        return boss;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ACT, 0);
        data.define(PHASE, 1);
        data.define(AWAKE, false);
    }

    public BlockPos center() {
        if (center == null) center = blockPosition().below((int) ORBIT_HEIGHT + 1); // veio de /summon
        return center;
    }

    public boolean isAwake() { return entityData.get(AWAKE); }

    public void openEyes() {
        entityData.set(AWAKE, true);
        begun = AwakenedRules.done(getHealth(), getMaxHealth());
        bar.setName(getDisplayName());
        bar.setColor(BossEvent.BossBarColor.YELLOW);
    }

    @Override
    protected Component getTypeName() { return isAwake() ? Component.translatable("entity.somnium_insomnia_plane.nightmare_weaver.awake") : super.getTypeName(); }

    public @Nullable Borrowed borrowed() { return borrowed; }

    /** Quantos pesadelos já foram até o fim. */
    int finished() { return borrowed == null ? begun : begun - 1; }

    void resume(int finished) { begun = finished; }

    /** Os que lutam dentro da arena. */
    public List<ServerPlayer> inside() { return level() instanceof ServerLevel level ? WeaverArena.players(level, center(), WeaverArena.REACH).stream().filter(player -> !player.isCreative()).toList() : List.of(); }

    /** As horas acesas do Mostrador, um bit para cada. */
    int hours() { return borrowed instanceof DarkDial dark ? dark.mask() : isAwake() || phase() == 3 ? WeaverAltarBlockEntity.ALL_HOURS : 0; }

    /** Toma um pesadelo quando a vida chega à dele, e o leva até o fim. */
    private void borrow(ServerLevel level) {
        if (WeaverArena.players(level, center(), WeaverArena.REACH).isEmpty()) return; // espera alguém voltar
        if (borrowed == null && AwakenedRules.isDue(begun, getHealth(), getMaxHealth())) {
            Borrow next = Borrow.values()[begun++];
            for (ServerPlayer player : inside()) player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.weaver.borrow." + next.name().toLowerCase(java.util.Locale.ROOT)));
            if (next == Borrow.ALLY) return;
            endAttack();
            cloneTicks = pocketTicks = openTicks = borrowTick = 0;
            borrowed = switch (next) {
                case DARK -> new DarkDial(random.nextInt(DarkDial.HOURS / 4));
                case BELLS -> new TwoBells();
                case TIDE -> new SandTide();
                default -> new BackTurn();
            };
            playSound(SomniumSounds.of("entity.nightmare_weaver.wake"), WeaverSounds.ARENA, 1.3F);
        }
        if (borrowed != null) {
            borrowed.tick(this, level, borrowTick);
            if (++borrowTick >= AwakenedRules.BORROW_TICKS) giveBack(level);
        }
        if (begun == Borrow.values().length) for (ServerPlayer player : inside()) {
            AllyDouble ally = allies.get(player.getUUID());
            if (ally == null || ally.isRemoved()) allies.put(player.getUUID(), AllyDouble.cross(level, player, this));
        }
    }

    private void giveBack(ServerLevel level) {
        if (borrowed != null) borrowed.stop(this, level);
        borrowed = null;
    }

    public int phase() { return entityData.get(PHASE); }

    private void setPhase(int phase) {
        entityData.set(PHASE, phase);
        bar.setDarkenScreen(phase >= 2);
    }

    public Act act() { return Act.values()[entityData.get(ACT)]; }

    public void show(Act act) { entityData.set(ACT, act.ordinal()); }

    /** Pairando, atordoado ou exausto: só assim ele recebe o dano inteiro. */
    public boolean isOpen() { return openTicks > 0; }

    /** Interrompe o que estiver fazendo e fica parado em {@code where}, à mercê de quem luta. */
    public void open(int ticks, Vec3 where, boolean exhausted) {
        endAttack();
        openTicks = ticks;
        anchor = where;
        this.exhausted = exhausted;
        playSound(WeaverSounds.HOVER, WeaverSounds.ARENA, exhausted ? 0.6F : 1);
    }

    public Set<UUID> attackers() { return attackers; }

    /** Quem vê a barra de vida. */
    public Collection<ServerPlayer> watchers() { return bar.getPlayers(); }

    /** Quem ele pode atacar: os da arena ou, sem ninguém nela, o mais próximo dos arredores. */
    public List<ServerPlayer> targets() {
        if (!(level() instanceof ServerLevel level)) return List.of();
        var near = WeaverArena.players(level, center(), WeaverArena.PRESENCE).stream().filter(player -> !player.isCreative()).toList();
        var inside = near.stream().filter(player -> WeaverArena.isWithin(center(), player, WeaverArena.REACH)).toList();
        if (!inside.isEmpty()) return inside;
        return near.stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).map(List::of).orElse(List.of());
    }

    public @Nullable ServerPlayer pickTarget() {
        var targets = targets();
        return targets.isEmpty() ? null : targets.get(random.nextInt(targets.size()));
    }

    @Override
    protected void registerGoals() {}

    /** O altar que responde por ele. Sem altar, como em /summon, a luta não deixa nada. */
    void belongTo(WeaverAltarBlockEntity altar) { this.altar = altar; }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (altar != null && altar.isRemoved()) { // o chunk do altar saiu da memória; ao voltar, ele cria outro
            discard();
            return;
        }
        updateBar(level);
        sequence.tick();
        if (cloneTicks > 0) cloneTicks--;
        if (pocketTicks > 0) {
            pocketTicks--;
            for (Vec3 pocket : pockets) {
                TimeZones.apply(level, pocket, POCKET);
                TimeZones.outline(level, pocket, POCKET.radius());
            }
        }
        if (tickCount % CLOCK_TICKS == 0) playSound(WeaverSounds.TICK, 2, 1);
        sinceAttack++;
        if (transitionTicks > 0) {
            transitionTicks--;
            show(Act.TRANSITION);
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (isReal() && isAwake()) borrow(level);
        if (openTicks > 0) {
            openTicks--;
            rest();
            show(exhausted ? Act.EXHAUSTED : Act.HOVER);
            flyTo(anchor, RETURN_SPEED);
            return;
        }
        if (attack == null) {
            show(Act.FLY);
            if (sinceAttack >= FightRules.interval(phase()) && !targets().isEmpty()) begin(next());
        }
        if (attack == null || !attack.steers()) orbit();
        else setDeltaMovement(Vec3.ZERO);
        if (attack != null) continueAttack();
    }

    private Attack next() {
        if (borrowed == null) return sequence.next(phase(), hasClones());
        return borrowed.only() != null ? borrowed.only() : sequence.next(1, false); // os especiais esperam
    }

    /** Começa este ataque agora, no lugar do que estiver em curso. */
    public void begin(Attack next) {
        kind = next;
        attack = create(next);
        attackTick = sinceAttack = 0;
        playSound(WeaverSounds.WARNING.get(next), WeaverSounds.ARENA, 1);
    }

    private static WeaverAttack create(Attack kind) {
        return switch (kind) {
            case NEEDLES -> new Needles();
            case WEB -> new Web();
            case DIVE -> new Dive(true);
            case CLONES -> new Clones();
            case CALL -> new Call();
            case INVERSION -> new Inversion();
            case POCKETS -> new Pockets();
            case SPIRAL -> new Spiral();
        };
    }

    private void continueAttack() {
        int warning = FightRules.warning(kind), tick = attackTick++;
        WeaverAttack now = attack;
        if (tick < warning) now.warn(this, tick);
        // O próprio ataque pode ter aberto a guarda e se encerrado.
        else if (!now.run(this, tick - warning) && attack == now) endAttack();
    }

    private void endAttack() {
        attack = null;
        kind = null;
        rest();
    }

    /** Um ataque comprido, ou uma guarda aberta, não emenda no próximo. */
    private void rest() {
        sinceAttack = Math.min(sinceAttack, FightRules.interval(phase()) - REST_TICKS);
    }

    /** O ponto da órbita a {@code offset} radianos do dele. */
    Vec3 orbitSpot(double offset) {
        return WeaverArena.above(center(), ORBIT_HEIGHT + Math.sin(tickCount * 0.05) * 0.9).add(Math.cos(angle + offset) * ORBIT, 0, Math.sin(angle + offset) * ORBIT);
    }

    /** Divide-se em três por {@value #CLONE_TICKS} ticks. */
    public void split() {
        if (!(level() instanceof ServerLevel level)) return;
        cloneTicks = CLONE_TICKS;
        clones = WeaverClone.split(level, this);
    }

    /** O tempo engrossa nestes pontos por {@value #POCKET_TICKS} ticks. */
    public void thicken(List<Vec3> pockets) {
        this.pockets = pockets;
        pocketTicks = POCKET_TICKS;
    }

    public boolean hasClones() { return cloneTicks > 0 && isAlive(); }

    /** Ele e as cópias que ainda existem. */
    public List<NightmareWeaver> all() {
        List<NightmareWeaver> all = new java.util.ArrayList<>(List.of(this));
        if (hasClones()) for (WeaverClone clone : clones) if (!clone.isRemoved()) all.add(clone);
        return all;
    }

    /** O Sino de Mão desfaz as cópias e o deixa atordoado. Sem cópias, ele não liga e devolve falso. */
    public boolean hearHandBell(ServerLevel level) {
        if (!hasClones()) return false;
        for (WeaverClone clone : clones) if (!clone.isRemoved()) clone.vanish(level);
        cloneTicks = 0;
        open(STUN_TICKS, position(), false);
        return true;
    }

    /** Volta para a altura da órbita. */
    public void climb() { flyTo(orbitSpot(0), RETURN_SPEED); }

    private void orbit() {
        angle += ORBIT_SPEED / ORBIT;
        Vec3 spot = orbitSpot(0);
        flyTo(spot, spot.distanceToSqr(position()) > 4 ? RETURN_SPEED : ORBIT_SPEED * 1.5);
        face(Vec3.atCenterOf(center()));
    }

    public void flyTo(Vec3 spot, double speed) {
        Vec3 way = spot.subtract(position());
        double length = way.length();
        setDeltaMovement(length <= speed ? way : way.scale(speed / length));
    }

    public void face(Vec3 spot) {
        double dx = spot.x - getX(), dz = spot.z - getZ();
        if (dx * dx + dz * dz < 0.01) return;
        setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, 12));
        yBodyRot = yHeadRot = getYRot();
    }

    private void updateBar(ServerLevel level) {
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setDarkenScreen(phase() >= 2 || borrowed instanceof DarkDial);
        bar.setCreateWorldFog(borrowed instanceof DarkDial);
        var near = WeaverArena.players(level, center(), WeaverArena.PRESENCE);
        for (ServerPlayer player : List.copyOf(bar.getPlayers())) if (!near.contains(player)) bar.removePlayer(player);
        near.forEach(bar::addPlayer);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (transitionTicks > 0 || source.getEntity() != null && !WeaverArena.isWithin(center(), source.getEntity(), WeaverArena.REACH)) return false;
            if (borrowed != null && !borrowed.isOpen(this)) {
                playSound(SomniumSounds.of("entity.bogeyman.dull"), 2, 1);
                return false;
            }
            damage = dev.somnium.boss.watchmaker.Echo.once(source, damage, damage * (isOpen() ? 1 : FLYING_DAMAGE) * weaponBonus(source.getWeaponItem()) * (isAwake() && source.getEntity() instanceof ServerPlayer player && player.hasEffect(SomniumEffects.CLEAR_EYES) ? SandmanRules.dealt(1, true) : 1));
        }
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && source.getEntity() instanceof ServerPlayer player) {
            attackers.add(player.getUUID());
            if (borrowed != null && !(source.getDirectEntity() instanceof PlayerImage)) borrowed.hurt(player, new Memory.Blow(damage, source.getDirectEntity() != player, this));
        }
        return hurt;
    }

    /** Vigília e Despertar não se somam: vale o maior. */
    private float weaponBonus(@Nullable ItemStack weapon) {
        if (weapon == null) return 1;
        return Math.max(weapon.is(ParalysisSentinel.WAKEFULNESS_WEAPONS) ? WAKEFULNESS_BONUS : 1, SomniumEnchantments.level(registryAccess(), weapon, SomniumEnchantments.AWAKENING) > 0 ? AWAKENING_BONUS : 1);
    }

    /** Um golpe não atravessa uma fase inteira. */
    @Override
    protected void actuallyHurt(ServerLevel level, DamageSource source, float damage) {
        super.actuallyHurt(level, source, damage);
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        float floor = FightRules.floorOf(phase(), getMaxHealth());
        if (isReal() && isAwake()) floor = Math.max(floor, AwakenedRules.floorOf(begun, getMaxHealth()));
        if (getHealth() < floor) setHealth(floor);
        int now = FightRules.phase(getHealth(), getMaxHealth());
        if (now <= phase()) return;
        setPhase(now);
        cloneTicks = 0;
        if (kind == Attack.CLONES || kind == Attack.CALL) endAttack(); // só da fase 2
        if (now != 2) return;
        endAttack();
        openTicks = 0;
        transitionTicks = TRANSITION_TICKS;
    }

    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
        return !effect.is(MobEffects.SLOWNESS) && !effect.is(MobEffects.LEVITATION) && super.addEffect(effect, source);
    }

    @Override
    public void travel(Vec3 input) { move(MoverType.SELF, getDeltaMovement()); }

    @Override
    protected void checkFallDamage(boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) { return false; }

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 multiplier) {}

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
        if (level() instanceof ServerLevel level) giveBack(level);
        bar.removeAllPlayers();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        endAttack();
        if (level() instanceof ServerLevel level) giveBack(level);
        bar.setProgress(0);
        if (altar != null && level() instanceof ServerLevel level) altar.onDefeated(level, this);
    }

    /** Quem o derrubou pode ter sido uma queda ou um lobo; a experiência é da luta. */
    @Override
    protected boolean isAlwaysExperienceDropper() { return true; }

    /** De olhos abertos, deixa o dobro. */
    @Override
    protected void dropFromLootTable(ServerLevel level, DamageSource source, boolean playerKill) {
        super.dropFromLootTable(level, source, playerKill);
        if (isAwake()) super.dropFromLootTable(level, source, playerKill);
    }

    @Override
    protected int getBaseExperienceReward(ServerLevel level) { return isAwake() ? altar != null && altar.isFirstVictory(level, this) ? 2500 : 700 : altar != null && altar.isFirstVictory(level, this) ? 1500 : 450; }

    @Override
    protected void tickDeath() {
        if (++deathTime < DEATH_TICKS || !(level() instanceof ServerLevel level) || isRemoved()) return;
        level.broadcastEntityEvent(this, (byte) 60); // fumaça
        remove(RemovalReason.KILLED);
    }

    @Override
    protected float getSoundVolume() { return 4; }

    @Override
    protected SoundEvent getAmbientSound() { return SomniumSounds.of("entity.nightmare_weaver.ambient"); }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.nightmare_weaver.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return SomniumSounds.of("entity.nightmare_weaver.death"); }

    /** Só as engrenagens do verdadeiro giram no sentido do relógio. */
    protected boolean isReal() { return true; }

    /** O que um clone lança não fere. */
    public boolean isHarmless() { return !isReal(); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(this.<NightmareWeaver>movement(weaver -> weaver.act().animation),
            new AnimationController<NightmareWeaver>("gears", 0, test -> test.setAndContinue(isReal() ? CLOCKWISE : COUNTER)));
    }
}
