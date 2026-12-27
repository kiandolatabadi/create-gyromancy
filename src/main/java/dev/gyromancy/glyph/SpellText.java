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
            for (int i = 0; i < t.spells().size(); i++) {
                // Several effects on the same place: the place is said once.
                boolean same = i > 0 && t.spells().get(i) instanceof Shot s && t.spells().get(i - 1) instanceof Shot last && s.sharesAim(last) && last.payload() == null && !s.isProjectile();
                c.append(i == 0 ? "" : " & ").append(same ? what((Shot) t.spells().get(i), ink) : describe(t.spells().get(i), ink));
            }
            return c;
        }
        Shot s = (Shot) spell;
        MutableComponent c = Component.empty();
        // A form speaks for its target, unless the target is the only thing that tells where it goes.
        if (s.isProjectile() || s.shape() == Glyph.TOUCH || s.target() == Glyph.CLOSEST)
            c.append(ink.name(s.target())).append(s.shape() == Glyph.TOUCH ? "" : " · ");
        Reaction fused = s.reaction();
        if (s.shape() != Glyph.TOUCH && fused == null)
            c.append(form(s.shape(), ink));
        if (fused != null)
            c.append(named(fused.title(), ink));
        c.append(more(s.shaping(), s.filter()));
        if (!s.effects().isEmpty() && fused == null)
            c.append(" → ").append(s.legend() != null ? named(s.legend().title(), ink) : ink.name(s.effects().getFirst()));
        return c.append(after(s, ink));
    }

    private static MutableComponent what(Shot s, Ink ink) {
        return Component.empty().append(ink.name(s.effects().getFirst())).append(after(s, ink));
    }

    private static MutableComponent after(Shot s, Ink ink) {
        MutableComponent c = more(s.modifiers(), null);
        if (s.payload() != null)
            c.append(" · ").append(ink.name(s.trigger())).append(" : ").append(describe(s.payload(), ink));
        return c;
    }

    private static Component form(Glyph shape, Ink ink) {
        return shape.kind == Glyph.Kind.PROJECTILE ? ink.name(shape) : shape.title().withColor(Glyph.mix(Glyph.Kind.TARGET.color, ink.towards, ink.amount));
    }

    private static Component named(MutableComponent title, Ink ink) {
        return title.withStyle(s -> s.withBold(true).withColor(ink.reaction));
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
