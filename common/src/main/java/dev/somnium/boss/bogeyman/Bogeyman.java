package dev.somnium.boss.bogeyman;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import dev.somnium.block.GiantLampBlock;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import dev.somnium.boss.bogeyman.attack.Breath;
import dev.somnium.boss.bogeyman.attack.Ceiling;
import dev.somnium.boss.bogeyman.attack.Grab;
import dev.somnium.boss.bogeyman.attack.Hands;
import dev.somnium.boss.bogeyman.attack.Hangers;
import dev.somnium.boss.bogeyman.attack.Jack;
import dev.somnium.boss.bogeyman.attack.Lunge;
import dev.somnium.boss.bogeyman.attack.Seek;
import dev.somnium.boss.bogeyman.attack.Sweep;
import dev.somnium.entity.NightmareMonster;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O Bicho-Papão. Nunca vai para o disco: a caixa de música guarda a luta e o cria. */
public class Bogeyman extends NightmareMonster {
    /** O que o corpo mostra agora. A ordem vai pela rede. */
    public enum Act {
        IDLE, WALK, EMERGE, ENTER, LUNGE, SWEEP, BREATH, BURN, TRAPPED, THROW, CLIMB, CEILING, FALL, JACK;

        private final RawAnimation animation = RawAnimation.begin().thenPlayAndHold(name().toLowerCase(java.util.Locale.ROOT));
        private final RawAnimation loop = RawAnimation.begin().thenLoop(name().toLowerCase(java.util.Locale.ROOT));

        RawAnimation animation() {
            return switch (this) {
                case IDLE, WALK, BURN, TRAPPED, CEILING -> loop;
                default -> animation;
            };
        }
    }

    public static final int STUN_TICKS = 80;
    private static final int DEATH_TICKS = 60;
    /** Quanto espera, escondido, antes de escolher por onde sair; e, parado sem querer, antes de desmanchar. */
    private static final int LURK_TICKS = 20, STUCK_TICKS = 28, UNREACHABLE_TICKS = 20, ENTER_TICKS = 20, CLEAR_TICKS = 20, REST_TICKS = 20;
    private static final int FIRST_EXPERIENCE = 1000, NEXT_EXPERIENCE = 300;
    private static final int LAMPS_BLOWN = 2, BREATH_REACH = 6;
    private static final double CLOSE = 3, ARM_HEIGHT = 4.5, WANDER = 5, DOORSTEP = 2; // o jogo dá o caminho por terminado até a 1,4 do fim
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Bogeyman.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HIDDEN = SynchedEntityData.defineId(Bogeyman.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
    private @Nullable MusicBoxBlockEntity box;
    private int stunTicks;
    private final BogeymanRules.Sequence sequence = new BogeymanRules.Sequence();
    private @Nullable Hideout inside;
    private @Nullable Attack kind;
    private @Nullable BogeymanAttack attack;
    private int attackTick, sinceAttack, hiddenTicks, outTicks, unreachableTicks, stillTicks, enterTicks, seeks;
    private float healthOut;
    private Vec3 stillAt = Vec3.ZERO;
    private @Nullable Vec3 dash;

    public Bogeyman(EntityType<? extends Bogeyman> type, Level level) {
        super(type, level);
        bar.setPlayBossMusic(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, BogeymanRules.maxHealth(1)).add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 1)
            .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.STEP_HEIGHT, 1.1);
    }

    static Bogeyman start(ServerLevel level, MusicBoxBlockEntity box, float maxHealth) {
        var boss = new Bogeyman(SomniumEntities.BOGEYMAN, level);
        boss.box = box;
        boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(maxHealth);
        boss.setHealth(maxHealth);
        boss.enter(box.hideouts().get(1 + level.getRandom().nextInt(RoomLayout.WARDROBES.size())));
        level.addFreshEntity(boss);
        return boss;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ACT, 0);
        data.define(HIDDEN, false);
    }

    public Act act() { return Act.values()[entityData.get(ACT)]; }

    public void show(Act act) { entityData.set(ACT, act.ordinal()); }

    /** Dentro de um esconderijo: não se vê, não se toca e não se fere. */
    public boolean isHidden() { return entityData.get(HIDDEN); }

    public void hide(boolean hidden) {
        entityData.set(HIDDEN, hidden);
        noPhysics = hidden;
        setNoGravity(hidden);
    }

    public boolean isStunned() { return stunTicks > 0; }

    public void stun(int ticks) { stunTicks = ticks; }

    /** Um dos sons dele, pelo fim do nome. */
    public static SoundEvent sound(String name) { return SomniumSounds.of("entity.bogeyman." + name); }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return sound(isStunned() || level().getBrightness(LightLayer.BLOCK, blockPosition()) >= BogeymanRules.LIT ? "hurt" : "dull"); }

    @Override
    protected SoundEvent getDeathSound() { return sound("death"); }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) { playSound(sound("step"), 0.6F, 1); }

    /** O esconderijo em que ele está, ou por onde vai sair. */
    public @Nullable Hideout inside() { return inside; }

    public @Nullable Attack attack() { return kind; }

    /** Quantos ticks do ataque já passaram; 0 logo que ele começa. */
    public int attackTick() { return attackTick; }

    public @Nullable Hideout bed() { return box == null ? null : box.hideouts().stream().filter(Hideout::isBed).findFirst().orElse(null); }

    /** O jogador mais próximo no quarto. */
    public @Nullable ServerPlayer target() {
        return box == null ? null : box.players().stream().filter(player -> !player.isCreative()).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    public void face(Vec3 spot) {
        double dx = spot.x - getX(), dz = spot.z - getZ();
        if (dx * dx + dz * dz < 0.01) return;
        setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, 30));
        yBodyRot = yHeadRot = getYRot();
    }

    private boolean isTooHigh(Entity other) { return other.getY() > getY() + ARM_HEIGHT; }

    /** Se o braço chega até ele: nem alto demais, nem atrás de parede. */
    public boolean reaches(ServerPlayer player) {
        if (isTooHigh(player)) return false;
        Vec3 chest = position().add(0, 1.2, 0), to = player.getBoundingBox().getCenter();
        return hasLineOfSight(player) || level().clip(new ClipContext(chest, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /** Fere um jogador do quarto. Quem está com Coragem leva menos. */
    public boolean strike(ServerLevel level, ServerPlayer player, DamageSource source, Attack by) {
        return player.hurtServer(level, source, BogeymanRules.taken(BogeymanRules.damage(by), player.hasEffect(SomniumEffects.COURAGE)));
    }

    public void strike(ServerLevel level, ServerPlayer player, Attack by) { strike(level, player, damageSources().mobAttack(this), by); }

    public @Nullable MusicBoxBlockEntity box() { return box; }

    /** Corre em linha reta até trocar por nulo, ou bater. */
    public void dash(@Nullable Vec3 step) {
        dash = step;
        setDeltaMovement(Vec3.ZERO);
    }

    public void enter(Hideout hideout) {
        endAttack();
        getNavigation().stop();
        inside = hideout;
        hiddenTicks = sinceAttack = stillTicks = enterTicks = 0;
        hide(true);
        setDeltaMovement(Vec3.ZERO);
        setPos(hideout.position());
    }

    public void leave(Hideout hideout) {
        hideout.show(Hideout.Mood.BURST);
        inside = null;
        outTicks = unreachableTicks = stillTicks = 0;
        healthOut = getHealth();
        hide(false);
        Vec3 spot = isFree(hideout) ? hideout.mouth() : freeSpot();
        setPos(spot);
        setYRot(hideout.getYRot());
        yBodyRot = yHeadRot = getYRot();
    }

    /** Este esconderijo acabou de ser trancado. */
    void shutIn(Hideout hideout) {
        if (inside != hideout) return;
        endAttack();
        leave(hideout);
        stun(STUN_TICKS);
        playSound(sound("trapped"), 2, 1);
    }

    public List<Hideout> open() { return box.hideouts().stream().filter(hideout -> !hideout.isShut()).toList(); }

    private boolean isFree(Hideout hideout) { return fits(hideout.mouth()); }

    /** Arranca o que puserem na frente dos esconderijos: só segurar a porta os fecha. */
    private void clearMouths(ServerLevel level) {
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) return;
        for (Hideout hideout : open()) for (BlockPos pos : BlockPos.betweenClosed(getBoundingBox().move(hideout.mouth().subtract(position())).deflate(1.0E-3)))
            if (level.getBlockState(pos).getDestroySpeed(level, pos) >= 0 && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) MusicBoxBlockEntity.dropWhole(level, pos);
    }

    private boolean fits(Vec3 spot) { return RoomLayout.isInside(box.center(), spot) && level().noCollision(this, getBoundingBox().move(spot.subtract(position())).deflate(1.0E-3)); }

    /** Um lugar vago no chão do quarto, do centro para fora. */
    private Vec3 freeSpot() {
        BlockPos center = box.center();
        return java.util.stream.StreamSupport.stream(BlockPos.withinBoxByManhattanDistance(center.above(), RoomLayout.HALF - 1, 0, RoomLayout.HALF - 1).spliterator(), false).map(pos -> Vec3.atBottomCenterOf(pos)).filter(this::fits).findFirst().orElse(position());
    }

    /** Desmancha em pano e reaparece onde puder: ninguém o prende. */
    private void slip(ServerLevel level) {
        puff(level);
        var near = open().stream().min(Comparator.comparingDouble(this::distanceToSqr));
        if (near.isPresent()) enter(near.get());
        else {
            setPos(freeSpot());
            stillTicks = 0;
        }
    }

    private void puff(ServerLevel level) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 2, getZ(), 40, 0.6, 1.4, 0.6, 0.02);
        playSound(sound("slip"), 1.5F, 1);
    }

    @Override
    protected void registerGoals() {}

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (box == null || box.isRemoved()) { // o chunk da caixa saiu da memória; ao voltar, o quarto recomeça
            discard();
            return;
        }
        updateBar();
        if (stunTicks > 0) {
            stunTicks--;
            show(Act.TRAPPED);
            getNavigation().stop();
            return;
        }
        if (tickCount % CLEAR_TICKS == 0) clearMouths(level);
        sinceAttack++;
        outTicks++;
        if (!RoomLayout.isInside(box.center(), position())) setPos(freeSpot());
        if (attack != null) continueAttack();
        else if (inside != null) lurk();
        else hunt(level);
    }

    private void lurk() {
        show(Act.IDLE);
        ServerPlayer target = target();
        if (++hiddenTicks == LURK_TICKS || hiddenTicks > LURK_TICKS && !isFree(inside)) {
            Hideout exit = exit(target);
            if (exit != null) {
                inside.show(Hideout.Mood.CALM);
                inside = exit;
                exit.show(Hideout.Mood.PEEK);
                setPos(exit.position());
                exit.playSound(sound("peek"), 2, 1);
            }
        }
        if (hiddenTicks > LURK_TICKS && target != null && sinceAttack >= interval() && !seek()) begin(sequence.used(way(inside)));
    }

    /** O que ele faz ao sair de cada um. */
    private static Attack way(Hideout hideout) {
        return switch (hideout.kind()) {
            case WARDROBE -> Attack.LUNGE;
            case BED -> Attack.GRAB;
            case CHEST -> Attack.JACK;
        };
    }

    /** O Esconde-esconde, quando é hora dele e há onde brincar. */
    private boolean seek() {
        int due = BogeymanRules.seeksDue(getHealth(), getMaxHealth());
        var free = open().stream().filter(this::isFree).toList();
        if (seeks >= due || free.isEmpty() || open().size() < 2) return false;
        seeks = due;
        if (inside == null) puff((ServerLevel) level());
        else inside.show(Hideout.Mood.CALM);
        enter(free.get(random.nextInt(free.size())));
        begin(sequence.used(Attack.SEEK));
        return true;
    }

    /**
     * Os esconderijos se ligam por dentro. De preferência, um com caminho livre até o alvo, ou com
     * ele ao alcance do braço; entre esses, a saída usada há mais tempo.
     */
    private @Nullable Hideout exit(@Nullable ServerPlayer target) {
        var free = open().stream().filter(this::isFree).toList();
        if (free.isEmpty()) return null;
        var clear = target == null ? List.<Hideout>of() : free.stream().filter(hideout -> {
            if (hideout.isBed()) return hideout.getBoundingBox().distanceToSqr(target.position()) <= Grab.REACH * Grab.REACH;
            if (hideout.kind() == Hideout.Kind.CHEST) return true; // salta por cima
            Vec3 from = hideout.mouth().add(0, 1.2, 0), to = target.position().add(0, 1.2, 0), way = to.subtract(from);
            return level().clip(new ClipContext(from, way.length() <= Lunge.REACH ? to : from.add(way.normalize().scale(Lunge.REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
        }).toList();
        var useful = clear.isEmpty() ? free : clear;
        Attack next = sequence.exit(useful.stream().map(Bogeyman::way).toList());
        var from = useful.stream().filter(hideout -> way(hideout) == next).toList();
        return from.get(random.nextInt(from.size()));
    }

    private int interval() { return BogeymanRules.interval(getHealth(), getMaxHealth(), open().isEmpty()); }

    private void hunt(ServerLevel level) {
        ServerPlayer target = target();
        boolean lit = level.getBrightness(LightLayer.BLOCK, blockPosition()) >= BogeymanRules.LIT;
        show(lit ? Act.BURN : getNavigation().isDone() ? Act.IDLE : Act.WALK);
        if (target == null) {
            getNavigation().stop();
            return;
        }
        boolean reached = reaches(target);
        double distance = target.position().subtract(position()).horizontalDistance();
        unreachableTicks = distance <= CLOSE && !reached ? unreachableTicks + 1 : 0;
        boolean unreachable = isTooHigh(target) || unreachableTicks >= UNREACHABLE_TICKS;
        var refuge = open().stream().filter(this::isFree).min(Comparator.comparingDouble(hideout -> distanceToSqr(hideout.mouth())));
        boolean retreat = refuge.isPresent() && (BogeymanRules.mustHide(outTicks, healthOut - getHealth(), getMaxHealth()) || unreachable && sinceAttack < outTicks);
        boolean atDoor = retreat && position().distanceTo(refuge.get().mouth()) < DOORSTEP; // o ataque espera: senão ele nunca acaba de entrar
        if (!atDoor && sinceAttack >= interval()) {
            if (seek()) return;
            Attack next = sequence.next(reached ? distance : Double.MAX_VALUE, bed() != null && !bed().isShut(), box.litLamps() + playerLights(level).size(), box.litLamps() == RoomLayout.LAMPS.size());
            if (next == null && !unreachable) next = sequence.used(Attack.LUNGE); // longe e sem luz para apagar: corre até lá
            if (next != null) {
                begin(next);
                return;
            }
        }
        if (retreat) {
            Vec3 mouth = refuge.get().mouth();
            if (atDoor) {
                goIn(refuge.get());
                return;
            }
            enterTicks = 0;
            walk(mouth);
        } else if (unreachable) {
            if (getNavigation().isDone()) prowl(target);
        } else if (distance > CLOSE || !reached) walk(target.position());
        else {
            getNavigation().stop();
            face(target.position());
            stillTicks = 0;
        }
        if (position().distanceTo(stillAt) > 0.5) {
            stillAt = position();
            stillTicks = 0;
        } else if (++stillTicks >= STUCK_TICKS) slip(level);
    }

    /** Ronda em volta de quem está fora do alcance. */
    private void prowl(ServerPlayer target) {
        for (int i = 0; i < 10; i++) {
            Vec3 spot = new Vec3(target.getX() + (random.nextDouble() - 0.5) * 2 * WANDER, getY(), target.getZ() + (random.nextDouble() - 0.5) * 2 * WANDER);
            if (spot.distanceTo(position()) < 2 || !fits(spot)) continue;
            walk(spot);
            return;
        }
    }

    /** Leva um instante para se espremer lá para dentro; ainda dá para feri-lo, ou para fechar a porta antes. */
    private void goIn(Hideout refuge) {
        getNavigation().stop();
        face(refuge.position());
        show(Act.ENTER);
        if (++enterTicks >= ENTER_TICKS) enter(refuge);
    }

    private void walk(Vec3 spot) {
        if (getNavigation().isDone() || tickCount % 10 == 0) getNavigation().moveTo(spot.x, spot.y, spot.z, 1);
    }

    /** Começa este ataque agora, no lugar do que estiver em curso. */
    public void begin(Attack next) {
        endAttack();
        kind = next;
        attack = switch (next) {
            case LUNGE -> new Lunge(Attack.LUNGE);
            case SWEEP -> new Sweep();
            case HANDS -> new Hands();
            case BREATH -> new Breath();
            case GRAB -> new Grab();
            case JACK -> new Jack();
            case HANGERS -> new Hangers();
            case CEILING -> new Ceiling();
            case SEEK -> new Seek();
        };
        attackTick = sinceAttack = enterTicks = 0;
        getNavigation().stop();
        Hideout bed = bed();
        (next == Attack.HANDS && bed != null ? bed : this).playSound(sound(next.name().toLowerCase(java.util.Locale.ROOT)), 2, 1);
    }

    private void continueAttack() {
        int warning = BogeymanRules.warning(kind), tick = attackTick++;
        BogeymanAttack now = attack;
        if (tick < warning) now.warn(this, tick);
        else if (!now.run(this, tick - warning) && attack == now) endAttack();
    }

    private void endAttack() {
        BogeymanAttack ended = attack;
        if (ended == null) return;
        attack = null;
        sinceAttack = Math.min(sinceAttack, interval() - REST_TICKS); // depois dos longos, sempre há um respiro
        ended.stop(this);
        kind = null;
        dash = null;
    }

    private List<BlockPos> playerLights(ServerLevel level) {
        BlockPos feet = blockPosition(), center = box.center();
        return BlockPos.betweenClosedStream(feet.offset(-BREATH_REACH, -1, -BREATH_REACH), feet.offset(BREATH_REACH, BREATH_REACH, BREATH_REACH))
            .filter(pos -> pos.distSqr(feet) <= BREATH_REACH * BREATH_REACH && RoomLayout.isInside(center, Vec3.atBottomCenterOf(pos)) && MusicBoxBlockEntity.isPlayerLight(level, pos)).map(BlockPos::immutable).toList();
    }

    /** O Sopro: os abajures acesos mais próximos e as luzes de jogador em volta. */
    public void blowOut(ServerLevel level) {
        box.lampsLit().stream().sorted(Comparator.comparingDouble(pos -> pos.distSqr(blockPosition()))).limit(LAMPS_BLOWN).forEach(pos -> {
            GiantLampBlock.set(level, pos, false);
            GiantLampBlock.sound(level, pos, false);
        });
        playerLights(level).forEach(pos -> MusicBoxBlockEntity.putOut(level, pos));
    }

    @Override
    public void travel(Vec3 input) {
        if (dash == null) {
            super.travel(input);
            return;
        }
        if (box != null && !RoomLayout.isInside(box.center(), position().add(dash.x, 0, dash.z))) dash = dash.multiply(0, 1, 0); // a porta não é saída
        move(MoverType.SELF, dash);
    }

    private void updateBar() {
        bar.setProgress(getHealth() / getMaxHealth());
        List<ServerPlayer> inside = box.players();
        for (ServerPlayer player : List.copyOf(bar.getPlayers())) if (!inside.contains(player)) bar.removePlayer(player);
        inside.forEach(bar::addPlayer);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // Da porta para fora, ou do alto de uma torre, ele não pode revidar. Atordoado, vale tudo o que vier de dentro.
            Entity attacker = source.getEntity();
            if (box != null && attacker != null && (!RoomLayout.isInside(box.center(), attacker.position()) || !isStunned() && isTooHigh(attacker))) return false;
            float dealt = damage * BogeymanRules.damageFactor(level.getBrightness(LightLayer.BLOCK, blockPosition()), isHidden(), isStunned(), source.is(DamageTypeTags.IS_PROJECTILE));
            dealt = BogeymanRules.dealt(dealt, attacker instanceof LivingEntity brave && brave.hasEffect(SomniumEffects.COURAGE));
            if (dealt <= 0) return false;
            damage = dev.somnium.boss.watchmaker.Echo.once(source, damage, dealt);
        }
        return super.hurtServer(level, source, damage);
    }

    @Override
    public boolean isInvisible() { return isHidden() && act() != Act.EMERGE || super.isInvisible(); }

    @Override
    public boolean isPickable() { return !isHidden() && super.isPickable(); }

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
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) { return false; }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        bar.removeAllPlayers();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        endAttack();
        hide(false);
        bar.setProgress(0);
        if (box != null && level() instanceof ServerLevel level) box.onDefeated(level);
    }

    @Override
    protected boolean isAlwaysExperienceDropper() { return true; }

    @Override
    protected int getBaseExperienceReward(ServerLevel level) { return box != null && box.isFirstVictory(level) ? FIRST_EXPERIENCE : NEXT_EXPERIENCE; }

    @Override
    protected void tickDeath() {
        if (++deathTime < DEATH_TICKS || !(level() instanceof ServerLevel level) || isRemoved()) return;
        level.broadcastEntityEvent(this, (byte) 60); // fumaça
        remove(RemovalReason.KILLED);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(this.<Bogeyman>movement(boss -> boss.act().animation())); }
}
