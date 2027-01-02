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
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

public class RitualHintGameTest {
    @GameTest
    public void avisa(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        player.getStats().setValue(player, Stats.CUSTOM.get(Stats.TIME_SINCE_REST), 71_990);
        for (int i = 0; i < 40; i++) player.doTick();
        long hints = ((TestPlayers.Listener) player).heard.stream().filter(message -> message.toString().contains("somnium_insomnia_plane.ritual.hint")).count();
        TestPlayers.leave(player);
        helper.assertTrue(hints == 1, "avisos: " + hints);
        helper.succeed();
    }

    /** O NeoForge somava dois por tick, e o ritual abria na metade do tempo. */
    @GameTest
    public void insoniaContaUmPorTick(GameTestHelper helper) {
        var level = helper.getLevel();
        boolean before = level.getGameRules().get(GameRules.ADVANCE_TIME);
        level.getGameRules().set(GameRules.ADVANCE_TIME, true, level.getServer());
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var stat = Stats.CUSTOM.get(Stats.TIME_SINCE_REST);
        int start = player.getStats().getValue(stat);
        for (int i = 0; i < 10; i++) player.doTick();
        int gained = player.getStats().getValue(stat) - start;
        level.getGameRules().set(GameRules.ADVANCE_TIME, before, level.getServer());
        TestPlayers.leave(player);
        helper.assertTrue(gained == 10, "10 ticks somaram " + gained);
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
