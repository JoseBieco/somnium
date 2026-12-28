package dev.somnium.boss.bogeyman;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** As portas de um armário, a colcha da cama ou a tampa do baú. A caixa de música os cria; a madeira em volta é do quarto. */
public class Hideout extends Entity implements GeoEntity {
    public static final int HOLD_TICKS = 20, SHUT_TICKS = 300;
    /** O jogo repete o uso a cada 4 ticks; com atraso de rede, menos regular. */
    private static final int GAP_TICKS = 10;
    private static final double MOUTH = 1.25, BED_MOUTH = 2; // o colchão avança um bloco além da colcha
    private static final int BURST_TICKS = 15, SWING_TICKS = 3;
    private static final double CHEST_SKIN = 0.06; // por dentro há barreiras: o toque tem de achar o baú antes delas
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Hideout.class, EntityDataSerializers.INT), MOOD = SynchedEntityData.defineId(Hideout.class, EntityDataSerializers.INT);

    public enum Kind { WARDROBE, BED, CHEST }

    /** O que se vê por fora. A ordem vai pela rede. */
    public enum Mood {
        CALM("open"), /** Algo se mexe lá dentro; na cama, na frente ou de um lado. */ STIR("stir"), STIR_LEFT("stir_left"), STIR_RIGHT("stir_right"), /** Os botões dele, de tamanhos diferentes. */ PEEK("peek"), /** Botões falsos, iguais. */ FAKE("fake"), BURST("burst"), SHUT("shut");

        private final RawAnimation animation;

        Mood(String name) { animation = name.equals("burst") ? RawAnimation.begin().thenPlayAndHold(name) : RawAnimation.begin().thenLoop(name); }
    }

    private record Hold(long first, long last) {}

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private final Map<UUID, Hold> holds = new HashMap<>();
    private @Nullable MusicBoxBlockEntity box;
    private int shutTicks, burstTicks;

    public Hideout(EntityType<? extends Hideout> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** @param cells o vão que ele ocupa no modelo do quarto, e {@code front} para onde se abre */
    static Hideout create(ServerLevel level, MusicBoxBlockEntity box, Kind kind, List<Vec3i> cells, Direction front) {
        var hideout = new Hideout(SomniumEntities.HIDEOUT, level);
        hideout.box = box;
        hideout.entityData.set(KIND, kind.ordinal());
        Vec3i turned = RoomLayout.turn(box.facing(), front.getUnitVec3i());
        AABB space = AABB.encapsulatingFullBlocks(box.at(cells.getFirst()), box.at(cells.getLast()));
        hideout.snapTo(space.getCenter().x, space.minY, space.getCenter().z, Direction.getApproximateNearest(turned.getX(), 0, turned.getZ()).toYRot(), 0);
        level.addFreshEntity(hideout);
        return hideout;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<Hideout>("doors", SWING_TICKS, test -> test.setAndContinue(mood().animation))); }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(KIND, 0);
        data.define(MOOD, 0);
    }

    public Kind kind() { return Kind.values()[entityData.get(KIND)]; }

    public boolean isBed() { return kind() == Kind.BED; }

    public Mood mood() { return Mood.values()[entityData.get(MOOD)]; }

    /** Trancado, só {@link #open} o muda. */
    public void show(Mood mood) {
        if (isShut()) return;
        entityData.set(MOOD, mood.ordinal());
        burstTicks = mood == Mood.BURST ? BURST_TICKS : 0;
    }

    public boolean isShut() { return mood() == Mood.SHUT; }

    /** Os botões dele brilham aqui: é por aqui que vai sair. */
    public boolean isPeeking() { return mood() == Mood.PEEK; }

    /** Para onde ele se abre. */
    public Direction front() { return Direction.fromYRot(getYRot()); }

    /** Meia largura e meia profundidade do vão. A moldura do armário não conta. */
    private double halfAcross() { return kind() == Kind.WARDROBE ? RoomLayout.WARDROBE_HALF - 0.5 : kind() == Kind.CHEST ? 2.5 + CHEST_SKIN : 2.5; }

    private double halfDepth() { return switch (kind()) {
        case WARDROBE -> RoomLayout.WARDROBE_DEPTH / 2.0;
        case BED -> 3.5;
        case CHEST -> 1.5 + CHEST_SKIN;
    }; }

    private double height() { return switch (kind()) {
        case WARDROBE -> RoomLayout.WARDROBE_HEIGHT - 1;
        case BED -> 2;
        case CHEST -> 3;
    }; }

    @Override
    protected AABB makeBoundingBox(Vec3 at) {
        boolean northSouth = front().getAxis() == Direction.Axis.Z;
        double x = northSouth ? halfAcross() : halfDepth(), z = northSouth ? halfDepth() : halfAcross();
        return new AABB(at.x - x, at.y, at.z - z, at.x + x, at.y + height(), at.z + z);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == KIND) setBoundingBox(makeBoundingBox(position()));
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setBoundingBox(makeBoundingBox(position()));
    }

    /** O chão em frente, com espaço para o corpo dele. */
    public Vec3 mouth() { return position().add(front().getUnitVec3().scale(halfDepth() + (isBed() ? BED_MOUTH : MOUTH))); }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 where) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer holder && !(kind() == Kind.CHEST && box != null && box.claim(holder))) hold(holder);
        return InteractionResult.SUCCESS;
    }

    /** Um uso seguido de {@code player}. Cada um conta o próprio tempo. */
    public void hold(ServerPlayer player) {
        if (isShut() || box == null || box.state() != MusicBoxBlockEntity.State.FIGHTING) return;
        long now = level().getGameTime();
        Hold before = holds.get(player.getUUID());
        Hold hold = new Hold(before == null || now - before.last > GAP_TICKS ? now : before.first, now);
        holds.put(player.getUUID(), hold);
        if (before == null || hold.first == now) playSound(SomniumSounds.of("entity.hideout.hold"), 1, 1);
        if (now - hold.first >= HOLD_TICKS) shut();
    }

    /** Fecha por {@value #SHUT_TICKS} ticks. Se um jogador lá dentro não tem para onde ir, a porta não fecha. */
    public void shut() {
        holds.clear();
        if (!(level() instanceof ServerLevel level)) return;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().deflate(CHEST_SKIN), player -> player.isAlive() && !player.isSpectator())) {
            Vec3 free = freeSpot(level, player);
            if (free == null) return;
            player.teleportTo(free.x, free.y, free.z);
        }
        shutTicks = SHUT_TICKS;
        if (!isShut()) playSound(SomniumSounds.of("entity.hideout.shut"), 1.5F, 1);
        show(Mood.SHUT);
        if (box != null && box.boss() != null) box.boss().shutIn(this);
    }

    private @Nullable Vec3 freeSpot(ServerLevel level, Entity who) {
        for (double out = 0; out <= 2; out++) for (double side : new double[] {0, -1, 1, -2, 2}) {
            Vec3 spot = mouth().add(front().getUnitVec3().scale(out)).add(front().getClockWise().getUnitVec3().scale(side));
            if (level.noCollision(who, who.getBoundingBox().move(spot.subtract(who.position())))) return spot;
        }
        return null;
    }

    void open() {
        shutTicks = 0;
        holds.clear();
        entityData.set(MOOD, Mood.CALM.ordinal());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        if (box == null || box.isRemoved()) discard();
        else if (burstTicks > 0 && --burstTicks == 0) show(Mood.CALM);
        else if (shutTicks > 0 && --shutTicks == 0) {
            open();
            playSound(SomniumSounds.of("entity.hideout.open"), 1, 1);
        }
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) { return isShut(); }

    @Override
    public boolean isPickable() { return !isShut(); }

    /** Quem está dentro dele mira para fora. */
    @Override
    public boolean canBePickedFromInside() { return false; }

    @Override
    public boolean canBeHitByProjectile() { return false; }

    @Override
    public boolean skipAttackInteraction(Entity attacker) { return true; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
