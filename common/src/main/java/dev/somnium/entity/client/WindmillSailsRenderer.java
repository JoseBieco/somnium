package dev.somnium.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import dev.somnium.entity.WindmillSails;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

public class WindmillSailsRenderer extends GeoEntityRenderer<WindmillSails, EntityRenderState> {
    public WindmillSailsRenderer(EntityRendererProvider.Context context) { super(context, SomniumEntities.WINDMILL_SAILS); }

    /** As pás passam muito da caixa da entidade: sem isto sumiriam quando o eixo saísse da tela. */
    @Override
    protected AABB getBoundingBoxForCulling(WindmillSails sails, float partialTick) { return sails.getBoundingBox().inflate(WindmillSails.REACH); }

    /** Só a face virada para a câmera: nas peças sem espessura, frente e verso ficam no mesmo plano e riscariam a textura. */
    @Override
    public @Nullable RenderType getRenderType(EntityRenderState state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityCutoutCull(texture); }
}
