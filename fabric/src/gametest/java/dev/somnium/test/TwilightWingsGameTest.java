package dev.somnium.test;

import java.util.List;

import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

public class TwilightWingsGameTest {
    @GameTest
    public void ferrariaEConserto(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var unbreaking = enchantments.getOrThrow(Enchantments.UNBREAKING);
        var elytra = new ItemStack(Items.ELYTRA);
        elytra.enchant(unbreaking, 3);
        elytra.setDamageValue(100);
        var menu = new SmithingMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), player.blockPosition()));
        menu.getSlot(0).set(new ItemStack(SomniumItems.WEAVER_SPINDLE));
        menu.getSlot(1).set(elytra);
        menu.getSlot(2).set(new ItemStack(SomniumItems.STELLAR_MEMBRANE));
        var wings = menu.getSlot(3).getItem().copy();
        player.setItemSlot(EquipmentSlot.CHEST, wings);
        boolean worn = dev.somnium.item.TwilightWings.canLaunch(player);
        TestPlayers.leave(player);
        helper.assertTrue(wings.is(SomniumItems.TWILIGHT_WINGS) && wings.getDamageValue() == 100 && wings.getMaxDamage() == 432 && wings.getEnchantments().getLevel(unbreaking) == 3 && worn, "ferraria: " + wings);
        helper.assertTrue(wings.isValidRepairItem(new ItemStack(SomniumItems.STELLAR_MEMBRANE)) && !wings.isValidRepairItem(new ItemStack(Items.PHANTOM_MEMBRANE)), "conserto");
        for (var key : List.of(Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.BINDING_CURSE)) helper.assertTrue(enchantments.getOrThrow(key).value().canEnchant(new ItemStack(SomniumItems.TWILIGHT_WINGS)), "recusa " + key);
        helper.succeed();
    }

    @GameTest
    public void receitaDoRelogio(GameTestHelper helper) {
        Item e = SomniumItems.SPECTRAL_GEAR, c = SomniumItems.WAKEFULNESS_CRYSTAL;
        WoodGameTest.craft(helper, 3, 3, List.of(e, Items.CLOCK, e, c, SomniumItems.WEAVER_SPINDLE, c, e, Items.AIR, e).stream().map(ItemStack::new).toList(), SomniumItems.ASTRAL_CLOCK, 1);
        helper.succeed();
    }
}
