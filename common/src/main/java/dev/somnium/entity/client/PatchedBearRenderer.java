package dev.somnium.entity.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.ItemInHandGeoLayer;
import dev.somnium.entity.PatchedBear;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public class PatchedBearRenderer extends GeoEntityRenderer<PatchedBear, LivingEntityRenderState> {
    private static final DataTicket<Boolean> MENDED = DataTicket.create("somnium_mended", Boolean.class);

    public PatchedBearRenderer(EntityRendererProvider.Context context) {
        super(context, SomniumEntities.PATCHED_BEAR);
        withRenderLayer(renderer -> new ItemInHandGeoLayer<>(context, renderer, "arm_right", "arm_left"));
        shadowRadius = 0.25F;
    }

    @Override
    public @Nullable RenderType getRenderType(LivingEntityRenderState state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityCutoutCull(texture); }

    @Override
    public void addRenderData(PatchedBear bear, @Nullable Void related, LivingEntityRenderState state, float partialTick) { state.addGeckolibData(MENDED, bear.isMended()); }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots bones) {
        var state = pass.renderState();
        boolean mended = state.getOrDefaultGeckolibData(MENDED, false);
        bones.ifPresent("arm_left", bone -> bone.skipRender(!mended));
        bones.ifPresent("stuffing", bone -> bone.skipRender(mended));
        bones.ifPresent("head", bone -> bone.setRotX(bone.getRotX() - state.xRot * Mth.DEG_TO_RAD).setRotY(bone.getRotY() - state.yRot * Mth.DEG_TO_RAD));
    }
}
