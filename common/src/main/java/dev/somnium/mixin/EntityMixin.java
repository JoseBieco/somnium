package dev.somnium.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.somnium.time.TimeZones;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true)
    private Vec3 somnium$timeZone(Vec3 step, MoverType type) { return type == MoverType.SELF ? TimeZones.scale((Entity) (Object) this, step) : step; }

    @WrapMethod(method = "saveWithoutId")
    private void somnium$saveOriginalFlight(ValueOutput output, Operation<Void> original) { TimeZones.saveOriginal((Entity) (Object) this, () -> original.call(output)); }
}
