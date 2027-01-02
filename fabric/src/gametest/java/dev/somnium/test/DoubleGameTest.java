package dev.somnium.test;

import java.util.List;

import dev.somnium.block.MirrorHubBlock;
import dev.somnium.boss.BossHost;
import dev.somnium.boss.mirror.DoubleRules;
import dev.somnium.boss.mirror.DoubleRules.Attack;
import dev.somnium.boss.mirror.Furniture;
import dev.somnium.boss.mirror.GlassShard;
import dev.somnium.boss.mirror.MirrorHubBlockEntity;
import dev.somnium.boss.mirror.TheDouble;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A luta com O Duplo numa sala de teste: só a moldura, ao longo de x. A porta fica ao sul. */
public class DoubleGameTest {
    static NightmareArena room(GameTestHelper helper, int slot) {
        var arena = NightmareArena.open(helper, slot);
        for (BlockPos pos : frame(arena)) arena.level().setBlock(pos, SomniumBlocks.MIRROR_PANE.defaultBlockState(), Block.UPDATE_CLIENTS);
        arena.level().setBlockAndUpdate(arena.floor().above(), SomniumBlocks.MIRROR_HUB.defaultBlockState().setValue(MirrorHubBlock.FACING, Direction.SOUTH));
        return arena;
    }

    private static Iterable<BlockPos> frame(NightmareArena arena) { return BlockPos.betweenClosed(arena.floor().offset(-12, 1, 0), arena.floor().offset(12, 5, 0)); }

    static MirrorHubBlockEntity hub(NightmareArena arena) { return (MirrorHubBlockEntity) arena.level().getBlockEntity(arena.floor().above()); }

    static TheDouble boss(NightmareArena arena) { return hub(arena).boss(); }

    /** Chamar em todo tick: toca a moldura em 5 e 20. A luta começa em 20. */
    static void wake(NightmareArena arena, ServerPlayer player, int now) { if (now == 5 || now == 20) SandmanGameTest.use(arena, player, arena.floor().above()); }

    static void hit(NightmareArena arena, ServerPlayer player, float damage) {
        boss(arena).damageCooldownTime = 0;
        boss(arena).hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), damage);
    }

    static Furniture standing(NightmareArena arena) { return boss(arena).furniture().stream().filter(piece -> piece.isStanding() && !piece.isHole()).findFirst().orElseThrow(); }

    /** Anda de um jeito que faça o reflexo dele tropeçar num móvel. */
    static void trip(NightmareArena arena, ServerPlayer player) { player.setPos(boss(arena).layout().mirror(standing(arena).position())); }

    static <T extends Entity> List<T> all(NightmareArena arena, Class<T> type) { return arena.level().getEntitiesOfClass(type, new AABB(arena.floor()).inflate(30)); }

    static void close(NightmareArena arena, ServerPlayer... players) {
        for (ServerPlayer player : players) TestPlayers.leave(player);
        for (BlockPos pos : frame(arena)) arena.level().removeBlock(pos, false);
        arena.close();
    }

    private static boolean near(Vec3 a, Vec3 b) { return a.distanceTo(b) < 0.1; }

    /** Antes da luta ele só imita, não sente nada, e pergunta uma vez. */
    @GameTest(maxTicks = 100)
    public void imitaEPergunta(GameTestHelper helper) {
        var arena = room(helper, 850);
        var player = arena.player(helper, 3, 6);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 4) {
                hit(arena, player, 7);
                log.append(near(boss(arena).position(), arena.at(3, 1, -6))).append(' ').append(boss(arena).getHealth() == boss(arena).getMaxHealth()).append(' ');
            }
            wake(arena, player, now);
            if (now == 7) log.append(hub(arena).state()).append(' ');
            if (now == 22) player.setPos(arena.at(-2, 1, 4));
            if (now != 24) return;
            int pieces = boss(arena).furniture().size();
            log.append(hub(arena).state()).append(' ').append(near(boss(arena).position(), arena.at(-2, 1, -4))).append(' ').append(pieces >= 3 && pieces <= 4).append(' ')
                .append(boss(arena).furniture().stream().allMatch(piece -> piece.getZ() < arena.at(0, 1, 0).z));
            close(arena, player);
            helper.assertTrue(log.toString().equals("true true READY FIGHTING true true true"), log.toString());
            helper.succeed();
        });
    }

    /** Um tropeço avisa, dois quebram o vidro: ele cai do lado do jogador, e os móveis somem. Depois do duelo, tudo recomeça. */
    @GameTest(maxTicks = 420)
    public void aQuebra(GameTestHelper helper) {
        var arena = room(helper, 851);
        var player = arena.player(helper, 0, 6);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 24) trip(arena, player);
            if (now == 27) {
                log.append(boss(arena).stumbles()).append(' ').append(boss(arena).act()).append(' ');
                trip(arena, player);
            }
            if (now == 30) {
                log.append(boss(arena).act()).append(' ').append(boss(arena).furniture().size()).append(' ');
                player.setPos(arena.at(0, 1, 6));
            }
            if (now == 50) log.append(boss(arena).isDueling()).append(' ').append(boss(arena).isStunned()).append(' ').append(boss(arena).layout().side(boss(arena).position())).append(' ');
            if (now > 80 && now < 235) boss(arena).stun(5);
            if (now != 300) return;
            log.append(boss(arena).isDueling()).append(' ').append(boss(arena).layout().side(boss(arena).position())).append(' ').append(boss(arena).furniture().size() >= 3);
            close(arena, player);
            helper.assertTrue(log.toString().equals("1 STUMBLE CROSS 0 true true 1 false -1 true"), log.toString());
            helper.succeed();
        });
    }

    /** Um buraco no piso vale por dois tropeços. Ele nem sempre está lá: troca de lado até aparecer um. */
    @GameTest(maxTicks = 300)
    public void oBuraco(GameTestHelper helper) {
        var arena = room(helper, 852);
        var player = arena.player(helper, 0, 6);
        boolean[] fell = {false};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now < 24) return;
            if (fell[0]) {
                boolean broke = boss(arena).act() == TheDouble.Act.CROSS;
                close(arena, player);
                helper.assertTrue(broke, "o buraco não o derrubou");
                helper.succeed();
                return;
            }
            var hole = boss(arena).furniture().stream().filter(Furniture::isHole).findFirst();
            if (hole.isPresent()) {
                player.setPos(boss(arena).layout().mirror(hole.get().position()));
                fell[0] = true;
            } else if (now % 3 == 0) player.setPos(boss(arena).layout().mirror(player.position()));
        });
    }

    /** Pela moldura ele quase não sente, e devolve a quem ele reflete; ao aliado, não. No duelo, sente tudo. */
    @GameTest(maxTicks = 160)
    public void danoPelaMoldura(GameTestHelper helper) {
        var arena = room(helper, 853);
        var player = arena.player(helper, 0, 5);
        var ally = arena.player(helper, 4, 11);
        var log = new StringBuilder();
        float[] lost = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now < 24) player.setHealth(20);
            wake(arena, player, now);
            if (now == 24) {
                float before = boss(arena).getHealth();
                hit(arena, player, 10);
                lost[0] = before - boss(arena).getHealth();
                hit(arena, ally, 10);
                log.append(player.getHealth()).append(' ').append(ally.getHealth()).append(' ');
                trip(arena, player);
            }
            if (now == 27) trip(arena, player);
            if (now == 30) player.setPos(arena.at(0, 1, 5));
            if (now != 50) return;
            float before = boss(arena).getHealth();
            hit(arena, player, 10);
            float full = before - boss(arena).getHealth();
            log.append(lost[0] > 0.5 && full > lost[0] * 3.5).append(' ').append(player.getHealth());
            close(arena, player, ally);
            helper.assertTrue(log.toString().equals("17.0 20.0 true 17.0"), log + " (" + lost[0] + ", " + full + ")");
            helper.succeed();
        });
    }

    /** O que ele mostra vestir não existe: nada cai, nem com /kill, e ele não tem nada nas mãos. */
    @GameTest(maxTicks = 80)
    public void nadaCai(GameTestHelper helper) {
        var arena = room(helper, 854);
        var player = arena.player(helper, 0, 5);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        boolean[] bare = {false};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 5 || now == 20) hub(arena).touch(arena.level(), player);
            if (now == 25) {
                bare[0] = java.util.Arrays.stream(EquipmentSlot.values()).allMatch(slot -> boss(arena).getItemBySlot(slot).isEmpty());
                boss(arena).kill(arena.level());
            }
            if (now != 50) return;
            int items = all(arena, ItemEntity.class).size();
            close(arena, player);
            helper.assertTrue(bare[0] && items == 0, "mãos vazias " + bare[0] + ", itens no chão " + items);
            helper.succeed();
        });
    }

    /** Gente e itens não atravessam a moldura; flechas, sim. */
    @GameTest(maxTicks = 60)
    public void aMoldura(GameTestHelper helper) {
        var arena = room(helper, 855);
        var player = arena.player(helper, 0, 5);
        AABB there = new AABB(arena.at(5, 1.5, 0), arena.at(5, 2, 0)).inflate(0.2);
        var arrow = EntityTypes.ARROW.create(arena.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        var item = new ItemEntity(arena.level(), 0, 0, 0, new ItemStack(Items.APPLE));
        boolean stops = !arena.level().noCollision(player, there) && !arena.level().noCollision(item, there), lets = arena.level().noCollision(arrow, there);
        close(arena, player);
        helper.assertTrue(stops && lets, "segura gente e itens " + stops + ", deixa a flecha " + lets);
        helper.succeed();
    }

    /** Aos 60% de vida os dois mudam de lado, sem dano; um golpe num móvel o faz tropeçar e o vidro quebra. */
    @GameTest(maxTicks = 200)
    public void aTroca(GameTestHelper helper) {
        var arena = room(helper, 856);
        var player = arena.player(helper, 0, 6);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now < 61) player.setHealth(20);
            wake(arena, player, now);
            if (now == 22) boss(arena).setHealth(boss(arena).getMaxHealth() * 0.59F);
            if (now == 62) log.append(boss(arena).attack() == Attack.SWAP).append(' ');
            if (now == 110) {
                log.append(boss(arena).act()).append(' ').append(boss(arena).layout().side(player.position())).append(' ').append(boss(arena).layout().side(boss(arena).position())).append(' ').append(player.getHealth()).append(' ');
                Furniture piece = standing(arena);
                log.append(boss(arena).drag(player.position()).length() > 0).append(' ').append(piece.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1)).append(' ');
            }
            if (now != 112) return;
            log.append(boss(arena).act()).append(' ').append(boss(arena).furniture().size());
            close(arena, player);
            helper.assertTrue(log.toString().equals("true LEAD -1 1 20.0 true true CROSS 0"), log.toString());
            helper.succeed();
        });
    }

    /** Levado contra dois móveis, o jogador volta ao lado dele, e fora da Troca um golpe não derruba nada. */
    @GameTest(maxTicks = 200)
    public void aTrocaPerdida(GameTestHelper helper) {
        var arena = room(helper, 857);
        var player = arena.player(helper, 0, 6);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 22) {
                log.append(standing(arena).hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1)).append(' ');
                boss(arena).lead(arena.level());
            }
            if (now == 25 || now == 28) player.setPos(standing(arena).position());
            if (now != 31) return;
            log.append(boss(arena).act()).append(' ').append(boss(arena).layout().side(player.position())).append(' ').append(boss(arena).layout().side(boss(arena).position()));
            close(arena, player);
            helper.assertTrue(log.toString().equals("false REFLECT 1 -1"), log.toString());
            helper.succeed();
        });
    }

    /** Vencido, não morre: abre os olhos, some na luz e descansa. Nem os cacos que já voavam ferem. */
    @GameTest(maxTicks = 260)
    public void derrota(GameTestHelper helper) {
        var arena = room(helper, 858);
        var player = arena.player(helper, 0, 6);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now < 52) player.setHealth(20);
            wake(arena, player, now);
            if (now == 24) boss(arena).begin(Attack.SHARDS);
            if (now == 24 + DoubleRules.warning(Attack.SHARDS) + 3) {
                log.append(all(arena, GlassShard.class).isEmpty()).append(' '); // os cacos já voam
                boss(arena).setHealth(1);
                hit(arena, player, 200);
                player.setHealth(20);
            }
            if (now == 54) log.append(hub(arena).state()).append(' ').append(boss(arena).act()).append(' ').append(boss(arena).furniture().size()).append(' ').append(boss(arena).isInvisible()).append(' ');
            if (now == 160) SandmanGameTest.use(arena, player, arena.floor().above());
            if (now != 200) return;
            log.append(hub(arena).state()).append(' ').append(boss(arena).isInvisible()).append(' ').append(player.getHealth()).append(' ').append(all(arena, TheDouble.class).size());
            close(arena, player);
            helper.assertTrue(log.toString().equals("false RESTING REST 0 false RESTING true 20.0 1"), log.toString());
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 400)
    public void salaVazia(GameTestHelper helper) {
        var arena = room(helper, 859);
        var player = arena.player(helper, 0, 6);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 25) {
                hit(arena, player, 50);
                player.setPos(arena.at(0, 1, 18));
            }
            if (now == 200) log.append(hub(arena).state()).append(' ');
            if (now != 25 + BossHost.LEAVE_TICKS + 10) return;
            log.append(hub(arena).state()).append(' ').append(boss(arena).getHealth() == boss(arena).getMaxHealth()).append(' ').append(all(arena, Furniture.class).size());
            close(arena, player);
            helper.assertTrue(log.toString().equals("FIGHTING READY true 0"), log.toString());
            helper.succeed();
        });
    }

    /** De um pilar a que os golpes dele não chegam, ninguém o fere. */
    @GameTest(maxTicks = 80)
    public void pilar(GameTestHelper helper) {
        var arena = room(helper, 860);
        var player = arena.player(helper, 0, 5);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now != 25) return;
            float before = boss(arena).getHealth();
            player.setPos(arena.at(0, 1 + DoubleRules.TOP + 0.1, 5));
            hit(arena, player, 10);
            boolean safe = boss(arena).getHealth() == before;
            player.setPos(arena.at(0, DoubleRules.TOP, 5));
            hit(arena, player, 10);
            boolean reached = boss(arena).getHealth() < before;
            close(arena, player);
            helper.assertTrue(safe && reached, "a salvo no alto " + safe + ", ao alcance embaixo " + reached);
            helper.succeed();
        });
    }

    /** Sem ninguém tropeçar, um móvel brilha; e se ele cai, outro brilha no lugar. */
    @GameTest(maxTicks = 520)
    public void aDica(GameTestHelper helper) {
        var arena = room(helper, 861);
        var player = arena.player(helper, 0, 6);
        var log = new StringBuilder();
        boolean[] hole = {false};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 400) log.append(lit(arena).size()).append(' ');
            if (now == 425) {
                log.append(lit(arena).size()).append(' ');
                Furniture piece = lit(arena).getFirst();
                hole[0] = piece.isHole(); // esse sozinho quebra o vidro
                player.setPos(boss(arena).layout().mirror(piece.position()));
            }
            if (now != 428) return;
            log.append(lit(arena).size());
            close(arena, player);
            helper.assertTrue(log.toString().equals(hole[0] ? "0 1 0" : "0 1 1"), log.toString());
            helper.succeed();
        });
    }

    private static List<Furniture> lit(NightmareArena arena) { return boss(arena).furniture().stream().filter(piece -> piece.isStanding() && piece.isLit()).toList(); }

    /** Quem vence do lado sem porta volta para o lado dela, e a experiência também. */
    @GameTest(maxTicks = 120)
    public void venceuDoOutroLado(GameTestHelper helper) {
        var arena = room(helper, 862);
        var player = arena.player(helper, 0, 6);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 22) boss(arena).lead(arena.level());
            if (now == 25) standing(arena).hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1);
            if (now != 50) return;
            var layout = boss(arena).layout();
            boolean there = boss(arena).isDueling() && layout.side(player.position()) == -1;
            boss(arena).setHealth(1);
            hit(arena, player, 200);
            int side = layout.side(player.position());
            var orbs = all(arena, net.minecraft.world.entity.ExperienceOrb.class);
            boolean near = !orbs.isEmpty() && orbs.stream().allMatch(orb -> layout.side(orb.position()) == 1);
            close(arena, player);
            helper.assertTrue(there && side == 1 && near, "duelo do outro lado " + there + ", lado no fim " + side + ", experiência do lado da porta " + near);
            helper.succeed();
        });
    }

    /** Depois de um duelo do lado sem porta, o reflexo recomeça com o jogador do lado dela. */
    @GameTest(maxTicks = 340)
    public void voltaDepoisDoDuelo(GameTestHelper helper) {
        var arena = room(helper, 863);
        var player = arena.player(helper, 0, 6);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 22) boss(arena).lead(arena.level());
            if (now == 25) standing(arena).hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1);
            if (now > 60 && now < 235) boss(arena).stun(5);
            if (now != 300) return;
            var layout = boss(arena).layout();
            String sides = boss(arena).isDueling() + " " + layout.side(player.position()) + " " + layout.side(boss(arena).position());
            close(arena, player);
            helper.assertTrue(sides.equals("false 1 -1"), sides);
            helper.succeed();
        });
    }

    /** No duelo, do outro lado do vidro ele também quase não sente. */
    @GameTest(maxTicks = 120)
    public void dueloPeloVidro(GameTestHelper helper) {
        var arena = room(helper, 864);
        var player = arena.player(helper, 0, 6);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 24 || now == 27) trip(arena, player);
            if (now == 30) player.setPos(arena.at(0, 1, 6));
            if (now != 50) return;
            float full = boss(arena).getHealth();
            hit(arena, player, 10);
            full -= boss(arena).getHealth();
            player.setPos(arena.at(0, 1, -2));
            float across = boss(arena).getHealth();
            hit(arena, player, 10);
            across -= boss(arena).getHealth();
            boolean dueling = boss(arena).isDueling();
            close(arena, player);
            helper.assertTrue(dueling && across > 0 && full > across * 3.5, "do lado dele " + full + ", pelo vidro " + across);
            helper.succeed();
        });
    }

    /** Sair pela porta no último instante não desfaz o que já foi anunciado, nem gasta a Troca. */
    @GameTest(maxTicks = 240)
    public void sairNoFimNaoLivra(GameTestHelper helper) {
        var arena = room(helper, 865);
        var player = arena.player(helper, 0, 12);
        var log = new StringBuilder();
        boolean[] led = {false};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 22) boss(arena).begin(Attack.SHARDS);
            if (now == 40) player.setPos(arena.at(0, 1, 15));
            if (now == 48) log.append(boss(arena).attack()).append(' ').append(all(arena, GlassShard.class).size()).append(' ');
            if (now == 70) {
                player.setPos(arena.at(0, 1, 6));
                boss(arena).setHealth(boss(arena).getMaxHealth() * 0.59F);
            }
            if (now == 80) boss(arena).begin(Attack.SWAP);
            if (now == 110) player.setPos(arena.at(0, 1, 15));
            if (now == 125) player.setPos(arena.at(0, 1, 6));
            if (now > 126 && now < 215) led[0] |= boss(arena).isLeading();
            if (now != 215) return;
            log.append(led[0]);
            close(arena, player);
            helper.assertTrue(log.toString().equals("SHARDS 5 true"), log.toString());
            helper.succeed();
        });
    }

    /** Em grupo, depois da Troca só um está com ele: é a esse que ele persegue, mesmo com um aliado mais perto, do outro lado do vidro. */
    @GameTest(maxTicks = 160)
    public void miraEmQuemEstaComEle(GameTestHelper helper) {
        var arena = room(helper, 981);
        var player = arena.player(helper, 0, 6);
        var ally = arena.player(helper, 4, 11);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            ally.setHealth(20);
            wake(arena, player, now);
            if (now == 22) boss(arena).lead(arena.level());
            if (now == 25) standing(arena).hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1);
            if (now < 50 || now > 52) return;
            var layout = boss(arena).layout();
            if (now == 50) player.setPos(layout.at(layout.along(boss(arena).position()) > 0 ? -9 : 9, -10));
            ally.setPos(layout.at(layout.along(boss(arena).position()), 1));
            if (now != 52) return;
            String got = boss(arena).isDueling() + " " + layout.side(player.position()) + " " + layout.side(ally.position()) + " " + (boss(arena).distanceTo(ally) < boss(arena).distanceTo(player)) + " " + (boss(arena).target() == player);
            close(arena, player, ally);
            helper.assertTrue(got.equals("true -1 1 true true"), got);
            helper.succeed();
        });
    }

    /** Só quem ele reflete muda de lado, e a flecha de um aliado, pela moldura, derruba o móvel que o faz tropeçar. */
    @GameTest(maxTicks = 160)
    public void oAliadoAjudaNaTroca(GameTestHelper helper) {
        var arena = room(helper, 982);
        var player = arena.player(helper, 0, 6);
        var ally = arena.player(helper, 4, 11);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            ally.setHealth(20);
            wake(arena, player, now);
            if (now == 22) boss(arena).lead(arena.level());
            if (now == 25) {
                var layout = boss(arena).layout();
                log.append(layout.side(player.position())).append(' ').append(layout.side(ally.position())).append(' ');
                Vec3 piece = standing(arena).getBoundingBox().getCenter(), from = new Vec3(piece.x, piece.y, layout.at(0, 1).z);
                var arrow = new net.minecraft.world.entity.projectile.arrow.Arrow(arena.level(), ally, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
                arrow.setPos(from);
                arrow.setNoGravity(true);
                arrow.setDeltaMovement(piece.subtract(from).normalize().scale(1.5));
                arena.level().addFreshEntity(arrow);
            }
            if (now != 38) return;
            log.append(boss(arena).act());
            close(arena, player, ally);
            helper.assertTrue(log.toString().equals("-1 1 CROSS"), log.toString());
            helper.succeed();
        });
    }

    /** Se quem ele reflete morre, no reflexo ou na Troca, ele passa a refletir outro, e a luta segue. */
    @GameTest(maxTicks = 160)
    public void refleteOutroSeUmMorre(GameTestHelper helper) {
        var arena = room(helper, 983);
        var first = arena.player(helper, 0, 4);
        var second = arena.player(helper, 4, 7);
        var third = arena.player(helper, -4, 10);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            wake(arena, first, now);
            if (now == 22) {
                log.append(boss(arena).reflected() == first).append(' ');
                first.setHealth(0);
            }
            if (now == 25) {
                log.append(boss(arena).reflected() == second).append(' ');
                boss(arena).lead(arena.level());
            }
            if (now == 27) {
                log.append(boss(arena).act()).append(' ');
                second.setHealth(0);
            }
            if (now != 30) return;
            log.append(boss(arena).reflected() == third).append(' ').append(boss(arena).act()).append(' ').append(hub(arena).state());
            close(arena, first, second, third);
            helper.assertTrue(log.toString().equals("true true LEAD true REFLECT FIGHTING"), log.toString());
            helper.succeed();
        });
    }

    /** A vida cresce com o grupo até o teto, e cada um dos três recebe a sua parte, uma vez só. */
    @GameTest(maxTicks = 160)
    public void vidaEPremioEmGrupo(GameTestHelper helper) {
        var arena = room(helper, 984);
        ServerPlayer[] players = {arena.player(helper, 0, 4), arena.player(helper, 4, 7), arena.player(helper, -4, 10)};
        var log = new StringBuilder().append(dev.somnium.boss.mirror.DoubleRules.maxHealth(2)).append(' ');
        WeaverGameTest.ticks(helper, now -> {
            wake(arena, players[0], now);
            if (now == 24) {
                log.append(boss(arena).getMaxHealth());
                boss(arena).setHealth(1);
                hit(arena, players[1], 200);
            }
            if (now != 30) return;
            for (ServerPlayer player : players) log.append(' ').append(hub(arena).claim(player)).append(' ').append(hub(arena).claim(player));
            close(arena, players);
            helper.assertTrue(log.toString().equals("900.0 1024.0 true false true false true false"), log.toString());
            helper.succeed();
        });
    }
}
