package acr;

/**
 * Detects sustained spikes and sheds *internal* work (rebuild budget, entity/BE distance).
 * It never writes to the player's options, so there is no resource reload and no setting churn.
 * Escalates fast, recovers slowly (hysteresis) to avoid oscillation.
 */
public final class Stabilizer {
    public static final int MAX_LEVEL = 3;
    private int level = 0;
    private long lastEval, calmSince;
    private int badStreak;

    public int level() { return level; }

    /** Distance multiplier for entities / block entities. */
    public float distanceScale() { return switch (level) { case 0 -> 1f; case 1 -> 0.85f; case 2 -> 0.7f; default -> 0.55f; }; }

    public void tick(FrameStats s, long nowMs) {
        if (!Config.stabilizer || nowMs - lastEval < 500 || s.samples() < 120) return;
        lastEval = nowMs;
        float med = s.medianMs(), p99 = s.p99Ms();
        // spike = tail far above typical pacing, or tail beyond a 30 fps floor
        boolean bad = p99 > Math.max(2.0f * med, 12f) && p99 > 25f;
        if (bad) {
            calmSince = 0;
            if (++badStreak >= 2 && level < MAX_LEVEL) { level++; badStreak = 0; }
        } else {
            badStreak = 0;
            if (calmSince == 0) calmSince = nowMs;
            if (nowMs - calmSince > 10_000 && level > 0) { level--; calmSince = nowMs; }
        }
    }
    public void reset() { level = 0; badStreak = 0; calmSince = 0; }
}
