package dev.somnium.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import dev.somnium.entity.WindmillSails;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.AABB;

public class WindmillSailsRenderer extends GeoEntityRenderer<WindmillSails, EntityRenderState> {
    public WindmillSailsRenderer(EntityRendererProvider.Context context) { super(context, SomniumEntities.WINDMILL_SAILS); }

    /** As pás passam muito da caixa da entidade: sem isto sumiriam quando o eixo saísse da tela. */
    @Override
    protected AABB getBoundingBoxForCulling(WindmillSails sails, float partialTick) { return sails.getBoundingBox().inflate(WindmillSails.REACH); }
}
