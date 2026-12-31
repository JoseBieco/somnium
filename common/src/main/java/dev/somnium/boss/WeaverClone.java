package dev.somnium.boss;

import java.util.ArrayList;
import java.util.List;

import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Cópia que voa a {@link #offset} do verdadeiro e imita o que ele mostra. Um toque a desfaz. */
public class WeaverClone extends NightmareWeaver {
    private static final int BLIND_TICKS = 60;

    private @Nullable NightmareWeaver real;
    private double offset;

    public WeaverClone(EntityType<? extends WeaverClone> type, Level level) { super(type, level); }

    /** As duas cópias, a 120° dele e uma da outra. */
    static List<WeaverClone> split(ServerLevel level, NightmareWeaver real) {
        List<WeaverClone> clones = new ArrayList<>();
        for (int i = 1; i <= 2; i++) {
            var clone = new WeaverClone(SomniumEntities.WEAVER_CLONE, level);
            clone.real = real;
            clone.offset = i * Mth.TWO_PI / 3;
            if (real.isAwake()) clone.openEyes();
            clone.setHealth(1);
            clone.setPos(real.orbitSpot(clone.offset));
            level.addFreshEntity(clone);
            clones.add(clone);
        }
        return clones;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (real == null || !real.hasClones()) {
            discard();
            return;
        }
        show(real.act());
        flyTo(real.orbitSpot(offset), 1);
        face(net.minecraft.world.phys.Vec3.atCenterOf(real.center()));
    }

    @Override
    protected boolean isReal() { return false; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (isRemoved()) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            discard();
            return true;
        }
        if (!(source.getEntity() instanceof Player player)) return false;
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TICKS), this);
        vanish(level);
        return true;
    }

    @Override
    public boolean hearHandBell(ServerLevel level) { return real != null && real.hearHandBell(level); }

    void vanish(ServerLevel level) {
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.WITCH, getX(), getY(0.5), getZ(), 40, 1.5, 0.8, 1.5, 0.1);
        level.playSound(null, getX(), getY(), getZ(), SomniumSounds.of("entity.nightmare_weaver.vanish"), getSoundSource(), 2, 1);
        discard();
    }
}
