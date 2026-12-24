package dev.somnium.entity.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.somnium.entity.MistRam;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

public class MistRamRenderer extends GeoEntityRenderer<MistRam, LivingEntityRenderState> {
    private static final DataTicket<Boolean> SHEARED = DataTicket.create("somnium_sheared", Boolean.class), BLINKING = DataTicket.create("somnium_blinking", Boolean.class);

    public MistRamRenderer(EntityRendererProvider.Context context) {
        super(context, SomniumEntities.MIST_RAM);
        withRenderLayer(GlowLayer::new);
        shadowRadius = 0.6F;
    }

    @Override
    public void addRenderData(MistRam ram, Void unused, LivingEntityRenderState state, float partialTick) {
        state.addGeckolibData(SHEARED, ram.isSheared());
        state.addGeckolibData(BLINKING, ram.isBlinking());
    }

    /** O filhote usa o mesmo modelo, menor. */
    @Override
    public void scaleModelForRender(RenderPassInfo<LivingEntityRenderState> pass, float width, float height) {
        float age = pass.renderState().ageScale;
        super.scaleModelForRender(pass, width * age, height * age);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots bones) {
        var state = pass.renderState();
        bones.ifPresent("wool", bone -> bone.skipRender(state.getOrDefaultGeckolibData(SHEARED, false)));
        bones.ifPresent("lids", bone -> bone.skipRender(!state.getOrDefaultGeckolibData(BLINKING, false)));
        bones.ifPresent("head", bone -> bone.setRotX(bone.getRotX() - state.xRot * Mth.DEG_TO_RAD).setRotY(bone.getRotY() - state.yRot * Mth.DEG_TO_RAD));
    }
}
