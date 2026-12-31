package dev.somnium.item;

import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.server.level.ServerPlayer;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.boss.WeaverAltarBlockEntity;
import dev.somnium.registry.SomniumItems;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.time.TimeZone;
import dev.somnium.time.TimeZones;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Os usos ficam em componente próprio: com durabilidade comum, a bancada, o rebolo e a bigorna juntariam duas gastas. */
public class DreamHourglass extends Item {
    public static final int USES = 8, BUBBLE_TICKS = 80;
    public static final float COOLDOWN_SECONDS = 45;
    private static final int BAR_WIDTH = 13;
    public static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("c", "bosses"));
    private static final TimeZone BUBBLE = new TimeZone(5, 0.2, 0, entity -> !(entity instanceof Player) && !entity.is(BOSSES));

    public DreamHourglass(Properties properties) { super(properties); }

    private static int uses(ItemStack stack) { return stack.getOrDefault(SomniumItems.HOURGLASS_USES, USES); }

    /** Agachado, o jogo pula o bloco e vem direto ao item. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!context.getLevel().getBlockState(context.getClickedPos()).is(SomniumBlocks.WEAVER_ALTAR)) return super.useOn(context);
        if (context.getLevel() instanceof ServerLevel level && context.getPlayer() instanceof ServerPlayer player && level.getBlockEntity(context.getClickedPos()) instanceof WeaverAltarBlockEntity altar) altar.touchCrouching(level, player, context.getItemInHand());
        return InteractionResult.SUCCESS.withoutItem(); // senão o jogo a poria em recarga
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server) {
            ItemStack stack = player.getItemInHand(hand);
            TimeZones.place(server, player.position(), BUBBLE, BUBBLE_TICKS);
            server.playSound(null, player.blockPosition(), SomniumSounds.of("item.dream_hourglass.use"), SoundSource.PLAYERS, 1, 1);
            player.awardStat(Stats.ITEM_USED.get(this));
            if (!player.hasInfiniteMaterials()) {
                int left = uses(stack) - 1;
                if (left > 0) stack.set(SomniumItems.HOURGLASS_USES, left);
                else {
                    server.playSound(null, player.blockPosition(), SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 1, 1);
                    stack.shrink(1);
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) { return uses(stack) < USES; }

    @Override
    public int getBarWidth(ItemStack stack) { return Math.round((float) BAR_WIDTH * uses(stack) / USES); }

    @Override
    public int getBarColor(ItemStack stack) { return Mth.hsvToRgb(uses(stack) / (USES * 3F), 1, 1); }
}
