package dev.somnium.item;

import dev.somnium.Somnium;
import dev.somnium.platform.Registrar;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.commands.arguments.BooleanArgument;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;

/** Troca o dia pela noite; agachado, limpa o céu. */
public class AstralClock extends Item {
    public static final int COOLDOWN_TICKS = 1200;
    private static final int TIME_LEVELS = 5, WEATHER_LEVELS = 3, CLEAR_TICKS = 12_000, DAY_TICKS = 24_000, NIGHTFALL = 13_000;
    public static GameRule<Boolean> RULE;

    public AstralClock(Properties properties) { super(properties); }

    public static void registerRule(Registrar registrar) {
        RULE = registrar.register(BuiltInRegistries.GAME_RULE, Somnium.id("astral_clock"), () -> new GameRule<Boolean>(GameRuleCategory.PLAYER, GameRuleType.BOOL, BooleanArgument.INSTANCE,
            GameRuleTypeVisitor::visitBoolean, Codec.BOOL, on -> on ? 1 : 0, true, FeatureFlagSet.of()));
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        if (!(world instanceof ServerLevel level) || !(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        boolean weather = player.isShiftKeyDown();
        int cost = weather ? WEATHER_LEVELS : TIME_LEVELS;
        String refusal = level.dimension() != Level.OVERWORLD ? "only_overworld" : !level.getGameRules().get(RULE) ? "disabled"
            : weather && !level.isRaining() ? "clear_already" : !player.hasInfiniteMaterials() && player.experienceLevel < cost ? "no_levels" : null;
        if (refusal != null) {
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.astral_clock." + refusal, cost));
            return InteractionResult.FAIL;
        }
        if (weather) level.getServer().setWeatherParameters(CLEAR_TICKS, 0, false, false);
        else {
            // Pelo relógio, e não pela luz: numa trovoada o meio-dia passa por noite.
            boolean day = Math.floorMod(level.getOverworldClockTime(), DAY_TICKS) < NIGHTFALL;
            level.getServer().clockManager().moveToTimeMarker(level.dimensionType().defaultClock().orElseThrow(), day ? ClockTimeMarkers.NIGHT : ClockTimeMarkers.DAY);
        }
        if (!player.hasInfiniteMaterials()) player.giveExperienceLevels(-cost);
        player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
        player.awardStat(Stats.ITEM_USED.get(this));
        level.playSound(null, player.blockPosition(), SomniumSounds.of("item.astral_clock.use"), SoundSource.PLAYERS, 1, weather ? 1.2F : 1);
        return InteractionResult.SUCCESS;
    }
}
