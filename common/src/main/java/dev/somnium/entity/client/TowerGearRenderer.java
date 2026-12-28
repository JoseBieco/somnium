package dev.somnium.entity.client;

import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.somnium.Somnium;
import dev.somnium.entity.TowerGear;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** A engrenagem da luta, em outro tamanho e presa pelo meio. */
public class TowerGearRenderer extends GeoEntityRenderer<TowerGear, EntityRenderState> {
    private static final DataTicket<Float> ANGLE = DataTicket.create("somnium_gear_angle", Float.class), SIZE = DataTicket.create("somnium_gear_size", Float.class);
    /** A altura do eixo no modelo. */
    private static final float AXLE = 0.75F;

    public TowerGearRenderer(EntityRendererProvider.Context context) { super(context, new DefaultedEntityGeoModel<>(Somnium.id("rolling_gear"))); }

    @Override
    public void addRenderData(TowerGear gear, @Nullable Void related, EntityRenderState state, float partialTick) {
        state.addGeckolibData(ANGLE, (float) Math.toRadians(gear.angle(partialTick)));
        state.addGeckolibData(SIZE, gear.size());
        state.addGeckolibData(DataTickets.ENTITY_BODY_YAW, gear.getYRot());
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<EntityRenderState> pass, BoneSnapshots bones) { bones.ifPresent("gear", bone -> bone.setRotX(pass.renderState().getOrDefaultGeckolibData(ANGLE, 0F))); }

    @Override
    public void submit(EntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        float size = state.getOrDefaultGeckolibData(SIZE, 1F);
        pose.pushPose();
        pose.scale(size, size, size);
        pose.translate(0, -AXLE, 0);
        super.submit(state, pose, collector, camera);
        pose.popPose();
    }

    @Override
    protected AABB getBoundingBoxForCulling(TowerGear gear, float partialTick) { return gear.getBoundingBox().inflate(gear.size()); }

    @Override
    public @Nullable RenderType getRenderType(EntityRenderState state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityCutoutCull(texture); }
}
