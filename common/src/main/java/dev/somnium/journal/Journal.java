package dev.somnium.journal;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.google.common.collect.MapMaker;
import dev.somnium.Somnium;
import dev.somnium.platform.Registrar;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import dev.somnium.registry.SomniumTriggers;
import dev.somnium.travel.SomniumSavedData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatType;
import net.minecraft.stats.Stats;
import net.minecraft.stats.StatsCounter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** O que cada jogador já descobriu. Fica nas estatísticas do jogo, que são dele e não do livro, e o cliente as pede ao abrir. */
public final class Journal {
    public static final String AWAKENED = "awakened_weaver";

    public enum Kind { CREATURE, PLACE, BOSS }

    public enum State { UNKNOWN, SEEN, STUDIED }

    /** @param friendly criatura que se estuda tocando, e não derrotando */
    public record Page(String name, Kind kind, boolean friendly) {
        public @Nullable EntityType<?> type() { return kind == Kind.PLACE ? null : BuiltInRegistries.ENTITY_TYPE.getValue(Somnium.id(isAwakened() ? "nightmare_weaver" : name)); }

        /** É o mesmo Tecelão, de olhos abertos: a criatura não basta para saber de qual página se fala. */
        public boolean isAwakened() { return name.equals(AWAKENED); }
    }

    /** Na ordem em que o livro as mostra. */
    public static final List<Page> PAGES = Stream.of(
        pages(Kind.CREATURE, true, "mist_ram", "cloud_allay", "memory_firefly", "pillow_owl", "patched_bear"),
        pages(Kind.CREATURE, false, "sleepless_ram", "sleepwalker", "bark_eye", "cuckoo", "paralysis_sentinel", "crawling_phantom", "abyssal_phantom", "distorted_vex", "pendulum_specter"),
        pages(Kind.PLACE, false, "clearing", "allay_gazebo", "cloud_nursery", "empty_pen", "forgotten_bed", "statue_circle", "hanging_windmill", "lavender_maze", "watchmaker_workshop", "forgotten_observatory", "dawn_tower",
            "paralysis_crypt", "locked_room", "wardrobe_manor", "fallen_hand", "inverted_pendulum_tower", "broken_dial"),
        pages(Kind.BOSS, false, "waker", "bogeyman", "nightmare_weaver"),
        // No fim: o registro guarda a posição da última página, e as antigas não podem mudar de lugar.
        pages(Kind.PLACE, false, "false_clearing", "sand_castle"),
        pages(Kind.BOSS, false, "sandman"),
        pages(Kind.PLACE, false, "still_cathedral"),
        pages(Kind.BOSS, false, "blind_watchmaker"),
        pages(Kind.PLACE, false, "mirror_house"),
        pages(Kind.BOSS, false, "the_double", Journal.AWAKENED)).flatMap(Function.identity()).toList();

    /** As páginas soltas, de 1 a este número. */
    public static final int LOOSE = 9;

    private static final Map<String, Page> BY_NAME = PAGES.stream().collect(Collectors.toMap(Page::name, Function.identity()));
    private static final String SEEN = "seen", STUDIED = "studied", FOUGHT = "fought", LOST = "lost";
    /** O registro do jogo só reconhece o mesmo objeto que recebeu, não outro igual. */
    private static final Map<String, Identifier> IDS = new ConcurrentHashMap<>();
    /** O chefe que cada um está enfrentando. */
    private static final Map<Player, Fight> FIGHTS = new MapMaker().weakKeys().makeMap();
    private static final Identifier LATEST = Somnium.id("journal/latest");

    /** Tipo próprio: no tipo comum, a tela de Estatísticas listaria o nome de cada página ainda por descobrir. */
    private static StatType<Identifier> type;

    private record Fight(Page boss, ServerLevel level) {}

    private Journal() {}

    private static Stream<Page> pages(Kind kind, boolean friendly, String... names) { return Stream.of(names).map(name -> new Page(name, kind, friendly)); }

    public static void register(Registrar registrar) {
        type = registrar.register(BuiltInRegistries.STAT_TYPE, Somnium.id("journal"), () -> new StatType<>(BuiltInRegistries.CUSTOM_STAT, Component.translatable("stat_type.somnium_insomnia_plane.journal")));
        registrar.register(BuiltInRegistries.CUSTOM_STAT, LATEST, () -> LATEST);
        for (int i = 1; i <= LOOSE; i++) {
            Identifier id = loose(i);
            registrar.register(BuiltInRegistries.CUSTOM_STAT, id, () -> id);
        }
        for (Page page : PAGES) for (String mark : page.kind() == Kind.BOSS ? new String[] {SEEN, STUDIED, FOUGHT, LOST} : new String[] {SEEN, STUDIED}) {
            Identifier id = id(page, mark);
            registrar.register(BuiltInRegistries.CUSTOM_STAT, id, () -> id);
        }
    }

    private static Identifier id(Page page, String mark) { return IDS.computeIfAbsent(page.name() + "/" + mark, path -> Somnium.id("journal/" + path)); }

    private static Identifier loose(int number) { return IDS.computeIfAbsent("loose_" + number, path -> Somnium.id("journal/" + path)); }

    public static boolean hasLoose(StatsCounter stats, int number) { return stats.getValue(type.get(loose(number))) > 0; }

    /** @return a primeira página solta que falta, ou a última se não falta nenhuma */
    public static int missingLoose(StatsCounter stats) {
        for (int i = 1; i <= LOOSE; i++) if (!hasLoose(stats, i)) return i;
        return LOOSE;
    }

    static void keepLoose(ServerPlayer player, int number) {
        if (hasLoose(player.getStats(), number)) return;
        player.awardStat(type.get(loose(number)));
        checkComplete(player);
    }

    private static void checkComplete(ServerPlayer player) {
        var stats = player.getStats();
        if (hasLoose(stats, missingLoose(stats)) && PAGES.stream().allMatch(page -> state(stats, page) == State.STUDIED)) SomniumTriggers.JOURNAL_COMPLETE.trigger(player);
    }

    static boolean carried(Player player) { return player.getInventory().hasAnyMatching(stack -> stack.is(SomniumItems.DREAM_JOURNAL)); }

    /** @return nulo se o nome não tem página */
    public static @Nullable Page page(String name) { return BY_NAME.get(name); }

    public static @Nullable Page page(EntityType<?> type) {
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        Page page = id.getNamespace().equals(Somnium.MOD_ID) ? BY_NAME.get(id.getPath()) : null;
        return page == null || page.kind() == Kind.PLACE ? null : page;
    }

    public static State state(StatsCounter stats, Page page) {
        // As mortes que o jogo já contava valem: é o que um mundo de antes do Diário tem.
        if (has(stats, page, STUDIED) || page.type() != null && !page.isAwakened() && stats.getValue(Stats.ENTITY_KILLED.get(page.type())) > 0) return State.STUDIED;
        return has(stats, page, SEEN) || fought(stats, page) || lost(stats, page) ? State.SEEN : State.UNKNOWN;
    }

    /** Quantas vezes a página foi vista. */
    public static int count(StatsCounter stats, Page page) { return stats.getValue(type.get(id(page, SEEN))); }

    public static boolean fought(StatsCounter stats, Page boss) { return boss.kind() == Kind.BOSS && has(stats, boss, FOUGHT); }

    public static boolean lost(StatsCounter stats, Page boss) { return boss.kind() == Kind.BOSS && has(stats, boss, LOST); }

    private static boolean has(StatsCounter stats, Page page, String mark) { return stats.getValue(type.get(id(page, mark))) > 0; }

    /** @return a página mais nova, ou nulo se não há nenhuma */
    public static @Nullable Page latest(StatsCounter stats) {
        int index = stats.getValue(type.get(LATEST)) - 1;
        return index < 0 || index >= PAGES.size() ? null : PAGES.get(index);
    }

    public static void saw(ServerPlayer player, Page page) { mark(player, page, SEEN); }

    public static void study(ServerPlayer player, Page page) {
        if (has(player.getStats(), page, STUDIED)) return;
        mark(player, page, STUDIED);
        checkComplete(player);
    }

    /** O altar chama a cada tick para quem está na luta. */
    public static void fight(ServerPlayer player, Page boss) {
        if (!fought(player.getStats(), boss)) mark(player, boss, FOUGHT);
        FIGHTS.put(player, new Fight(boss, player.level()));
    }

    /** Perde na hora quem morre ou acorda: sem ninguém por perto a arena descarrega, e o altar nunca daria a luta por perdida. */
    public static void tick(ServerPlayer player) {
        Fight fight = FIGHTS.get(player);
        if (fight != null && (!player.isAlive() || player.level() != fight.level)) quit(player);
    }

    public static void quit(ServerPlayer player) {
        Fight fight = FIGHTS.remove(player);
        if (fight != null) lose(player, fight.boss);
    }

    public static void lose(ServerPlayer player, Page boss) { mark(player, boss, LOST); }

    /** A luta acabou sem vitória, para quem ainda está no jogo. */
    public static void lost(ServerLevel level, Collection<UUID> fighters, String boss) { online(level, fighters).forEach(player -> {
        FIGHTS.remove(player);
        lose(player, page(boss));
    }); }

    public static void won(ServerLevel level, Collection<UUID> fighters, String boss) { online(level, fighters).forEach(player -> {
        FIGHTS.remove(player);
        study(player, page(boss));
    }); }

    private static Stream<ServerPlayer> online(ServerLevel level, Collection<UUID> players) { return players.stream().map(level.getServer().getPlayerList()::getPlayer).filter(Objects::nonNull); }

    /** Só a primeira vez de cada marca é novidade, e só para quem ainda não sabia tudo. */
    private static void mark(ServerPlayer player, Page page, String mark) {
        // A morte já foi contada quando ela mesma estuda a página: aí só a marca diz se é novidade.
        boolean news = !has(player.getStats(), page, mark) && (mark.equals(STUDIED) || state(player.getStats(), page) != State.STUDIED);
        player.awardStat(type.get(id(page, mark)));
        if (!news) return;
        player.getStats().setValue(player, type.get(LATEST), PAGES.indexOf(page) + 1);
        if (!carried(player)) return;
        player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.journal.new"));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.4F, 1.3F);
    }

    /** O jogo contou uma morte causada por este jogador. */
    public static void onStat(ServerPlayer player, Stat<?> stat) {
        if (stat.getType() != Stats.ENTITY_KILLED) return;
        Page page = page((EntityType<?>) stat.getValue());
        if (page != null) study(player, page);
    }

    /** O que já era do jogador antes de haver Diário ou conquista. Roda ao entrar no jogo e ao abrir o livro, sem aviso. */
    public static void recall(ServerPlayer player) {
        var data = SomniumSavedData.get(player.level().getServer());
        if (data.hasBeatenWeaver(player.getUUID())) recall(player, SomniumEntities.NIGHTMARE_WEAVER);
        if (data.hasBeatenBogeyman(player.getUUID())) recall(player, SomniumEntities.BOGEYMAN);
        if (data.hasBeatenWaker(player.getUUID())) {
            recall(player, SomniumEntities.WAKER);
            SomniumTriggers.WAKER_DEFEATED.trigger(player);
        }
        if (data.hasBeatenSandman(player.getUUID())) {
            recall(player, SomniumEntities.SANDMAN);
            SomniumTriggers.SANDMAN_DEFEATED.trigger(player);
        }
        if (data.hasBeatenWatchmaker(player.getUUID())) {
            recall(player, SomniumEntities.BLIND_WATCHMAKER);
            SomniumTriggers.WATCHMAKER_DEFEATED.trigger(player);
        }
        if (data.hasBeatenDouble(player.getUUID())) {
            recall(player, SomniumEntities.THE_DOUBLE);
            SomniumTriggers.DOUBLE_DEFEATED.trigger(player);
        }
        if (data.hasBeatenAwakened(player.getUUID())) recall(player, page(AWAKENED));
        beatAll(player);
        checkComplete(player);
    }

    /** A do Desperto é só de quem também venceu todos os outros, em qualquer ordem. */
    public static void beatAll(ServerPlayer player) {
        var data = SomniumSavedData.get(player.level().getServer());
        if (data.hasBeatenAwakened(player.getUUID()) && data.missingBosses(player.getUUID()) == 0) SomniumTriggers.AWAKENED_DEFEATED.trigger(player);
    }

    private static void recall(ServerPlayer player, EntityType<?> boss) { recall(player, page(boss)); }

    private static void recall(ServerPlayer player, Page page) {
        if (!has(player.getStats(), page, STUDIED)) player.awardStat(type.get(id(page, STUDIED)));
    }
}
