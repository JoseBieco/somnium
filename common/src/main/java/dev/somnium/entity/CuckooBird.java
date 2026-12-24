package dev.somnium.entity;

import java.util.HashSet;
import java.util.Set;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O pássaro do Cuco: a casa o move, e o dano que ele leva é dela. */
public class CuckooBird extends Entity implements GeoEntity {
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private final Set<Player> struck = new HashSet<>();
    private @Nullable Cuckoo house;

    public CuckooBird(EntityType<? extends CuckooBird> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    void release(Cuckoo house, Vec3 door) {
        this.house = house;
        snapTo(door.x, door.y - getBbHeight() / 2, door.z, house.getYRot(), 0);
    }

    /** Fere uma vez cada jogador que estiver entre o ponto de antes e este. */
    void flyTo(Vec3 center) {
        var path = getBoundingBox();
        setPos(center.x, center.y - getBbHeight() / 2, center.z);
        path = path.minmax(getBoundingBox());
        for (Player player : level().getEntitiesOfClass(Player.class, path, house::isPrey)) if (struck.add(player)) house.doHurtTarget((ServerLevel) level(), player);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (house == null || house.isRemoved() || !house.isAlive())) discard();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return house != null && house.isAlive() && house.hurtServer(level, source, damage); }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean isIgnoringBlockTriggers() { return true; }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) { return false; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<CuckooBird>("fly", 0, test -> test.setAndContinue(FLY)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }
}
