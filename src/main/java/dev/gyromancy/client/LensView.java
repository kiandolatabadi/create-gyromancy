package dev.gyromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.item.LensItem;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.net.Payloads.Lines;
import dev.gyromancy.net.Payloads.Piece;
import dev.gyromancy.world.Braid;
import dev.gyromancy.world.Current;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The wild currents, as a lens shows them: streams of light, each in its own colour, wound around each other where two of them meet.
 * Looked through, the lens brings them closer, shows them through stone, and names the one in the middle.
 * What a Wellspring pours is there for everyone to see. Lines between pylons are drawn by the pylons.
 */
final class LensView {
    private static final double CROSSING = 8;
    private static final float FAR = 104;

    /** A line cut into short steps, as a curve. Each step knows what flows there. The first one is counted from the start of the whole line, so that nothing jumps when a new piece arrives. */
    private record Strand(Piece piece, int first, Vec3[] points, Braid[] braids) {}

    /** Steps between two points of a wild line. */
    private static final int CUTS = 2;

    private static List<Strand> strands = List.of();
    private static Strand looked;
    private static Braid lookedAt = Braid.NONE;
    private static float shown;

    static void receive(Lines lines) {
        List<Strand> made = new ArrayList<>();
        for (Piece piece : lines.pieces()) {
            List<Vec3> p = new ArrayList<>();
            List<Vec3> q = piece.points();
            for (int i = 0; i + 1 < q.size(); i++) {
                // A line that somebody pours is straight, a wild one is a curve through its points.
                int cuts = q.size() > 2 ? CUTS : Math.max(1, Mth.ceil(q.get(0).distanceTo(q.get(1)) / 1.6));
                for (int c = 0; c < cuts; c++)
                    p.add(curve(q.get(Math.max(0, i - 1)), q.get(i), q.get(i + 1), q.get(Math.min(q.size() - 1, i + 2)), c / (double) cuts));
            }
            if (p.isEmpty())
                continue;
            p.add(piece.points().getLast());
            Braid[] braids = new Braid[p.size()];
            java.util.Arrays.fill(braids, new Braid(piece.braid()));
            made.add(new Strand(piece, piece.start() * CUTS, p.toArray(Vec3[]::new), braids));
        }
        for (Strand s : made)
            for (Strand other : made) {
                if (s == other || s.piece.held() || (other.piece.braid() & ~s.piece.braid()) == 0)
                    continue;
                for (int i = 0; i < s.points.length; i++)
                    for (Vec3 q : other.points)
                        if (s.points[i].distanceToSqr(q) < CROSSING * CROSSING) {
                            s.braids[i] = s.braids[i].with(new Braid(other.piece.braid()));
                            break;
                        }
            }
        strands = made;
    }

    /** Goes from b to c, coming from a and leaving towards d. */
    private static Vec3 curve(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double t) {
        double t2 = t * t, t3 = t2 * t;
        return a.scale(-t3 + 2 * t2 - t).add(b.scale(3 * t3 - 5 * t2 + 2)).add(c.scale(-3 * t3 + 4 * t2 + t)).add(d.scale(t3 - t2)).scale(0.5);
    }

    /** How clearly a point is seen, from its distance on the map. The Sky runs so high that only that counts. */
    private static float clear(Vec3 p, Vec3 eye, float far) {
        return Mth.clamp((far - (float) Math.sqrt(Mth.square(p.x - eye.x) + Mth.square(p.z - eye.z))) / 26, 0, 1);
    }

    /** Strong lines are wide. */
    static float width(float stress) {
        return Mth.clamp((float) Math.sqrt(stress / 1400F), 0.7F, 2.2F);
    }

    /** Leaves, drops, embers and sparks ride along. */
    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            strands = List.of();
            return;
        }
        if (mc.player == null || mc.isPaused() || shown <= 0 && strands.stream().allMatch(s -> s.piece.held()))
            return;
        RandomSource random = mc.level.random;
        for (Strand s : strands)
            for (int tries = 0; tries < 2; tries++) {
                int i = random.nextInt(s.points.length - 1);
                Vec3 p = s.points[i];
                if (p.distanceToSqr(mc.player.position()) > 36 * 36)
                    continue;
                Vec3 along = s.points[i + 1].subtract(p).normalize().scale((0.22 + Math.abs(s.piece.rpm()) * 0.004) * (s.piece.rpm() < 0 ? -1 : 1));
                p = p.add(random.nextGaussian() * 0.7, random.nextGaussian() * 0.6, random.nextGaussian() * 0.7);
                mc.level.addParticle(new GlowOptions(random.nextInt(3) == 0 ? s.braids[i].lead().look : GlowOptions.Look.MOTE, s.braids[i].color(random.nextInt(6)), 0.11F, 36), p.x, p.y, p.z, along.x, along.y, along.z);
            }
    }

    static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES)
            return;
        Minecraft mc = Minecraft.getInstance();
        boolean through = mc.player != null && LensItem.isLookedThrough(mc.player);
        shown = Mth.clamp(shown + (through ? 0.06F : -0.1F), 0, 1);
        looked = null;
        if (strands.isEmpty())
            return;
        Vec3 eye = event.getCamera().getPosition(), look = new Vec3(event.getCamera().getLookVector());
        float now = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        // Ink gives them a body in full daylight, light makes them shine in the dark.
        for (int pass = 0; pass < 2; pass++) {
            var light = pass == 0 ? Glow.ink(buffers, Glow.LINE) : Glow.add(buffers, Glow.STREAKS);
            for (Strand s : strands)
                if (!s.piece.held())
                    draw(light, pose, s, eye, now, pass == 0 ? 0.5F : 0.75F, pass == 0 ? 1.4F : 1.1F);
        }
        buffers.endBatch();
        if (shown > 0) {
            var xray = Glow.xray(buffers, Glow.STREAKS);
            double best = 0.99;
            for (Strand s : strands) {
                if (!s.piece.held())
                    draw(xray, pose, s, eye, now, 0.6F * shown, 0.8F);
                for (int i = 0; i < s.points.length; i++) {
                    double facing = s.points[i].subtract(eye).normalize().dot(look);
                    if (facing > best) {
                        best = facing;
                        looked = s;
                        lookedAt = s.braids[i];
                    }
                }
            }
            buffers.endBatch();
        }
        pose.popPose();
    }

    private static void draw(VertexConsumer light, PoseStack pose, Strand s, Vec3 eye, float now, float strength, float wide) {
        int from = 0;
        // Pieces of the same braid are drawn in one go, so that their strands wind without a seam.
        for (int i = 1; i <= s.points.length; i++)
            if (i == s.points.length || !s.braids[i].equals(s.braids[from])) {
                int to = Math.min(i, s.points.length - 1);
                if (to > from) {
                    boolean high = s.points[from].y - eye.y > 50;
                    Vec3[] part = java.util.Arrays.copyOfRange(s.points, from, to + 1);
                    // Every point fades by itself: with the distance, and towards both ends of the line.
                    float[] seen = new float[part.length];
                    float most = 0;
                    for (int k = 0; k < part.length; k++) {
                        int end = Math.min(from + k, s.points.length - 1 - from - k);
                        seen[k] = strength * clear(part[k], eye, high ? 156 : FAR) * (s.points.length > 8 ? Math.min(1, end / 4F) : 1);
                        most = Math.max(most, seen[k]);
                    }
                    if (most > 0.01F)
                        braid(light, pose, part, s.braids[from].pures(), eye, now, s.piece.rpm(), wide * 0.62F * width(s.piece.stress()) * (high ? 3.4F : 1), seen, s.first + from, 0.34F);
                }
                from = to;
            }
    }

    /** The same strength everywhere. */
    static void braid(VertexConsumer light, PoseStack pose, Vec3[] points, List<Current> runs, Vec3 eye, float now, float rpm, float width, float strength, float step) {
        float[] seen = new float[points.length];
        java.util.Arrays.fill(seen, strength);
        braid(light, pose, points, runs, eye, now, rpm, width, seen, 0, step);
    }

    /**
     * Ribbons that wind around one line, one for each current in it. Each is a single strip without a seam.
     * @param first how many steps of the line come before these points
     * @param step  how much of the pattern goes into one step
     */
    static void braid(VertexConsumer light, PoseStack pose, Vec3[] points, List<Current> runs, Vec3 eye, float now, float rpm, float width, float[] strength, int first, float step) {
        int n = runs.size(), last = points.length - 1;
        float flow = now * 0.02F * Math.max(0.6F, Math.abs(rpm) / 24F) * (rpm < 0 ? -1 : 1);
        Vec3[][] wound = new Vec3[n][points.length];
        for (int i = 0; i <= last; i++) {
            Vec3 along = points[Math.min(i + 1, last)].subtract(points[Math.max(0, i - 1)]).normalize();
            Vec3 side = Math.abs(along.y) > 0.95 ? new Vec3(1, 0, 0) : along.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(along);
            for (int k = 0; k < n; k++) {
                double a = (first + i) * 0.45 + k * Math.PI * 2 / n + now * 0.012, r = n == 1 ? 0 : width * 0.85;
                wound[k][i] = points[i].add(side.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
            }
        }
        float w = width * (n == 1 ? 1 : n == 2 ? 0.75F : 0.55F);
        for (int k = 0; k < n; k++) {
            Vec3[] path = wound[k], sides = new Vec3[points.length];
            Vec3 before = null;
            for (int i = 0; i <= last; i++) {
                // Both pieces that meet in a point share its edge, so the ribbon bends instead of breaking.
                Vec3 side = path[Math.min(i + 1, last)].subtract(path[Math.max(0, i - 1)]).cross(eye.subtract(path[i]));
                side = side.lengthSqr() < 1.0E-8 ? before == null ? new Vec3(0, 1, 0) : before : side.normalize();
                if (before != null && side.dot(before) < 0)
                    side = side.scale(-1);
                sides[i] = before = side;
            }
            int color = runs.get(k).color;
            strip(light, pose, path, sides, w, now, color, strength, first, step, flow);
            strip(light, pose, path, sides, w * 0.26F, now, Glyph.mix(color, 0xFFFFFF, 0.35F), strength, first, step * 0.5F, flow * 0.5F);
        }
    }

    private static void strip(VertexConsumer light, PoseStack pose, Vec3[] path, Vec3[] sides, float width, float now, int color, float[] strength, int first, float step, float flow) {
        // Only the part of the pattern that matters is kept, so that it stays sharp in old worlds.
        float base = Mth.positiveModulo(first * step - flow, 1);
        for (int i = 0; i + 1 < path.length; i++) {
            if (strength[i] <= 0.004F && strength[i + 1] <= 0.004F)
                continue;
            for (int c = 0; c < 4; c++) {
                int at = c < 2 ? i : i + 1;
                boolean left = c == 0 || c == 3;
                double x = width * (1 + 0.18F * Mth.sin((first + at) * 0.6F - now * 0.05F)) * (left ? -1 : 1);
                Vec3 p = path[at].add(sides[at].scale(x));
                Glow.vertex(light, pose, (float) p.x, (float) p.y, (float) p.z, left ? 0 : 1, base + at * step, color, strength[at]);
            }
        }
    }

    /** Through the lens: the name of the line in the middle, its speed and its strength. */
    static void drawHud(GuiGraphics gui, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (shown < 0.5F || looked == null || mc.options.hideGui)
            return;
        int x = gui.guiWidth() / 2, y = gui.guiHeight() / 2 + 22;
        Component name = lookedAt.title();
        gui.drawCenteredString(mc.font, name, x, y, 0xFFFFFF);
        gui.drawCenteredString(mc.font, Component.translatable("gyromancy.goggles.line", Math.round(Math.abs(looked.piece.rpm())), Math.round(looked.piece.stress())), x, y + 11, 0xE6DDF5);
    }

    private LensView() {}
}
