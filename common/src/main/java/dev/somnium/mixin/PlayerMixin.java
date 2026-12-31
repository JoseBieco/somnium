package dev.somnium.mixin;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerPlayer;
import dev.somnium.boss.sandman.SandHubBlockEntity;
import dev.somnium.journal.JournalWatch;
import dev.somnium.registry.SomniumEffects;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Player.class)
abstract class PlayerMixin {
    @Inject(method = "interactOn", at = @At("HEAD"))
    private void somnium$journalTouch(Entity entity, InteractionHand hand, Vec3 at, CallbackInfoReturnable<InteractionResult> cir) {
        if (!((Object) this instanceof ServerPlayer player)) return;
        JournalWatch.onTouch(player, entity);
        if (entity instanceof ServerPlayer sleeper) SandHubBlockEntity.rouse(player.level(), player, sleeper);
    }

    /** Quem cochila fica deitado: o jogo refaz a pose a cada tick. */
    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void somnium$nap(CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (!self.hasEffect(SomniumEffects.NAP)) return;
        self.setPose(Pose.SWIMMING); // deitado, mas com corpo para o amigo tocar: dormindo, a caixa tem um palmo
        ci.cancel();
    }

    /** A lança não pergunta o bônus do item, como os outros golpes do jogador perguntam. */
    @ModifyArg(method = "stabAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z"), index = 1)
    private float somnium$spearBonus(DamageSource source, float damage, @Local(argsOnly = true) EquipmentSlot slot, @Local(argsOnly = true) Entity victim) {
        return damage + ((LivingEntity) (Object) this).getItemBySlot(slot).getItem().getAttackDamageBonus(victim, damage, source);
    }
}
