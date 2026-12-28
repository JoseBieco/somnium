package dev.somnium.boss.bogeyman;

import java.util.HashSet;
import java.util.Set;

import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Um cabide que vai e volta. O do Bicho-Papão some na volta; o do jogador é o próprio item, e nunca se perde. */
public class ThrownHanger extends ThrowableItemProjectile {
    public static final float PLAYER_DAMAGE = 7;
    private static final double BOSS_SPEED = 0.7, PLAYER_SPEED = 1.1, CAUGHT = 1.4;
    private static final int BOSS_TICKS = 20, PLAYER_TICKS = 14, LIFE_TICKS = 100;

    /** Cada um só é ferido uma vez na ida e outra na volta. */
    private final Set<Entity> hit = new HashSet<>();
    private boolean owned, returning;
    private int slot = -1;
    /** De onde foi lançado: o chão que havia. */
    private Vec3 from = Vec3.ZERO;

    public ThrownHanger(EntityType<? extends ThrownHanger> type, Level level) { super(type, level); }

    /** Um dos três que o Bicho-Papão lança. */
    public static void fling(ServerLevel level, Bogeyman boss, Vec3 from, Vec3 way) { launch(level, boss, from, way.normalize().scale(BOSS_SPEED), new ItemStack(SomniumItems.BOGEYMAN_HANGER)); }

    /** O do jogador. {@code stack} é o próprio item, já fora do inventário, e volta para {@code slot}. */
    public static void fling(ServerLevel level, ServerPlayer player, ItemStack stack, int slot) {
        var hanger = launch(level, player, player.getEyePosition().subtract(0, 0.2, 0), player.getLookAngle().scale(PLAYER_SPEED), stack);
        hanger.owned = true;
        hanger.slot = slot;
    }

    private static ThrownHanger launch(ServerLevel level, LivingEntity owner, Vec3 from, Vec3 speed, ItemStack stack) {
        var hanger = new ThrownHanger(SomniumEntities.THROWN_HANGER, level);
        hanger.setOwner(owner);
        hanger.setItem(stack);
        hanger.setPos(from);
        hanger.from = from;
        hanger.setDeltaMovement(speed);
        level.addFreshEntity(hanger);
        return hanger;
    }

    @Override
    protected Item getDefaultItem() { return SomniumItems.BOGEYMAN_HANGER; }

    @Override
    protected double getDefaultGravity() { return 0; }

    @Override
    protected float getAirDrag() { return 1; }

    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel level)) {
            super.tick();
            return;
        }
        Entity owner = getOwner();
        if (tickCount > LIFE_TICKS || owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != level) {
            finish(level);
            return;
        }
        if (!returning) {
            super.tick();
            if (!isRemoved() && tickCount >= (owned ? PLAYER_TICKS : BOSS_TICKS)) turnBack();
            return;
        }
        // De volta, atravessa tudo: preso num canto, ele se perderia.
        baseTick();
        Vec3 way = owner.getBoundingBox().getCenter().subtract(position());
        double speed = owned ? PLAYER_SPEED : BOSS_SPEED;
        if (way.length() <= Math.max(CAUGHT, speed)) {
            finish(level);
            return;
        }
        setDeltaMovement(way.normalize().scale(speed));
        setPos(position().add(getDeltaMovement()));
        for (Entity entity : level.getEntities(this, getBoundingBox().inflate(0.3), this::canHitEntity)) strike(level, entity);
    }

    private void turnBack() {
        returning = noPhysics = true;
        hit.clear();
    }

    /** O do jogador volta para o dono, onde ele estiver; se ele morreu ou saiu do jogo, cai de onde foi lançado, que aqui pode não haver chão. */
    private void finish(ServerLevel level) {
        if (isRemoved()) return;
        discard();
        if (!owned) return;
        ItemStack stack = getItem().copy();
        ServerPlayer player = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner.getUUID());
        if (player == null || !player.isAlive()) {
            setPos(from);
            var item = spawnAtLocation(level, stack);
            if (item == null) return;
            item.setExtendedLifetime();
            // Quem o lançou podia estar no ar, entre duas ilhas: sem chão embaixo, ele fica onde está.
            if (level.clip(new ClipContext(from, from.with(Direction.Axis.Y, level.getMinY()), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, item)).getType() == HitResult.Type.MISS) {
                item.setNoGravity(true);
                item.setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        stack.hurtAndBreak(1, player, slot == net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND);
        if (stack.isEmpty()) return;
        level.playSound(null, player.blockPosition(), SomniumSounds.of("item.bogeyman_hanger.catch"), player.getSoundSource(), 0.7F, 1);
        var inventory = player.getInventory();
        if (slot >= 0 && inventory.getItem(slot).isEmpty()) inventory.setItem(slot, stack);
        else inventory.placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        Entity owner = getOwner();
        if (entity == owner || hit.contains(entity) || entity instanceof ThrownHanger || !super.canHitEntity(entity)) return false;
        if (owner != null && owner.isPassengerOfSameVehicle(entity)) return false;
        if (returning && owner instanceof LivingEntity thrower && !thrower.hasLineOfSight(entity)) return false; // na volta ele atravessa paredes
        return owned || entity instanceof ServerPlayer player && !player.isCreative();
    }

    private void strike(ServerLevel level, Entity entity) {
        if (!hit.add(entity)) return;
        if (!owned) {
            if (getOwner() instanceof Bogeyman boss && entity instanceof ServerPlayer player) boss.strike(level, player, damageSources().mobProjectile(this, boss), Attack.HANGERS);
        } else entity.hurtServer(level, damageSources().thrown(this, getOwner()), PLAYER_DAMAGE);
        playSound(SomniumSounds.of("item.bogeyman_hanger.hit"), 1, 1);
    }

    /** Atravessa quem fere e segue; numa parede, volta mais cedo. */
    @Override
    protected void onHit(HitResult result) {
        if (!(level() instanceof ServerLevel level)) return;
        if (result instanceof EntityHitResult on) strike(level, on.getEntity());
        else if (result.getType() == HitResult.Type.BLOCK) turnBack();
    }

    /** Um golpe derruba o do Bicho-Papão. */
    @Override
    public boolean isPickable() { return !(getOwner() instanceof Player); } // vale também no cliente, que não conhece owned

    @Override
    public float getPickRadius() { return 0.4F; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (owned || !(source.getEntity() instanceof ServerPlayer) || isRemoved()) return false;
        level.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 8, 0.2, 0.2, 0.2, 0.1);
        playSound(SomniumSounds.of("item.bogeyman_hanger.hit"), 1, 0.7F);
        discard();
        return true;
    }

    @Override
    protected void onBelowWorld() {
        if (level() instanceof ServerLevel level) finish(level);
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) { return false; }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("owned", owned);
        output.putInt("slot", slot);
        output.store("from", Vec3.CODEC, from);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        owned = input.getBooleanOr("owned", false);
        slot = input.getIntOr("slot", -1);
        from = input.read("from", Vec3.CODEC).orElse(position());
        turnBack();
    }
}
