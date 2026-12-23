package dev.somnium.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.somnium.item.TwilightWings;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class LivingEntityFlightMixin {
    /** Só o deslocamento muda: cortar a velocidade guardada seria desfeito na conta do tick seguinte. */
    @ModifyExpressionValue(method = "travelFallFlying", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDeltaMovement()Lnet/minecraft/world/phys/Vec3;", ordinal = 1))
    private Vec3 somnium$slowDescent(Vec3 movement) {
        return movement.y < 0 && (Object) this instanceof LocalPlayer player && player.isShiftKeyDown() && TwilightWings.isWorn(player) ? movement.multiply(1, TwilightWings.SLOW_DESCENT, 1) : movement;
    }
}
