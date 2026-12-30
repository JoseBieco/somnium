package dev.somnium.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.somnium.enchantment.SomniumEnchantments;
import dev.somnium.boss.watchmaker.Echo;
import dev.somnium.item.EchoWatch;
import dev.somnium.item.OreGear;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.travel.Rewind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /** A Névoa não tem colisão, então a visão do jogo passa por ela. Para mob hostil, não pode passar. */
    @ModifyReturnValue(method = "hasLineOfSight(Lnet/minecraft/world/entity/Entity;)Z", at = @At("RETURN"))
    private boolean somnium$mist(boolean sees, Entity target) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!sees || !(self instanceof Enemy)) return sees;
        return BlockGetter.traverseBlocks(self.getEyePosition(), target.getEyePosition(), self.level(),
            (level, pos) -> level.getBlockState(pos).is(SomniumBlocks.SOLID_MIST) ? Boolean.FALSE : null, level -> Boolean.TRUE);
    }

    @Unique private static final String SOMNIUM$ADD_EFFECT = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z";

    @Inject(method = SOMNIUM$ADD_EFFECT, at = @At("HEAD"), cancellable = true)
    private void somnium$helmet(MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> result) {
        if (WakefulnessItems.isImmune((LivingEntity) (Object) this, effect)) result.setReturnValue(false);
    }

    @ModifyVariable(method = SOMNIUM$ADD_EFFECT, at = @At("HEAD"), argsOnly = true)
    private MobEffectInstance somnium$shorterEffect(MobEffectInstance effect) {
        LivingEntity self = (LivingEntity) (Object) this;
        return SomniumEnchantments.shorten(self, WakefulnessItems.shorten(self, effect));
    }

    @ModifyVariable(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), argsOnly = true)
    private float somnium$armor(float damage, DamageSource source) {
        LivingEntity self = (LivingEntity) (Object) this;
        // Qualquer golpe acorda quem o Saco de Areia adormeceu; o de alguém dói o dobro.
        if (self instanceof Mob && self.removeEffect(SomniumEffects.NAP) && source.getEntity() != null) damage *= 2;
        return OreGear.protect(self, source, WakefulnessItems.protect(self, source, damage));
    }

    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void somnium$recordBlow(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> hurt) { if (hurt.getReturnValue()) EchoWatch.onHurt((LivingEntity) (Object) this, source, damage); }

    /** O golpe final. Aqui, e não em {@code die}, que os chefes trocam por inteiro. */
    @Inject(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;die(Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void somnium$dejaVu(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> hurt) { if (source.getDirectEntity() instanceof Echo echo) echo.onKill((LivingEntity) (Object) this); }

    /** Para o cliente, o Eco é um Manequim comum, e engoliria os golpes de quem luta ao lado dele. Estas três marcas juntas só ele tem. */
    @ModifyReturnValue(method = {"isPickable", "isPushable"}, at = @At("RETURN"))
    private boolean somnium$echo(boolean solid) { return solid && !((Object) this instanceof Mannequin echo && echo.isNoGravity() && echo.isSilent() && echo.isCurrentlyGlowing()); }

    /** Adormecido pelo Saco de Areia. O cochilo dos jogadores tem regra própria. */
    @ModifyReturnValue(method = "isImmobile", at = @At("RETURN"))
    private boolean somnium$asleep(boolean immobile) { return immobile || (Object) this instanceof Mob mob && mob.hasEffect(SomniumEffects.NAP); }

    /** Antes do Totem, que assim continua na mão. */
    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
    private void somnium$rewind(DamageSource killingDamage, CallbackInfoReturnable<Boolean> result) {
        if ((Object) this instanceof ServerPlayer player && !killingDamage.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && Rewind.rescue(player)) result.setReturnValue(true);
    }
}
