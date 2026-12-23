package dev.somnium.boss;

import java.util.HashSet;
import java.util.Set;

import dev.somnium.boss.FightRules.Attack;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Duas linhas de {@value #LENGTH} blocos que se cruzam: primeiro só aviso, depois ferem quem encosta. */
public class TemporalWeb extends Entity {
    public static final float LENGTH = 7, WIDTH = 0.6F;
    private static final int SOLID_TICKS = 60, SLOW_TICKS = 60, GROUND_SEARCH = 4;
    private static final float DAMAGE = 5;
    private static final EntityDataAccessor<Boolean> DIAGONAL = SynchedEntityData.defineId(TemporalWeb.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SOLID = SynchedEntityData.defineId(TemporalWeb.class, EntityDataSerializers.BOOLEAN);

    private final Set<Player> hurt = new HashSet<>();
    private @Nullable NightmareWeaver boss;

    public TemporalWeb(EntityType<? extends TemporalWeb> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static TemporalWeb weave(ServerLevel level, NightmareWeaver boss, Vec3 under) {
        var web = new TemporalWeb(SomniumEntities.TEMPORAL_WEB, level);
        web.boss = boss;
        web.entityData.set(DIAGONAL, level.getRandom().nextBoolean());
        web.setPos(under.x, ground(level, boss.center(), under), under.z);
        level.addFreshEntity(web);
        return web;
    }

    /** O chão logo abaixo do jogador; sem nenhum por perto, o piso do mostrador. */
    private static double ground(ServerLevel level, BlockPos center, Vec3 under) {
        BlockPos feet = BlockPos.containing(under.x, under.y + 0.01, under.z);
        for (int down = 0; down <= GROUND_SEARCH; down++) {
            BlockPos pos = feet.below(down);
            var shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty() && pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y) <= under.y + 0.01) return pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
        }
        return center.getY() + 1;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(DIAGONAL, false);
        data.define(SOLID, false);
    }

    /** Em X em vez de cruz. */
    public boolean isDiagonal() { return entityData.get(DIAGONAL); }

    public boolean isSolid() { return entityData.get(SOLID); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        int solidAt = FightRules.warning(Attack.WEB);
        if (boss == null || boss.isRemoved() || !boss.isAlive() || tickCount > solidAt + SOLID_TICKS) {
            discard();
            return;
        }
        if (tickCount < solidAt) return;
        if (!isSolid()) {
            entityData.set(SOLID, true);
            playSound(SoundEvents.TRIDENT_HIT_GROUND, 1.5F, 0.6F);
        }
        for (Player player : level.getEntitiesOfClass(Player.class, getBoundingBox(), player -> !hurt.contains(player) && touches(player))) {
            if (!player.hurtServer(level, damageSources().indirectMagic(this, boss), DAMAGE)) continue;
            hurt.add(player);
            if (!WakefulnessItems.wearsLeggings(player)) player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOW_TICKS, 1), boss);
        }
    }

    private boolean touches(Player player) {
        double x = player.getX() - getX(), z = player.getZ() - getZ();
        if (isDiagonal()) {
            double turned = (x + z) * Math.sqrt(0.5);
            z = (z - x) * Math.sqrt(0.5);
            x = turned;
        }
        double near = (WIDTH + player.getBbWidth()) / 2, far = LENGTH / 2;
        return Math.abs(x) <= near && Math.abs(z) <= far || Math.abs(z) <= near && Math.abs(x) <= far;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
