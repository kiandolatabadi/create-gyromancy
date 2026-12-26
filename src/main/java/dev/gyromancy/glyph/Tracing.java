package dev.gyromancy.glyph;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * A stroke being drawn on the hexagonal grid, in the air or on paper.
 * Positions are in grid units: one step between two dots is 1, and y points down.
 */
public final class Tracing {
    private static final float CATCH = 0.44F;
    private static final int LONGEST = 14;

    /** A glyph that the stroke can still become, and the dot that comes next. */
    public record Guess(Glyph glyph, int[] next) {}

    private final List<int[]> points = new ArrayList<>();

    public List<int[]> points() {
        return points;
    }

    public boolean isEmpty() {
        return points.isEmpty();
    }

    public void clear() {
        points.clear();
    }

    public static int[] dotNear(float x, float y, float reach) {
        for (int q = -2; q <= 2; q++)
            for (int r = -2; r <= 2; r++) {
                float dx = Glyph.gridX(q, r) - x, dy = Glyph.gridY(r) - y;
                if (Math.abs(q + r) <= 2 && dx * dx + dy * dy < reach * reach)
                    return new int[] {q, r};
            }
        return null;
    }

    /** Puts the pen down. Returns false when no dot is close. */
    public boolean start(float x, float y) {
        points.clear();
        int[] dot = dotNear(x, y, 0.55F);
        if (dot != null)
            points.add(dot);
        return dot != null;
    }

    /** Moves the pen. Returns true when the stroke changed. Going back over the last line erases it. */
    public boolean move(float x, float y) {
        int[] dot = dotNear(x, y, CATCH);
        if (dot == null || points.isEmpty())
            return false;
        int[] last = points.getLast();
        int dq = dot[0] - last[0], dr = dot[1] - last[1], far = Math.max(Math.max(Math.abs(dq), Math.abs(dr)), Math.abs(dq + dr));
        if (far == 0)
            return false;
        if (points.size() > 1 && Arrays.equals(points.get(points.size() - 2), dot)) {
            points.removeLast();
            return true;
        }
        if (far == 2 && dq % 2 == 0 && dr % 2 == 0)
            return extend(new int[] {last[0] + dq / 2, last[1] + dr / 2}) | extend(dot); // a quick hand can skip a dot on a straight line
        return far == 1 && extend(dot);
    }

    private boolean extend(int[] dot) {
        List<int[]> longer = new ArrayList<>(points);
        longer.add(dot);
        if (edges(longer).size() < longer.size() - 1 || longer.size() > LONGEST)
            return false;
        points.add(dot);
        return true;
    }

    /** The glyph that was drawn, wherever it is on the grid and from whichever end, or null. */
    public Glyph match(Predicate<Glyph> allowed) {
        if (points.size() < 2)
            return null;
        Set<Integer> mine = edges(points);
        for (Glyph g : Glyph.awake())
            if (edges(pointsOf(g)).equals(mine) && allowed.test(g))
                return g;
        return null;
    }

    /** Every allowed glyph that starts like this stroke, from either end. */
    public List<Guess> guesses(Predicate<Glyph> allowed) {
        List<Guess> list = new ArrayList<>();
        if (points.isEmpty())
            return list;
        for (Glyph g : Glyph.awake()) {
            if (!allowed.test(g))
                continue;
            List<int[]> path = pointsOf(g);
            for (int way = 0; way < 2; way++) {
                Guess guess = follows(g, way == 0 ? path : path.reversed());
                if (guess != null) {
                    list.add(guess);
                    break;
                }
            }
        }
        return list;
    }

    private Guess follows(Glyph g, List<int[]> path) {
        if (path.size() <= points.size())
            return null;
        int oq = points.getFirst()[0] - path.getFirst()[0], or = points.getFirst()[1] - path.getFirst()[1];
        for (int i = 0; i < path.size(); i++) {
            int q = path.get(i)[0] + oq, r = path.get(i)[1] + or;
            if (Math.abs(q) > 2 || Math.abs(r) > 2 || Math.abs(q + r) > 2)
                return null;
            if (i < points.size() && (points.get(i)[0] != q || points.get(i)[1] != r))
                return null;
        }
        int[] next = path.get(points.size());
        return new Guess(g, new int[] {next[0] + oq, next[1] + or});
    }

    private static List<int[]> pointsOf(Glyph g) {
        List<int[]> list = new ArrayList<>();
        for (int i = 0; i < g.path.length; i += 2)
            list.add(new int[] {g.path[i], g.path[i + 1]});
        return list;
    }

    /** The segments of a stroke, moved to a corner of the grid so that its place doesn't matter. */
    private static Set<Integer> edges(List<int[]> points) {
        int minQ = points.stream().mapToInt(p -> p[0]).min().orElse(0), minR = points.stream().mapToInt(p -> p[1]).min().orElse(0);
        Set<Integer> set = new HashSet<>();
        for (int i = 0; i + 1 < points.size(); i++) {
            int a = (points.get(i)[0] - minQ) * 8 + points.get(i)[1] - minR, b = (points.get(i + 1)[0] - minQ) * 8 + points.get(i + 1)[1] - minR;
            set.add(Math.min(a, b) * 64 + Math.max(a, b));
        }
        return set;
    }
}
