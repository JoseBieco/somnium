package dev.somnium.boss.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.somnium.Somnium;
import dev.somnium.boss.bogeyman.GrabbingArm;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A mão, e a manga que vai do punho até a beira da cama. */
public class GrabbingArmRenderer extends GeoEntityRenderer<GrabbingArm, EntityRenderState> {
    private static final float SCALE = 1.6F, SLEEVE = 0.6F, HEIGHT = 0.5F, WRIST = 1.6F * 24 / 16;
    private static final DataTicket<Vec3> ROOT = DataTicket.create("somnium_root", Vec3.class);
    private static final RenderType SLEEVE_TYPE = RenderTypes.entityCutoutCull(Somnium.id("textures/entity/grabbing_sleeve.png"));

    public GrabbingArmRenderer(EntityRendererProvider.Context context) {
        super(context, SomniumEntities.GRABBING_ARM);
        withScale(SCALE);
        withRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            protected RenderType getRenderType(EntityRenderState state) { return RenderTypes.eyes(getTextureResource(state)); }
        });
    }

    @Override
    public void addRenderData(GrabbingArm arm, @Nullable Void related, EntityRenderState state, float partialTick) { state.addGeckolibData(ROOT, arm.root().subtract(arm.getPosition(partialTick))); }

    @Override
    protected AABB getBoundingBoxForCulling(GrabbingArm arm, float partialTick) { return arm.getBoundingBox().inflate(1).minmax(new AABB(arm.root(), arm.root()).inflate(1)); }

    @Override
    public @Nullable RenderType getRenderType(EntityRenderState state, Identifier texture) { return RenderTypes.entityCutoutCull(texture); }

    @Override
    public void submit(EntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, pose, collector, camera);
        Vec3 root = state.getOrDefaultGeckolibData(ROOT, Vec3.ZERO);
        float length = (float) root.horizontalDistance() - WRIST;
        if (length <= 0) return;
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, (float) (Mth.atan2(root.x, root.z) * Mth.RAD_TO_DEG));
        pose.translate(0, HEIGHT, WRIST + length / 2);
        int light = state.lightCoords;
        for (int side = 0; side < 4; side++) {
            collector.submitCustomGeometry(pose, SLEEVE_TYPE, (at, buffer) -> Quads.wall(at, buffer, SLEEVE, length, SLEEVE / 2, light));
            pose.rotateDegrees(Axis.ZP, 90);
        }
        pose.popPose();
    }
}
