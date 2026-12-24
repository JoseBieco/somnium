package dev.somnium.entity.client;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/** A cabeça acompanha o olhar: é assim que se vê a criatura em trégua. */
public class TruceRenderer<T extends LivingEntity & GeoAnimatable> extends NightmareRenderer<T> {
    public TruceRenderer(EntityRendererProvider.Context context, EntityType<T> type, float shadow) { super(context, type, shadow); }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots bones) {
        var state = pass.renderState();
        bones.ifPresent("head", bone -> bone.setRotX(bone.getRotX() - state.xRot * Mth.DEG_TO_RAD).setRotY(bone.getRotY() - state.yRot * Mth.DEG_TO_RAD));
    }
}
