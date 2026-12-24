package dev.somnium.test;

import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

import com.geckolib.cache.GeckoLibResources;
import com.google.gson.JsonParser;
import dev.somnium.Somnium;
import dev.somnium.boss.FightRules.Attack;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverSounds;
import dev.somnium.boss.attack.Call;
import dev.somnium.boss.attack.Dive;
import dev.somnium.boss.attack.Inversion;
import dev.somnium.boss.attack.Needles;
import dev.somnium.boss.WeaverAttack;
import dev.somnium.entity.PendulumSpecter;
import dev.somnium.entity.Updraft;
import dev.somnium.client.BossMusic;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.time.TimeZones;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.Music;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

/** A arte do Tecelão: tudo o que o código pede existe, e uma foto por pose. */
public class WeaverClientTest implements FabricClientGameTest {
    private static final BlockPos FLOOR = new BlockPos(0, 200, 0);

    private ClientGameTestContext client;
    private TestSingleplayerContext world;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        completo();
        world = context.worldBuilder().create();
        try {
            world.getServer().runCommand("gamerule send_command_feedback false");
            world.getServer().runCommand("gamerule spawn_mobs false");
            world.getServer().runCommand("difficulty normal");
            world.getServer().runCommand("time set noon");
            server(p -> {
                p.setGameMode(GameType.CREATIVE);
                for (BlockPos pos : BlockPos.betweenClosed(FLOOR.offset(-14, 0, -14), FLOOR.offset(14, 0, 20))) p.level().setBlock(pos, SomniumBlocks.DIAL_STONE.defaultBlockState(), 2);
                p.teleportTo(p.level(), 0.5, 203, 9.5, java.util.Set.of(), 180, 0, true);
            });
            client.waitTicks(60);
            for (var act : NightmareWeaver.Act.values()) pose(act, act == NightmareWeaver.Act.EXHAUSTED ? 90 : 350, act.name().toLowerCase());
            server(p -> bosses(p, boss -> boss.setYRot(150)));
            itens();
            acessivel();
            musica();
        } finally {
            world.close();
        }
    }

    private void completo() {
        client.runOnClient(mc -> {
            var animations = GeckoLibResources.getBakedAnimations();
            for (String name : new String[] {"fly", "spread", "scream", "dive", "hover", "exhausted", "transition", "death", "gears_clockwise", "gears_counter"})
                check(animations.getAnimation(Somnium.id("entity/nightmare_weaver"), new net.minecraft.resources.Identifier[0], name) != null, "sem animação " + name);
            for (String texture : new String[] {"nightmare_weaver", "nightmare_weaver_glowmask", "nightmare_weaver_collapse", "nightmare_weaver_collapse_glowmask"})
                check(mc.getResourceManager().getResource(Somnium.id("textures/entity/" + texture + ".png")).isPresent(), "sem textura " + texture);
            check(WeaverSounds.WARNING.size() == Attack.values().length, "há ataque sem som");
            var files = new java.util.HashSet<net.minecraft.resources.Identifier>();
            for (var sound : WeaverSounds.WARNING.values()) files.add(mc.getSoundManager().getSoundEvent(sound.location()).getSound(net.minecraft.util.RandomSource.create()).getLocation());
            check(files.size() == Attack.values().length, "dois avisos com o mesmo som: " + files);
            for (String language : new String[] {"pt_br", "en_us"}) try (var in = mc.getResourceManager().open(Somnium.id("lang/" + language + ".json"))) {
                var words = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
                for (var sound : WeaverSounds.WARNING.values()) {
                    var events = mc.getSoundManager().getSoundEvent(sound.location());
                    check(events != null && events.getSubtitle() != null && words.has(((net.minecraft.network.chat.contents.TranslatableContents) events.getSubtitle().getContents()).getKey()), "sem som ou legenda em " + language + ": " + sound.location());
                }
            } catch (java.io.IOException e) { throw new AssertionError(e); }
        });
    }

    private void pose(NightmareWeaver.Act act, float health, String name) {
        server(p -> {
            bosses(p, NightmareWeaver::discard);
            var boss = NightmareWeaver.wake(p.level(), FLOOR, health, 350);
            boss.setNoAi(true);
            boss.snapTo(0.5, 203, 1.5, 25, 0);
            boss.yBodyRot = boss.yHeadRot = 25;
            boss.show(act);
        });
        client.waitTicks(22);
        client.takeScreenshot("tecelao_" + name);
    }

    private void itens() {
        server(p -> {
            bosses(p, NightmareWeaver::discard);
            p.level().setBlockAndUpdate(FLOOR.offset(0, 1, 9), SomniumBlocks.WEAVER_HEAD.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.SOUTH));
            for (int i = 0; i < 2; i++) {
                var stand = new net.minecraft.world.entity.decoration.ArmorStand(p.level(), i == 0 ? -1.5 : 2.5, 201, 9.5);
                stand.setYRot(i == 0 ? 0 : 180);
                stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(SomniumBlocks.WEAVER_HEAD));
                stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(SomniumItems.TWILIGHT_WINGS));
                p.level().addFreshEntity(stand);
            }
            var items = new ItemStack[] {new ItemStack(SomniumItems.WEAVER_SPINDLE), new ItemStack(SomniumItems.ASTRAL_CLOCK), new ItemStack(SomniumItems.TWILIGHT_WINGS), new ItemStack(SomniumItems.MUSIC_DISC_INSOMNIA), new ItemStack(SomniumBlocks.WEAVER_HEAD)};
            for (int i = 0; i < items.length; i++) p.getInventory().setItem(i, items[i]);
            p.teleportTo(p.level(), 0.5, 201, 13, java.util.Set.of(), 180, 10, true);
        });
        world.getServer().runCommand("time set noon");
        client.waitTicks(20);
        client.takeScreenshot("tecelao_itens");
    }

    /** Com as partículas no mínimo e do outro lado da arena, o que avisa de perigo continua à vista. */
    private void acessivel() {
        client.runOnClient(mc -> {
            mc.options.particles().set(ParticleStatus.MINIMAL);
            mc.options.screenEffectScale().set(0.0);
        });
        server(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().invulnerable = true;
            p.teleportTo(p.level(), 0.5, 201, 19.5, java.util.Set.of(), 180, 0, true);
            p.level().getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, new AABB(FLOOR).inflate(60)).forEach(e -> e.discard());
            p.level().removeBlock(FLOOR.offset(0, 1, 9), false);
            var boss = NightmareWeaver.wake(p.level(), FLOOR, 350, 350);
            boss.setNoAi(true);
            boss.snapTo(0.5, 203, -13.5, 0, 0);
        });
        client.waitTicks(20);
        check(particles(p -> {}) == 0, "há partículas sem ataque nenhum");
        attack("Mergulho", new Dive(true));
        attack("Agulhas", new Needles());
        attack("Inversão", new Inversion());
        attack("Chamado", new Call());
        check(particles(p -> TimeZones.outline(p.level(), p.position().add(0, 0, -34), 4)) > 0, "zona de tempo invisível");
        server(p -> bosses(p, NightmareWeaver::discard));
        check(particles(p -> {
            var specter = SomniumEntities.PENDULUM_SPECTER.create(p.level(), EntitySpawnReason.COMMAND);
            specter.setNoAi(true);
            specter.snapTo(0.5, 201, 8.5, 0, 0);
            p.level().addFreshEntity(specter);
        }) > 0, "borda da aura invisível");
        client.takeScreenshot("acessivel_aura");
        server(p -> p.level().getEntitiesOfClass(PendulumSpecter.class, new AABB(FLOOR).inflate(60)).forEach(e -> e.discard()));
        check(particles(p -> Updraft.spawn(p.level(), new net.minecraft.world.phys.Vec3(0.5, 201, 8.5), 100)) > 0, "corrente de ar invisível");
    }

    private void musica() {
        client.runOnClient(mc -> {
            var place = new Music(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SomniumSounds.of("music.nightmare")), 6000, 12000, false);
            check(BossMusic.choose(place, BossMusic.WEAVER, false) == BossMusic.WEAVER && BossMusic.choose(null, BossMusic.WEAVER, false) == BossMusic.WEAVER, "lutando, não é a do chefe");
            check(BossMusic.choose(place, null, true).equals(new Music(place.sound(), 6000, 12000, true)), "a do lugar não corta a do chefe");
            check(BossMusic.choose(place, null, false) == place && BossMusic.choose(null, null, true) == null && BossMusic.choose(null, null, false) == null, "fora da luta mudou a música do lugar");
        });
        server(p -> {
            bosses(p, NightmareWeaver::discard);
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.level().getServer().getLevel(Somnium.INSOMNIA_PLANE), 0.5, 203, 9.5, java.util.Set.of(), 180, 0, true);
        });
        // Os testes de tela nascem com a música em zero, e assim o jogo nem a toca.
        client.runOnClient(mc -> mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC).set(0.02));
        client.waitTicks(100);
        check(!bossMusic(), "toca sem luta");
        server(p -> NightmareWeaver.wake(p.level(), FLOOR, 350, 350));
        client.waitTicks(40);
        check(bossMusic(), "a luta não tem música");
        server(p -> bosses(p, NightmareWeaver::discard));
        client.waitTicks(40);
        check(!bossMusic(), "a música da luta continua depois do fim");
    }

    private boolean bossMusic() { return client.computeOnClient(mc -> mc.getMusicManager().isPlayingMusic(BossMusic.WEAVER)); }

    private void attack(String name, WeaverAttack attack) {
        check(particles(p -> bosses(p, boss -> { for (int tick = 0; tick < 3; tick++) attack.warn(boss, tick); })) > 0, name + " sem aviso visível");
        client.takeScreenshot("acessivel_" + name.toLowerCase());
    }

    /** Quantas partículas existem pouco depois de {@code cause}, partindo do zero. */
    private int particles(Consumer<ServerPlayer> cause) {
        client.waitTicks(5);
        client.runOnClient(mc -> mc.particleEngine.clearParticles());
        server(cause);
        client.waitTicks(4);
        return client.computeOnClient(mc -> Integer.parseInt(mc.particleEngine.countParticles().replaceFirst("\\D*(\\d+).*", "$1")));
    }

    private static void bosses(ServerPlayer p, Consumer<NightmareWeaver> action) { p.level().getEntitiesOfClass(NightmareWeaver.class, new AABB(FLOOR).inflate(60)).forEach(action); }

    private void server(Consumer<ServerPlayer> action) { world.getServer().runOnServer(server -> action.accept(server.getPlayerList().getPlayers().getFirst())); }

    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
