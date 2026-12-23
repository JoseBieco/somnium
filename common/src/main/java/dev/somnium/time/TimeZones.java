package dev.somnium.time;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.common.collect.MapMaker;
import dev.somnium.Somnium;
import dev.somnium.enchantment.SomniumEnchantments;
import dev.somnium.mixin.AbstractArrowAccessor;
import dev.somnium.mixin.FireworkRocketEntityAccessor;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Quem está em que zona. As zonas são renovadas a cada tick; no fim do tick do mundo, quem não foi renovado é solto.
 * Assim nenhum dono precisa avisar que morreu, descarregou ou saiu.
 */
public final class TimeZones {
    private static final Identifier MODIFIER = Somnium.id("time_zone");
    /** Velocidade zero faria o jogo recalcular a rotação como atan2(0, 0) e girar a flecha. */
    private static final double MIN_SPEED = 0.002;
    private static final int SYNC_INTERVAL = 5, OUTLINE_PARTICLES = 10;
    private static final DustParticleOptions OUTLINE = new DustParticleOptions(0xD4AC70, 1);

    private static class State {
        double factor = 1, pending = Double.NaN;
        @Nullable Level pendingLevel;
        @Nullable Flight flight;
    }

    /** O voo original do projétil, com o impulso próprio das bolas de fogo, e a última velocidade que demos a ele. */
    private record Flight(Vec3 velocity, boolean noGravity, double power, Vec3 given) {}

    private static final class Placed {
        final Vec3 center;
        final TimeZone zone;
        int ticks;

        Placed(Vec3 center, TimeZone zone, int ticks) {
            this.center = center;
            this.zone = zone;
            this.ticks = ticks;
        }
    }

    // Chaves fracas comparam por identidade: o jogador que renasce tem o mesmo id do que morreu.
    private static final Map<Entity, State> STATES = new MapMaker().weakKeys().makeMap();
    private static final Map<ServerLevel, List<Placed>> PLACED = new MapMaker().weakKeys().makeMap();

    private TimeZones() {}

    /** Chamado a cada tick pelo dono da zona. Vale a partir do fim deste tick. */
    public static void apply(ServerLevel level, Vec3 center, TimeZone zone) {
        double r = zone.radius();
        for (Entity entity : level.getEntities((Entity) null, AABB.ofSize(center, r * 2, r * 2, r * 2).inflate(1),
            e -> (e instanceof LivingEntity || isFreeProjectile(e)) && e.position().distanceToSqr(center) <= r * r && zone.affects().test(e))) {
            State state = STATES.computeIfAbsent(entity, e -> new State());
            double factor = entity instanceof LivingEntity living ? SomniumEnchantments.anchored(living, zone.entityFactor()) : zone.projectileFactor();
            state.pending = state.pendingLevel == level && state.pending < factor ? state.pending : factor;
            state.pendingLevel = level;
        }
    }

    /** Boia de pesca e foguete de Elytra pertencem ao jogador, que a zona não prende. */
    private static boolean isFreeProjectile(Entity entity) {
        return entity instanceof Projectile && !(entity instanceof FishingHook) && !(entity instanceof FireworkRocketEntity && ((FireworkRocketEntityAccessor) entity).somnium$attachedTo() != null);
    }

    /** Zona parada, que o mundo renova sozinho por {@code ticks} ticks. */
    public static void place(ServerLevel level, Vec3 center, TimeZone zone, int ticks) {
        PLACED.computeIfAbsent(level, l -> new ArrayList<>()).add(new Placed(center, zone, ticks));
    }

    public static double factorOf(Entity entity) {
        State state = STATES.get(entity);
        return state == null ? 1 : state.factor;
    }

    /** Fim do tick do mundo. */
    public static void endTick(ServerLevel level) {
        List<Placed> placed = PLACED.get(level);
        if (placed != null) {
            placed.removeIf(p -> p.ticks-- <= 0);
            for (Placed p : placed) {
                apply(level, p.center, p.zone);
                outline(level, p.center, p.zone.radius());
            }
        }
        for (var entry : STATES.entrySet()) {
            Entity entity = entry.getKey();
            State state = entry.getValue();
            if (entity.level() != level && !entity.isRemoved()) continue;
            boolean renewed = state.pendingLevel == entity.level() && !entity.isRemoved();
            state.factor = renewed ? state.pending : 1;
            state.pendingLevel = null;
            if (entity instanceof Player player) {
                setModifier(player, Attributes.MOVEMENT_SPEED, state.factor - 1);
                setModifier(player, Attributes.ATTACK_SPEED, state.factor - 1);
            }
            // O projétil ainda precisa receber de volta a velocidade no começo do próximo tick dele.
            if (!renewed && (state.flight == null || entity.isRemoved())) STATES.remove(entity);
        }
    }

    /** Pontos na casca da esfera, para se ver até onde ela vai. */
    public static void outline(ServerLevel level, Vec3 center, double radius) {
        for (int i = 0; i < OUTLINE_PARTICLES; i++) {
            Vec3 dot = center.add(new Vec3(level.getRandom().nextGaussian(), level.getRandom().nextGaussian(), level.getRandom().nextGaussian()).normalize().scale(radius));
            level.sendParticles(OUTLINE, true, true, dot.x, dot.y, dot.z, 1, 0, 0, 0, 0);
        }
    }

    private static void setModifier(Player player, Holder<Attribute> attribute, double amount) {
        var instance = player.getAttribute(attribute);
        var current = instance.getModifier(MODIFIER);
        if (current != null && current.amount() == amount || current == null && amount == 0) return;
        if (amount == 0) instance.removeModifier(MODIFIER);
        else instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** O deslocamento de um ser vivo dentro da zona. Pulo e queda ficam normais, senão ninguém subiria um degrau. */
    public static Vec3 scale(Entity entity, Vec3 step) {
        if (!(entity instanceof LivingEntity) || entity instanceof Player) return step;
        double factor = factorOf(entity);
        return factor == 1 ? step : step.multiply(factor, entity.isNoGravity() ? factor : 1, factor);
    }

    /** Antes do tick de cada projétil. */
    public static void beforeTick(Projectile projectile) {
        State state = STATES.get(projectile);
        if (state == null) return;
        Flight flight = state.flight;
        Vec3 now = projectile.getDeltaMovement();
        if (projectile instanceof AbstractArrow arrow && ((AbstractArrowAccessor) arrow).somnium$isInGround()) {
            if (flight != null) restore(projectile, flight, now);
            state.flight = null;
            return;
        }
        if (state.factor == 1) {
            if (flight == null) return;
            restore(projectile, flight, original(flight, now));
            projectile.needsSync = true;
            state.flight = null;
            return;
        }
        if (flight == null && now.length() < MIN_SPEED) return;
        Vec3 velocity = flight == null ? now : original(flight, now);
        Vec3 given = velocity.normalize().scale(Math.max(velocity.length() * state.factor, MIN_SPEED));
        boolean noGravity = flight == null ? projectile.isNoGravity() : flight.noGravity;
        double power = flight == null ? power(projectile) : flight.power;
        projectile.setDeltaMovement(given);
        projectile.setNoGravity(true);
        setPower(projectile, power * state.factor);
        if (flight == null || projectile.tickCount % SYNC_INTERVAL == 0 || !given.equals(flight.given)) projectile.needsSync = true;
        state.flight = new Flight(velocity, noGravity, power, given);
    }

    /** Fator 0: o projétil nem roda o próprio tick, senão o de Shulker aceleraria sozinho. */
    public static boolean isFrozen(Entity entity) {
        State state = STATES.get(entity);
        return state != null && state.factor == 0 && state.flight != null;
    }

    /** Salva o projétil com o voo original: o que a zona mudou não pode ir para o disco nem para outra dimensão. */
    public static void saveOriginal(Entity entity, Runnable save) {
        State state = STATES.get(entity);
        if (state == null || state.flight == null) {
            save.run();
            return;
        }
        Projectile projectile = (Projectile) entity;
        Vec3 now = projectile.getDeltaMovement();
        boolean noGravity = projectile.isNoGravity();
        double power = power(projectile);
        restore(projectile, state.flight, original(state.flight, now));
        try {
            save.run();
        } finally {
            projectile.setDeltaMovement(now);
            projectile.setNoGravity(noGravity);
            setPower(projectile, power);
        }
    }

    private static void restore(Projectile projectile, Flight flight, Vec3 velocity) {
        projectile.setDeltaMovement(velocity);
        projectile.setNoGravity(flight.noGravity);
        setPower(projectile, flight.power);
    }

    private static double power(Projectile projectile) { return projectile instanceof AbstractHurtingProjectile hurting ? hurting.accelerationPower : 0; }

    private static void setPower(Projectile projectile, double power) { if (projectile instanceof AbstractHurtingProjectile hurting) hurting.accelerationPower = power; }

    /** A velocidade que o projétil teria fora da zona. Se algo o rebateu lá dentro, a direção e a perda de força valem. */
    private static Vec3 original(Flight flight, Vec3 now) {
        double ratio = now.length() / flight.given.length();
        if (ratio > 0.9 && ratio < 1.1 && now.normalize().dot(flight.given.normalize()) > 0.999) return flight.velocity;
        double full = flight.velocity.length();
        return now.normalize().scale(Math.min(full * ratio, Math.max(full, now.length())));
    }
}
