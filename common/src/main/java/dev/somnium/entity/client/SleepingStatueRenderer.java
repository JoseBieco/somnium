package dev.somnium.entity.client;

import java.util.Locale;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.somnium.Somnium;
import dev.somnium.entity.SleepingStatue;
import dev.somnium.entity.SleepingStatue.Who;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** O modelo de cada chefe, menor e em pedra. O Duplo não tem um: o dele foi feito para cá. */
public class SleepingStatueRenderer extends GeoEntityRenderer<SleepingStatue, EntityRenderState> {
    private static final DataTicket<Who> WHO = DataTicket.create("somnium_statue", Who.class);
    private static final float SMALL = 0.36F, OWN = 0.95F;

    public SleepingStatueRenderer(EntityRendererProvider.Context context) {
        super(context, new Stone());
    }

    /** O do Duplo já foi feito pequeno. */
    @Override
    public void scaleModelForRender(RenderPassInfo<EntityRenderState> pass, float width, float height) {
        float scale = pass.renderState().getOrDefaultGeckolibData(WHO, Who.DOUBLE) == Who.DOUBLE ? OWN : SMALL;
        super.scaleModelForRender(pass, width * scale, height * scale);
    }

    private static final class Stone extends GeoModel<SleepingStatue> {
        private static final Identifier POSES = Somnium.id("entity/sleeping_statue");

        private static Who who(GeoRenderState state) { return state.getOrDefaultGeckolibData(WHO, Who.DOUBLE); }

        @Override
        public Identifier getModelResource(GeoRenderState state) {
            Who who = who(state);
            return Somnium.id("entity/" + (who == Who.DOUBLE ? "statue_double" : who == Who.WATCHMAKER ? "blind_watchmaker" : name(who)));
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) { return Somnium.id("textures/entity/statue/" + name(who(state)) + ".png"); }

        @Override
        public Identifier getAnimationResource(SleepingStatue statue) { return POSES; }
    }

    private static String name(Who who) { return who.name().toLowerCase(Locale.ROOT); }

    @Override
    public void addRenderData(SleepingStatue statue, @Nullable Void related, EntityRenderState state, float partialTick) { state.addGeckolibData(WHO, statue.who()); }

    @Override
    protected AABB getBoundingBoxForCulling(SleepingStatue statue, float partialTick) { return statue.getBoundingBox().inflate(2); }
}
