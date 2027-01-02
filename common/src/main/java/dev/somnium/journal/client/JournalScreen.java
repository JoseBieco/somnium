package dev.somnium.journal.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.InputConstants;
import dev.somnium.Somnium;
import dev.somnium.boss.AwakenedRules;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.journal.Journal;
import dev.somnium.journal.Journal.Kind;
import dev.somnium.journal.Journal.Page;
import dev.somnium.journal.Journal.State;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.StatsCounter;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** O Diário aberto. Tudo cabe em 320×240, a menor área que o jogo garante. */
public class JournalScreen extends Screen {
    /** A última aba é a das pistas, que não tem páginas próprias. */
    private static final int CHAPTERS = 4, CLUES = 3;
    private static final int WIDTH = 320, HEIGHT = 240;
    /** As linhas do papel, e quantas cabem em cada página. */
    static final int LINE = 11, FIRST_LINE = 43, LINES = 13, TEXT_WIDTH = 116;
    private static final int LEFT = 30, RIGHT = 165, MIDDLE = 88, SPINE = 156, SHEET_TOP = 27, SHEET_WIDTH = 133, SHEET_HEIGHT = 186;
    private static final int TURN_TICKS = 6, START_SPIN = -25;
    private static final int INK = 0xFF423254, SOFT = 0xFF7A6680, ACCENT = 0xFFA83C5A, PAPER = 0xFFFAF2E2;
    private static final Identifier BOOK = Somnium.id("textures/gui/journal/book.png"), PARTS = Somnium.id("textures/gui/journal/parts.png");
    private static final int PARTS_SIZE = 64;

    /** Asas, galhos e anéis que passam da caixa de colisão. */
    private static final Map<String, Float> BIGGER_THAN_BOX = Map.of("nightmare_weaver", 0.68F, Journal.AWAKENED, 0.6F, "pillow_owl", 0.8F, "bark_eye", 0.85F, "abyssal_phantom", 0.85F, "sleepwalker", 0.82F, "cuckoo", 0.85F, "pendulum_specter", 0.92F, "sandman", 0.72F, "blind_watchmaker", 0.8F);

    /** Onde o livro foi fechado. */
    private static int chapter;
    private static final int[] INDEX = {-1, -1, -1, -1};
    private static @Nullable Page newest;

    private final List<Mark> marks = new ArrayList<>();
    private final boolean stay;
    private int left, top, age, turning, direction;
    private Spread shown, before;
    private float spin = START_SPIN;
    private @Nullable Entity model;
    private @Nullable Page modelOf;
    private @Nullable Component told;

    /** O que está escrito nas duas páginas abertas. */
    private record Spread(int chapter, int index) {}

    /** Um pedaço de texto da página direita. */
    private record Line(Component text, int color) {}

    /** @param stay fica na página pedida, mesmo havendo outra mais nova */
    public JournalScreen(boolean stay) {
        super(Component.translatable("item.somnium_insomnia_plane.dream_journal"));
        this.stay = stay;
    }

    /** @param loose como em {@link dev.somnium.journal.JournalItem#screen} */
    public static void open(int loose) {
        if (loose != 0) {
            chapter = CLUES;
            INDEX[CLUES] = ((loose > 0 ? loose : Journal.missingLoose(Minecraft.getInstance().player.getStats())) + 1) / 2;
        }
        Minecraft.getInstance().gui.setScreen(new JournalScreen(loose != 0));
    }

    // As páginas

    private static List<Page> pages(int chapter) { return chapter == CLUES ? List.of() : Journal.PAGES.stream().filter(page -> page.kind().ordinal() == chapter).toList(); }

    private static @Nullable Page page(Spread at) { return at.chapter == CLUES ? null : pages(at.chapter).get(at.index); }

    /** Nas pistas, o próximo passo e depois as soltas, duas a duas. */
    private static int size(int chapter) { return chapter == CLUES ? 1 + (Journal.LOOSE + 1) / 2 : pages(chapter).size(); }

    private StatsCounter stats() { return minecraft.player.getStats(); }

    private static Component chapterName(int chapter) { return Component.translatable("journal.somnium_insomnia_plane.chapter." + chapter); }

    private static boolean written(String key) { return Language.getInstance().has(key); }

    private static String key(Page page, String part) { return "journal.somnium_insomnia_plane." + page.name() + "." + part; }

    static Component name(Page page) { return Component.translatable(page.kind() == Kind.PLACE ? key(page, "name") : page.type().getDescriptionId() + (page.isAwakened() ? ".awake" : "")); }

    /** O texto que este estado já libera, e nada além. O Narrador lê o mesmo. */
    static List<Component> text(StatsCounter stats, Page page) { return lines(stats, page).stream().map(Line::text).toList(); }

    private static List<Line> lines(StatsCounter stats, Page page) {
        var lines = new ArrayList<Line>();
        State state = Journal.state(stats, page);
        if (state == State.UNKNOWN) {
            lines.add(new Line(Component.translatable("journal.somnium_insomnia_plane.blank"), SOFT));
            return lines;
        }
        boolean all = state == State.STUDIED;
        lines.add(new Line(Component.translatable(key(page, "quote")), INK));
        // O bando tem 1 de vida só porque o jogo exige alguma: nada o fere.
        if (page.type() != null && !page.name().equals("memory_firefly") && (all || Journal.fought(stats, page))) lines.add(new Line(numbers(page), ACCENT));
        if (page.kind() == Kind.BOSS && (all || Journal.lost(stats, page))) lines.add(new Line(Component.translatable(key(page, "rule")), INK));
        if (all) {
            if (written(key(page, "drops"))) lines.add(new Line(Component.translatable("journal.somnium_insomnia_plane.drops", Component.translatable(key(page, "drops"))), INK));
            lines.add(new Line(Component.translatable(key(page, "tip")), INK));
            if (written(key(page, "letter"))) lines.add(new Line(Component.translatable(key(page, "letter")), ACCENT));
        }
        return lines;
    }

    /** Vêm dos atributos, para nunca discordarem do jogo. Os chefes ferem por ataque, não pelo atributo. */
    @SuppressWarnings("unchecked")
    private static Component numbers(Page page) {
        var attributes = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) page.type());
        int life = Mth.floor(page.isAwakened() ? AwakenedRules.maxHealth(1) : attributes.getBaseValue(Attributes.MAX_HEALTH));
        if (page.kind() == Kind.BOSS || page.friendly()) return Component.translatable("journal.somnium_insomnia_plane.life", life);
        return Component.translatable("journal.somnium_insomnia_plane.life_and_damage", life, Mth.floor(attributes.getBaseValue(Attributes.ATTACK_DAMAGE)));
    }

    private Component caption(Page page) {
        State state = Journal.state(stats(), page);
        Component name = Component.translatable("journal.somnium_insomnia_plane.state." + state.name().toLowerCase(java.util.Locale.ROOT));
        int count = Journal.count(stats(), page);
        return count == 0 ? name : Component.translatable("journal.somnium_insomnia_plane.count", count, name);
    }

    /** A primeira pista cuja condição ainda não se cumpriu. */
    private Component clue() {
        String[][] steps = {{"clearing"}, {"allay_gazebo", "hanging_windmill"}, {"forgotten_observatory"}, {"paralysis_sentinel"}, {"broken_dial"}, {"nightmare_weaver"}, {Journal.AWAKENED}};
        for (int i = 0; i < steps.length; i++) {
            boolean done = java.util.stream.Stream.of(steps[i]).map(Journal::page).anyMatch(page -> page.kind() == Kind.PLACE ? Journal.state(stats(), page) != State.UNKNOWN : Journal.state(stats(), page) == State.STUDIED);
            if (!done) return Component.translatable("journal.somnium_insomnia_plane.clue." + i);
        }
        return Component.translatable("journal.somnium_insomnia_plane.clue.end");
    }

    private static Component looseTitle(int number) { return Component.translatable("journal.somnium_insomnia_plane.loose", number); }

    private Line loose(int number) { return Journal.hasLoose(stats(), number) ? new Line(Component.translatable("journal.somnium_insomnia_plane.loose." + number), INK) : new Line(Component.translatable("journal.somnium_insomnia_plane.loose.missing"), SOFT); }

    private List<Line> tallies() {
        var lines = new ArrayList<Line>();
        for (int i = 0; i < CLUES; i++) lines.add(new Line(tally(i), INK));
        long found = java.util.stream.IntStream.rangeClosed(1, Journal.LOOSE).filter(number -> Journal.hasLoose(stats(), number)).count();
        lines.add(new Line(Component.translatable("journal.somnium_insomnia_plane.loose.tally", found, Journal.LOOSE), INK));
        return lines;
    }

    private Component tally(int chapter) {
        var pages = pages(chapter);
        long known = pages.stream().filter(page -> Journal.state(stats(), page) != State.UNKNOWN).count();
        return Component.translatable("journal.somnium_insomnia_plane.tally", chapterName(chapter), known, pages.size());
    }

    // Abrir, virar, fechar

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        if (shown == null) shown = before = new Spread(chapter, remembered(chapter));
        marks.clear();
        for (int i = 0; i < CHAPTERS; i++) marks.add(addRenderableWidget(new Mark(left + 294, top + 34 + i * 40, 22, 30, i)));
        marks.add(addRenderableWidget(new Mark(left + 28, top + 191, 16, 16, Mark.BACK)));
        marks.add(addRenderableWidget(new Mark(left + 270, top + 191, 16, 16, Mark.NEXT)));
        refresh();
    }

    private void refresh() {
        marks.get(Mark.BACK).show(shown.index > 0);
        marks.get(Mark.NEXT).show(shown.index < size(shown.chapter) - 1);
    }

    @Override
    public void tick() {
        // Só agora: a tela abre antes de o uso do item sair para o servidor, e a resposta viria sem o que ele acabou de guardar.
        if (age++ == 0) minecraft.getConnection().send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
        if (turning > 0) turning--;
        if (model != null) model.tickCount++;
        // As estatísticas chegam pouco depois de abrir: se há página nova, o livro se abre nela.
        Page latest = Journal.latest(stats());
        if (!stay && age <= 40 && latest != null && latest != newest) {
            newest = latest;
            go(latest.kind().ordinal(), pages(latest.kind().ordinal()).indexOf(latest), false);
        }
        if (age > 40) return;
        // O Narrador leu a página antes de o progresso chegar.
        Component now = getNarrationMessage();
        if (told != null && !now.equals(told)) triggerImmediateNarration(true);
        told = now;
    }

    private void goChapter(int to) { go(to, remembered(to), true); }

    /** Onde esta aba ficou. Na primeira vez, a primeira página que já se conhece. */
    private int remembered(int chapter) {
        if (INDEX[chapter] >= 0) return INDEX[chapter];
        var pages = pages(chapter);
        for (int i = 0; i < pages.size(); i++) if (Journal.state(stats(), pages.get(i)) != State.UNKNOWN) return i;
        return 0;
    }

    private void go(int toChapter, int toIndex, boolean turn) {
        int last = size(toChapter) - 1;
        Spread next = new Spread(toChapter, Math.clamp(toIndex, 0, last));
        if (next.equals(shown)) return;
        direction = next.chapter != shown.chapter ? Integer.signum(next.chapter - shown.chapter) : Integer.signum(next.index - shown.index);
        before = shown;
        shown = next;
        chapter = next.chapter;
        INDEX[chapter] = next.index;
        // Quem desliga as distorções da tela também não quer a folha passando.
        turning = turn && minecraft.options.screenEffectScale().get() > 0 ? TURN_TICKS : 0;
        spin = START_SPIN;
        refresh();
        if (!turn) return;
        told = null;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1, 1));
        triggerImmediateNarration(true);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isLeft() || event.key() == InputConstants.KEY_PAGEUP) go(shown.chapter, shown.index - 1, true);
        else if (event.isRight() || event.key() == InputConstants.KEY_PAGEDOWN) go(shown.chapter, shown.index + 1, true);
        else if (event.isUp()) goChapter(Math.floorMod(shown.chapter - 1, CHAPTERS));
        else if (event.isDown()) goChapter((shown.chapter + 1) % CHAPTERS);
        else if (minecraft.options.keyInventory.matches(event)) onClose();
        else return super.keyPressed(event);
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double across, double along) {
        if (along != 0) go(shown.chapter, shown.index - (int) Math.signum(along), true);
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double across, double along) {
        if (event.x() < left + SPINE) spin += (float) across * 2;
        return super.mouseDragged(event, across, along);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public Component getNarrationMessage() {
        MutableComponent message = Component.empty().append(title).append(CommonComponents.NARRATION_SEPARATOR).append(chapterName(shown.chapter));
        Page page = page(shown);
        message.append(CommonComponents.NARRATION_SEPARATOR).append(pageNumber(shown)).append(CommonComponents.NARRATION_SEPARATOR);
        if (page == null) {
            if (shown.index == 0) {
                message.append(clue());
                for (Line line : tallies()) message.append(CommonComponents.NARRATION_SEPARATOR).append(line.text);
            } else for (int number = shown.index * 2 - 1; number <= Math.min(Journal.LOOSE, shown.index * 2); number++)
                message.append(looseTitle(number)).append(CommonComponents.NARRATION_SEPARATOR).append(loose(number).text).append(CommonComponents.NARRATION_SEPARATOR);
            return message;
        }
        if (Journal.state(stats(), page) != State.UNKNOWN) message.append(name(page)).append(CommonComponents.NARRATION_SEPARATOR);
        message.append(caption(page));
        for (Component line : text(stats(), page)) message.append(CommonComponents.NARRATION_SEPARATOR).append(line);
        return message;
    }

    private static Component pageNumber(Spread at) { return Component.translatable("journal.somnium_insomnia_plane.page", at.index + 1, size(at.chapter)); }

    /** Para os testes: abre numa página sem a virada. */
    public void show(int chapter, int index) { go(chapter, index, false); }

    /** @return as páginas cujo texto passa do papel com o que estas estatísticas liberam */
    public static String overflow(Font font, StatsCounter stats) {
        // A solta perde uma linha para o título.
        var loose = java.util.stream.IntStream.rangeClosed(1, Journal.LOOSE).filter(number -> font.split(Component.translatable("journal.somnium_insomnia_plane.loose." + number), TEXT_WIDTH).size() > LINES - 1).mapToObj(number -> "solta " + number);
        var pages = Journal.PAGES.stream().filter(page -> text(stats, page).stream().mapToInt(line -> font.split(line, TEXT_WIDTH).size()).sum() > LINES).map(Page::name);
        return java.util.stream.Stream.concat(pages, loose).collect(java.util.stream.Collectors.joining(", "));
    }

    // Desenho

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BOOK, left, top, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        float progress = turning == 0 ? 1 : 1 - (turning - minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / TURN_TICKS;
        boolean forward = direction >= 0;
        // Enquanto a folha passa, o lado de onde ela sai já mostra a página nova, e o outro ainda a antiga.
        drawLeft(graphics, progress < 1 && forward ? before : shown);
        drawRight(graphics, progress < 1 && !forward ? before : shown);
        if (progress < 1) drawSheet(graphics, forward ? progress : 1 - progress);
    }

    /** A folha entre a página direita, em 0, e a esquerda, em 1. */
    private void drawSheet(GuiGraphicsExtractor graphics, float progress) {
        float wide = (float) Math.cos(progress * Math.PI);
        graphics.nextStratum();
        graphics.pose().pushMatrix();
        graphics.pose().translate(left + SPINE + (wide < 0 ? wide * SHEET_WIDTH : 0), top + SHEET_TOP);
        graphics.pose().scale(Math.abs(wide), 1);
        graphics.blit(GuiPipeline.TEXTURED, BOOK, 0, 0, wide < 0 ? SPINE - SHEET_WIDTH - 2 : SPINE, SHEET_TOP, SHEET_WIDTH, SHEET_HEIGHT, WIDTH, HEIGHT);
        graphics.pose().popMatrix();
    }

    private void centered(GuiGraphicsExtractor graphics, Component text, int y, int color) { centered(graphics, text, MIDDLE, y, color); }

    private void centered(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
        int wide = font.width(text);
        float scale = Math.min(1, (float) TEXT_WIDTH / wide);
        graphics.pose().pushMatrix();
        graphics.pose().translate(left + x - wide * scale / 2, top + y);
        graphics.pose().scale(scale, scale);
        graphics.text(font, text, 0, 0, color, false);
        graphics.pose().popMatrix();
    }

    private void drawLeft(GuiGraphicsExtractor graphics, Spread at) {
        Page page = page(at);
        if (page == null) {
            int number = at.index * 2 - 1;
            centered(graphics, number < 0 ? Component.translatable("journal.somnium_insomnia_plane.next_step") : looseTitle(number), 37, ACCENT);
            write(graphics, List.of(number < 0 ? new Line(clue(), INK) : loose(number)), LEFT, 1);
            centered(graphics, pageNumber(at), 195, SOFT);
            return;
        }
        boolean known = Journal.state(stats(), page) != State.UNKNOWN;
        centered(graphics, known ? name(page) : Component.literal("???"), 37, INK);
        graphics.blit(GuiPipeline.TEXTURED, Somnium.id("textures/gui/journal/photo.png"), left + 32, top + 48, 0, 0, 112, 114, 112, 114);
        if (known && page.kind() != Kind.PLACE) drawModel(graphics, page);
        else drawPicture(graphics, page, known);
        centered(graphics, caption(page), 168, SOFT);
        centered(graphics, pageNumber(at), 195, SOFT);
    }

    /** O desenho de um lugar, ou o vulto do que ainda não se conhece. */
    private void drawPicture(GuiGraphicsExtractor graphics, Page page, boolean known) {
        // De um lugar desconhecido não há nem o vulto.
        if (known || page.kind() != Kind.PLACE) graphics.blit(GuiPipeline.TEXTURED, Somnium.id("textures/gui/journal/" + (known ? "" : "shadow/") + page.name() + ".png"), left + 36, top + 55, 0, 0, 104, 102, 104, 102);
        if (!known) centered(graphics, Component.literal("?"), 102, page.kind() == Kind.PLACE ? SOFT : PAPER);
    }

    private void drawModel(GuiGraphicsExtractor graphics, Page page) {
        if (page != modelOf) {
            modelOf = page;
            model = page.type().create(minecraft.level, EntitySpawnReason.LOAD);
            // Nunca entra no mundo, mas a animação guarda o estado pelo número: um negativo não colide com ninguém.
            if (page.isAwakened() && model instanceof NightmareWeaver weaver) weaver.openEyes();
            if (model != null) model.setId(-1000 - Journal.PAGES.indexOf(page));
        }
        if (model == null) return;
        EntityRenderState state = minecraft.getEntityRenderDispatcher().getRenderer(model).createRenderState(model, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        state.shadowPieces.clear();
        state.outlineColor = EntityRenderState.NO_OUTLINE;
        state.nameTag = null;
        state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
        float scale = Math.min(74 / state.boundingBoxHeight, 62 / state.boundingBoxWidth) * BIGGER_THAN_BOX.getOrDefault(page.name(), 1F);
        Quaternionf turn = new Quaternionf().rotateZ(Mth.PI).rotateX(-0.2F).rotateY((180 + spin) * Mth.DEG_TO_RAD);
        graphics.entity(state, scale, new Vector3f(0, state.boundingBoxHeight / 2, 0), turn, null, left + 36, top + 55, left + 140, top + 157);
    }

    private void drawRight(GuiGraphicsExtractor graphics, Spread at) {
        Page page = page(at);
        if (page != null) {
            write(graphics, lines(stats(), page), RIGHT, 0);
            return;
        }
        if (at.index == 0) {
            write(graphics, tallies(), RIGHT, 0);
            return;
        }
        if (at.index * 2 > Journal.LOOSE) return; // a última fica sozinha
        centered(graphics, looseTitle(at.index * 2), RIGHT + TEXT_WIDTH / 2, 37, ACCENT);
        write(graphics, List.of(loose(at.index * 2)), RIGHT, 1);
    }

    /** Cada parágrafo começa numa linha do papel, com uma linha livre entre eles se couber. */
    private void write(GuiGraphicsExtractor graphics, List<Line> lines, int x, int row) {
        var parts = lines.stream().map(line -> font.split(line.text, TEXT_WIDTH)).toList();
        boolean airy = parts.stream().mapToInt(List::size).sum() + lines.size() - 1 <= LINES;
        for (int i = 0; i < parts.size(); i++) {
            for (var part : parts.get(i)) graphics.text(font, part, left + x, top + FIRST_LINE + row++ * LINE, lines.get(i).color, false);
            if (airy) row++;
        }
    }

    /** Uma aba ou uma seta. */
    private class Mark extends AbstractButton {
        static final int BACK = 4, NEXT = 5;
        private final int what;

        Mark(int x, int y, int width, int height, int what) {
            super(x, y, width, height, what < CHAPTERS ? chapterName(what) : Component.translatable(what == BACK ? "journal.somnium_insomnia_plane.back" : "journal.somnium_insomnia_plane.next"));
            this.what = what;
        }

        void show(boolean show) { visible = active = show; }

        @Override
        public void onPress(InputWithModifiers input) {
            if (what < CHAPTERS) goChapter(what);
            else go(shown.chapter, shown.index + (what == BACK ? -1 : 1), true);
        }

        @Override
        public void playDownSound(net.minecraft.client.sounds.SoundManager sounds) {} // a folha já faz barulho

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            boolean lit = isHovered() || isFocused();
            if (what >= CHAPTERS) {
                graphics.blit(GuiPipeline.TEXTURED, PARTS, getX(), getY(), (what - BACK) * 16, lit ? 48 : 32, 16, 16, PARTS_SIZE, PARTS_SIZE);
                return;
            }
            int out = shown.chapter == what ? 0 : lit ? -2 : -5;
            // A aba sai de trás da capa: recolhida, aparece menos dela.
            graphics.blit(GuiPipeline.TEXTURED, Somnium.id("textures/gui/journal/tab_" + what + ".png"), getX(), getY(), -out, 0, getWidth() + out, getHeight(), 22, 30);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
    }
}
