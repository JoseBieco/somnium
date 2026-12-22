package dev.somnium.mixin;

import java.util.function.BooleanSupplier;

import dev.somnium.time.TimeZones;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "tickNonPassenger", at = @At("HEAD"))
    private void somnium$projectile(Entity entity, CallbackInfo ci) {
        if (entity instanceof Projectile projectile) TimeZones.beforeTick(projectile);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void somnium$timeZones(BooleanSupplier haveTime, CallbackInfo ci) { TimeZones.endTick((ServerLevel) (Object) this); }
}
