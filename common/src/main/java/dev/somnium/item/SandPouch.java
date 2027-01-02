package dev.somnium.item;

import dev.somnium.registry.SomniumEffects;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** O Saco de Areia: põe um monstro para dormir até apanhar. O golpe que o acorda dói o dobro, em {@link dev.somnium.mixin.LivingEntityMixin}. */
public class SandPouch extends Item {
    public static final int USES = 64, COOLDOWN_TICKS = 600, SLEEP_TICKS = 200;
    private static final double REACH = 8;

    public SandPouch(Properties properties) { super(properties); }

    /** O creeper aceso com isqueiro não tem como apagar, então não dorme. */
    private static boolean canSleep(Entity target) {
        return target instanceof Mob mob && mob instanceof Enemy && mob.isAlive() && !mob.is(DreamHourglass.BOSSES) && !(mob instanceof Creeper creeper && creeper.isIgnited());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (!(ProjectileUtil.getHitResultOnViewVector(player, SandPouch::canSleep, REACH) instanceof EntityHitResult hit && hit.getEntity() instanceof Mob mob)) {
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.sand_pouch.nothing"));
            return InteractionResult.FAIL;
        }
        mob.addEffect(new MobEffectInstance(SomniumEffects.NAP, SLEEP_TICKS), player);
        if (mob instanceof Creeper creeper) creeper.setSwellDir(-1); // o pavio não é IA: dormindo, ele explodiria assim mesmo
        ItemStack pouch = player.getItemInHand(hand);
        player.getCooldowns().addCooldown(pouch, COOLDOWN_TICKS);
        pouch.hurtAndBreak(1, player, hand);
        Vec3 from = player.getEyePosition().subtract(0, 0.3, 0), way = mob.getEyePosition().subtract(from);
        for (double at = 0.15; at <= 1; at += 0.1) {
            Vec3 spot = from.add(way.scale(at));
            server.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), spot.x, spot.y, spot.z, 5, at * 0.3, at * 0.3, at * 0.3, 0);
        }
        level.playSound(null, player.blockPosition(), SomniumSounds.of("entity.sandman.throw"), player.getSoundSource(), 0.8F, 1.2F);
        return InteractionResult.SUCCESS_SERVER;
    }
}
