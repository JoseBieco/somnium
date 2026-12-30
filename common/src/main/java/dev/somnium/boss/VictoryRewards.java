package dev.somnium.boss;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** O que cada um ganhou e ainda não tirou do baú de um chefe. */
public final class VictoryRewards {
    private static final Codec<Map<UUID, List<ItemStack>>> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, ItemStack.CODEC.listOf());

    private final Map<UUID, List<ItemStack>> waiting = new HashMap<>();

    public boolean isEmpty() { return waiting.isEmpty(); }

    public void add(ServerLevel level, BlockPos from, UUID player, ResourceKey<LootTable> table) {
        waiting.computeIfAbsent(player, id -> new ArrayList<>()).addAll(roll(level, from, table));
    }

    /** @param from de onde os mapas procuram */
    public static List<ItemStack> roll(ServerLevel level, BlockPos from, ResourceKey<LootTable> table) {
        return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(from)).create(LootContextParamSets.CHEST));
    }

    /** @return se havia algo para este jogador; vai tudo para ele */
    public boolean give(ServerPlayer player) {
        List<ItemStack> mine = waiting.remove(player.getUUID());
        if (mine == null) return false;
        // A Pelúcia do Duplo é quem venceu.
        for (ItemStack stack : mine) if (stack.is(SomniumBlocks.DOUBLE_PLUSH.asItem())) stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
        for (ItemStack stack : mine) player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
        return true;
    }

    public void save(ValueOutput output) { output.store("rewards", CODEC, waiting); }

    public void load(ValueInput input) {
        waiting.clear();
        input.read("rewards", CODEC).orElse(Map.of()).forEach((id, items) -> waiting.put(id, new ArrayList<>(items)));
    }
}
