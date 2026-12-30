package dev.somnium.test;

import java.util.Set;

import dev.somnium.Somnium;
import dev.somnium.block.PlushBlock;
import dev.somnium.boss.watchmaker.Echo;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

/** Fotos dos prêmios do Relojoeiro em uso. Fora da suíte. */
public class CathedralPrizeClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        BlockPos floor = new BlockPos(0, 220, 900);
        try (var world = context.worldBuilder().create()) {
            for (String rule : new String[] {"spawn_mobs false", "send_command_feedback false"}) world.getServer().runCommand("gamerule " + rule);
            world.getServer().runOnServer(server -> {
                var plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-8, 0, -8), floor.offset(8, 0, 8))) plane.setBlockAndUpdate(pos, SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState());
                plane.setBlockAndUpdate(floor.offset(-2, 1, 3), SomniumBlocks.WATCHMAKER_PLUSH.defaultBlockState().setValue(PlushBlock.FACING, Direction.SOUTH));
                plane.setBlockAndUpdate(floor.offset(2, 1, 3), SomniumBlocks.WATCHMAKER_LOUPES.defaultBlockState().setValue(PlushBlock.FACING, Direction.SOUTH));
                var player = server.getPlayerList().getPlayers().getFirst();
                player.teleportTo(plane, 0.5, 221, 900.5, Set.of(), 0, 0, true);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
                player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(SomniumItems.WATCHMAKER_LENS));
                player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(SomniumBlocks.WATCHMAKER_LOUPES));
                var husk = EntityTypes.HUSK.create(plane, EntitySpawnReason.COMMAND);
                husk.setPos(0.5, 221, 904.5);
                husk.setNoAi(true);
                husk.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                plane.addFreshEntity(husk);
            });
            context.waitTicks(60);
            context.takeScreenshot("premio_lente");
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.ECHO_WATCH));
            });
            context.waitTicks(10);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(20);
            context.takeScreenshot("premio_gravando");
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var husk = player.level().getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Husk.class, new AABB(floor).inflate(9)).getFirst();
                husk.hurtServer(player.level(), player.damageSources().playerAttack(player), 4);
            });
            context.waitTicks(80);
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().teleportTo(server.getLevel(Somnium.INSOMNIA_PLANE), -3.5, 221, 897.5, Set.of(), -35, 8, true));
            context.waitTicks(25);
            context.takeScreenshot("premio_eco");
            int echoes = world.getServer().computeOnServer(server -> server.getLevel(Somnium.INSOMNIA_PLANE).getEntitiesOfClass(Echo.class, new AABB(floor).inflate(9)).size());
            if (echoes != 1) throw new AssertionError("Ecos: " + echoes);
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().teleportTo(server.getLevel(Somnium.INSOMNIA_PLANE), 0.5, 221, 895.5, Set.of(), 180, 0, true));
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(10);
            context.takeScreenshot("premio_lupas");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        }
    }
}
