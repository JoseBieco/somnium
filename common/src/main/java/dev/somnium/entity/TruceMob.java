package dev.somnium.entity;

import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Criatura que deixa em paz quem veste a armadura do minério do bioma dela, até apanhar dele. */
public abstract class TruceMob extends NightmareMonster {
    private static final int GREET_INTERVAL = 200;
    private static final double GREET_RANGE = 8, BOND_RANGE = 4;

    private final Truce truce;
    private int nextGreeting;

    protected TruceMob(EntityType<? extends TruceMob> type, Level level, Truce truce) {
        super(type, level);
        this.truce = truce;
        xpReward = 5;
    }

    public Truce truce() { return truce; }

    /** O jogo passa por aqui para escolher um alvo e, a cada tick, para mantê-lo. */
    @Override
    public boolean canAttack(LivingEntity target) { return !truce.calms(target) && super.canAttack(target); }

    protected boolean isPrey(Player player) { return !player.isCreative() && canAttack(player); }

    /** Se está em paz com ele. O cliente só sabe da armadura: a trégua quebrada fica no servidor. */
    boolean isCalmFor(Player player) { return level().isClientSide() ? truce.gear().pieces(player) > 0 : truce.calms(player); }

    /** Ele, ou um dos seus, apanhou deste jogador. */
    protected void provoked(ServerPlayer player) { setTarget(player); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (!hurt || !(source.getEntity() instanceof ServerPlayer player)) return hurt;
        truce.breakFor(player);
        for (TruceMob mob : level.getEntitiesOfClass(TruceMob.class, getBoundingBox().inflate(Truce.ALERT_RADIUS), mob -> mob.truce == truce && mob.isAlive() && mob.distanceTo(this) <= Truce.ALERT_RADIUS))
            if (mob.isPrey(player)) mob.provoked(player);
        return true;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (nextGreeting > 0) nextGreeting--;
        ServerPlayer friend = friend(level);
        if (friend == null) return;
        getLookControl().setLookAt(friend);
        if (nextGreeting > 0) return;
        nextGreeting = GREET_INTERVAL;
        playSound(SomniumSounds.of("entity." + BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath() + ".truce"), 0.8F, getVoicePitch());
    }

    /** O mais próximo em trégua com ele. Quem está bem perto conta para a conquista. */
    private @Nullable ServerPlayer friend(ServerLevel level) {
        ServerPlayer nearest = null;
        for (ServerPlayer player : level.players()) {
            double distance = distanceTo(player);
            if (distance > GREET_RANGE || player.isSpectator() || !truce.calms(player)) continue;
            if (distance <= BOND_RANGE) Truce.bond(player);
            if (nearest == null || distance < distanceTo(nearest)) nearest = player;
        }
        return nearest;
    }
}
