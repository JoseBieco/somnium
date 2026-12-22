package dev.somnium.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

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
}
