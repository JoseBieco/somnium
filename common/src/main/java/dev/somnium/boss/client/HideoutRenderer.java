package dev.somnium.boss.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import dev.somnium.Somnium;
import dev.somnium.boss.bogeyman.Hideout;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** As portas do armário, a colcha da cama ou a tampa do baú. */
public class HideoutRenderer extends GeoEntityRenderer<Hideout, EntityRenderState> {
    private static final DataTicket<Hideout.Kind> KIND = DataTicket.create("somnium_hideout", Hideout.Kind.class);

    public HideoutRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        withRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            protected RenderType getRenderType(EntityRenderState state) { return RenderTypes.eyes(getTextureResource(state)); }
        });
    }

    @Override
    public void addRenderData(Hideout hideout, @Nullable Void related, EntityRenderState state, float partialTick) { state.addGeckolibData(KIND, hideout.kind()); }

    /** A cornija e a colcha passam da caixa da entidade. */
    @Override
    protected AABB getBoundingBoxForCulling(Hideout hideout, float partialTick) { return hideout.getBoundingBox().inflate(2); }

    /** A luz é a do quarto, em frente; dentro do armário é sempre escuro. */
    @Override
    protected int getBlockLightLevel(Hideout hideout, BlockPos pos) { return hideout.level().getBrightness(LightLayer.BLOCK, BlockPos.containing(hideout.mouth())); }

    @Override
    public @Nullable RenderType getRenderType(EntityRenderState state, Identifier texture) { return RenderTypes.entityCutoutCull(texture); }

    private static final class Model extends GeoModel<Hideout> {
        private final GeoModel<Hideout> wardrobe = new DefaultedEntityGeoModel<>(Somnium.id("giant_wardrobe")), bed = new DefaultedEntityGeoModel<>(Somnium.id("giant_bed_skirt")), chest = new DefaultedEntityGeoModel<>(Somnium.id("giant_toy_chest"));

        private GeoModel<Hideout> of(Hideout.Kind kind) {
            return switch (kind) {
                case WARDROBE -> wardrobe;
                case BED -> bed;
                case CHEST -> chest;
            };
        }

        private GeoModel<Hideout> of(GeoRenderState state) { return of(state.getOrDefaultGeckolibData(KIND, Hideout.Kind.WARDROBE)); }

        @Override
        public Identifier getModelResource(GeoRenderState state) { return of(state).getModelResource(state); }

        @Override
        public Identifier getTextureResource(GeoRenderState state) { return of(state).getTextureResource(state); }

        @Override
        public Identifier getAnimationResource(Hideout hideout) { return of(hideout.kind()).getAnimationResource(hideout); }
    }
}
