package dev.somnium.enchantment;

import dev.somnium.Somnium;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** O que os encantamentos fazem além dos dados em {@code data/somnium_insomnia_plane/enchantment}. */
public final class SomniumEnchantments {
    public static final ResourceKey<Enchantment> LUCIDITY = key("lucidity"), CLOUD_STEP = key("cloud_step"), AWAKENING = key("awakening"), TEMPORAL_ANCHOR = key("temporal_anchor");

    private static final float LUCIDITY_CUT = 0.25F;
    private static final double ANCHOR_IGNORES = 0.33;
    private static final int ANCHOR_MAX = 3;

    private SomniumEnchantments() {}

    private static ResourceKey<Enchantment> key(String name) { return ResourceKey.create(Registries.ENCHANTMENT, Somnium.id(name)); }

    public static int level(LivingEntity entity, EquipmentSlot slot, ResourceKey<Enchantment> key) {
        return level(entity.registryAccess(), entity.getItemBySlot(slot), key);
    }

    public static int level(RegistryAccess registries, ItemStack stack, ResourceKey<Enchantment> key) {
        if (!stack.isEnchanted()) return 0;
        return registries.lookupOrThrow(Registries.ENCHANTMENT).get(key).map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack)).orElse(0);
    }

    /** Lucidez encurta Náusea, Lentidão e Escuridão. */
    public static MobEffectInstance shorten(LivingEntity entity, MobEffectInstance effect) {
        if (!effect.is(MobEffects.NAUSEA) && !effect.is(MobEffects.SLOWNESS) && !effect.is(MobEffects.DARKNESS)) return effect;
        int level = level(entity, EquipmentSlot.HEAD, LUCIDITY);
        return level == 0 ? effect : effect.withScaledDuration(Math.max(0, 1 - LUCIDITY_CUT * level));
    }

    /** O fator de tempo que sobra para quem usa a Âncora. No nível máximo, nenhum. */
    public static double anchored(LivingEntity entity, double factor) {
        int level = level(entity, EquipmentSlot.LEGS, TEMPORAL_ANCHOR);
        if (level == 0) return factor;
        return level >= ANCHOR_MAX ? 1 : 1 + (factor - 1) * (1 - ANCHOR_IGNORES * level);
    }
}
