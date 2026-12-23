package dev.somnium.test;

import java.util.Map;

import dev.somnium.Somnium;
import dev.somnium.item.AstralClock;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** O relógio e o tempo são do servidor inteiro: cada teste mexe e devolve no mesmo tick. */
public class AstralClockGameTest {
    private record Used(boolean worked, int spent, boolean cooling) {}

    private static Used use(ServerPlayer player, ServerLevel level, boolean crouched, int levels) {
        var stack = new ItemStack(SomniumItems.ASTRAL_CLOCK);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setExperienceLevels(levels);
        player.setShiftKeyDown(crouched);
        player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(stack));
        boolean worked = SomniumItems.ASTRAL_CLOCK.use(level, player, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS;
        return new Used(worked, levels - player.experienceLevel, player.getCooldowns().isOnCooldown(stack));
    }

    private static void time(ServerLevel level, boolean day) {
        level.getServer().clockManager().moveToTimeMarker(level.dimensionType().defaultClock().orElseThrow(), day ? ClockTimeMarkers.NOON : ClockTimeMarkers.MIDNIGHT);
    }

    private static boolean isDay(ServerLevel level) { return level.getOverworldClockTime() % 24000 < 13000; }

    @GameTest
    public void alterna(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(Level.OVERWORLD);
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        time(level, true);
        Used first = use(player, level, false, 7);
        boolean night = !isDay(level);
        time(level, false);
        Used second = use(player, level, false, 5);
        boolean day = isDay(level);
        Used poor = use(player, level, false, 4);
        boolean stayed = isDay(level) == day;
        player.setGameMode(GameType.CREATIVE);
        Used creative = use(player, level, false, 0);
        time(level, true);
        TestPlayers.leave(player);
        helper.assertTrue(first.equals(new Used(true, 5, true)) && night && second.equals(new Used(true, 5, true)) && day, first + ", noite " + night + "; " + second + ", dia " + day);
        helper.assertTrue(poor.equals(new Used(false, 0, false)) && stayed && creative.equals(new Used(true, 0, true)), "sem nível " + poor + "; Criativo " + creative);
        helper.succeed();
    }

    @GameTest
    public void chuva(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(Level.OVERWORLD);
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        level.getServer().setWeatherParameters(0, 6000, true, true);
        level.setRainLevel(1);
        Used poor = use(player, level, true, 2), storm = use(player, level, true, 4);
        boolean over = !level.getServer().getWeatherData().isRaining() && !level.getServer().getWeatherData().isThundering();
        level.setRainLevel(0);
        Used dry = use(player, level, true, 9);
        TestPlayers.leave(player);
        helper.assertTrue(poor.equals(new Used(false, 0, false)) && storm.equals(new Used(true, 3, true)) && over && dry.equals(new Used(false, 0, false)), poor + "; " + storm + ", parou " + over + "; " + dry);
        helper.succeed();
    }

    @GameTest
    public void foraDoOverworldEDesligado(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var level = server.getLevel(Level.OVERWORLD);
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        Used plane = use(player, server.getLevel(Somnium.INSOMNIA_PLANE), false, 9), nether = use(player, server.getLevel(Level.NETHER), false, 9);
        level.getGameRules().set(AstralClock.RULE, false, server);
        Used off = use(player, level, false, 9);
        level.getGameRules().set(AstralClock.RULE, true, server);
        TestPlayers.leave(player);
        var nothing = new Used(false, 0, false);
        helper.assertTrue(plane.equals(nothing) && nether.equals(nothing) && off.equals(nothing), plane + ", " + nether + ", " + off);
        helper.assertTrue(BuiltInRegistries.GAME_RULE.getKey(AstralClock.RULE).equals(Somnium.id("astral_clock")), "id da regra");
        helper.succeed();
    }
}
