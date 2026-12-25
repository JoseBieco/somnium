package dev.somnium.boss.client;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.somnium.boss.waker.ClockHand;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Os dois ponteiros são um modelo só: cada entidade mostra o seu. */
public class ClockHandRenderer extends WakerPropRenderer<ClockHand> {
    private static final DataTicket<Boolean> LONG = DataTicket.create("somnium_long_hand", Boolean.class);

    public ClockHandRenderer(EntityRendererProvider.Context context) { super(context, "clock_hand"); }

    @Override
    public void addRenderData(ClockHand hand, @Nullable Void related, EntityRenderState state, float partialTick) {
        super.addRenderData(hand, related, state, partialTick);
        state.addGeckolibData(LONG, hand.isLong());
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<EntityRenderState> pass, BoneSnapshots bones) {
        boolean isLong = pass.renderState().getOrDefaultGeckolibData(LONG, false);
        bones.ifPresent("long", bone -> bone.skipRender(!isLong));
        bones.ifPresent("short", bone -> bone.skipRender(isLong));
    }

    @Override
    protected AABB getBoundingBoxForCulling(ClockHand hand, float partialTick) { return hand.getBoundingBox().inflate(ClockHand.LONG); }
}
