package dev.somnium.mixin;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerPlayer;
import dev.somnium.journal.JournalWatch;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Unique;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.EntityDataAccessor;
import dev.somnium.entity.OwlPerch;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Player.class)
abstract class PlayerMixin implements OwlPerch {
    @Unique
    private static final EntityDataAccessor<Byte> SOMNIUM$OWLS = SynchedEntityData.defineId(Player.class, EntityDataSerializers.BYTE);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void somnium$defineOwls(SynchedEntityData.Builder builder, CallbackInfo ci) { builder.define(SOMNIUM$OWLS, (byte) 0); }

    @Override
    public int somnium$owls() { return ((Player) (Object) this).getEntityData().get(SOMNIUM$OWLS); }

    @Override
    public void somnium$perch(int side, boolean owl) { ((Player) (Object) this).getEntityData().set(SOMNIUM$OWLS, (byte) (owl ? somnium$owls() | side : somnium$owls() & ~side)); }

    @Inject(method = "interactOn", at = @At("HEAD"))
    private void somnium$journalTouch(Entity entity, InteractionHand hand, Vec3 at, CallbackInfoReturnable<InteractionResult> cir) {
        if ((Object) this instanceof ServerPlayer player) JournalWatch.onTouch(player, entity);
    }

    /** A lança não pergunta o bônus do item, como os outros golpes do jogador perguntam. */
    @ModifyArg(method = "stabAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z"), index = 1)
    private float somnium$spearBonus(DamageSource source, float damage, @Local(argsOnly = true) EquipmentSlot slot, @Local(argsOnly = true) Entity victim) {
        return damage + ((LivingEntity) (Object) this).getItemBySlot(slot).getItem().getAttackDamageBonus(victim, damage, source);
    }
}
