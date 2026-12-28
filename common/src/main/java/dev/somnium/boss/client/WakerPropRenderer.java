package dev.somnium.boss.client;

import com.geckolib.constant.DataTickets;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import dev.somnium.Somnium;
import dev.somnium.boss.waker.WakerProp;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/** As peças da luta com o Despertador. O GeckoLib só suaviza o giro de quem é vivo; aqui ele é suave sempre. */
public class WakerPropRenderer<T extends WakerProp> extends GeoEntityRenderer<T, EntityRenderState> {
    public WakerPropRenderer(EntityRendererProvider.Context context, String model) { super(context, new DefaultedEntityGeoModel<>(Somnium.id(model))); }

    @Override
    public void addRenderData(T prop, @Nullable Void related, EntityRenderState state, float partialTick) { state.addGeckolibData(DataTickets.ENTITY_BODY_YAW, Mth.rotLerp(partialTick, prop.yRotO, prop.getYRot())); }

    @Override
    public @Nullable RenderType getRenderType(EntityRenderState state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityCutoutCull(texture); }
}
