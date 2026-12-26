package dev.gyromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.gyromancy.block.SingingStandBlockEntity;
import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Knowledge;
import dev.gyromancy.glyph.Ring;
import dev.gyromancy.glyph.SpellText;
import dev.gyromancy.glyph.SpellText.Ink;
import dev.gyromancy.glyph.Tracing.Guess;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.spell.Reaction;
import dev.gyromancy.wand.PartItem;
import dev.gyromancy.wand.WandParts.Gear;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Paints the ring that a wand unfolds above a singing stand, and the grid of lights where glyphs are traced. */
final class StandRing {
    private static final float R = StandWriter.RADIUS, STEP = StandWriter.STEP;

    /** Stands on screen in this frame. */
    static final Set<SingingStandBlockEntity> SEEN = new HashSet<>();

    static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || SEEN.isEmpty())
            return;
        Vec3 eye = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        buffers.endBatch();
        for (SingingStandBlockEntity stand : SEEN) {
            pose.pushPose();
            pose.translate(stand.getBlockPos().getX() - eye.x, stand.getBlockPos().getY() - eye.y, stand.getBlockPos().getZ() - eye.z);
            draw(stand, event.getPartialTick().getGameTimeDeltaPartialTick(false), pose, buffers);
            pose.popPose();
        }
        SEEN.clear();
        buffers.endBatch();
    }

    static void draw(SingingStandBlockEntity stand, float partial, PoseStack pose, MultiBufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        int slots = stand.slots();
        if (slots == 0 || player == null)
            return;
        var pos = stand.getBlockPos();
        boolean pondered = stand.getLevel() != mc.level;
        Vec3 eye = player.getEyePosition(partial), n = pondered ? new Vec3(-1, 0, -1).normalize() : StandWriter.facing(pos, eye), c = StandWriter.centre(pos, n);
        float shown = pondered ? 1 : Mth.clamp((7 - (float) Math.sqrt(eye.distanceToSqr(c))) / 2, 0, 1), now = StandWriter.now();
        if (shown <= 0)
            return;
        boolean mine = !pondered && pos.equals(StandWriter.target), way = stand.sunwise, chisel = mine && StandWriter.holdsChisel(player);
        List<Glyph> ring = stand.ring();
        Ring.Reading reading = Ring.read(ring);
        boolean works = reading.works(), single = slots == 1;
        int tint = way ? 0xFFB347 : 0x7FB8FF;

        pose.pushPose();
        pose.translate(c.x - pos.getX(), c.y - pos.getY(), c.z - pos.getZ());
        Glow.face(pose, n);
        Glow.square(Glow.ink(buffers, Glow.GLOW), pose, 1.45F, 0x0C0616, 0.55F * shown);
        for (int k = 0; k < 2; k++) {
            pose.pushPose();
            pose.translate(0, 0, 0.01F);
            pose.mulPose(Axis.ZP.rotationDegrees((k == 0 ? -1 : 0.6F) * (way ? 1 : -1) * now * 0.6F));
            Glow.square(Glow.ink(buffers, k == 0 ? Glow.CIRCLE : Glow.SMALL_CIRCLE), pose, k == 0 ? 1.17F : 0.6F, Glyph.mix(tint, 0xFFFFFF, 0.5F), (k == 0 ? 0.42F : 0.25F) * shown);
            Glow.square(Glow.add(buffers, k == 0 ? Glow.CIRCLE : Glow.SMALL_CIRCLE), pose, k == 0 ? 1.17F : 0.6F, tint, 0.4F * shown);
            pose.popPose();
        }
        // Where reading starts and which way it goes: three sparks run along the ring.
        for (int i = 0; i < 3; i++) {
            float a = (now * 0.03F + i * 0.09F) % 1 * Mth.TWO_PI * (way ? 1 : -1);
            at(pose, Mth.sin(a) * R * 1.2F, Mth.cos(a) * R * 1.2F, () -> Glow.square(Glow.add(buffers, Glow.GLOW), pose, 0.06F, tint, 0.8F * shown));
        }
        float size = Math.min(0.14F, 1.75F / slots * 0.45F), reader = now * 0.06F % 1.5F * slots;
        for (int i = 0; i < slots; i++) {
            int slot = i;
            float a = StandWriter.slotAngle(i, slots, way);
            Glyph g = i < ring.size() ? ring.get(i) : null;
            Glyph ghost = g == null && mine ? StandWriter.ghost(player, i, way) : null;
            boolean over = mine && StandWriter.hover == i, chosen = chisel && StandWriter.chosen == i;
            boolean culprit = !works && i == reading.at();
            boolean fused = works && g != null && fused(ring, i);
            at(pose, Mth.sin(a) * R, Mth.cos(a) * R, () -> {
                Glow.square(Glow.ink(buffers, Glow.GLOW), pose, size * 2.3F, 0x07030F, 0.9F * shown);
                Glow.square(Glow.ink(buffers, Glow.HEX), pose, size * 1.5F, chosen ? 0xFFF1C0 : over ? 0xFFFFFF : 0xA98BD6, (chosen || over ? 0.9F : 0.45F) * shown);
                if (chosen)
                    Glow.square(Glow.add(buffers, Glow.GLOW), pose, size * 2.4F, tint, (0.5F + 0.3F * Mth.sin(now * 0.2F)) * shown);
                if (fused)
                    Glow.square(Glow.add(buffers, Glow.SMALL_STAR), pose, size * (1.9F + 0.35F * Mth.sin(now * 0.3F + slot)), 0xFFD27A, 0.8F * shown);
                if (works && g != null)
                    Glow.square(Glow.add(buffers, Glow.GLOW), pose, size * 2.6F, g.lightColor(), Math.max(0, 1 - Math.abs(reader - slot)) * 0.8F * shown);
                if (culprit) {
                    Glow.square(Glow.add(buffers, Glow.GLOW), pose, size * 2.8F, 0xFF3A2A, (0.7F + 0.25F * Mth.sin(now * 0.25F)) * shown);
                    pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(now * 0.4F) * 16));
                }
                if (g != null)
                    Glow.glyph(buffers, pose, g, size, culprit ? 0xFF6A5A : tone(g), shown, 1);
                else if (ghost != null)
                    Glow.glyph(buffers, pose, ghost, size, 0xB9A8D8, 0.28F * shown, 1);
            });
        }
        if (chisel)
            grid(player, stand, pose, buffers, now);
        else if (single && !ring.isEmpty())
            Glow.glyph(buffers, pose, ring.getFirst(), 0.3F, tone(ring.getFirst()), 0.6F * shown, 1);
        words(mc, player, stand, ring, reading, single, mine, pose, buffers, shown);
        pose.popPose();
    }

    /** Whether a glyph has fused with one of its neighbours. */
    private static boolean fused(List<Glyph> ring, int i) {
        return i > 0 && fuses(ring.get(i - 1), ring.get(i)) || i + 1 < ring.size() && fuses(ring.get(i), ring.get(i + 1));
    }

    private static boolean fuses(Glyph a, Glyph b) {
        return b.isEffect() && (a.isEffect() || a.kind == Glyph.Kind.PROJECTILE) && Reaction.of(a, b) != null;
    }

    static String price(Glyph g) {
        return g.price() == Math.round(g.price()) ? String.valueOf(Math.round(g.price())) : String.valueOf(g.price());
    }

    static int tone(Glyph g) {
        return g.isEffect() ? g.color : g.kind.color;
    }

    private static void at(PoseStack pose, float x, float y, Runnable draw) {
        pose.pushPose();
        pose.translate(x, y, 0.02F);
        draw.run();
        pose.popPose();
    }

    private static void grid(LocalPlayer player, SingingStandBlockEntity stand, PoseStack pose, MultiBufferSource buffers, float now) {
        Glow.square(Glow.ink(buffers, Glow.GLOW), pose, 0.86F, 0x07030F, 0.92F);
        var stroke = StandWriter.STROKE;
        List<Guess> guesses = StandWriter.tracing ? stroke.guesses(g -> Knowledge.unlocked(player, g)) : List.of();
        Glyph guide = stroke.isEmpty() ? StandWriter.ghost(player, StandWriter.chosen, stand.sunwise) : null;
        for (int q = -2; q <= 2; q++)
            for (int r = -2; r <= 2; r++) {
                if (Math.abs(q + r) > 2)
                    continue;
                int fq = q, fr = r;
                float x = Glyph.gridX(q, r) * STEP, y = -Glyph.gridY(r) * STEP;
                boolean near = Mth.square(x - StandWriter.gazeX) + Mth.square(y - StandWriter.gazeY) < STEP * STEP * 0.25F;
                boolean next = guesses.stream().anyMatch(g -> g.next()[0] == fq && g.next()[1] == fr);
                at(pose, x, y, () -> {
                    if (next)
                        Glow.square(Glow.add(buffers, Glow.GLOW), pose, 0.075F + 0.015F * Mth.sin(now * 0.3F), 0xB58CFF, 0.75F);
                    Glow.square(Glow.ink(buffers, Glow.GLOW), pose, near ? 0.05F : 0.028F, near ? 0xFFF4D0 : 0xD9CCF2, 0.95F);
                });
            }
        if (guide != null) {
            path(pose, buffers, points(guide.path), 0xB9A8D8, 0.4F, 0.018F);
            // A light runs along the stroke to show how it is drawn.
            float[] p = points(guide.path);
            float t = now % 50 / 36 * (p.length / 2F - 1);
            int i = (int) t;
            if (i < p.length / 2 - 1)
                at(pose, Mth.lerp(t - i, p[i * 2], p[i * 2 + 2]), Mth.lerp(t - i, p[i * 2 + 1], p[i * 2 + 3]), () -> Glow.square(Glow.add(buffers, Glow.GLOW), pose, 0.09F, tone(guide), 0.95F));
        }
        if (!stroke.isEmpty()) {
            List<int[]> dots = stroke.points();
            float shake = StandWriter.tracing ? 0 : Mth.sin(now * 3) * 0.02F;
            float[] p = new float[dots.size() * 2 + (StandWriter.tracing ? 2 : 0)];
            for (int i = 0; i < dots.size(); i++) {
                p[i * 2] = Glyph.gridX(dots.get(i)[0], dots.get(i)[1]) * STEP + shake;
                p[i * 2 + 1] = -Glyph.gridY(dots.get(i)[1]) * STEP;
            }
            if (StandWriter.tracing) {
                p[p.length - 2] = StandWriter.gazeX;
                p[p.length - 1] = StandWriter.gazeY;
            }
            float alpha = StandWriter.tracing ? 1 : Mth.clamp(1 - (now - StandWriter.failedAt) / 14, 0, 1);
            path(pose, buffers, p, StandWriter.tracing ? 0xC79BFF : 0xFF6A5A, alpha, 0.03F);
        }
        float since = now - StandWriter.lastWrittenAt;
        if (since < 20 && StandWriter.lastWritten != null) {
            Glyph g = StandWriter.lastWritten;
            Glow.square(Glow.add(buffers, Glow.SHOCK), pose, 0.8F * Glow.ease(since / 20), tone(g), 1 - since / 20);
            Glow.glyph(buffers, pose, g, 0.34F + since * 0.004F, tone(g), 1 - since / 20, 1);
        }
    }

    private static float[] points(int[] path) {
        float[] p = new float[path.length];
        for (int i = 0; i < path.length; i += 2) {
            p[i] = Glyph.gridX(path[i], path[i + 1]) * STEP;
            p[i + 1] = -Glyph.gridY(path[i + 1]) * STEP;
        }
        return p;
    }

    private static void path(PoseStack pose, MultiBufferSource buffers, float[] p, int color, float alpha, float width) {
        Vec3 viewer = new Vec3(0, 0, 50);
        for (int i = 0; i + 3 < p.length; i += 2) {
            Vec3 a = new Vec3(p[i], p[i + 1], 0.03), b = new Vec3(p[i + 2], p[i + 3], 0.03);
            Glow.ribbon(Glow.add(buffers, Glow.LINE), pose, a, b, viewer, width * 2.6F, width * 2.6F, color, alpha * 0.6F, alpha * 0.6F, 0.5F, 0.5F);
            Glow.ribbon(Glow.ink(buffers, Glow.LINE), pose, a, b, viewer, width, width, Glyph.mix(color, 0xFFFFFF, 0.7F), alpha, alpha, 0.5F, 0.5F);
        }
    }

    // ------------------------------------------------------------------ words

    private static void words(Minecraft mc, LocalPlayer player, SingingStandBlockEntity stand, List<Glyph> ring, Ring.Reading reading, boolean single,
                              boolean mine, PoseStack pose, MultiBufferSource buffers, float shown) {
        List<Component> below = new ArrayList<>();
        if (!single) {
            Gear gear = stand.gear.getItem() instanceof PartItem p && p.part instanceof Gear g ? g : Gear.PLAIN;
            if (ring.isEmpty())
                below.add(Component.translatable("gyromancy.stand.start").withColor(0xCFC4E4));
            else if (!reading.works())
                below.add(reading.clue().copy().withColor(0xFF9A8A));
            else {
                int i = 0;
                for (var turn : reading.turns()) {
                    MutableComponent line = reading.turns().size() > 1 ? Component.literal(++i + ". ").withColor(0xFFD27A) : Component.empty();
                    below.add(line.append(SpellText.describe(turn, Ink.LIGHT)).append(Component.literal("  "))
                            .append(Component.translatable("gyromancy.book.cost", CastHandler.cost(turn, gear)).withColor(0xC79BFF)));
                }
            }
        }
        // Everything is said above the ring, where nothing hides it: what the spell does, then what can be done.
        List<FormattedCharSequence> spoken = new ArrayList<>();
        for (Component line : below)
            spoken.addAll(mc.font.split(line, 270));
        float y = 1.27F + (spoken.size() - 1) * 0.125F;
        for (int i = 0; i < spoken.size(); i++)
            text(mc.font, spoken.get(i), 0, y - i * 0.125F, 0.0112F, pose, buffers, shown);
        if (!mine)
            return;
        Component top;
        if (StandWriter.tracing) {
            List<Guess> guesses = StandWriter.STROKE.guesses(g -> Knowledge.unlocked(player, g));
            Glyph now = StandWriter.STROKE.match(g -> Knowledge.unlocked(player, g));
            MutableComponent c = now == null ? Component.empty() : now.title().withStyle(s -> s.withBold(true).withColor(now.lightColor()));
            guesses.stream().sorted(Comparator.comparingInt(g -> g.glyph().path.length)).limit(4).forEach(g ->
                    c.append(c.getSiblings().isEmpty() && now == null ? "" : "  ·  ").append(g.glyph().title().withColor(0xCFC4E4)));
            top = c;
        } else if (StandWriter.hover >= 0 && StandWriter.hover < ring.size()) {
            Glyph g = ring.get(StandWriter.hover);
            top = g.title().withColor(g.lightColor()).append(Component.literal("  × " + price(g) + "  ").withColor(0xC79BFF)).append(Component.translatable("gyromancy.stand.erase").withColor(0x9A94A6));
        } else if (StandWriter.holdsChisel(player))
            top = Component.translatable("gyromancy.stand.trace").withColor(0xCFC4E4);
        else
            top = Component.translatable("gyromancy.stand.tools").withColor(0x9A94A6);
        List<FormattedCharSequence> lines = mc.font.split(top, 300);
        for (int i = 0; i < lines.size(); i++)
            text(mc.font, lines.get(i), 0, (spoken.isEmpty() ? 1.27F : y + 0.17F) + (lines.size() - 1 - i) * 0.11F, 0.0095F, pose, buffers, 1);
    }

    static void text(Font font, FormattedCharSequence line, float x, float y, float size, PoseStack pose, MultiBufferSource buffers, float alpha) {
        float half = font.width(line) * size / 2;
        pose.pushPose();
        pose.translate(x, y, 0.035F);
        pose.scale(half * 1.35F + 0.1F, 0.13F, 1);
        Glow.square(Glow.ink(buffers, Glow.GLOW), pose, 1, 0x07030F, 0.85F * alpha);
        pose.popPose();
        pose.pushPose();
        pose.translate(x, y, 0.04F);
        pose.scale(size, -size, size);
        int a = Mth.clamp((int) (alpha * 255), 8, 255) << 24;
        font.drawInBatch(line, -font.width(line) / 2F, -4, 0xFFFFFF | a, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
        pose.popPose();
    }

    private StandRing() {}
}
