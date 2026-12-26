package dev.gyromancy.client.gui;

import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.glyph.Glyph;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** A new glyph: its rune draws itself, with its name and what it does. */
public class GlyphToast implements Toast {
    private static final int WIDTH = 200, TEXT = 142;
    private final Glyph glyph;
    private final boolean quick;
    private List<FormattedCharSequence> lines;

    public GlyphToast(Glyph glyph, boolean quick) {
        this.glyph = glyph;
        this.quick = quick;
    }

    private List<FormattedCharSequence> lines() {
        if (lines == null)
            lines = net.minecraft.client.Minecraft.getInstance().font.split(glyph.description(), (int) (TEXT / 0.8F));
        return lines;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return Math.max(50, 32 + lines().size() * 8);
    }

    @Override
    public Visibility render(GuiGraphics gui, ToastComponent toasts, long time) {
        Font font = toasts.getMinecraft().font;
        int w = width(), h = height() - 2, color = GuiGlyph.color(glyph);
        gui.fill(1, 0, w - 1, h, 0xF0181224);
        gui.fill(0, 1, w, h - 1, 0xF0181224);
        gui.renderOutline(1, 1, w - 2, h - 2, 0xFF5B4A78);
        gui.fill(6, 6, 46, 46 > h - 4 ? h - 4 : 46, 0xFF0E0A17);
        gui.renderOutline(6, 6, 40, Math.min(40, h - 10), 0xFF000000 | Glyph.mix(color, 0x181224, 0.45F));
        gui.flush();
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(26, 26, 0);
        float drawn = Math.min(1, time / 900F), flash = Math.max(0, 1 - Math.abs(time - 950) / 450F);
        Glow.square(Glow.add(gui.bufferSource(), Glow.GLOW), pose, 22, color, 0.25F + 0.6F * flash);
        pose.scale(1, -1, 1);
        Glow.glyph(gui.bufferSource(), pose, glyph, 13, color, 1, drawn);
        pose.popPose();
        gui.flush();
        gui.drawString(font, Component.translatable("gyromancy.toast.one"), 52, 7, 0xFFB9A6D6, false);
        gui.drawString(font, glyph.title(), 52, 18, 0xFF000000 | glyph.lightColor(), false);
        pose.pushPose();
        pose.translate(52, 30, 0);
        pose.scale(0.8F, 0.8F, 1);
        for (int i = 0; i < lines().size(); i++)
            gui.drawString(font, lines().get(i), 0, i * 10, 0xFFE8E0F5, false);
        pose.popPose();
        return time < (quick ? 3500 : 7500) * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.SHOW : Visibility.HIDE;
    }
}
