package dev.gyromancy.glyph;

import dev.gyromancy.glyph.Spell.Shot;
import dev.gyromancy.glyph.Spell.Together;
import dev.gyromancy.spell.Reaction;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Says a spell in plain words, as it was understood. */
public final class SpellText {
    /** How glyph names are coloured: dark on paper, bright in the air. */
    public enum Ink {
        PAPER(0x2A1030, 0.6F, 0xB06A10), LIGHT(0xFFFFFF, 0.45F, 0xFFD27A);

        private final int towards, reaction;
        private final float amount;

        Ink(int towards, float amount, int reaction) {
            this.towards = towards;
            this.amount = amount;
            this.reaction = reaction;
        }

        Component name(Glyph g) {
            return g.title().withColor(Glyph.mix(g.isEffect() ? g.color : g.kind.color, towards, amount));
        }
    }

    public static MutableComponent describe(Spell spell, Ink ink) {
        if (spell instanceof Together t) {
            MutableComponent c = Component.empty();
            for (int i = 0; i < t.spells().size(); i++)
                c.append(i == 0 ? "" : " & ").append(describe(t.spells().get(i), ink));
            return c;
        }
        Shot s = (Shot) spell;
        MutableComponent c = Component.empty();
        // A form speaks for its target, unless the target is the only thing that tells where it goes.
        if (s.isProjectile() || s.shape() == Glyph.TOUCH || s.target() == Glyph.CLOSEST)
            c.append(ink.name(s.target())).append(s.shape() == Glyph.TOUCH ? "" : " · ");
        Reaction fused = s.reaction();
        if (s.shape() != Glyph.TOUCH && (fused == null || !fused.isCharm()))
            c.append(form(s.shape(), ink));
        if (fused != null && fused.isCharm())
            c.append(fused(fused, ink));
        c.append(more(s.shaping(), s.filter()));
        if (!s.effects().isEmpty() && (fused == null || !fused.isCharm()))
            c.append(" → ").append(fused != null ? fused(fused, ink) : ink.name(s.effects().getFirst()));
        c.append(more(s.modifiers(), null));
        if (s.payload() != null)
            c.append(" · ").append(ink.name(s.trigger())).append(" : ").append(describe(s.payload(), ink));
        return c;
    }

    private static Component form(Glyph shape, Ink ink) {
        return shape.kind == Glyph.Kind.PROJECTILE ? ink.name(shape) : shape.title().withColor(Glyph.mix(Glyph.Kind.TARGET.color, ink.towards, ink.amount));
    }

    private static Component fused(Reaction r, Ink ink) {
        return r.title().withStyle(s -> s.withBold(true).withColor(ink.reaction));
    }

    private static MutableComponent more(List<Glyph> settings, Glyph filter) {
        List<Glyph> all = new ArrayList<>(settings);
        if (filter != null)
            all.addFirst(filter);
        MutableComponent c = Component.empty();
        for (int i = 0; i < all.size(); i++)
            c.append(i == 0 ? " (" : ", ").append(all.get(i).title()).append(i == all.size() - 1 ? ")" : "");
        return c;
    }

    private SpellText() {}
}
