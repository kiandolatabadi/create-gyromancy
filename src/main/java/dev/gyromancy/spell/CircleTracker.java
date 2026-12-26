package dev.gyromancy.spell;

/**
 * Recognises circles in a stream of mouse movements. Screen coordinates: x to the right, y downwards.
 * It only looks at how much the movement turns, so size, speed and starting point don't matter.
 */
public final class CircleTracker {
    private static final double MIN_STEP = 6;
    private static final double FULL_TURN = Math.PI * 2;
    /** A sharper corner than this is a jerk of the hand, not part of a circle. */
    private static final double MAX_CORNER = 2.4;

    private double pendingX, pendingY, lastX, lastY;
    /** Heading so far, and the furthest it has been each way. A circle is a full turn away from either end. */
    private double heading, furthestLeft, furthestRight;
    private boolean hasLast;
    /** Where the hand has been, and its heading there. A finished circle is judged on its last full turn. */
    private final java.util.ArrayDeque<double[]> path = new java.util.ArrayDeque<>();
    private double atX, atY;
    private float round;

    /** Feeds a movement. Returns 1 for a finished clockwise circle, -1 for counterclockwise, 0 otherwise. */
    public int move(double dx, double dy) {
        pendingX += dx;
        pendingY += dy;
        if (Math.hypot(pendingX, pendingY) < MIN_STEP)
            return 0;
        double x = pendingX, y = pendingY;
        pendingX = pendingY = 0;
        atX += x;
        atY += y;
        if (!hasLast) {
            hasLast = true;
            lastX = x;
            lastY = y;
            return 0;
        }
        double angle = Math.atan2(lastX * y - lastY * x, lastX * x + lastY * y);
        lastX = x;
        lastY = y;
        if (Math.abs(angle) > MAX_CORNER) {
            startOver(0);
            return 0;
        }
        heading += angle;
        path.addLast(new double[] {atX, atY, angle});
        if (path.size() > 400)
            path.removeFirst();
        furthestLeft = Math.min(furthestLeft, heading);
        furthestRight = Math.max(furthestRight, heading);
        if (heading - furthestLeft >= FULL_TURN) {
            judge();
            startOver(heading - furthestLeft - FULL_TURN);
            return 1;
        }
        if (furthestRight - heading >= FULL_TURN) {
            judge();
            startOver(heading - furthestRight + FULL_TURN);
            return -1;
        }
        return 0;
    }

    /** How round the last full turn was: the distance to its middle should always be the same. */
    private void judge() {
        java.util.List<double[]> turn = new java.util.ArrayList<>();
        double turned = 0, cx = 0, cy = 0;
        for (var it = path.descendingIterator(); it.hasNext() && Math.abs(turned) < FULL_TURN;) {
            double[] p = it.next();
            turn.add(p);
            turned += p[2];
            cx += p[0];
            cy += p[1];
        }
        path.clear();
        round = 0;
        if (turn.size() < 8)
            return;
        cx /= turn.size();
        cy /= turn.size();
        double mean = 0, off = 0;
        for (double[] p : turn)
            mean += Math.hypot(p[0] - cx, p[1] - cy) / turn.size();
        for (double[] p : turn)
            off += Math.pow(Math.hypot(p[0] - cx, p[1] - cy) - mean, 2) / turn.size();
        round = (float) Math.clamp(1 - (Math.sqrt(off) / Math.max(1, mean) - 0.06) / 0.2, 0, 1);
    }

    /** From 0 for a scribble to 1 for a perfect circle. Only means something right after a circle was finished. */
    public float round() {
        return round;
    }

    /** Keeps what was drawn past the end of the last circle, so circling without a pause loses nothing. */
    private void startOver(double leftover) {
        heading = leftover;
        furthestLeft = Math.min(0, leftover);
        furthestRight = Math.max(0, leftover);
    }

    /** From -1 (full counterclockwise circle) to 1 (full clockwise circle). */
    public double progress() {
        double right = heading - furthestLeft, left = furthestRight - heading;
        return (right >= left ? right : -left) / FULL_TURN;
    }

    public void reset() {
        pendingX = pendingY = lastX = lastY = 0;
        startOver(0);
        path.clear();
        hasLast = false;
    }
}
