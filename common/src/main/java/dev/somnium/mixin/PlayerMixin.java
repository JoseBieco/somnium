package dev.somnium.mixin;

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
abstract class PlayerMixin {
    /** A lança não pergunta o bônus do item, como os outros golpes do jogador perguntam. */
    @ModifyArg(method = "stabAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z"), index = 1)
    private float somnium$spearBonus(DamageSource source, float damage, @Local(argsOnly = true) EquipmentSlot slot, @Local(argsOnly = true) Entity victim) {
        return damage + ((LivingEntity) (Object) this).getItemBySlot(slot).getItem().getAttackDamageBonus(victim, damage, source);
    }
}
