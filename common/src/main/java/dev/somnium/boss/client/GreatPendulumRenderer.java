package dev.somnium.boss.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.somnium.Somnium;
import dev.somnium.boss.watchmaker.GreatPendulum;
import dev.somnium.entity.TowerPendulum;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O pêndulo da rosácea, com o modelo do da Torre, no ângulo que o servidor manda. */
public class GreatPendulumRenderer extends GeoEntityRenderer<GreatPendulum, EntityRenderState> {
    private static final DataTicket<Float> ANGLE = DataTicket.create("somnium_great_swing", Float.class);
    private static final DataTicket<Vec3> AHEAD = DataTicket.create("somnium_great_swing_axis", Vec3.class);

    public GreatPendulumRenderer(EntityRendererProvider.Context context) { super(context, new DefaultedEntityGeoModel<>(Somnium.id("tower_pendulum"))); }

    @Override
    public void addRenderData(GreatPendulum pendulum, @Nullable Void related, EntityRenderState state, float partialTick) {
        state.addGeckolibData(ANGLE, (float) Math.toDegrees(pendulum.angle(partialTick)));
        state.addGeckolibData(AHEAD, Vec3.directionFromRotation(0, pendulum.getYRot()));
    }

    @Override
    public void submit(EntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.rotateDegrees(Axis.of(state.getOrDefaultGeckolibData(AHEAD, new Vec3(0, 0, 1)).toVector3f()), state.getOrDefaultGeckolibData(ANGLE, 0F));
        super.submit(state, pose, collector, camera);
        pose.popPose();
    }

    @Override
    protected AABB getBoundingBoxForCulling(GreatPendulum pendulum, float partialTick) { return pendulum.getBoundingBox().inflate(TowerPendulum.LENGTH + TowerPendulum.BOB); }

    @Override
    public @Nullable RenderType getRenderType(EntityRenderState state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityCutoutCull(texture); }
}
