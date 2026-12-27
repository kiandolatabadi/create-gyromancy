package dev.gyromancy.client.gui;

import com.mojang.math.Axis;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Journal;
import dev.gyromancy.glyph.Knowledge;
import dev.gyromancy.glyph.Ring;
import dev.gyromancy.glyph.Spell;
import dev.gyromancy.glyph.SpellText;
import dev.gyromancy.glyph.Tracing;
import dev.gyromancy.net.Payloads.Ink;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.spell.Effects;
import dev.gyromancy.spell.Legend;
import dev.gyromancy.spell.Reaction;
import dev.gyromancy.world.Current;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The grimoire explains everything. Left page: glyphs, combinations and currents, and a grid to practise strokes.
 * Right page: what the chosen one does, or a draft ring that costs nothing.
 * Whoever carries the notebook sees the draft in pale ghosts on a singing stand, ready to be traced for real.
 */
public class GrimoireScreen extends Screen {
    static final ResourceLocation BOOK = Gyromancy.id("textures/gui/grimoire.png");
    private static final ResourceLocation GEAR = Gyromancy.id("textures/gui/gear.png");
    /** The tabs of the journal hang below the book. */
    private static final int W = 384, H = 224, HANG = 20;
    static final int INK = 0xFF3A2536, FAINT = 0xFF8A7050, GOLD = 0xFF9A5B10, RED = 0xFFA03028;
    private static final int COLUMNS = 8, CELL = 20, GRID_X = 19, GRID_Y = 47;
    private static final float BOARD_X = 57, BOARD_Y = 163, STEP = 17;
    private static final float RING_X = 284, RING_Y = 114, RING_R = 60;
    private static final Glyph[] TAB_ICONS = {Glyph.CLOSEST, Glyph.BOLT, Glyph.HARM, Glyph.GROW, Glyph.IMPACT, Glyph.ORBIT};

    /** Targets and filters, projectiles and settings, effects that hurt, the other effects, triggers, infused spells, currents, and Legends once there is one to tell. */
    private static final int CHARMS = 5, CURRENTS = 6, LEGENDS = 7, TABS = 8, TAB_STEP = 20;

    private static int tab;
    /** The right page: explanations, or the draft ring. */
    private static boolean explaining = true;
    private static Reaction pair = Reaction.FIRE_BOLT;
    private static Legend legend = Legend.SKYFALL;
    private static Current current = Current.WIND;
    private static boolean sunwise = true;
    private static final Glyph[][] DRAFT = {new Glyph[12], new Glyph[12]};

    private float scale = 1, left, top;
    private Glyph selected;
    private Glyph[] ring = DRAFT[sunwise ? 0 : 1];
    private Glyph carried;
    private int carriedFrom = -1;
    private final Tracing stroke = new Tracing();
    private boolean drawing;
    private int inkedAt = -100, failedAt = -100, time;
    private float gearTurn;
    private int copiedAt = -100;
    private String copied = "";
    private final JournalPages journal = new JournalPages(this);

    public GrimoireScreen() {
        super(Component.translatable("item.gyromancy.grimoire"));
    }

    @Override
    protected void init() {
        scale = Math.min(1, Math.min(width / (W + 8F), height / (H + HANG + 8F)));
        left = (width - W * scale) / 2;
        top = (height - (H + HANG) * scale) / 2;
        if (selected == null)
            selected = glyphs(tab < CHARMS ? tab : 0).stream().filter(this::hinted).findFirst().orElse(glyphs(0).getFirst());
        if (tab == LEGENDS && !fabled())
            tab = 0;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        time++;
    }

    // ------------------------------------------------------------------ state

    /** The glyph drafted for a slot, so that a singing stand can suggest it. */
    public static Glyph draft(boolean sunwise, int slot) {
        List<Glyph> list = Arrays.stream(DRAFT[sunwise ? 0 : 1]).filter(Objects::nonNull).toList();
        return slot >= 0 && slot < list.size() ? list.get(slot) : null;
    }

    private List<Glyph> written() {
        return Arrays.stream(ring).filter(Objects::nonNull).toList();
    }

    private static List<Glyph> glyphs(int tab) {
        return Arrays.stream(Glyph.values()).filter(g -> !g.sleeps() && tabOf(g) == tab).toList();
    }

    private static int tabOf(Glyph g) {
        return switch (g.kind) {
            case TARGET, FILTER -> 0;
            case PROJECTILE, MODIFIER -> 1;
            case EFFECT -> Effects.hurts(g) ? 2 : 3;
            default -> 4;
        };
    }

    // How much of a page is written: nothing, a hint, or all of it.

    /** The riddle of a glyph can be read. */
    private boolean hinted(Glyph g) {
        return unlocked(g) || Journal.knows(minecraft.player, Journal.HINT + g.getSerializedName());
    }

    private boolean known(Reaction r) {
        return Journal.knows(minecraft.player, r.known());
    }

    /** Someone who knows both halves can guess that they belong together. */
    private boolean hinted(Reaction r) {
        return known(r) || unlocked(r.first) && unlocked(r.second);
    }

    private boolean known(Current c) {
        return Journal.knows(minecraft.player, "current." + c.getSerializedName());
    }

    private boolean hinted(Current c) {
        return known(c) || c.isPure() || (c.isBlend() ? known(c.first) && known(c.second) : Arrays.stream(Current.PURE).allMatch(this::known));
    }

    private boolean earned(Legend l) {
        return Journal.knows(minecraft.player, l.earned());
    }

    private boolean known(Legend l) {
        return Journal.knows(minecraft.player, l.known());
    }

    /** Nobody hears of Legends before the first feat. */
    private boolean fabled() {
        return Arrays.stream(Legend.values()).anyMatch(this::earned);
    }

    private int tabCount() {
        return fabled() ? TABS : TABS - 1;
    }

    private boolean unlocked(Glyph g) {
        return Knowledge.unlocked(minecraft.player, g);
    }

    private boolean inked(Glyph g) {
        return Knowledge.inked(minecraft.player, g);
    }

    net.minecraft.client.gui.Font font() {
        return font;
    }

    void play(SoundEvent sound, float pitch, float volume) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    // ------------------------------------------------------------------ drawing the book

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
        super.render(gui, mouseX, mouseY, partial);
        float mx = (mouseX - left) / scale, my = (mouseY - top) / scale, now = time + partial;
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(left, top, 0);
        pose.scale(scale, scale, 1);
        journal.tabs(gui, mx, my);
        gui.blit(BOOK, 0, 0, 0, 0, W, H, 512, 256);
        tabs(gui, mx, my);
        if (JournalPages.chapter >= 0) {
            journal.render(gui, mx, my, now);
            gui.flush();
            pose.popPose();
            tooltip(gui, mx, my, mouseX, mouseY);
            return;
        }
        if (tab == CHARMS)
            infused(gui, mx, my);
        else if (tab == LEGENDS)
            legends(gui, mx, my, now);
        else if (tab == CURRENTS)
            currents(gui, mx, my);
        else {
            library(gui, mx, my, now);
            details(gui, now);
            board(gui, now);
        }
        if (explaining)
            explain(gui, now);
        else
            ringPage(gui, mx, my, now, partial);
        button(gui, turnX(), 18, Component.translatable(explaining ? "gyromancy.book.page.ring" : "gyromancy.book.page.explain"), true);
        if (carried != null) {
            pose.pushPose();
            pose.translate(0, 0, 200);
            gui.blit(BOOK, Math.round(mx) - 10, Math.round(my) - 10, 414, 0, 20, 20, 512, 256);
            GuiGlyph.light(gui, carried, mx, my, 6.2F, 1);
            pose.popPose();
        }
        gui.flush();
        pose.popPose();
        tooltip(gui, mx, my, mouseX, mouseY);
    }

    @Override
    public void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partial) {
        renderTransparentBackground(gui);
    }

    void small(GuiGraphics gui, FormattedCharSequence text, float x, float y, int color, float size) {
        gui.pose().pushPose();
        gui.pose().translate(x, y, 0);
        gui.pose().scale(size, size, 1);
        gui.drawString(font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    float paragraph(GuiGraphics gui, Component text, float x, float y, float width, int color, float size, boolean centred) {
        for (FormattedCharSequence line : font.split(text, (int) (width / size))) {
            small(gui, line, centred ? x - font.width(line) * size / 2 : x, y, color, size);
            y += 9.5F * size;
        }
        return y;
    }

    private void tabs(GuiGraphics gui, float mx, float my) {
        for (int i = 0; i < tabCount(); i++) {
            int x = 19 + i * TAB_STEP;
            boolean lit = i == tab && JournalPages.chapter < 0;
            gui.blit(BOOK, x, 17, lit ? 414 : 392, 24, 20, 18, 512, 256);
            if (i == CURRENTS) {
                gui.flush();
                for (int k = 0; k < 3; k++)
                    dot(gui, x + 6 + k * 4, 26 + (k % 2 == 0 ? 1.5F : -1.5F), 4.4F, Current.PURE[k * 2 + 1 - k % 2].color);
                continue;
            }
            if (i == LEGENDS) {
                gui.flush();
                gui.pose().pushPose();
                gui.pose().translate(x + 10, 26, 0);
                gui.pose().mulPose(Axis.ZP.rotationDegrees(time * 0.6F));
                Glow.square(Glow.ink(gui.bufferSource(), Glow.STAR), gui.pose(), 9, lit ? 0xB03A8A : 0x9A5B10, 1);
                gui.pose().popPose();
                continue;
            }
            Glyph g = TAB_ICONS[i];
            GuiGlyph.ink(gui, g, x + 10, 26, 5.4F, lit ? Glyph.mix(GuiGlyph.color(g), 0x2A1030, 0.55F) : 0x7D6844, 1);
        }
        gui.flush();
        if (JournalPages.chapter >= 0)
            return;
        small(gui, Component.translatable(tab == CHARMS ? "gyromancy.book.tab.charms" : tab == LEGENDS ? "gyromancy.book.tab.legends" : tab == CURRENTS ? "gyromancy.book.tab.currents" : "gyromancy.book.kind." + tab).getVisualOrderText(), 20, 38, GOLD, 0.8F);
    }

    // ------------------------------------------------------------------ explanations

    private static int turnX() {
        return explaining ? 324 : 264;
    }

    private void button(GuiGraphics gui, int x, int y, Component name, boolean lit) {
        gui.blit(BOOK, x, y, lit ? 436 : 392, 46, 40, 16, 512, 256);
        float size = Math.min(0.7F, 36F / font.width(name));
        small(gui, name.getVisualOrderText(), x + 20 - font.width(name) * size / 2, y + 8 - 4 * size, lit ? 0xFFFFFFFF : FAINT, size);
    }

    private void dot(GuiGraphics gui, float x, float y, float r, int color) {
        gui.pose().pushPose();
        gui.pose().translate(x, y, 0);
        Glow.square(Glow.ink(gui.bufferSource(), Glow.GLOW), gui.pose(), r * 1.5F, Glyph.mix(color, 0x2A1030, 0.35F), 1);
        Glow.square(Glow.ink(gui.bufferSource(), Glow.GLOW), gui.pose(), r, color, 1);
        gui.pose().popPose();
    }

    /** Six under each projectile. */
    private static int[] infusedCell(int i) {
        return new int[] {20, 60 + i / 6 * 51 + i % 6 / 2 * 12, i % 2};
    }

    private static int[] legendCell(int i) {
        return new int[] {20, 50 + i * 12};
    }

    private static int[] currentCell(int i) {
        return i < 6 ? new int[] {20 + i / 3 * 82, 50 + i % 3 * 12} : new int[] {20 + (i - 6) / 8 * 82, 98 + (i - 6) % 8 * 12};
    }

    /** A line of ink that hasn't come back yet. */
    private static void smear(GuiGraphics gui, float x, float y, float w, int seed) {
        for (int k = 0; k < 3; k++) {
            float a = x + w * k / 3, b = x + w * (k + 0.75F + 0.2F * Mth.sin(seed * 3 + k * 5)) / 3;
            gui.fill((int) a, (int) y, (int) b, (int) y + 3, (int) (52 + 24 * Mth.sin(seed * 1.7F + k * 2.1F)) << 24 | 0x6A4A30);
        }
    }

    private void question(GuiGraphics gui, float x, float y, float size, int color) {
        small(gui, Component.literal("?").getVisualOrderText(), x - 2.5F * size, y - 4 * size, color, size);
    }

    private void infused(GuiGraphics gui, float mx, float my) {
        for (int i = 0; i < Reaction.values().length; i++) {
            Reaction r = Reaction.values()[i];
            int[] c = infusedCell(i);
            int x = c[0] + c[2] * 82, y = c[1];
            if (i % 6 == 0)
                small(gui, r.first.title().getVisualOrderText(), 20, y - 9, FAINT, 0.72F);
            if (r == pair || mx >= x && mx < x + 80 && my >= y && my < y + 11)
                gui.fill(x, y, x + 80, y + 11, r == pair ? 0x50502810 : 0x28502810);
            if (!hinted(r)) {
                smear(gui, x + 4, y + 4, 60, i);
                continue;
            }
            boolean known = known(r);
            GuiGlyph.ink(gui, r.first, x + 6, y + 5.5F, 3.6F, Glyph.mix(r.first.color, 0x2A1030, 0.4F), 1);
            if (known)
                GuiGlyph.ink(gui, r.second, x + 16, y + 5.5F, 3.6F, Glyph.mix(r.second.color, 0x2A1030, 0.4F), 1);
            else
                question(gui, x + 16, y + 5.5F, 0.85F, GOLD);
            Component name = known ? r.title() : Component.literal("? ? ?");
            small(gui, name.getVisualOrderText(), x + 24, y + 3, known ? INK : FAINT, Math.min(0.66F, 55F / font.width(name)));
        }
        gui.flush();
    }

    private void legends(GuiGraphics gui, float mx, float my, float now) {
        for (int i = 0; i < Legend.values().length; i++) {
            Legend l = Legend.values()[i];
            int[] c = legendCell(i);
            if (l == legend || mx >= c[0] && mx < c[0] + 162 && my >= c[1] && my < c[1] + 11)
                gui.fill(c[0], c[1], c[0] + 162, c[1] + 11, l == legend ? 0x50502810 : 0x28502810);
            gui.flush();
            boolean open = earned(l);
            gui.pose().pushPose();
            gui.pose().translate(c[0] + 7, c[1] + 5.5F, 0);
            gui.pose().mulPose(Axis.ZP.rotationDegrees(open ? now * 0.8F + i * 20 : i * 20));
            Glow.square(Glow.ink(gui.bufferSource(), Glow.STAR), gui.pose(), 5.5F, open ? Glyph.mix(l.color, 0x2A1030, 0.35F) : 0xA89066, open ? 1 : 0.6F);
            gui.pose().popPose();
            if (open)
                small(gui, l.title().getVisualOrderText(), c[0] + 18, c[1] + 2.4F, known(l) ? INK : GOLD, 0.8F);
            else
                smear(gui, c[0] + 18, c[1] + 4, 90, i);
        }
        gui.flush();
    }

    private void currents(GuiGraphics gui, float mx, float my) {
        for (int i = 0; i < Current.values().length; i++) {
            Current k = Current.values()[i];
            int[] c = currentCell(i);
            if (k == current || mx >= c[0] && mx < c[0] + 80 && my >= c[1] && my < c[1] + 11)
                gui.fill(c[0], c[1], c[0] + 80, c[1] + 11, k == current ? 0x50502810 : 0x28502810);
            gui.flush();
            if (!hinted(k)) {
                smear(gui, c[0] + 6, c[1] + 4, 56, i);
                continue;
            }
            boolean known = known(k);
            if (k.isBlend()) {
                dot(gui, c[0] + 6, c[1] + 5.5F, 3.8F, k.first.color);
                dot(gui, c[0] + 12, c[1] + 5.5F, 3.8F, k.second.color);
            } else
                dot(gui, c[0] + 8, c[1] + 5.5F, 5, known ? k.color : 0xA89066);
            small(gui, known ? plain(k) : Component.literal("? ? ?").getVisualOrderText(), c[0] + 20, c[1] + 2.6F, known ? INK : FAINT, 0.7F);
        }
        gui.flush();
    }

    private static FormattedCharSequence plain(Current k) {
        return Component.translatable("current.gyromancy." + k.getSerializedName()).getVisualOrderText();
    }

    record Part(Component text, int color, float gap) {}

    /** Writes paragraphs down the right page, smaller when there are many. */
    void write(GuiGraphics gui, List<Part> parts, float y, float bottom) {
        float size = 0.76F;
        for (; size > 0.5F; size -= 0.04F) {
            float high = 0;
            for (Part p : parts)
                high += font.split(p.text, (int) (162 / size)).size() * 9.5F * size + p.gap;
            if (y + high <= bottom)
                break;
        }
        for (Part p : parts)
            y = paragraph(gui, p.text, 204, y, 162, p.color, size, false) + p.gap;
    }

    private static void more(List<Part> parts, String key) {
        for (String line : Component.translatable(key).getString().split("\n")) {
            String[] w = line.split("::", 2);
            if (w.length < 2)
                continue;
            parts.add(new Part(Component.literal(w[0]), GOLD, 0));
            parts.add(new Part(Component.literal(w[1]), INK, 3));
        }
    }

    private void rune(GuiGraphics gui, Glyph g, float x, float y, float r, float alpha) {
        gui.pose().pushPose();
        gui.pose().translate(x - r, y - r, 0);
        gui.pose().scale(r / 10, r / 10, 1);
        gui.blit(BOOK, 0, 0, 392, 0, 20, 20, 512, 256);
        gui.pose().popPose();
        GuiGlyph.light(gui, g, x, y, r * 0.6F, alpha);
        gui.flush();
    }

    private void explain(GuiGraphics gui, float now) {
        List<Part> parts = new java.util.ArrayList<>();
        if (tab == LEGENDS) {
            legend(gui, now, parts);
            return;
        }
        if (tab == CURRENTS && !known(current)) {
            String hint = current.isPure() ? "current.gyromancy." + current.getSerializedName() + ".hint" : current.isBlend() ? "gyromancy.book.hint.blend" : "gyromancy.book.hint.unison";
            blank(gui, hinted(current) ? Component.translatable(hint) : null, now);
            if (hinted(current) && current.isBlend()) {
                dot(gui, 250, 60, 13, current.first.color);
                dot(gui, 285, 60, 13, current.second.color);
                question(gui, 320, 60, 2.4F, GOLD);
            }
            return;
        }
        if (tab == CURRENTS) {
            String key = "current.gyromancy." + current.getSerializedName();
            if (current.isBlend()) {
                dot(gui, 214, 34, 12 + Mth.sin(now * 0.08F), current.first.color);
                dot(gui, 226, 34, 12 - Mth.sin(now * 0.08F), current.second.color);
            } else
                dot(gui, 220, 34, 17 + Mth.sin(now * 0.08F), current.color);
            gui.flush();
            paragraph(gui, Component.translatable(key), 244, 24, 78, INK, 0.95F, false);
            parts.add(new Part(Component.translatable(current.isPure() ? "gyromancy.book.where" : "gyromancy.book.blend"), GOLD, 0));
            parts.add(new Part(Component.translatable(key + ".where"), INK, 4));
            if (current.isPure())
                for (String what : new String[] {"you", "magic", "land"}) {
                    parts.add(new Part(Component.translatable("gyromancy.book." + what), GOLD, 0));
                    parts.add(new Part(Component.translatable(key + "." + what), INK, 4));
                }
            else {
                parts.add(new Part(Component.translatable("gyromancy.book.gift"), GOLD, 0));
                parts.add(new Part(Component.translatable(key + ".gift"), INK, 4));
                parts.add(new Part(Component.translatable(current == Current.UNISON ? "gyromancy.book.unison" : "gyromancy.book.both"), FAINT, 4));
            }
            parts.add(new Part(Component.translatable("gyromancy.goggles.line", current.rpm, current.stress), FAINT, 4));
            write(gui, parts, 58, 200);
            return;
        }
        if (tab == CHARMS) {
            if (!known(pair)) {
                blank(gui, hinted(pair) ? Component.translatable(pair.key() + ".hint") : null, now);
                if (hinted(pair)) {
                    rune(gui, pair.first, 265, 58, 15, 1);
                    question(gui, 305, 58, 2.6F, GOLD);
                }
                return;
            }
            List<Glyph> write = List.of(pair.first, pair.second);
            for (int i = 0; i < write.size(); i++) {
                rune(gui, write.get(i), 220 + i * 36, 62, 15, unlocked(write.get(i)) ? 1 : 0.55F);
                Component name = write.get(i).title();
                float size = Math.min(0.6F, 34F / font.width(name));
                small(gui, name.getVisualOrderText(), 220 + i * 36 - font.width(name) * size / 2, 80, INK, size);
            }
            paragraph(gui, pair.title(), 204, 24, 116, INK, 1, false);
            parts.add(new Part(Component.translatable(pair.key() + ".more"), INK, 8));
            parts.add(new Part(Component.translatable("gyromancy.book.charms.how"), FAINT, 0));
            write(gui, parts, 94, 200);
            return;
        }
        if (!hinted(selected)) {
            blank(gui, null, now);
            return;
        }
        Glyph g = selected;
        boolean known = unlocked(g);
        rune(gui, g, 221, 36, 17, known ? 1 : 0.55F);
        float y = paragraph(gui, g.title(), 243, 21, 78, 0xFF000000 | Glyph.mix(GuiGlyph.color(g), 0x2A1030, 0.62F), 0.95F, false) + 1;
        paragraph(gui, Component.translatable("gyromancy.book.kind." + tabOf(g)), 243, y, 78, FAINT, 0.62F, false);
        List<Reaction> with = Arrays.stream(Reaction.values()).filter(r -> r.first == g || r.second == g).toList();
        parts.add(new Part(g.description(), INK, 5));
        more(parts, "glyph.gyromancy." + g.getSerializedName() + ".more");
        parts.add(new Part(Component.translatable("gyromancy.book.price", "× " + (g.price() == Math.round(g.price()) ? String.valueOf(Math.round(g.price())) : String.valueOf(g.price()))), FAINT, 3));
        if (known)
            parts.add(new Part(Component.translatable("gyromancy.book.unlocked"), FAINT, 0));
        else {
            parts.add(new Part(Component.translatable("gyromancy.book.unlock"), RED, 0));
            parts.add(new Part(Component.literal("« ").append(g.riddle()).append(" »"), INK, 0));
        }
        write(gui, parts, 60, with.isEmpty() ? 204 : 166);
        if (with.isEmpty())
            return;
        // Its combinations: the glyph it fuses with, or a question mark for one that isn't known yet.
        small(gui, Component.translatable("gyromancy.book.combines").getVisualOrderText(), 204, 170, GOLD, 0.7F);
        for (int i = 0; i < with.size(); i++) {
            Glyph other = with.get(i).first == g ? with.get(i).second : with.get(i).first;
            boolean open = known(with.get(i));
            float x = PARTNER_X + i * partnerStep(with.size());
            rune(gui, open ? other : Glyph.TURN, x, PARTNER_Y, 8, open ? 1 : 0);
            if (!open)
                small(gui, Component.literal("?").getVisualOrderText(), x - 2.6F, PARTNER_Y - 4, 0xFFFFE9B0, 1);
        }
    }

    /** A page whose ink hasn't come back, with a hint when there is one. */
    private void blank(GuiGraphics gui, Component hint, float now) {
        float y = hint == null ? 44 : 128;
        for (int i = 0; y < 196; i++, y += 10)
            smear(gui, 206, y, 120 + 30 * Mth.sin(i * 2.4F + now * 0.01F), i + 40);
        if (hint != null)
            paragraph(gui, Component.literal("« ").append(hint).append(" »"), 285, 88, 150, INK, 0.8F, true);
        else
            paragraph(gui, Component.translatable("gyromancy.book.blank"), 285, 26, 150, FAINT, 0.8F, true);
        gui.flush();
    }

    /** A feat gives the name, a riddle and the first glyph. The others are found by trying. */
    private void legend(GuiGraphics gui, float now, List<Part> parts) {
        Legend l = legend;
        if (!earned(l)) {
            blank(gui, Component.translatable(l.key() + ".feat"), now);
            gui.pose().pushPose();
            gui.pose().translate(285, 58, 0);
            gui.pose().mulPose(Axis.ZP.rotationDegrees(now * 0.4F));
            Glow.square(Glow.ink(gui.bufferSource(), Glow.STAR), gui.pose(), 22, 0xA89066, 0.7F);
            gui.pose().popPose();
            return;
        }
        boolean known = known(l);
        gui.pose().pushPose();
        gui.pose().translate(285, 60, 0);
        gui.pose().mulPose(Axis.ZP.rotationDegrees(now * 0.5F));
        Glow.square(Glow.ink(gui.bufferSource(), Glow.CIRCLE), gui.pose(), 42, Glyph.mix(l.color, 0x2A1030, 0.25F), 0.55F);
        gui.pose().popPose();
        gui.flush();
        paragraph(gui, l.title(), 285, 20, 160, 0xFF000000 | Glyph.mix(l.color, 0x2A1030, 0.6F), 1.15F, true);
        for (int i = 0; i < 3; i++) {
            float x = 249 + i * 36;
            if (known || i == 0)
                rune(gui, l.glyphs.get(i), x, 60, 15, 1);
            else {
                rune(gui, Glyph.TURN, x, 60, 15, 0);
                question(gui, x + 0.5F, 60, 1.8F, 0xFFFFE9B0);
            }
        }
        parts.add(new Part(Component.translatable(l.key() + ".riddle").withStyle(net.minecraft.ChatFormatting.ITALIC), 0xFF7A4B2A, 6));
        if (known) {
            parts.add(new Part(Component.translatable(l.key() + ".more"), INK, 6));
            parts.add(new Part(Component.translatable("gyromancy.book.legends.cost", l.cost), FAINT, 0));
        } else
            parts.add(new Part(Component.translatable("gyromancy.book.legends.how"), FAINT, 0));
        write(gui, parts, 88, 204);
    }

    private static final float PARTNER_X = 213, PARTNER_Y = 187;

    private static float partnerStep(int n) {
        return Math.min(18, 150F / Math.max(1, n - 1));
    }

    /** The combination under the mouse, on the page of a glyph. */
    private Reaction partnerAt(float mx, float my) {
        if (!explaining || tab >= CHARMS || JournalPages.chapter >= 0 || Math.abs(my - PARTNER_Y) > 8)
            return null;
        Glyph g = selected;
        List<Reaction> with = Arrays.stream(Reaction.values()).filter(r -> r.first == g || r.second == g).toList();
        for (int i = 0; i < with.size(); i++)
            if (Math.abs(mx - PARTNER_X - i * partnerStep(with.size())) < partnerStep(with.size()) / 2)
                return with.get(i);
        return null;
    }

    private int[] cell(int i) {
        return new int[] {GRID_X + i % COLUMNS * CELL + (i % COLUMNS) / 4, GRID_Y + i / COLUMNS * CELL};
    }

    private Glyph glyphAt(float mx, float my) {
        if (tab >= CHARMS)
            return null;
        List<Glyph> list = glyphs(tab);
        for (int i = 0; i < list.size(); i++) {
            int[] c = cell(i);
            if (mx >= c[0] && mx < c[0] + CELL && my >= c[1] && my < c[1] + CELL)
                return list.get(i);
        }
        return null;
    }

    private void library(GuiGraphics gui, float mx, float my, float now) {
        List<Glyph> list = glyphs(tab);
        Glyph hover = glyphAt(mx, my);
        for (int i = 0; i < list.size(); i++) {
            Glyph g = list.get(i);
            int[] c = cell(i);
            boolean lit = g == selected || g == hover;
            if (inked(g)) {
                gui.blit(BOOK, c[0], c[1], lit ? 414 : 392, 0, 20, 20, 512, 256);
                GuiGlyph.light(gui, g, c[0] + 10, c[1] + 10, 5.8F, 1);
            } else {
                gui.blit(BOOK, c[0], c[1], 436, 0, 20, 20, 512, 256);
                boolean open = unlocked(g);
                if (hinted(g))
                    GuiGlyph.ink(gui, g, c[0] + 10, c[1] + 10, 5.8F, open ? 0x6A4A30 : 0xA89066, open ? 0.55F + 0.3F * Mth.sin(now * 0.12F + i) : 0.75F);
                if (lit)
                    gui.renderOutline(c[0], c[1], 20, 20, 0x60502810);
            }
            gui.flush();
        }
    }

    private void details(GuiGraphics gui, float now) {
        float x = 99, y = 122, w = 83;
        if (explaining) {
            boolean open = unlocked(selected);
            if (!inked(selected) && (!open || (int) (now / 12) % 2 == 0))
                paragraph(gui, Component.translatable(open ? "gyromancy.book.draw" : "gyromancy.book.locked"), x, y + 30, w, open ? GOLD : FAINT, 0.8F, false);
            return;
        }
        if (!hinted(selected))
            return;
        if (!unlocked(selected)) {
            y = paragraph(gui, Component.translatable("gyromancy.book.locked"), x, y, w, FAINT, 0.85F, false) + 3;
            paragraph(gui, Component.literal("« ").append(selected.riddle()).append(" »"), x, y, w, INK, 0.75F, false);
            return;
        }
        int color = 0xFF000000 | Glyph.mix(GuiGlyph.color(selected), 0x2A1030, 0.62F);
        y = paragraph(gui, selected.title(), x, y, w, color, 0.95F, false) + 2;
        y = paragraph(gui, selected.description(), x, y, w, INK, 0.72F, false) + 3;
        if (!inked(selected) && (int) (now / 12) % 2 == 0)
            paragraph(gui, Component.translatable("gyromancy.book.draw"), x, y, w, GOLD, 0.72F, false);
    }

    // ------------------------------------------------------------------ the drawing board

    private static float dotX(int q, int r) {
        return BOARD_X + Glyph.gridX(q, r) * STEP;
    }

    private static float dotY(int r) {
        return BOARD_Y + Glyph.gridY(r) * STEP;
    }

    private static float[] onBoard(int[] path) {
        float[] p = new float[path.length];
        for (int i = 0; i < path.length; i += 2) {
            p[i] = Glyph.gridX(path[i], path[i + 1]);
            p[i + 1] = Glyph.gridY(path[i + 1]);
        }
        return p;
    }

    private void board(GuiGraphics gui, float now) {
        for (int q = -2; q <= 2; q++)
            for (int r = -2; r <= 2; r++)
                if (Math.abs(q + r) <= 2) {
                    int x = Math.round(dotX(q, r)), y = Math.round(dotY(r));
                    gui.fill(x - 1, y - 1, x + 1, y + 1, 0xFF9A8058);
                }
        boolean known = inked(selected), open = unlocked(selected);
        int ink = Glyph.mix(GuiGlyph.color(selected), 0x2A1030, 0.5F);
        if (open && stroke.isEmpty()) {
            float[] path = onBoard(selected.path);
            float since = now - inkedAt;
            GuiGlyph.path(gui, path, BOARD_X, BOARD_Y, STEP, known ? ink : 0x9A8058, known ? 1 : 0.5F, known ? 2.4F : 1.6F, 1);
            // A light runs along the stroke to show how it is drawn.
            float t = now % 60 / 40 * (path.length / 2F - 1);
            int i = (int) t;
            if (i < path.length / 2 - 1) {
                float x = BOARD_X + Mth.lerp(t - i, path[i * 2], path[i * 2 + 2]) * STEP, y = BOARD_Y + Mth.lerp(t - i, path[i * 2 + 1], path[i * 2 + 3]) * STEP;
                gui.pose().pushPose();
                gui.pose().translate(x, y, 0);
                Glow.square(Glow.ink(gui.bufferSource(), Glow.GLOW), gui.pose(), 6, GuiGlyph.color(selected), 0.95F);
                Glow.square(Glow.ink(gui.bufferSource(), Glow.GLOW), gui.pose(), 2.6F, 0xFFFFFF, 1);
                gui.pose().popPose();
            }
            if (since < 24) {
                gui.pose().pushPose();
                gui.pose().translate(BOARD_X, BOARD_Y, 0);
                Glow.square(Glow.ink(gui.bufferSource(), Glow.SHOCK), gui.pose(), 52 * Glow.ease(since / 24), GuiGlyph.color(selected), 1 - since / 24);
                gui.pose().mulPose(Axis.ZP.rotationDegrees(since * 5));
                Glow.square(Glow.ink(gui.bufferSource(), Glow.STAR), gui.pose(), 38 * Glow.ease(since / 14), ink, 0.8F * (1 - since / 24));
                gui.pose().popPose();
            }
        } else if (!open && hinted(selected)) {
            GuiGlyph.path(gui, onBoard(selected.path), BOARD_X, BOARD_Y, STEP, 0xA89066, 0.45F, 1.6F, 1);
        }
        if (!stroke.isEmpty()) {
            float shake = now - failedAt < 12 ? Mth.sin(now * 3) * 1.5F : 0;
            List<int[]> dots = stroke.points();
            float[] p = new float[dots.size() * 2];
            for (int i = 0; i < dots.size(); i++) {
                p[i * 2] = Glyph.gridX(dots.get(i)[0], dots.get(i)[1]);
                p[i * 2 + 1] = Glyph.gridY(dots.get(i)[1]);
            }
            int color = drawing ? 0x5A2A80 : 0xA03028;
            GuiGlyph.path(gui, p, BOARD_X + shake, BOARD_Y, STEP, color, drawing ? 1 : Math.max(0, 1 - (now - failedAt) / 14), 2.6F, 1);
            for (int[] d : dots) {
                gui.pose().pushPose();
                gui.pose().translate(dotX(d[0], d[1]), dotY(d[1]), 0);
                Glow.square(Glow.ink(gui.bufferSource(), Glow.GLOW), gui.pose(), 5, 0x9A5CE0, drawing ? 0.9F : 0);
                gui.pose().popPose();
            }
            if (!drawing && now - failedAt > 14)
                stroke.clear();
        }
        gui.flush();
    }

    private void finishStroke() {
        drawing = false;
        if (stroke.points().size() < 2) {
            stroke.clear();
            return;
        }
        Glyph g = stroke.match(this::unlocked);
        if (g != null) {
            stroke.clear();
            selected = g;
            tab = tabOf(g);
            inkedAt = time;
            play(Gyromancy.INK_SOUND.get(), 1, 0.9F);
            if (!inked(g)) {
                minecraft.player.setData(Gyromancy.KNOWLEDGE, Knowledge.of(minecraft.player).ink(g));
                PacketDistributor.sendToServer(new Ink(g));
            }
            return;
        }
        failedAt = time;
        play(Gyromancy.FIZZLE_SOUND.get(), 1.3F, 0.4F);
    }

    // ------------------------------------------------------------------ the ring

    private float slotAngle(int i) {
        return (i + 0.5F) / ring.length * Mth.TWO_PI * (sunwise ? 1 : -1) - Mth.HALF_PI;
    }

    private int slotAt(float mx, float my) {
        for (int i = 0; i < ring.length; i++) {
            float a = slotAngle(i);
            if (Mth.square(RING_X + Mth.cos(a) * RING_R - mx) + Mth.square(RING_Y + Mth.sin(a) * RING_R - my) < 121)
                return i;
        }
        return -1;
    }

    private void ringPage(GuiGraphics gui, float mx, float my, float now, float partial) {
        List<Glyph> list = written();
        Ring.Reading reading = Ring.read(list);
        boolean works = reading.works(), close = !works && reading.at() >= 0;
        var pose = gui.pose();
        if (works)
            gearTurn += (sunwise ? 1 : -1) * minecraft.getTimer().getRealtimeDeltaTicks() * 0.5F;
        pose.pushPose();
        pose.translate(RING_X, RING_Y, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(gearTurn % 15));             // the teeth repeat every 15 degrees
        pose.translate(-80, -80, 0);
        gui.blit(GEAR, 0, 0, 0, 0, 160, 160, 256, 256);
        pose.popPose();

        for (int k = 0; k < 2; k++) {
            boolean way = k == 0;
            int x = way ? 204 : 324, y = 18;
            gui.blit(BOOK, x, y, way == sunwise ? 436 : 392, way ? 46 : 66, 40, 16, 512, 256);
            Component name = Component.translatable(way ? "gyromancy.book.sunwise" : "gyromancy.book.widdershins");
            small(gui, name.getVisualOrderText(), x + 20 - font.width(name) * 0.35F, y + 5.2F, way == sunwise ? 0xFFFFFFFF : FAINT, 0.7F);
        }
        // Where reading starts, and which way it goes.
        float tip = (sunwise ? 1 : -1) * (3 + 1.5F * Mth.sin(now * 0.15F));
        for (int i = 0; i < 4; i++)
            gui.fill((int) (RING_X + tip * 0.6F * i - 1), (int) (RING_Y - RING_R - 3 + i), (int) (RING_X + tip * 0.6F * i + 1), (int) (RING_Y - RING_R + 4 - i), INK);

        int index = 0, hover = slotAt(mx, my);
        float reader = now * 0.05F % 1.4F * ring.length;
        for (int i = 0; i < ring.length; i++) {
            float a = slotAngle(i), x = RING_X + Mth.cos(a) * RING_R, y = RING_Y + Mth.sin(a) * RING_R;
            gui.blit(BOOK, Math.round(x) - 10, Math.round(y) - 10, i == hover ? 414 : 392, 0, 20, 20, 512, 256);
            if (ring[i] == null)
                continue;
            int at = index++;
            boolean culprit = close && at == reading.at();
            float glow = works ? Math.max(0, 1 - Math.abs(reader - i)) : 0;
            pose.pushPose();
            pose.translate(x, y, 0);
            if (culprit)
                pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(now * 0.35F) * 14));
            if (glow > 0)
                Glow.square(Glow.ink(gui.bufferSource(), Glow.GLOW), pose, 17, GuiGlyph.color(ring[i]), glow * 0.8F);
            if (culprit)
                Glow.square(Glow.ink(gui.bufferSource(), Glow.GLOW), pose, 17, 0xFF2A1A, 0.75F);
            GuiGlyph.light(gui, ring[i], 0, 0, 6.2F + glow, 1);
            pose.popPose();
        }
        gui.flush();

        pose.pushPose();
        pose.translate(RING_X, RING_Y, 0);
        for (int i = 0; i < 2; i++)
            Glow.square(Glow.ink(gui.bufferSource(), Glow.GLOW), pose, 62, 0xF3E8CC, 1);
        pose.popPose();
        gui.flush();
        float y = RING_Y - 32;
        if (list.isEmpty())
            paragraph(gui, Component.translatable("gyromancy.book.start"), RING_X, y + 12, 74, FAINT, 0.7F, true);
        else if (!works)
            paragraph(gui, reading.clue(), RING_X, y + 14, 74, RED, 0.75F, true);
        else {
            int n = 0;
            for (Spell turn : reading.turns()) {
                MutableComponent line = reading.turns().size() > 1 ? Component.literal(++n + ". ").withColor(GOLD) : Component.empty();
                y = paragraph(gui, line.append(SpellText.describe(turn, SpellText.Ink.PAPER)), RING_X, y, 82, INK, reading.turns().size() > 2 ? 0.62F : 0.72F, true) + 2;
                int cost = CastHandler.cost(turn);
                y = paragraph(gui, Component.translatable("gyromancy.book.cost", cost), RING_X, y - 1, 80, 0xFF7A4FB0, 0.6F, true) + 3;
            }
        }
        button(gui, 204, 190, Component.translatable("gyromancy.book.copy"), !list.isEmpty());
        button(gui, 324, 190, Component.translatable("gyromancy.book.paste"), true);
        paragraph(gui, Component.translatable(time - copiedAt < 40 ? copied : "gyromancy.book.draft"), RING_X, 194, 74, time - copiedAt < 40 ? GOLD : FAINT, 0.6F, true);
    }

    // ------------------------------------------------------------------ spells as text

    /** The code of a ring: its glyphs in order, in English, so that it works for everyone. */
    private void copy() {
        List<Glyph> list = written();
        if (list.isEmpty())
            return;
        minecraft.keyboardHandler.setClipboard(SpellCode.write(list));
        say("gyromancy.book.copied");
    }

    private void paste() {
        List<Glyph> list = SpellCode.read(minecraft.keyboardHandler.getClipboard());
        if (list.isEmpty()) {
            say("gyromancy.book.not_a_spell");
            play(Gyromancy.FIZZLE_SOUND.get(), 1.3F, 0.4F);
            return;
        }
        for (int i = 0; i < ring.length; i++)
            ring[i] = i < list.size() ? list.get(i) : null;
        dev.gyromancy.client.Melody.play(list, minecraft.player.position());
        say(list.stream().allMatch(this::unlocked) ? "gyromancy.book.pasted" : "gyromancy.book.pasted_unknown");
    }

    private void say(String key) {
        copied = key;
        copiedAt = time;
    }

    private void tooltip(GuiGraphics gui, float mx, float my, int mouseX, int mouseY) {
        if (carried != null || journal.tooltip(gui, mx, my, mouseX, mouseY))
            return;
        int slot = explaining ? -1 : slotAt(mx, my);
        Glyph over = glyphAt(mx, my);
        if (slot >= 0 && ring[slot] != null)
            gui.renderComponentTooltip(font, List.of(ring[slot].title().withColor(ring[slot].lightColor()),
                    Component.translatable("gyromancy.book.remove").withColor(0x9A94A6)), mouseX, mouseY);
        else if (partnerAt(mx, my) != null)
            gui.renderTooltip(font, known(partnerAt(mx, my)) ? partnerAt(mx, my).title() : Component.literal("? ? ?"), mouseX, mouseY);
        else if (over != null)
            gui.renderTooltip(font, hinted(over) ? over.title().withColor(over.lightColor()) : Component.literal("? ? ?"), mouseX, mouseY);
    }

    // ------------------------------------------------------------------ the mouse

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        float mx = (float) (x - left) / scale, my = (float) (y - top) / scale;
        if (journal.click(mx, my))
            return true;
        if (JournalPages.chapter < 0 && mx >= turnX() && mx < turnX() + 40 && my >= 18 && my < 34) {
            explaining = !explaining;
            play(Gyromancy.PAGE_SOUND.get(), 1, 0.6F);
            return true;
        }
        for (int i = 0; i < tabCount(); i++)
            if (mx >= 19 + i * TAB_STEP && mx < 19 + (i + 1) * TAB_STEP && my >= 17 && my < 35) {
                tab = i;
                JournalPages.chapter = -1;
                if (i < CHARMS)
                    selected = glyphs(i).stream().filter(this::hinted).findFirst().orElse(glyphs(i).getFirst());
                else
                    explaining = true;
                play(Gyromancy.PAGE_SOUND.get(), 1.2F, 0.5F);
                return true;
            }
        if (JournalPages.chapter >= 0)
            return super.mouseClicked(x, y, button);
        for (int i = 0; tab == CHARMS && i < Reaction.values().length; i++) {
            int[] c = infusedCell(i);
            int x0 = c[0] + c[2] * 82;
            if (mx >= x0 && mx < x0 + 80 && my >= c[1] && my < c[1] + 11) {
                pair = Reaction.values()[i];
                explaining = true;
                play(Gyromancy.DOT_SOUND.get(), 1, 0.4F);
                return true;
            }
        }
        for (int i = 0; tab == LEGENDS && i < Legend.values().length; i++) {
            int[] c = legendCell(i);
            if (mx >= c[0] && mx < c[0] + 162 && my >= c[1] && my < c[1] + 11) {
                legend = Legend.values()[i];
                explaining = true;
                play(Gyromancy.DOT_SOUND.get(), 1, 0.4F);
                return true;
            }
        }
        for (int i = 0; tab == CURRENTS && i < Current.values().length; i++) {
            int[] c = currentCell(i);
            if (mx >= c[0] && mx < c[0] + 80 && my >= c[1] && my < c[1] + 11) {
                current = Current.values()[i];
                explaining = true;
                play(Gyromancy.DOT_SOUND.get(), 1, 0.4F);
                return true;
            }
        }
        Reaction with = partnerAt(mx, my);
        if (with != null) {
            pair = with;
            tab = CHARMS;
            play(Gyromancy.PAGE_SOUND.get(), 1.2F, 0.5F);
            return true;
        }
        if (!explaining && my >= 190 && my < 206 && (mx >= 204 && mx < 244 || mx >= 324 && mx < 364)) {
            if (mx < 244)
                copy();
            else
                paste();
            play(SoundEvents.UI_BUTTON_CLICK.value(), 1.2F, 0.4F);
            return true;
        }
        for (int k = 0; !explaining && k < 2; k++)
            if (mx >= 204 + k * 120 && mx < 244 + k * 120 && my >= 18 && my < 34 && sunwise != (k == 0)) {
                sunwise = k == 0;
                ring = DRAFT[k];
                play(SoundEvents.UI_BUTTON_CLICK.value(), 1.2F, 0.4F);
                return true;
            }
        Glyph g = glyphAt(mx, my);
        if (g != null) {
            selected = g;
            stroke.clear();
            play(Gyromancy.DOT_SOUND.get(), 1, 0.4F);
            if (unlocked(g) && !explaining) {
                if (button == 1 || hasShiftDown()) {
                    for (int i = 0; i < ring.length; i++)
                        if (ring[i] == null) {
                            put(i, g);
                            break;
                        }
                } else {
                    carried = g;
                    carriedFrom = -1;
                }
            }
            return true;
        }
        int slot = explaining ? -1 : slotAt(mx, my);
        if (slot >= 0) {
            if (button == 1) {
                put(slot, null);
            } else if (ring[slot] != null) {
                carried = ring[slot];
                carriedFrom = slot;
                ring[slot] = null;
            } else if (selected != null && unlocked(selected)) {
                put(slot, selected);
            }
            return true;
        }
        if (button == 0 && tab < CHARMS && stroke.start((mx - BOARD_X) / STEP, (my - BOARD_Y) / STEP)) {
            drawing = true;
            play(Gyromancy.DOT_SOUND.get(), 0.8F, 0.5F);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    private void put(int slot, Glyph g) {
        ring[slot] = g;
        play(g == null ? Gyromancy.DOT_SOUND.get() : SoundEvents.AMETHYST_BLOCK_PLACE, g == null ? 0.6F : 1.1F, 0.6F);
    }

    @Override
    public void mouseMoved(double x, double y) {
        if (drawing)
            if (stroke.move(((float) (x - left) / scale - BOARD_X) / STEP, ((float) (y - top) / scale - BOARD_Y) / STEP))
                play(Gyromancy.DOT_SOUND.get(), 0.8F + stroke.points().size() * 0.09F, 0.5F);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        float mx = (float) (x - left) / scale, my = (float) (y - top) / scale;
        if (drawing) {
            finishStroke();
            return true;
        }
        if (carried != null) {
            Glyph g = carried;
            int from = carriedFrom, slot = slotAt(mx, my);
            carried = null;
            if (slot >= 0) {
                if (from >= 0)
                    ring[from] = ring[slot];                                  // dropping on another glyph swaps them
                put(slot, g);
            } else if (from >= 0) {
                put(from, null);                                              // dropped outside: removed
            }
            return true;
        }
        return super.mouseReleased(x, y, button);
    }
}
