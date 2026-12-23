package dev.somnium.test;

import java.util.function.Consumer;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.attack.Inversion;
import dev.somnium.enchantment.SomniumEnchantments;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.entity.CrawlingPhantom;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** O Manto de Nuvem, o Passo de Nuvem e a Lucidez no cliente de verdade, com teclas de verdade. */
public class MovementClientTest implements FabricClientGameTest {
    /** Plataforma de 9 por 9 no alto. O norte é a borda. */
    private static final BlockPos FLOOR = new BlockPos(0, 200, 0);

    private ClientGameTestContext client;
    private TestSingleplayerContext world;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        world = context.worldBuilder().create();
        try {
            world.getServer().runCommand("gamerule send_command_feedback false");
            world.getServer().runCommand("difficulty peaceful");
            server(p -> {
                for (BlockPos pos : BlockPos.betweenClosed(FLOOR.offset(-4, 0, -4), FLOOR.offset(4, 0, 4))) p.level().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
            });
            puloExtra();
            planar();
            semManto();
            criativo();
            passoDeNuvem();
            impulso();
            descida();
            batida();
            mantoPorAsas();
            inversao();
            contorno();
        } finally {
            world.close();
        }
    }

    private void puloExtra() {
        place(EquipmentSlot.CHEST, new ItemStack(SomniumItems.CLOUD_MANTLE), 1.5, 0);
        for (int round = 0; round < 2; round++) {
            tap();
            double start = apexThen(true), top = apexThen(false);
            check(top - start > 1.4 && top - start < 1.6, "o segundo pulo subiu " + (top - start));
            tap();
            double after = y();
            client.waitTicks(3);
            check(y() < after, "o terceiro pulo subiu");
            waitGround();
        }
    }

    /** Espera começar a cair. Com {@code press}, pula nesse instante. Devolve a altura. */
    private double apexThen(boolean press) {
        double last = y();
        for (int i = 0; i < 40; i++) {
            client.waitTick();
            double now = y();
            if (now < last) {
                double from = press ? now : last;
                if (press) tap();
                return from;
            }
            last = now;
        }
        throw new AssertionError("não caiu");
    }

    private void planar() {
        place(EquipmentSlot.CHEST, new ItemStack(SomniumItems.CLOUD_MANTLE), 1.5, 20);
        client.getInput().holdKey(o -> o.keyJump);
        client.waitTicks(3); // aqui também gasta o pulo extra
        double last = y();
        int gliding = 0, waited = 0;
        while (y() >= last && waited++ < 40) { last = y(); client.waitTick(); }
        double fell = 0;
        while (gliding < 80) {
            fell = last - y();
            if (fell > 0.101) break;
            last = y();
            gliding++;
            client.waitTick();
        }
        client.getInput().releaseKey(o -> o.keyJump);
        check(gliding >= 58 && gliding <= 62, "planou " + gliding + " ticks, depois caiu " + fell);
        waitGround();
        double health = client.computeOnClient(mc -> (double) mc.player.getHealth());
        check(health < 20, "20 blocos menos 6 planados ainda machucam: vida " + health);
    }

    private void semManto() {
        place(EquipmentSlot.CHEST, ItemStack.EMPTY, 1.5, 0);
        tap();
        double start = apexThen(true), low = y();
        client.waitTicks(2);
        check(y() < low && low <= start, "pulou no ar sem o Manto");
        waitGround();
        place(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA), 1.5, 0);
        tap();
        apexThen(true);
        check(client.computeOnClient(mc -> mc.player.isFallFlying()), "a Elytra não abriu");
        waitGround();
    }

    private void criativo() {
        server(p -> p.setGameMode(GameType.CREATIVE));
        place(EquipmentSlot.CHEST, new ItemStack(SomniumItems.CLOUD_MANTLE), 1.5, 0);
        tap();
        client.waitTicks(2);
        tap();
        client.waitTick();
        check(client.computeOnClient(mc -> mc.player.getAbilities().flying), "o pulo duplo não ligou o voo");
        server(p -> p.setGameMode(GameType.SURVIVAL));
        waitGround();
    }

    private void passoDeNuvem() {
        for (int level = 0; level <= 2; level++) for (int round = 0; round < 2; round++) check(hover(level, false) == 6 * level, "nível " + level + ", ida " + round + ": " + hover);
        check(hover(2, true) == 0, "pulando da borda: " + hover);
    }

    private void impulso() {
        var wings = new ItemStack(SomniumItems.TWILIGHT_WINGS);
        place(EquipmentSlot.CHEST, wings, 1.5, 0);
        double floor = y();
        client.getInput().holdKey(o -> o.keyShift);
        client.waitTicks(3);
        tap();
        double top = apexThen(false) - floor;
        check(top > 7.5 && top < 8.5, "impulso de " + top);
        check(damage() == 4 && cooling(), "gasto " + damage() + ", recarga " + cooling());
        // No alto do impulso dá para abrir as asas e seguir planando.
        client.getInput().releaseKey(o -> o.keyShift);
        tap();
        client.waitTicks(40);
        check(client.computeOnClient(mc -> mc.player.isFallFlying()), "sem foguete, parou de planar");
        place(EquipmentSlot.FEET, ItemStack.EMPTY, 1.5, 0);
        int spent = damage();
        check(jumpCrouched() < 1.5 && damage() == spent, "impulso em recarga");
        for (int left : new int[] {4, 5}) {
            var worn = new ItemStack(SomniumItems.TWILIGHT_WINGS);
            worn.setDamageValue(432 - left);
            server(p -> p.getCooldowns().removeCooldown(p.getCooldowns().getCooldownGroup(worn)));
            place(EquipmentSlot.CHEST, worn, 1.5, 0);
            double height = jumpCrouched();
            check(left == 4 ? height < 1.5 && damage() == 428 : height > 7.5 && damage() == 431, "com " + left + " de durabilidade: " + height + ", desgaste " + damage());
        }
    }

    private double jumpCrouched() {
        double floor = y();
        client.getInput().holdKey(o -> o.keyShift);
        client.waitTicks(3);
        tap();
        double top = apexThen(false) - floor;
        client.getInput().releaseKey(o -> o.keyShift);
        waitGround();
        return top;
    }

    private int damage() { return world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getItemBySlot(EquipmentSlot.CHEST).getDamageValue()); }

    private boolean cooling() { return client.computeOnClient(mc -> mc.player.getCooldowns().isOnCooldown(mc.player.getItemBySlot(EquipmentSlot.CHEST))); }

    private void descida() {
        glide(Items.ELYTRA, false); // o primeiro voo depois do pouso começa um tick fora do passo
        double wings = glide(SomniumItems.TWILIGHT_WINGS, false), elytra = glide(Items.ELYTRA, false), slow = glide(SomniumItems.TWILIGHT_WINGS, true), still = glide(Items.ELYTRA, true);
        String all = "asas " + wings + ", Elytra " + elytra + "; agachado: asas " + slow + ", Elytra " + still;
        check(Math.abs(slow / still - 0.6) < 0.03 && Math.abs(elytra / wings - 1) < 0.03, all);
    }

    /** Pulo em voo: só as Asas ganham velocidade, uma vez a cada 40 ticks, gastando 1. */
    private void batida() {
        check(Math.abs(beat(Items.ELYTRA)) < 0.1, "a Elytra ganhou velocidade");
        double gained = beat(SomniumItems.TWILIGHT_WINGS);
        int spent = damage();
        check(gained > 0.6, "a batida deu só " + gained);
        double before = speed();
        tap();
        client.waitTicks(2);
        check(speed() < before + 0.1 && damage() <= spent + 1, "bateu de novo antes da hora");
        client.waitTicks(40);
        int worn = damage();
        tap();
        client.waitTicks(5);
        check(speed() < 1.75 && damage() >= worn + 1, "a segunda batida: velocidade " + speed() + ", desgaste " + (damage() - worn));
        // Fotos das asas abertas e fechadas, por trás.
        client.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        client.runOnClient(mc -> mc.player.setXRot(55)); // vista de cima
        client.waitTicks(4);
        client.takeScreenshot("asas_em_voo");
        place(EquipmentSlot.CHEST, new ItemStack(SomniumItems.TWILIGHT_WINGS), 1.5, 0);
        client.waitTicks(20);
        client.takeScreenshot("asas_fechadas");
        client.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
    }

    private double beat(Item item) {
        place(EquipmentSlot.CHEST, ItemStack.EMPTY, 1.5, 0); // pousa: em pleno voo, o pulo que abre já seria uma batida
        place(EquipmentSlot.CHEST, new ItemStack(item), 1.5, 90);
        client.waitTicks(3);
        tap();
        client.waitTicks(12);
        int spent = damage();
        double before = speed();
        tap();
        client.waitTicks(2);
        double after = speed();
        client.waitTicks(3); // a tecla leva mais de um tick até o servidor
        check(client.computeOnClient(mc -> mc.player.isFallFlying()), "parou de voar");
        check(damage() - spent <= 2 && (item == Items.ELYTRA || damage() > spent), "desgaste da batida de " + item + ": " + (damage() - spent));
        return after - before;
    }

    private double speed() { return client.computeOnClient(mc -> mc.player.getDeltaMovement().length()); }

    /** Quanto desce em 100 ticks de voo reto. */
    private double glide(Item item, boolean crouched) {
        place(EquipmentSlot.CHEST, new ItemStack(item), 1.5, 90);
        client.waitTicks(3);
        tap();
        client.waitTicks(2);
        check(client.computeOnClient(mc -> mc.player.isFallFlying()), "não abriu as asas");
        if (crouched) client.getInput().holdKey(o -> o.keyShift);
        client.waitTicks(2);
        double start = y();
        client.waitTicks(100);
        double fell = start - y();
        if (crouched) client.getInput().releaseKey(o -> o.keyShift);
        return fell;
    }

    private void mantoPorAsas() {
        place(EquipmentSlot.CHEST, new ItemStack(SomniumItems.CLOUD_MANTLE), 1.5, 0);
        tap();
        client.waitTicks(3);
        server(p -> p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(SomniumItems.TWILIGHT_WINGS)));
        double before = apexThen(true);
        client.waitTicks(2);
        check(y() < before, "trocar o Manto por Asas deu um pulo a mais");
        waitGround();
    }

    /** A Inversão do Tecelão com a física de verdade: quanto sobe e se dá para sobreviver. */
    private void inversao() {
        world.getServer().runCommand("difficulty normal");
        world.getServer().runCommand("gamerule natural_health_regeneration false");
        for (boolean legs : new boolean[] {false, true}) {
            server(p -> p.setItemSlot(EquipmentSlot.LEGS, legs ? new ItemStack(WakefulnessItems.LEGGINGS) : ItemStack.EMPTY));
            place(EquipmentSlot.CHEST, ItemStack.EMPTY, 1.5, 0);
            double floor = y();
            server(p -> {
                var boss = NightmareWeaver.wake(p.level(), FLOOR, 350, 350);
                new Inversion().run(boss, 0);
                boss.discard();
            });
            double top = floor;
            for (int i = 0; i < 90; i++) { client.waitTick(); top = Math.max(top, y()); }
            waitGround();
            double rise = top - floor, health = client.computeOnClient(mc -> (double) mc.player.getHealth());
            check((legs ? rise > 3 && rise < 7 : rise > 9 && rise < 12) && health > 0, (legs ? "com" : "sem") + " Calças de Vigília subiu " + rise + ", vida " + health);
        }
        server(p -> p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY));
        world.getServer().runCommand("difficulty peaceful");
    }

    private int hover;

    /** Anda para fora da borda e conta os ticks no ar sem cair. */
    private int hover(int level, boolean jump) {
        place(EquipmentSlot.FEET, level == 0 ? new ItemStack(Items.IRON_BOOTS) : enchanted(Items.IRON_BOOTS, SomniumEnchantments.CLOUD_STEP, level), -3, 0);
        client.getInput().holdKey(o -> o.keyUp);
        if (jump) client.getInput().holdKey(o -> o.keyJump);
        double floor = y(), last = floor;
        hover = 0;
        for (int i = 0; i < 80; i++) {
            client.waitTick();
            boolean air = client.computeOnClient(mc -> !mc.player.onGround());
            double now = y();
            if (air && now == last) hover++;
            last = now;
            if (now < floor - 1) break;
        }
        client.getInput().releaseKey(o -> o.keyUp);
        client.getInput().releaseKey(o -> o.keyJump);
        check(last < floor, "não saiu da borda");
        return hover;
    }

    private void contorno() {
        world.getServer().runCommand("gamerule spawn_mobs false");
        world.getServer().runCommand("difficulty easy");
        for (int level = 0; level <= 2; level++) for (int distance : new int[] {7, 9, 15, 17}) {
            int lucidity = level;
            server(p -> {
                p.level().getEntitiesOfClass(CrawlingPhantom.class, p.getBoundingBox().inflate(40)).forEach(e -> e.discard());
                p.setItemSlot(EquipmentSlot.HEAD, lucidity == 0 ? new ItemStack(Items.IRON_HELMET) : enchanted(p, Items.IRON_HELMET, SomniumEnchantments.LUCIDITY, lucidity));
            });
            place(EquipmentSlot.FEET, ItemStack.EMPTY, 3, 0);
            server(p -> {
                var phantom = SomniumEntities.CRAWLING_PHANTOM.create(p.level(), EntitySpawnReason.COMMAND);
                phantom.snapTo(p.getX(), p.getY(), p.getZ() - distance, 0, 0);
                phantom.setNoGravity(true);
                phantom.setNoAi(true);
                phantom.setPersistenceRequired();
                p.level().addFreshEntity(phantom);
            });
            client.waitTicks(6);
            boolean expected = distance < 8 * level;
            client.runOnClient(mc -> {
                var phantom = mc.level.getEntitiesOfClass(CrawlingPhantom.class, mc.player.getBoundingBox().inflate(40)).getFirst();
                check(phantom.isCamouflaged(), "precisa estar camuflado");
                check(mc.shouldEntityAppearGlowing(phantom) == expected, "Lucidez " + lucidity + " a " + distance + ": contorno " + !expected);
                check(!phantom.isCurrentlyGlowing(), "o brilho foi marcado para todos");
            });
            if (level == 2 && distance == 7) client.takeScreenshot("lucidez");
        }
        server(p -> p.level().getEntitiesOfClass(CrawlingPhantom.class, p.getBoundingBox().inflate(40)).forEach(e -> e.discard()));
    }

    private ItemStack enchanted(Item item, ResourceKey<Enchantment> key, int level) { return world.getServer().computeOnServer(server -> enchanted(server.getPlayerList().getPlayers().getFirst(), item, key, level)); }

    private static ItemStack enchanted(ServerPlayer player, Item item, ResourceKey<Enchantment> key, int level) {
        var stack = new ItemStack(item);
        stack.enchant(player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key), level);
        return stack;
    }

    /** Veste a peça e fica parado na plataforma, em z, olhando para o norte. */
    private void place(EquipmentSlot slot, ItemStack stack, double z, double height) {
        server(p -> {
            p.setItemSlot(slot, stack);
            p.setHealth(20);
            p.teleportTo(p.level(), 0.5, FLOOR.getY() + 1 + height, z + 0.5, java.util.Set.of(), 180, 0, true);
        });
        client.waitTicks(height > 0 ? 2 : 8);
        if (height == 0) check(client.computeOnClient(mc -> mc.player.onGround()), "deveria estar no chão");
    }

    private void waitGround() {
        for (int i = 0; i < 200; i++) {
            if (client.computeOnClient(mc -> mc.player.onGround())) { client.waitTicks(2); return; }
            client.waitTick();
        }
        throw new AssertionError("não tocou o chão");
    }

    private void tap() { client.getInput().holdKeyFor(o -> o.keyJump, 1); }

    private double y() { return client.computeOnClient(mc -> mc.player.getY()); }

    private void server(Consumer<ServerPlayer> action) { world.getServer().runOnServer(server -> action.accept(server.getPlayerList().getPlayers().getFirst())); }

    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
