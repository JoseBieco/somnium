package dev.somnium.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import dev.somnium.client.TwilightWingsModel;
import dev.somnium.registry.SomniumItems;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** As Asas do Crepúsculo têm forma própria: só o modelo muda, o resto do desenho é o da Elytra. */
@Mixin(WingsLayer.class)
abstract class WingsLayerMixin {
    @Unique
    private final TwilightWingsModel somnium$wings = TwilightWingsModel.create(false), somnium$babyWings = TwilightWingsModel.create(true);

    @ModifyArg(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/EquipmentLayerRenderer;renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I"))
    private Model<?> somnium$model(Model<?> model, @Local(argsOnly = true) HumanoidRenderState state) {
        return !state.chestEquipment.is(SomniumItems.TWILIGHT_WINGS) ? model : state.isBaby ? somnium$babyWings : somnium$wings;
    }
}
