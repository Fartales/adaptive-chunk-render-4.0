package acr;

import java.util.Arrays;

/** Ring buffer of frame times (ms). Allocation-free on the hot path. */
public final class FrameStats {
    private final float[] ring = new float[600];
    private final float[] scratch = new float[600];
    private int idx, count;
    private long last;

    public void reset() { idx = 0; count = 0; last = 0; }

    /** Call once per rendered frame. */
    public void onFrame() {
        long now = System.nanoTime();
        if (last != 0) {
            ring[idx] = (now - last) / 1_000_000f;
            idx = (idx + 1) % ring.length;
            if (count < ring.length) count++;
        }
        last = now;
    }

    public int samples() { return count; }

    private void sorted() {
        System.arraycopy(ring, 0, scratch, 0, count);
        Arrays.sort(scratch, 0, count);
    }

    public float avgMs() {
        float s = 0; for (int i = 0; i < count; i++) s += ring[i];
        return count == 0 ? 0 : s / count;
    }
    public float medianMs() { if (count == 0) return 0; sorted(); return scratch[count / 2]; }
    public float p99Ms() { if (count == 0) return 0; sorted(); return scratch[Math.min(count - 1, (int) (count * 0.99f))]; }
    public float maxMs() { float m = 0; for (int i = 0; i < count; i++) m = Math.max(m, ring[i]); return m; }
    /** FPS average of the slowest 1% of frames (the usual "1% low"). */
    public float onePercentLowFps() {
        if (count < 100) return 0;
        sorted();
        int n = Math.max(1, count / 100);
        float s = 0; for (int i = count - n; i < count; i++) s += scratch[i];
        return 1000f / (s / n);
    }
    public float avgFps() { float a = avgMs(); return a == 0 ? 0 : 1000f / a; }
}
