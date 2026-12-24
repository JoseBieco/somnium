package dev.somnium.test;

import java.util.function.Consumer;

import com.geckolib.cache.GeckoLibResources;
import dev.somnium.Somnium;
import dev.somnium.entity.CloudAllay;
import dev.somnium.entity.MistRam;
import dev.somnium.entity.Updraft;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Aparência das criaturas e do terreno do Sonho. As capturas são para conferir a olho; o que dá para afirmar, o teste afirma. */
public class CreatureClientTest implements FabricClientGameTest {
    /** Palco no alto dos Campos, acima do relevo. */
    private static BlockPos STAGE;

    private ClientGameTestContext client;
    private TestSingleplayerContext world;

    /** Nas peças sem espessura, frente e verso ficam no mesmo plano: desenhar os dois ao mesmo tempo risca a textura. O Carneiro não tem peças assim. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void flatPartsDrawOneSide(net.minecraft.client.Minecraft mc) {
        var texture = Somnium.id("textures/entity/cloud_allay.png");
        int seen = 0;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (!BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(Somnium.MOD_ID) || type == SomniumEntities.MIST_RAM) continue;
            var state = new net.minecraft.client.renderer.entity.state.LivingEntityRenderState();
            state.entityType = type;
            if (!(mc.getEntityRenderDispatcher().getRenderer(state) instanceof com.geckolib.renderer.GeoEntityRenderer renderer)) continue;
            var drawn = renderer.getRenderType(state, texture);
            if (drawn != RenderTypes.entityCutoutCull(texture) && drawn != RenderTypes.entityTranslucentCull(texture)) throw new AssertionError(type + " desenha os dois lados: " + drawn);
            seen++;
        }
        if (seen < 9) throw new AssertionError("só " + seen + " criaturas conferidas");
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        assets("mist_ram");
        assets("cloud_allay");
        assets("memory_firefly");
        assets("abyssal_phantom");
        assets("crawling_phantom");
        assets("distorted_vex");
        assets("paralysis_sentinel");
        assets("pendulum_specter");
        assets("sleepwalker");
        assets("sleepless_ram");
        assets("bark_eye");
        assets("cuckoo");
        assets("cuckoo_bird");
        context.runOnClient(CreatureClientTest::flatPartsDrawOneSide);
        world = context.worldBuilder().create();
        try {
            world.getServer().runCommand("gamerule send_command_feedback false");
            server(p -> {
                var area = VegetationGameTest.findArea(p.level().getServer().getLevel(Somnium.INSOMNIA_PLANE), "spectral_lavender_fields");
                STAGE = new BlockPos(area.x() * 16, 230, area.z() * 16);
                p.setGameMode(GameType.CREATIVE);
            });
            world.getServer().runCommand("difficulty peaceful");
            if (System.getenv("SO_CENAS") == null) {
                mistRam();
                cloudAllay();
                areiaVisivel();
                pesadelo();
                tregua();
                updraft();
            }
            scenery("cloudgrove", "bosque");
            scenery("spectral_lavender_fields", "campos");
            scenery("broken_clock_abyss", "abismo");
            server(p -> {
                ServerLevel plane = p.level().getServer().getLevel(Somnium.INSOMNIA_PLANE);
                dev.somnium.travel.Clearing.ensurePlaced(plane);
                p.teleportTo(plane, 3.5, 101.5, 9.5, java.util.Set.of(), 160, 0, true);
            });
            world.getConnection().waitForChunksRender();
            client.waitTicks(40);
            client.takeScreenshot("portal");
        } finally {
            world.close();
        }
    }

    private void assets(String name) {
        client.runOnClient(mc -> {
            var id = Somnium.id("entity/" + name);
            check(GeckoLibResources.getBakedModels().getModel(id) != null, "sem modelo: " + name);
            check(mc.getResourceManager().getResource(Somnium.id("textures/entity/" + name + ".png")).isPresent(), "sem textura: " + name);
            for (var type : BuiltInRegistries.ENTITY_TYPE) if (BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(Somnium.MOD_ID))
                check(BuiltInClientRegistries.ENTITY_RENDERER.containsKey(BuiltInRegistries.ENTITY_TYPE.getKey(type)), "sem renderizador: " + type);
        });
    }

    private void mistRam() {
        server(p -> {
            ServerLevel plane = stage(p);
            MistRam ram = spawn(plane, SomniumEntities.MIST_RAM, -1.2, 4, 215);
            MistRam sheared = spawn(plane, SomniumEntities.MIST_RAM, 1.6, 4, 145);
            sheared.shear(plane, SoundSource.PLAYERS, new ItemStack(Items.SHEARS));
            MistRam baby = spawn(plane, SomniumEntities.MIST_RAM, 0.2, 5, 180);
            baby.setBaby(true);
        });
        client.waitTicks(60);
        client.takeScreenshot("carneiro_de_nevoa");
    }

    private void cloudAllay() {
        server(p -> {
            ServerLevel plane = stage(p);
            for (var old : plane.getEntitiesOfClass(MistRam.class, new net.minecraft.world.phys.AABB(STAGE).inflate(20))) old.discard();
            spawn(plane, SomniumEntities.CLOUD_ALLAY, -0.8, 2, 200);
            spawn(plane, SomniumEntities.CLOUD_ALLAY, 0.9, 2, 40);
            CloudAllay calling = spawn(plane, SomniumEntities.CLOUD_ALLAY, 0, 7, 180);
            calling.hearBell(plane);
        });
        client.waitTicks(45);
        client.takeScreenshot("allay_de_nuvem");
        server(p -> {
            ServerLevel plane = stage(p);
            for (var old : plane.getEntitiesOfClass(CloudAllay.class, new net.minecraft.world.phys.AABB(STAGE).inflate(20))) old.discard();
            spawn(plane, SomniumEntities.MEMORY_FIREFLY, -1, 4, 180);
            for (BlockPos pos : BlockPos.betweenClosed(STAGE.offset(1, 1, 5), STAGE.offset(3, 2, 5))) plane.setBlockAndUpdate(pos, SomniumBlocks.DREAM_PLANKS.defaultBlockState());
            plane.setBlockAndUpdate(STAGE.offset(2, 2, 4), SomniumBlocks.DREAM_CATCHER.defaultBlockState());
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(dev.somnium.registry.SomniumItems.SPECTRAL_HAND_BELL));
        });
        client.waitTicks(30);
        client.takeScreenshot("vagalume_apanhador_sino");
        server(p -> {
            p.getInventory().clearContent();
            for (BlockPos pos : BlockPos.betweenClosed(STAGE.offset(1, 1, 4), STAGE.offset(3, 2, 5))) p.level().setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
        });
    }

    /** A Areia no ar precisa aparecer com a cor dela. A mesma vista sem areia serve de comparação. */
    private void areiaVisivel() {
        server(p -> stage(p));
        client.waitTicks(20);
        int before = sandPixels("areia_antes");
        server(p -> {
            for (int x = -1; x <= 1; x++) for (int y = 1; y <= 2; y++) p.level().setBlockAndUpdate(STAGE.offset(x, y, 5), SomniumBlocks.TIME_SAND.defaultBlockState());
            for (int y = 1; y <= 3; y++) p.level().setBlock(STAGE.offset(4, y, 6), SomniumBlocks.SOLID_MIST.defaultBlockState(), 2);
        });
        client.waitTicks(11);
        int during = sandPixels("areia_subindo");
        boolean blocks = world.getServer().computeOnServer(s -> s.getLevel(Somnium.INSOMNIA_PLANE).getBlockState(STAGE.offset(0, 1, 5)).isAir());
        check(blocks, "a areia não saiu do lugar");
        check(during > before + 2000, "areia invisível: " + before + " e " + during + " pixels");
        server(p -> { for (int y = 1; y <= 3; y++) p.level().setBlock(STAGE.offset(4, y, 6), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2); });
        client.waitTicks(100);
    }

    /** Os monstros do Pesadelo e a camuflagem do Rastejante, medida contra o mesmo fundo vazio. */
    private void pesadelo() {
        client.runOnClient(mc -> mc.options.particles().set(net.minecraft.server.level.ParticleStatus.MINIMAL)); // as pétalas do bioma estragariam a medida
        world.getServer().runCommand("difficulty normal"); // no Pacífico eles somem
        server(p -> {
            ServerLevel plane = stage(p);
            // Os itens e bichos das cenas anteriores se mexem e estragariam a medida.
            plane.getEntities(p, new net.minecraft.world.phys.AABB(STAGE).inflate(24)).forEach(e -> e.discard());
            for (BlockPos pos : BlockPos.betweenClosed(STAGE.offset(-8, 0, -8), STAGE.offset(8, 0, 12))) plane.setBlock(pos, SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState(), 2);
        });
        client.waitTicks(20);
        var empty = shot("rastejante_fundo");
        server(p -> spawn(p.level(), SomniumEntities.CRAWLING_PHANTOM, 0, 3, 180));
        client.waitTicks(20);
        var hidden = shot("rastejante_camuflado");
        server(p -> crawler(p).reveal());
        client.waitTicks(5);
        var shown = shot("rastejante_visivel");
        server(p -> { crawler(p).reveal(); crawler(p).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 200, 0, false, false)); });
        client.waitTicks(80);
        var belled = shot("rastejante_sino");
        double ratio = difference(empty, hidden) / difference(empty, shown), glow = difference(empty, belled) / difference(empty, hidden);
        System.out.println("CAMUFLAGEM: " + ratio + ", com sino: " + glow);
        check(ratio > 0.05 && ratio < 0.3, "contraste da camuflagem: " + ratio);
        check(glow > 1.5, "o sino não revela: " + glow);
        server(p -> {
            crawler(p).discard();
            spawn(p.level(), SomniumEntities.ABYSSAL_PHANTOM, 0, 5, 150).setPos(STAGE.getX() + 0.5, STAGE.getY() + 2.2, STAGE.getZ() + 5);
        });
        client.waitTicks(25);
        shot("phantom_abissal");
        server(p -> {
            p.level().getEntitiesOfClass(dev.somnium.entity.AbyssalPhantom.class, new net.minecraft.world.phys.AABB(STAGE).inflate(20)).forEach(e -> e.discard());
            spawn(p.level(), SomniumEntities.PARALYSIS_SENTINEL, -2, 5, 160);
            spawn(p.level(), SomniumEntities.DISTORTED_VEX, 1, 4, 200);
            spawn(p.level(), SomniumEntities.DISTORTED_VEX, 3, 5, 180).stun(p.level(), 200);
        });
        client.waitTicks(25);
        shot("sentinela_e_vex");
        server(p -> {
            p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, new net.minecraft.world.phys.AABB(STAGE).inflate(20)).forEach(e -> e.discard());
            spawn(p.level(), SomniumEntities.PENDULUM_SPECTER, 0, 5, 165);
        });
        client.waitTicks(70);
        shot("espectro_aviso");
        client.waitTicks(20);
        shot("espectro_rapido");
        server(p -> {
            p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, new net.minecraft.world.phys.AABB(STAGE).inflate(20)).forEach(e -> e.discard());
            for (int i = 0; i < 4; i++) {
                var stand = net.minecraft.world.entity.EntityTypes.ARMOR_STAND.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                stand.snapTo(STAGE.getX() + 2.5 - i * 1.6, STAGE.getY() + 1, STAGE.getZ() + 4, 180 * (1 - i % 2), 0);
                stand.setShowArms(true);
                stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(WakefulnessItems.HELMET));
                stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(i < 2 ? WakefulnessItems.CHESTPLATE : dev.somnium.registry.SomniumItems.CLOUD_MANTLE));
                stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(WakefulnessItems.LEGGINGS));
                stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(WakefulnessItems.BOOTS));
                stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(i == 0 ? WakefulnessItems.SWORD : WakefulnessItems.PICKAXE));
                p.level().addFreshEntity(stand);
            }
        });
        client.waitTicks(20);
        shot("conjunto_vigilia");
        server(p -> {
            clear(p.level());
            for (int i = 0; i < 4; i++) {
                var stand = net.minecraft.world.entity.EntityTypes.ARMOR_STAND.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                stand.snapTo(STAGE.getX() + 2.5 - i * 1.4, STAGE.getY() + 1, STAGE.getZ() + 3, 180 * (1 - i % 2), 0);
                stand.setShowArms(true);
                String metal = i < 2 ? "lunarite_" : "umbrite_";
                var pieces = java.util.Map.of(net.minecraft.world.entity.EquipmentSlot.HEAD, "helmet", net.minecraft.world.entity.EquipmentSlot.CHEST, "chestplate", net.minecraft.world.entity.EquipmentSlot.LEGS, "leggings",
                    net.minecraft.world.entity.EquipmentSlot.FEET, "boots", net.minecraft.world.entity.EquipmentSlot.MAINHAND, i % 2 == 0 ? "spear" : "sword");
                pieces.forEach((slot, piece) -> stand.setItemSlot(slot, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(dev.somnium.Somnium.id(metal + piece)))));
                p.level().addFreshEntity(stand);
            }
        });
        client.waitTicks(20);
        shot("conjuntos_minerios");
        server(p -> p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, new net.minecraft.world.phys.AABB(STAGE).inflate(20)).forEach(e -> e.discard()));
        world.getServer().runCommand("difficulty peaceful");
    }

    /** As quatro criaturas da trégua, com a IA ligada: o Olho e o Cuco reagem ao jogador de verdade. */
    private void tregua() {
        world.getServer().runCommand("difficulty normal");
        server(p -> {
            clear(stage(p));
            spawn(p.level(), SomniumEntities.MIST_RAM, -1.4, 4, 205);
            spawn(p.level(), SomniumEntities.SLEEPLESS_RAM, 1.4, 4, 155);
        });
        client.waitTicks(30);
        shot("carneiro_e_insone");
        server(p -> {
            clear(p.level());
            spawn(p.level(), SomniumEntities.SLEEPWALKER, -1.5, 4, 200);
            var awake = spawn(p.level(), SomniumEntities.SLEEPWALKER, 1.5, 4, 160);
            awake.hear(p.position());
            var ram = spawn(p.level(), SomniumEntities.SLEEPLESS_RAM, 0, 3, 180);
            ram.setNoAi(false);
            p.setGameMode(GameType.SURVIVAL);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 2000, 4, false, false));
        });
        client.waitTicks(16); // dentro do aviso de 20 ticks do Insone
        shot("sonambulo_e_insone_revelado");
        server(p -> {
            clear(p.level());
            var ram = spawn(p.level(), SomniumEntities.SLEEPLESS_RAM, 0, 4, 160);
            ram.hurtServer(p.level(), p.level().damageSources().playerAttack(p), 1);
        });
        client.waitTicks(60); // o aviso já acabou
        client.runOnClient(mc -> {
            boolean revealed = false;
            for (var entity : mc.level.entitiesForRendering()) if (entity instanceof dev.somnium.entity.SleeplessRam ram && ram.isRevealed()) revealed = true;
            check(revealed, "o cliente não vê o Insone revelado");
        });
        shot("insone_revelado_parado");
        server(p -> {
            clear(p.level());
            for (int y = 1; y <= 5; y++) p.level().setBlock(STAGE.offset(3, y, 7), SomniumBlocks.PARALYSIS_LOG.defaultBlockState(), 2);
            spawn(p.level(), SomniumEntities.BARK_EYE, 3, 6, 180).setNoAi(false);
            p.level().getEntitiesOfClass(dev.somnium.entity.BarkEye.class, new net.minecraft.world.phys.AABB(STAGE).inflate(20)).getFirst().attach(STAGE.offset(3, 2, 7), net.minecraft.core.Direction.NORTH);
            spawn(p.level(), SomniumEntities.CUCKOO, -2, 6, 180).setNoAi(false);
        });
        client.waitTicks(12);
        shot("olho_fechado_ou_abrindo_e_cuco");
        boolean leapt = false;
        for (int tick = 0; tick < 200 && !leapt; tick++) {
            client.waitTicks(1);
            leapt = client.computeOnClient(mc -> {
                for (var entity : mc.level.entitiesForRendering()) if (entity instanceof dev.somnium.entity.CuckooBird bird && bird.tickCount > 5) return true;
                return false;
            });
        }
        check(leapt, "o cliente não viu o pássaro");
        shot("olho_aberto_e_passaro");
        client.runOnClient(mc -> {
            int seen = 0;
            for (var entity : mc.level.entitiesForRendering()) {
                if (entity instanceof dev.somnium.entity.BarkEye eye) {
                    check(eye.isOpen(), "o cliente não vê o Olho aberto");
                    check(Math.abs(net.minecraft.util.Mth.wrapDegrees(eye.yBodyRot - 180)) < 1, "o corpo do Olho saiu da casca: " + eye.yBodyRot);
                    check(Math.abs(net.minecraft.util.Mth.wrapDegrees(eye.getYHeadRot() - eye.yBodyRot)) > 10, "a pupila não segue o jogador: " + eye.getYHeadRot());
                    seen++;
                }
                if (entity instanceof dev.somnium.entity.Cuckoo house) {
                    check(house.isOut() && Math.abs(net.minecraft.util.Mth.wrapDegrees(house.yBodyRot - house.getYRot())) < 1, "a casa: aberta " + house.isOut() + ", corpo " + house.yBodyRot + ", giro " + house.getYRot());
                    seen++;
                }
            }
            check(seen == 2, "o cliente vê " + seen + " de 2");
        });
        server(p -> {
            clear(p.level());
            for (int y = 1; y <= 5; y++) p.level().setBlock(STAGE.offset(3, y, 7), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            p.removeAllEffects();
            p.setHealth(20);
            p.setGameMode(GameType.CREATIVE);
        });
        world.getServer().runCommand("difficulty peaceful");
    }

    private static void clear(ServerLevel level) { level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(STAGE).inflate(24), e -> !(e instanceof net.minecraft.server.level.ServerPlayer)).forEach(e -> e.discard()); }

    private static dev.somnium.entity.CrawlingPhantom crawler(ServerPlayer player) {
        return player.level().getEntitiesOfClass(dev.somnium.entity.CrawlingPhantom.class, new net.minecraft.world.phys.AABB(STAGE).inflate(20)).getFirst();
    }

    private java.awt.image.BufferedImage shot(String name) {
        try {
            return javax.imageio.ImageIO.read(client.takeScreenshot(name).toFile());
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** Diferença média entre duas fotos no meio da tela, onde fica o mob. */
    private static double difference(java.awt.image.BufferedImage a, java.awt.image.BufferedImage b) {
        double sum = 0;
        for (int x = a.getWidth() * 3 / 10; x < a.getWidth() * 7 / 10; x++) for (int y = a.getHeight() / 2; y < a.getHeight() * 4 / 5; y++) {
            int p = a.getRGB(x, y), q = b.getRGB(x, y);
            for (int shift = 0; shift <= 16; shift += 8) sum += Math.abs((p >> shift & 255) - (q >> shift & 255));
        }
        return sum;
    }

    private int sandPixels(String name) {
        var image = shot(name);
        int found = 0;
        for (int x = 0; x < image.getWidth(); x++) for (int y = 0; y < image.getHeight(); y++) {
            int rgb = image.getRGB(x, y), r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
            if (r > 60 && r > g && g > b && r * 10 > b * 13) found++;
        }
        return found;
    }

    /** Sobe a coluna inteira sem tranco, sai pelo topo, cai de volta e chega ao chão sem dano. */
    private void updraft() {
        double floor = STAGE.getY() + 1;
        server(p -> {
            stage(p);
            p.setGameMode(GameType.SURVIVAL);
            p.setHealth(20);
            Updraft.spawn(p.level(), Vec3.atBottomCenterOf(STAGE.above()), 160);
        });
        double last = floor, top = floor;
        int reached = -1;
        for (int tick = 1; tick <= 150; tick++) {
            client.waitTicks(1);
            double y = client.computeOnClient(mc -> mc.player.getY());
            if (reached < 0) check(y >= last - 0.1, "recuou de " + last + " para " + y + " no tick " + tick);
            if (reached < 0 && y > floor + 23) reached = tick;
            top = Math.max(top, y);
            last = y;
        }
        check(reached > 0 && reached <= 120, "não chegou ao topo em 120 ticks: " + (top - floor));
        check(top > floor + Updraft.HEIGHT && last < top - 0.1, "não saiu pelo topo e voltou: topo " + (top - floor) + ", agora " + (last - floor));
        client.waitTicks(170);
        server(p -> check(p.onGround() && p.getHealth() == 20 && Math.abs(p.getY() - floor) < 0.1, "chegou ao chão com " + p.getHealth() + " de vida em y " + p.getY()));
    }

    /** Vista de quem está de pé no lugar mais aberto do bioma. */
    private void scenery(String biome, String name) {
        server(p -> {
            ServerLevel plane = p.level().getServer().getLevel(Somnium.INSOMNIA_PLANE);
            var area = biome.equals("broken_clock_abyss") ? NightmareBlocksGameTest.chunks(plane, 1, 2000, biome::equals).getFirst() : VegetationGameTest.findArea(plane, biome);
            BlockPos from = new BlockPos(area.x() * 16, 0, area.z() * 16), best = null;
            int most = -1;
            int[][] top = new int[96][96];
            for (int x = 0; x < 96; x++) for (int z = 0; z < 96; z++) {
                plane.getChunk((from.getX() + x) >> 4, (from.getZ() + z) >> 4);
                top[x][z] = plane.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, from.getX() + x, from.getZ() + z);
            }
            for (int x = 14; x < 82; x += 2) for (int z = 2; z < 60; z += 2) {
                if (top[x][z] < 64) continue;
                int score = 0;
                for (int dx = -12; dx <= 12; dx += 2) for (int dz = 2; dz <= 32; dz += 2) if (top[x + dx][z + dz] > 64 && Math.abs(top[x + dx][z + dz] - top[x][z]) <= 3) score++;
                boolean open = true;
                for (int dz = 0; dz < 7; dz++) for (int up = 0; up < 3; up++) open &= !plane.getBlockState(from.offset(x, top[x][z] + up, z + dz)).isSolidRender();
                if (open && score > most) { most = score; best = from.offset(x, top[x][z], z); }
            }
            p.setGameMode(GameType.SPECTATOR);
            p.teleportTo(plane, best.getX() + 0.5, best.getY() + 1, best.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
        });
        world.getConnection().waitForChunksRender();
        client.waitTicks(40);
        client.takeScreenshot("sonho_" + name);
    }

    /** Monta um piso limpo e põe o jogador de frente para ele. */
    private static ServerLevel stage(ServerPlayer player) {
        ServerLevel plane = player.level().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        for (BlockPos pos : BlockPos.betweenClosed(STAGE.offset(-8, 0, -8), STAGE.offset(8, 0, 12))) plane.setBlock(pos, SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState(), 2);
        player.teleportTo(plane, STAGE.getX() + 0.5, STAGE.getY() + 1, STAGE.getZ() + 0.5, java.util.Set.of(), 0, 15, true);
        return plane;
    }

    private static <T extends Mob> T spawn(ServerLevel level, EntityType<T> type, double x, double z, float yaw) {
        T mob = type.create(level, EntitySpawnReason.COMMAND);
        mob.snapTo(STAGE.getX() + 0.5 + x, STAGE.getY() + 1, STAGE.getZ() + 0.5 + z, yaw, 0);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
        mob.setNoAi(true);
        level.addFreshEntity(mob);
        return mob;
    }

    private void server(Consumer<ServerPlayer> action) {
        world.getServer().runOnServer(server -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
