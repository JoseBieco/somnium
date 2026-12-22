package dev.somnium.mixin;

import java.util.Comparator;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.somnium.entity.Solidify;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.phys.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Vex.class)
public abstract class VexMixin implements Solidify {
    @Unique private static final int somnium$EXIT_RADIUS = 4;
    @Unique private int somnium$solidTicks;

    @WrapOperation(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/monster/Vex;noPhysics:Z", opcode = Opcodes.PUTFIELD, ordinal = 0))
    private void somnium$collide(Vex self, boolean noPhysics, Operation<Void> set) { set.call(self, noPhysics && !somnium$isSolid()); }

    @Inject(method = "tick", at = @At("TAIL"))
    private void somnium$countDown(CallbackInfo ci) {
        if (somnium$solidTicks > 0) somnium$solidTicks--;
    }

    @Override
    public void somnium$solidify(int ticks) {
        Vex self = (Vex) (Object) this;
        if (!self.level().noCollision(self)) {
            var exit = BlockPos.betweenClosedStream(self.blockPosition().offset(-somnium$EXIT_RADIUS, -somnium$EXIT_RADIUS, -somnium$EXIT_RADIUS), self.blockPosition().offset(somnium$EXIT_RADIUS, somnium$EXIT_RADIUS, somnium$EXIT_RADIUS))
                .map(Vec3::atBottomCenterOf).filter(pos -> pos.distanceToSqr(self.position()) <= somnium$EXIT_RADIUS * somnium$EXIT_RADIUS)
                .sorted(Comparator.comparingDouble(pos -> pos.distanceToSqr(self.position())))
                .filter(pos -> self.level().noCollision(self, self.getDimensions(self.getPose()).makeBoundingBox(pos))).findFirst();
            if (exit.isEmpty()) return;
            self.setPos(exit.get());
            self.setDeltaMovement(Vec3.ZERO);
        }
        somnium$solidTicks = Math.max(somnium$solidTicks, ticks);
    }

    @Override
    public boolean somnium$isSolid() { return somnium$solidTicks > 0; }
}
