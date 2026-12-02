package acr;

/**
 * Per-frame rebuild budget. Hook point: wherever chunk/section rebuild tasks are
 * submitted (vanilla ChunkBuilder, or Sodium's RenderSectionManager). Call allow()
 * before submitting a task; a denied task is simply retried next frame.
 */
public final class ChunkThrottle {
    private static int usedThisFrame;
    public static long requested, allowed; // for the "chunk update frequency" metric

    public static void newFrame() { usedThisFrame = 0; }

    /** Important (player-adjacent) rebuilds should pass important=true and are never denied. */
    public static boolean allow(boolean important, int level) {
        requested++;
        if (!Config.throttle || important) { allowed++; return true; }
        int budget = switch (level) { case 0 -> Integer.MAX_VALUE; case 1 -> 6; case 2 -> 3; default -> 1; };
        if (usedThisFrame < budget) { usedThisFrame++; allowed++; return true; }
        return false;
    }
}
