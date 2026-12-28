package dev.somnium.fabric.mixin;

import dev.somnium.entity.OwlPerch;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class OwlPlayerMixin implements OwlPerch {
    @Unique
    private static final EntityDataAccessor<Byte> SOMNIUM$OWLS = SynchedEntityData.defineId(Player.class, EntityDataSerializers.BYTE);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void somnium$defineOwls(SynchedEntityData.Builder builder, CallbackInfo ci) { builder.define(SOMNIUM$OWLS, (byte) 0); }

    @Override
    public int somnium$owls() { return ((Player) (Object) this).getEntityData().get(SOMNIUM$OWLS); }

    @Override
    public void somnium$perch(int side, boolean owl) { ((Player) (Object) this).getEntityData().set(SOMNIUM$OWLS, (byte) (owl ? somnium$owls() | side : somnium$owls() & ~side)); }
}
