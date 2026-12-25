package dev.somnium.entity.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.somnium.entity.TowerPendulum;
import dev.somnium.registry.SomniumEntities;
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

/** Pendurado na posição da entidade, no mesmo ângulo que o servidor usa para empurrar. */
public class TowerPendulumRenderer extends GeoEntityRenderer<TowerPendulum, EntityRenderState> {
    private static final DataTicket<Float> ANGLE = DataTicket.create("somnium_swing", Float.class);
    private static final DataTicket<Vec3> AHEAD = DataTicket.create("somnium_swing_axis", Vec3.class);

    public TowerPendulumRenderer(EntityRendererProvider.Context context) { super(context, SomniumEntities.TOWER_PENDULUM); }

    @Override
    public void addRenderData(TowerPendulum pendulum, @Nullable Void related, EntityRenderState state, float partialTick) {
        state.addGeckolibData(ANGLE, (float) Math.toDegrees(TowerPendulum.angle(pendulum.level().getGameTime() + partialTick)));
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
    protected AABB getBoundingBoxForCulling(TowerPendulum pendulum, float partialTick) { return pendulum.getBoundingBox().inflate(TowerPendulum.LENGTH + TowerPendulum.BOB); }

    @Override
    public @Nullable RenderType getRenderType(EntityRenderState state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityCutoutCull(texture); }
}
