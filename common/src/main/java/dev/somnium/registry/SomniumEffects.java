package dev.somnium.registry;

import dev.somnium.Somnium;
import dev.somnium.platform.Registrar;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public final class SomniumEffects {
    /** Só age contra o Bicho-Papão; a conta está em {@link dev.somnium.boss.bogeyman.BogeymanRules}. */
    public static Holder<MobEffect> COURAGE;

    /** Não faz nada: leva até a tela quantos Toques do Despertador a pessoa já ouviu. */
    public static Holder<MobEffect> WAKING;

    /** Não faz nada: cala o ambiente e devolve os passos em quem está na Clareira falsa. */
    public static Holder<MobEffect> HUSH;

    private SomniumEffects() {}

    public static void register(Registrar registrar) {
        var courage = registrar.register(BuiltInRegistries.MOB_EFFECT, Somnium.id("courage"), () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xFFC24D) {});
        COURAGE = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(courage);
        var waking = registrar.register(BuiltInRegistries.MOB_EFFECT, Somnium.id("waking"), () -> new MobEffect(MobEffectCategory.NEUTRAL, 0xFFC9B8) {});
        WAKING = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(waking);
        var hush = registrar.register(BuiltInRegistries.MOB_EFFECT, Somnium.id("hush"), () -> new MobEffect(MobEffectCategory.NEUTRAL, 0xB9B4C4) {});
        HUSH = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(hush);
    }
}
