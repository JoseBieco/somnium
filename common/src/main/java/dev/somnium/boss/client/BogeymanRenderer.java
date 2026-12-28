package dev.somnium.boss.client;

import com.geckolib.constant.dataticket.DataTicket;
import dev.somnium.Somnium;
import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.entity.client.NightmareRenderer;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Os botões brilham sempre; as costuras, só enquanto a luz o queima. */
public class BogeymanRenderer extends NightmareRenderer<Bogeyman> {
    private static final double ARMS = 3;
    private static final DataTicket<Boolean> LIT = DataTicket.create("somnium_lit", Boolean.class);
    private static final Identifier LIT_TEXTURE = Somnium.id("textures/entity/bogeyman_lit.png");

    public BogeymanRenderer(EntityRendererProvider.Context context) { super(context, SomniumEntities.BOGEYMAN, 1); }

    /** Escondido, só aparece quando as portas já se abriram para o bote. */
    @Override
    public boolean shouldRender(Bogeyman boss, Frustum frustum, double x, double y, double z, float partialTick) { return !(boss.isHidden() && boss.isInvisible()) && super.shouldRender(boss, frustum, x, y, z, partialTick); }

    @Override
    public void addRenderData(Bogeyman boss, @Nullable Void related, LivingEntityRenderState state, float partialTick) { state.addGeckolibData(LIT, boss.act() == Bogeyman.Act.BURN); }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) { return state.getOrDefaultGeckolibData(LIT, false) ? LIT_TEXTURE : super.getTextureLocation(state); }

    @Override
    protected AABB getBoundingBoxForCulling(Bogeyman boss, float partialTick) { return boss.getBoundingBox().inflate(ARMS); }
}
