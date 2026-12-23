package dev.somnium.test;

import dev.somnium.item.WakefulnessItems;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class RitualHintGameTest {
    @GameTest
    public void avisa(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        player.getStats().setValue(player, Stats.CUSTOM.get(Stats.TIME_SINCE_REST), 71_990);
        for (int i = 0; i < 40; i++) player.doTick();
        long hints = ((TestPlayers.Listener) player).heard.stream().filter(message -> message.toString().contains("somnium.ritual.hint")).count();
        TestPlayers.leave(player);
        helper.assertTrue(hints == 1, "avisos: " + hints);
        helper.succeed();
    }

    @GameTest
    public void descricoes(GameTestHelper helper) {
        for (Item item : new Item[] {SomniumItems.RETURN_PENDULUM, SomniumItems.DREAM_HOURGLASS, SomniumItems.SPECTRAL_HAND_BELL, SomniumItems.CLOUD_MANTLE, SomniumItems.TWILIGHT_WINGS, SomniumItems.ASTRAL_CLOCK,
                WakefulnessItems.SWORD, WakefulnessItems.PICKAXE, WakefulnessItems.HELMET, WakefulnessItems.CHESTPLATE, WakefulnessItems.LEGGINGS, WakefulnessItems.BOOTS, SomniumBlocks.DREAM_CATCHER.asItem()}) {
            var lore = new ItemStack(item).get(DataComponents.LORE);
            helper.assertTrue(!lore.styledLines().isEmpty(), "sem descrição: " + item);
            helper.assertTrue(lore.styledLines().stream().noneMatch(line -> line.getStyle().isItalic()), "em itálico: " + item);
        }
        helper.succeed();
    }
}
