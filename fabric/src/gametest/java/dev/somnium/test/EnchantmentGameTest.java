package dev.somnium.test;

import java.util.List;

import dev.somnium.enchantment.SomniumEnchantments;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.time.TimeZone;
import dev.somnium.time.TimeZones;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

public class EnchantmentGameTest {
    private static Holder<Enchantment> holder(GameTestHelper helper, ResourceKey<Enchantment> key) { return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key); }

    private static ItemStack enchanted(GameTestHelper helper, Item item, ResourceKey<Enchantment> key, int level) {
        var stack = new ItemStack(item);
        stack.enchant(holder(helper, key), level);
        return stack;
    }

    @GameTest
    public void despertar(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var phantom = EntityTypes.PHANTOM.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        var pig = EntityTypes.PIG.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        var sword = enchanted(helper, Items.IRON_SWORD, SomniumEnchantments.AWAKENING, 5);
        var bow = enchanted(helper, Items.BOW, SomniumEnchantments.AWAKENING, 5);
        var melee = player.damageSources().playerAttack(player);
        var shot = player.damageSources().arrow(new Arrow(EntityTypes.ARROW, level), player);
        float[] got = {EnchantmentHelper.modifyDamage(level, sword, phantom, melee, 0), EnchantmentHelper.modifyDamage(level, bow, phantom, shot, 0), EnchantmentHelper.modifyDamage(level, sword, pig, melee, 0), EnchantmentHelper.modifyDamage(level, bow, pig, shot, 0)};
        TestPlayers.leave(player);
        helper.assertTrue(java.util.Arrays.equals(got, new float[] {12.5F, 7.5F, 0, 0}), java.util.Arrays.toString(got));
        helper.assertTrue(sword.getItem() != null && holder(helper, SomniumEnchantments.AWAKENING).value().canEnchant(new ItemStack(WakefulnessItems.SWORD)) && !holder(helper, SomniumEnchantments.AWAKENING).value().canEnchant(new ItemStack(Items.IRON_AXE)), "itens aceitos");
        helper.succeed();
    }

    @GameTest
    public void exclusoes(GameTestHelper helper) {
        var ours = holder(helper, SomniumEnchantments.AWAKENING);
        for (var key : List.of(Enchantments.SHARPNESS, Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS, Enchantments.POWER))
            helper.assertTrue(!Enchantment.areCompatible(ours, holder(helper, key)) && !Enchantment.areCompatible(holder(helper, key), ours), "combina com " + key);
        helper.assertTrue(Enchantment.areCompatible(ours, holder(helper, Enchantments.LOOTING)), "não combina com Saque");
        helper.succeed();
    }

    @GameTest
    public void lucidez(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        for (int level = 1; level <= 2; level++) {
            player.setItemSlot(EquipmentSlot.HEAD, enchanted(helper, Items.IRON_HELMET, SomniumEnchantments.LUCIDITY, level));
            for (var effect : List.of(MobEffects.SLOWNESS, MobEffects.NAUSEA, MobEffects.DARKNESS)) {
                player.removeAllEffects();
                player.addEffect(new MobEffectInstance(effect, 100));
                helper.assertTrue(player.getEffect(effect).getDuration() == 100 - 25 * level, effect + " no nível " + level + ": " + player.getEffect(effect));
            }
        }
        player.removeAllEffects();
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(WakefulnessItems.LEGGINGS));
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100));
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
        helper.assertTrue(player.getEffect(MobEffects.SLOWNESS).getDuration() == 25 && player.getEffect(MobEffects.POISON).getDuration() == 100, "com as Calças: " + player.getActiveEffects());
        TestPlayers.leave(player);
        helper.succeed();
    }

    private static double factor(GameTestHelper helper, LivingEntity entity, double zone) {
        TimeZones.apply(helper.getLevel(), entity.position(), new TimeZone(1, zone, 1, e -> e == entity));
        TimeZones.endTick(helper.getLevel());
        return TimeZones.factorOf(entity);
    }

    @GameTest
    public void ancora(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        double[] slow = {0.732, 0.864, 1}, fast = {1.201, 1.102, 1};
        helper.assertTrue(Math.abs(factor(helper, player, 0.6) - 0.6) < 1e-9, "sem Âncora");
        for (int level = 1; level <= 3; level++) {
            player.setItemSlot(EquipmentSlot.LEGS, enchanted(helper, Items.IRON_LEGGINGS, SomniumEnchantments.TEMPORAL_ANCHOR, level));
            player.doTick();
            double resistance = player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), a = factor(helper, player, 0.6), b = factor(helper, player, 1.3);
            helper.assertTrue(Math.abs(resistance - 0.2 * level) < 1e-6 && Math.abs(a - slow[level - 1]) < 1e-9 && Math.abs(b - fast[level - 1]) < 1e-9, "nível " + level + ": empurrão " + resistance + ", lento " + a + ", rápido " + b);
        }
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void soTesouro(GameTestHelper helper) {
        for (var key : List.of(SomniumEnchantments.LUCIDITY, SomniumEnchantments.CLOUD_STEP, SomniumEnchantments.AWAKENING, SomniumEnchantments.TEMPORAL_ANCHOR)) {
            var holder = holder(helper, key);
            helper.assertTrue(holder.is(EnchantmentTags.TREASURE) && holder.is(EnchantmentTags.TOOLTIP_ORDER), key + " fora de tesouro");
            for (var tag : List.of(EnchantmentTags.IN_ENCHANTING_TABLE, EnchantmentTags.TRADEABLE, EnchantmentTags.ON_RANDOM_LOOT, EnchantmentTags.ON_MOB_SPAWN_EQUIPMENT, EnchantmentTags.ON_TRADED_EQUIPMENT)) helper.assertFalse(holder.is(tag), key + " em " + tag);
        }
        helper.succeed();
    }
}
