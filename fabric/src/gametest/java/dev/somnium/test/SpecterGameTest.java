package dev.somnium.test;

import java.util.TreeSet;

import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import dev.somnium.time.TimeZones;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class SpecterGameTest {
    @GameTest(maxTicks = 300)
    public void alterna(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 48);
        var specter = arena.spawn(SomniumEntities.PENDULUM_SPECTER, 0, 1, 0);
        specter.setNoAi(true);
        var husk = arena.spawn(EntityTypes.HUSK, 3, 1, 0);
        husk.setNoAi(true);
        var changes = new TreeSet<Integer>();
        var warnings = new TreeSet<Integer>();
        int[] tick = {0};
        boolean[] last = {specter.isFast()};
        helper.onEachTick(() -> {
            int now = ++tick[0];
            if (specter.isFast() != last[0]) changes.add(now);
            last[0] = specter.isFast();
            if (specter.isWarning()) warnings.add(now);
            if (now == 40) helper.assertTrue(TimeZones.factorOf(husk) == 0.6 && TimeZones.factorOf(specter) == 1, "lenta: " + TimeZones.factorOf(husk) + ", espectro " + TimeZones.factorOf(specter));
            if (now == 130) helper.assertTrue(TimeZones.factorOf(husk) == 1.3 && husk.getHealth() == husk.getMaxHealth(), "acelerada: " + TimeZones.factorOf(husk) + ", vida " + husk.getHealth());
            if (now < 250) return;
            arena.close();
            helper.assertTrue(changes.size() == 3 && changes.last() - changes.first() == 160, "trocas em " + changes);
            for (int change : changes) for (int i = 1; i <= 21; i++) helper.assertTrue(warnings.contains(change - i) == i <= 20, "troca em " + change + ", aviso em " + warnings);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 120)
    public void pulso(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 49);
        var specter = arena.spawn(SomniumEntities.PENDULUM_SPECTER, 0, 1, 0);
        specter.setNoAi(true);
        var near = arena.player(helper, 5.9, 0);
        var far = arena.player(helper, 0, 6.1);
        near.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        int[] tick = {0};
        helper.onEachTick(() -> {
            near.doTick();
            if (++tick[0] < 100) return;
            float hit = near.getHealth(), spared = far.getHealth();
            TestPlayers.leave(near);
            TestPlayers.leave(far);
            arena.close();
            helper.assertTrue(hit == 14 && spared == 20, "a 5,9: " + hit + ", a 6,1: " + spared);
            helper.succeed();
        });
    }

    /** Morto ainda na animação de morte, ou com o chunk descarregado: ninguém fica preso. */
    @GameTest(maxTicks = 100)
    public void morreDescarrega(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 50);
        var husk = arena.spawn(EntityTypes.HUSK, 3, 1, 0);
        husk.setNoAi(true);
        var sequence = helper.startSequence().thenIdle(10);
        for (boolean dies : new boolean[] {true, false}) {
            Entity[] specter = {null};
            sequence.thenExecute(() -> {
                specter[0] = arena.spawn(SomniumEntities.PENDULUM_SPECTER, 0, 1, 0);
            }).thenIdle(5).thenExecute(() -> {
                helper.assertTrue(TimeZones.factorOf(husk) == 0.6, "fora da aura");
                if (dies) specter[0].kill(arena.level());
                else specter[0].setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            }).thenIdle(2).thenExecute(() -> helper.assertTrue(TimeZones.factorOf(husk) == 1, (dies ? "morto" : "descarregado") + ": ainda preso"));
        }
        sequence.thenExecute(arena::close).thenSucceed();
    }

    @GameTest(maxTicks = 40)
    public void saque(GameTestHelper helper) {
        AbyssalPhantomGameTest.loot(helper, 51, SomniumEntities.PENDULUM_SPECTER, SomniumItems.SPECTRAL_GEAR, 100, (min, max) -> min == 1 && max >= 3 && max <= 5);
    }

    @GameTest(maxTicks = 40)
    public void saqueAreia(GameTestHelper helper) {
        AbyssalPhantomGameTest.loot(helper, 52, SomniumEntities.PENDULUM_SPECTER, SomniumBlocks.TIME_SAND.asItem(), 100, (min, max) -> min == 0 && max >= 3 && max <= 5);
    }
}
