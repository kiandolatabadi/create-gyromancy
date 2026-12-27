package dev.gyromancy.client.gui;

import dev.gyromancy.glyph.Journal;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/** Pages of the journal that can be read now. Several at once share one small note. */
public class PageToast implements Toast {
    private static final int WIDTH = 170, HEIGHT = 30, TIME = 4000;
    private final MutableComponent title, name;
    private final ItemStack icon;

    public PageToast(List<String> names) {
        Journal.Chapter chapter = Journal.chapters().stream().filter(c -> names.contains(c.id())).findFirst().orElse(null);
        Journal.Page page = Journal.chapters().stream().flatMap(c -> c.pages().stream()).filter(p -> names.contains(p.name())).findFirst().orElse(null);
        Component found = page != null || chapter != null ? null : java.util.stream.Stream.concat(names.stream().filter(n -> n.startsWith("feat.")), names.stream()).map(PageToast::found).filter(java.util.Objects::nonNull).findFirst().orElse(null);
        title = Component.translatable(names.stream().anyMatch(n -> n.startsWith("feat.")) ? "gyromancy.toast.feat" : chapter != null ? "gyromancy.toast.chapter" : "gyromancy.toast.page");
        name = chapter != null ? Component.translatable(chapter.key()) : page != null ? JournalPages.title(page).copy() : found != null ? found.copy() : Component.empty();
        icon = page != null ? new ItemStack(page.icon()) : new ItemStack(dev.gyromancy.Gyromancy.GRIMOIRE.get());
        if (names.size() > 1)
            name.append(" +" + (names.size() - 1));
    }

    /** The name of a spell, a current or a Legend that has just been written down. */
    private static Component found(String name) {
        for (dev.gyromancy.spell.Legend l : dev.gyromancy.spell.Legend.values())
            if (name.equals(l.earned()) || name.equals(l.known()))
                return l.title();
        for (dev.gyromancy.spell.Reaction r : dev.gyromancy.spell.Reaction.values())
            if (name.equals(r.known()))
                return r.title();
        return name.startsWith("current.") ? Component.translatable("current.gyromancy." + name.substring(8)) : null;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    @Override
    public Visibility render(GuiGraphics gui, ToastComponent toasts, long time) {
        var font = toasts.getMinecraft().font;
        gui.fill(1, 0, WIDTH - 1, HEIGHT - 2, 0xF0EBDDB8);
        gui.fill(0, 1, WIDTH, HEIGHT - 3, 0xF0EBDDB8);
        gui.renderOutline(1, 1, WIDTH - 2, HEIGHT - 4, 0xFF8F5F24);
        gui.renderItem(icon, 7, 6);
        gui.drawString(font, title, 30, 5, 0xFF9A5B10, false);
        gui.drawString(font, font.plainSubstrByWidth(name.getString(), WIDTH - 36), 30, 16, 0xFF3A2536, false);
        return time < TIME * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.SHOW : Visibility.HIDE;
    }
}
