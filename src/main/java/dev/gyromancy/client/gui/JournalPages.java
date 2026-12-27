package dev.gyromancy.client.gui;

import com.simibubi.create.AllBlocks;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Journal;
import dev.gyromancy.glyph.Journal.Chapter;
import dev.gyromancy.glyph.Journal.Page;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.ItemLike;

/** The bottom half of the grimoire's tabs: Odile's journal. A list of pages on the left, the chosen one on the right. */
final class JournalPages {
    static final int TAB_X = 24, TAB_Y = 220, TAB_W = 28, TAB_H = 20, TAB_STEP = 30;
    private static final int LIST_X = 19, LIST_Y = 49, LIST_W = 165, ROW = 14;
    /** The hand of the Keeper, in the margins. */
    private static final int KEEPER = 0xFF4F4CA8, SMUDGE = 0xFFA89066;
    private static final String SECOND_HAND = "grows", LAST = "last";

    /** The open chapter, or -1 while the spells are open. The page is null for the story of the chapter. */
    static int chapter = -1;
    private static Page page;

    private final GrimoireScreen book;
    private final Map<Item, Recipe<?>> recipes = new HashMap<>();
    private ItemStack hovered = ItemStack.EMPTY;

    JournalPages(GrimoireScreen book) {
        this.book = book;
    }

    static Component title(Page p) {
        return Language.getInstance().has(p.key() + ".title") ? Component.translatable(p.key() + ".title") : p.items().getFirst().getDescription();
    }

    private static Chapter current() {
        return Journal.chapters().get(chapter);
    }

    private static boolean open(Chapter c) {
        return Journal.open(Minecraft.getInstance().player, c);
    }

    private static boolean open(Page p) {
        return Journal.open(Minecraft.getInstance().player, p);
    }

    // ------------------------------------------------------------------ tabs and list

    void tabs(GuiGraphics gui, float mx, float my) {
        List<Chapter> all = Journal.chapters();
        for (int i = 0; i < all.size(); i++) {
            Chapter c = all.get(i);
            boolean open = open(c), lit = i == chapter;
            int x = TAB_X + i * TAB_STEP, y = TAB_Y + (lit ? 2 : 0);
            gui.blit(GrimoireScreen.BOOK, x, y, lit ? 422 : 392, 90, TAB_W, TAB_H, 512, 256);
            gui.fill(x + 4, y + TAB_H - 3, x + TAB_W - 4, y + TAB_H - 2, 0xFF000000 | (open ? c.color() : 0xA89066));
            icon(gui, new ItemStack(face(c)), x + 8, y + 4.2F, 0.75F, open);
        }
        gui.flush();
    }

    private static Item face(Chapter c) {
        return switch (c.id()) {
            case "line" -> Stuff.CURRENT_LENS.get();
            case "winds" -> find(c, "bloom");
            case "grows" -> find(c, "crystals");
            case "box" -> find(c, "hubs");
            case "elsewhere" -> find(c, "portal_pylon");
            default -> find(c, "halo");
        };
    }

    private static Item find(Chapter c, String id) {
        return c.pages().stream().filter(p -> p.id().equals(id)).findFirst().map(Page::icon).orElse(Items.BOOK);
    }

    /** An item, or only its shadow when it isn't known yet. */
    private void icon(GuiGraphics gui, ItemStack stack, float x, float y, float size, boolean known) {
        gui.flush();
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(size, size, 1);
        if (!known)
            gui.setColor(0.24F, 0.17F, 0.13F, 0.6F);
        gui.renderFakeItem(stack, 0, 0);
        gui.flush();
        gui.setColor(1, 1, 1, 1);
        pose.popPose();
    }

    void render(GuiGraphics gui, float mx, float my, float now) {
        hovered = ItemStack.EMPTY;
        Chapter c = current();
        Component name = Component.translatable(c.key());
        book.small(gui, name.getVisualOrderText(), 20, 38, GrimoireScreen.GOLD, 0.8F);
        if (!open(c)) {
            float y = book.paragraph(gui, Component.translatable("gyromancy.journal.closed"), 101, 100, 130, GrimoireScreen.INK, 0.9F, true) + 6;
            book.paragraph(gui, Component.translatable("gyromancy.journal.closed." + c.deed()), 101, y, 130, GrimoireScreen.FAINT, 0.8F, true);
            smears(gui, 204, 30, 200, now);
            return;
        }
        long read = c.pages().stream().filter(JournalPages::open).count();
        Component count = Component.translatable("gyromancy.journal.pages", read, c.pages().size());
        book.small(gui, count.getVisualOrderText(), 184 - book.font().width(count) * 0.65F, 39, GrimoireScreen.FAINT, 0.65F);
        for (int i = 0; i <= c.pages().size(); i++) {
            Page p = i == 0 ? null : c.pages().get(i - 1);
            int y = LIST_Y + i * ROW;
            boolean over = row(mx, my) == i, known = p == null || open(p);
            if (p == page || over)
                gui.fill(LIST_X, y, LIST_X + LIST_W, y + ROW - 1, p == page ? 0x50502810 : 0x28502810);
            icon(gui, new ItemStack(p == null ? Items.WRITABLE_BOOK : p.icon()), LIST_X + 3, y + 0.5F, 0.75F, known);
            Component text = p == null ? Component.translatable("gyromancy.journal.story") : title(p);
            book.small(gui, text.getVisualOrderText(), LIST_X + 20, y + 3.5F, p == null ? 0xFF000000 | Glyph.mix(c.color(), 0x2A1030, 0.5F) : known ? GrimoireScreen.INK : SMUDGE, Math.min(0.8F, 142F / book.font().width(text)));
        }
        gui.flush();
        if (page == null)
            story(gui, c);
        else
            page(gui, page, mx, my, now);
    }

    private int row(float mx, float my) {
        if (mx < LIST_X || mx >= LIST_X + LIST_W || my < LIST_Y)
            return -1;
        int i = (int) ((my - LIST_Y) / ROW);
        return i <= current().pages().size() ? i : -1;
    }

    // ------------------------------------------------------------------ the right page

    private void story(GuiGraphics gui, Chapter c) {
        int color = 0xFF000000 | Glyph.mix(c.color(), 0x2A1030, 0.5F);
        book.paragraph(gui, Component.translatable(c.key()), 285, 22, 160, color, 1.1F, true);
        gui.fill(250, 35, 320, 36, 0x60000000 | c.color());
        text(gui, c.key() + ".story", GrimoireScreen.INK, 42, 206);
    }

    private void text(GuiGraphics gui, String key, int color, float y, float bottom) {
        List<GrimoireScreen.Part> parts = new ArrayList<>();
        for (String line : Component.translatable(key).getString().split("\n"))
            parts.add(new GrimoireScreen.Part(Component.literal(line), color, 4));
        book.write(gui, parts, y, bottom);
    }

    private void page(GuiGraphics gui, Page p, float mx, float my, float now) {
        boolean known = open(p);
        icon(gui, new ItemStack(p.icon()), 203, 20 + (known ? Mth.sin(now * 0.08F) : 0), 1.8F, known);
        int color = 0xFF000000 | Glyph.mix(current().color(), 0x2A1030, 0.5F);
        float y = book.paragraph(gui, title(p), 238, p.items().size() > 1 && known ? 20 : 26, 128, known ? color : SMUDGE, 1, false) + 2;
        if (p.items().size() > 1 && known)
            for (int i = 0; i < p.items().size(); i++)
                spot(gui, new ItemStack(p.items().get(i)), 238 + i * 14, y, 0.75F, mx, my);
        if (p.id().equals(LAST) && known) {
            text(gui, p.key() + ".what", KEEPER, 54, 206);
            return;
        }
        Recipe<?> recipe = p.items().isEmpty() ? null : recipe(shown(p, now));
        float bottom = recipe == null ? 206 : recipe(gui, recipe, shown(p, now), mx, my, now);
        List<GrimoireScreen.Part> parts = new ArrayList<>();
        if (!known) {
            parts.add(new GrimoireScreen.Part(Component.translatable("gyromancy.journal.smudged"), GrimoireScreen.RED, 1));
            parts.add(new GrimoireScreen.Part(Component.translatable("gyromancy.journal.smudged." + (p.id().equals(LAST) ? "last" : p.by().name().toLowerCase(java.util.Locale.ROOT))), GrimoireScreen.INK, 0));
            book.write(gui, parts, 58, 84);
            smears(gui, 204, 88, bottom - 4, now);
            return;
        }
        Language words = Language.getInstance();
        String item = p.icon().getDescriptionId() + ".tooltip.";
        if (words.has(p.key() + ".what"))
            parts.add(new GrimoireScreen.Part(Component.translatable(p.key() + ".what"), GrimoireScreen.INK, 4));
        else {
            parts.add(new GrimoireScreen.Part(plain(item + "summary"), GrimoireScreen.INK, 4));
            for (int i = 1; words.has(item + "condition" + i); i++) {
                parts.add(new GrimoireScreen.Part(plain(item + "condition" + i), GrimoireScreen.GOLD, 0));
                parts.add(new GrimoireScreen.Part(plain(item + "behaviour" + i), GrimoireScreen.INK, 4));
            }
        }
        if (words.has(p.key() + ".odile"))
            parts.add(new GrimoireScreen.Part(Component.translatable(p.key() + ".odile").withStyle(ChatFormatting.ITALIC), 0xFF7A4B2A, 4));
        if (words.has(p.key() + ".keeper") && Journal.chapters().stream().anyMatch(c -> c.id().equals(SECOND_HAND) && open(c)))
            parts.add(new GrimoireScreen.Part(Component.translatable(p.key() + ".keeper").withStyle(ChatFormatting.ITALIC), KEEPER, 0));
        book.write(gui, parts, 56, bottom - 2);
    }

    /** A text written for the tooltips, without their marks. */
    private static Component plain(String key) {
        return Component.literal(Component.translatable(key).getString().replace("_", ""));
    }

    /** Lines of ink that water has washed away. */
    private void smears(GuiGraphics gui, float x, float y, float bottom, float now) {
        for (int i = 0; y < bottom - 4; i++, y += 9) {
            float w = i % 5 == 4 ? 70 : 140 + 20 * Mth.sin(i * 2.4F);
            for (int k = 0; k < 6; k++) {
                float a = x + w * k / 6, b = x + w * (k + 0.8F + 0.15F * Mth.sin(i * 3 + k * 5)) / 6;
                int fade = (int) (46 + 26 * Mth.sin(i * 1.7F + k * 2.1F) + 8 * Mth.sin(now * 0.05F + i + k));
                gui.fill((int) a, (int) y, (int) b, (int) y + 3, fade << 24 | 0x6A4A30);
            }
        }
        gui.flush();
    }

    // ------------------------------------------------------------------ how to make it

    /** Pages about several things show how to make each of them in turn. */
    private static Item shown(Page p, float now) {
        return p.items().get((int) (now / 60) % p.items().size());
    }

    private Recipe<?> recipe(Item item) {
        return recipes.computeIfAbsent(item, i -> {
            var level = Minecraft.getInstance().level;
            return level.getRecipeManager().getRecipes().stream().map(RecipeHolder::value)
                    .filter(r -> r.getResultItem(level.registryAccess()).is(i) && r.getIngredients().stream().anyMatch(in -> !in.isEmpty()))
                    .min(Comparator.comparingInt(r -> r instanceof CraftingRecipe ? 0 : 1)).orElse(null);
        });
    }

    private static ItemLike machine(Recipe<?> r) {
        return switch (String.valueOf(BuiltInRegistries.RECIPE_TYPE.getKey(r.getType())).replace("create:", "")) {
            case "mixing", "compacting" -> AllBlocks.MECHANICAL_MIXER;
            case "pressing" -> AllBlocks.MECHANICAL_PRESS;
            case "filling" -> AllBlocks.SPOUT;
            case "deploying", "sequenced_assembly" -> AllBlocks.DEPLOYER;
            case "milling" -> AllBlocks.MILLSTONE;
            case "crushing" -> AllBlocks.CRUSHING_WHEEL;
            case "mechanical_crafting" -> AllBlocks.MECHANICAL_CRAFTER;
            default -> Items.CRAFTING_TABLE;
        };
    }

    /** Draws a recipe at the foot of the page. @return where the text above it must stop */
    private float recipe(GuiGraphics gui, Recipe<?> r, Item result, float mx, float my, float now) {
        List<Ingredient> parts = r.getIngredients();
        int wide = r instanceof ShapedRecipe s ? s.getWidth() : Math.min(3, parts.size()), high = Mth.positiveCeilDiv(parts.size(), wide);
        float cell = Math.min(13, 39F / high), top = 206 - high * cell, x = 206;
        for (int i = 0; i < parts.size(); i++) {
            float cx = x + i % wide * cell, cy = top + i / wide * cell;
            gui.fill((int) cx, (int) cy, (int) (cx + cell - 1), (int) (cy + cell - 1), 0x30502810);
            ItemStack[] any = parts.get(i).getItems();
            if (any.length > 0)
                spot(gui, any[(int) (now / 25) % any.length], cx + 0.3F, cy + 0.3F, (cell - 1.6F) / 16, mx, my);
        }
        float middle = top + high * cell / 2, after = x + wide * cell + 8;
        spot(gui, new ItemStack(machine(r)), after, middle - 7, 0.85F, mx, my);
        book.small(gui, Component.literal("→").getVisualOrderText(), after + 19, middle - 4, GrimoireScreen.FAINT, 1);
        spot(gui, r.getResultItem(Minecraft.getInstance().level.registryAccess()), after + 33, middle - 9, 1.1F, mx, my);
        float line = Math.min(top, middle - 10) - 9;
        book.small(gui, Component.translatable("gyromancy.journal.recipe").getVisualOrderText(), 204, line, GrimoireScreen.GOLD, 0.7F);
        return line - 3;
    }

    private void spot(GuiGraphics gui, ItemStack stack, float x, float y, float size, float mx, float my) {
        icon(gui, stack, x, y, size, true);
        if (stack.getCount() > 1)
            above(gui, stack.getCount(), x + 16 * size, y + 16 * size);
        if (mx >= x && mx < x + 16 * size && my >= y && my < y + 16 * size)
            hovered = stack;
    }

    private void above(GuiGraphics gui, int count, float right, float bottom) {
        gui.pose().pushPose();
        gui.pose().translate(0, 0, 200);
        String n = String.valueOf(count);
        book.small(gui, Component.literal(n).getVisualOrderText(), right - book.font().width(n) * 0.7F, bottom - 6, GrimoireScreen.INK, 0.7F);
        gui.pose().popPose();
    }

    // ------------------------------------------------------------------ the mouse

    private static int tabAt(float mx, float my) {
        int i = Mth.floor((mx - TAB_X) / TAB_STEP);
        return my >= TAB_Y && my < TAB_Y + TAB_H + 2 && i >= 0 && i < Journal.chapters().size() && mx - TAB_X - i * TAB_STEP < TAB_W ? i : -1;
    }

    boolean tooltip(GuiGraphics gui, float mx, float my, int mouseX, int mouseY) {
        int tab = tabAt(mx, my);
        if (tab >= 0)
            gui.renderTooltip(book.font(), Component.translatable(Journal.chapters().get(tab).key()), mouseX, mouseY);
        else if (chapter >= 0 && !hovered.isEmpty())
            gui.renderTooltip(book.font(), hovered.getHoverName(), mouseX, mouseY);
        return tab >= 0 || chapter >= 0;
    }

    /** @return true when the click was for the journal */
    boolean click(float mx, float my) {
        int tab = tabAt(mx, my);
        if (tab >= 0) {
            chapter = tab;
            page = null;
            book.play(Gyromancy.PAGE_SOUND.get(), 1, 0.6F);
            return true;
        }
        if (chapter < 0)
            return false;
        int row = open(current()) ? row(mx, my) : -1;
        if (row >= 0) {
            page = row == 0 ? null : current().pages().get(row - 1);
            book.play(Gyromancy.DOT_SOUND.get(), 1, 0.4F);
        }
        return row >= 0;
    }

    /** Shows a page, by name. */
    static void show(int which, String id) {
        chapter = which;
        page = which < 0 ? null : current().pages().stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
    }
}
