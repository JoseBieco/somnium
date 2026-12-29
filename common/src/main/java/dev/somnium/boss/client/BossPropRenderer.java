package dev.somnium.boss.client;

import com.geckolib.constant.DataTickets;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import dev.somnium.Somnium;
import dev.somnium.boss.BossProp;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** As peças das lutas. O GeckoLib só suaviza o giro de quem é vivo; aqui ele é suave sempre. */
public class BossPropRenderer<T extends BossProp<?>> extends GeoEntityRenderer<T, EntityRenderState> {
    private final double reach;

    public BossPropRenderer(EntityRendererProvider.Context context, String model) { this(context, model, 0); }

    /** @param reach quanto o modelo passa da caixa da entidade */
    public BossPropRenderer(EntityRendererProvider.Context context, String model, double reach) {
        super(context, new DefaultedEntityGeoModel<>(Somnium.id(model)));
        this.reach = reach;
    }

    @Override
    protected AABB getBoundingBoxForCulling(T prop, float partialTick) { return prop.getBoundingBox().inflate(reach); }

    @Override
    public void addRenderData(T prop, @Nullable Void related, EntityRenderState state, float partialTick) { state.addGeckolibData(DataTickets.ENTITY_BODY_YAW, Mth.rotLerp(partialTick, prop.yRotO, prop.getYRot())); }

    @Override
    public @Nullable RenderType getRenderType(EntityRenderState state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityCutoutCull(texture); }
}
