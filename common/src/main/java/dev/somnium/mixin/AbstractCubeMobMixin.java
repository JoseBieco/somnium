package dev.somnium.mixin;

import dev.somnium.registry.SomniumEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractCubeMob.class)
public abstract class AbstractCubeMobMixin {
    /** O dano do slime é de contato, não de IA: dormindo pelo Saco de Areia, ele não fere. */
    @Inject(method = "dealDamage", at = @At("HEAD"), cancellable = true)
    private void somnium$asleep(LivingEntity target, CallbackInfo info) {
        if (((LivingEntity) (Object) this).hasEffect(SomniumEffects.NAP)) info.cancel();
    }
}
