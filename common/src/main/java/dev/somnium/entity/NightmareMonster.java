package dev.somnium.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** O que os monstros do Pesadelo têm em comum: animação de morte própria e o cache do GeckoLib. */
public abstract class NightmareMonster extends Monster implements GeoEntity {
    private static final int TRANSITION = 4;
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);

    protected NightmareMonster(EntityType<? extends NightmareMonster> type, Level level) {
        super(type, level);
    }

    /** Controlador principal: a animação pedida enquanto vivo, a de morte depois. */
    protected <T extends NightmareMonster> AnimationController<T> movement(java.util.function.Function<T, RawAnimation> alive) {
        return new AnimationController<T>("move", TRANSITION, test -> {
            test.controller().setAnimationSpeed(animationSpeed());
            test.controller().setTransitionTicks(animationSpeed() == 0 ? 0 : TRANSITION); // parada no tempo, a transição nunca acabaria
            return test.setAndContinue(isDeadOrDying() ? DEATH : alive.apply(test.animatable()));
        });
    }

    protected double animationSpeed() { return 1; }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }
}
