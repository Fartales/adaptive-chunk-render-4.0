package acr;

import com.sun.management.OperatingSystemMXBean;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.*;
import java.util.*;

/**
 * A/B harness. Stand still in the same spot, run /acr bench. Runs 30 s with every feature OFF
 * (baseline), then 30 s with each feature alone ON, writes acr-bench.csv, and permanently
 * disables any feature whose 1% low or average FPS regressed by more than 3%.
 * Live-gameplay noise is real: repeat 2-3 times before trusting a verdict.
 */
public final class Benchmark {
    private enum F { STABILIZER, THROTTLE, ENTITY_LOD, GUI }
    private static final long WINDOW_MS = 30_000;
    private static final OperatingSystemMXBean OS = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();

    private static boolean running;
    private static int phase = -1; // -1 baseline, then F ordinal
    private static long phaseStart;
    private static final List<String> rows = new ArrayList<>();
    private static final Map<String, float[]> result = new LinkedHashMap<>();
    private static float cpuSum; private static int cpuN;
    private static long reqAtStart;

    public static boolean running() { return running; }

    public static void start(long now) {
        running = true; phase = -1; rows.clear(); result.clear();
        rows.add("phase,avg_fps,low1_fps,p99_ms,max_ms,cpu_pct,heap_mb,chunk_req_per_s,chunk_allowed_per_s");
        begin(now);
    }

    private static void apply() {
        Config.stabilizer = Config.throttle = Config.entityLod = Config.guiOpt = false;
        if (phase == F.STABILIZER.ordinal()) Config.stabilizer = true;
        if (phase == F.THROTTLE.ordinal()) Config.throttle = true;
        if (phase == F.ENTITY_LOD.ordinal()) Config.entityLod = true;
        if (phase == F.GUI.ordinal()) Config.guiOpt = true;
    }

    private static void begin(long now) {
        apply(); AcrMod.STATS.reset(); AcrMod.STAB.reset();
        phaseStart = now; cpuSum = 0; cpuN = 0; ChunkThrottle.requested = ChunkThrottle.allowed = 0;
    }

    public static void tick(long now) {
        if (!running) return;
        double c = OS.getProcessCpuLoad(); if (c >= 0) { cpuSum += c * 100; cpuN++; }
        if (now - phaseStart < WINDOW_MS) return;
        FrameStats s = AcrMod.STATS;
        String name = phase < 0 ? "baseline" : F.values()[phase].name();
        float sec = WINDOW_MS / 1000f;
        float heap = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576f;
        rows.add(String.format(Locale.ROOT, "%s,%.1f,%.1f,%.1f,%.1f,%.1f,%.0f,%.1f,%.1f", name, s.avgFps(), s.onePercentLowFps(),
                s.p99Ms(), s.maxMs(), cpuN == 0 ? 0 : cpuSum / cpuN, heap, ChunkThrottle.requested / sec, ChunkThrottle.allowed / sec));
        result.put(name, new float[]{s.avgFps(), s.onePercentLowFps()});
        if (++phase >= F.values().length) { finish(); return; }
        begin(now);
    }

    private static void finish() {
        running = false;
        float[] base = result.get("baseline");
        for (F f : F.values()) {
            float[] r = result.get(f.name());
            boolean worse = r[1] < base[1] * 0.97f || r[0] < base[0] * 0.97f;
            rows.add("verdict," + f.name() + "," + (worse ? "DISABLED(regression)" : "kept"));
            boolean on = !worse;
            switch (f) { case STABILIZER -> Config.stabilizer = on; case THROTTLE -> Config.throttle = on;
                         case ENTITY_LOD -> Config.entityLod = on; case GUI -> Config.guiOpt = on; }
        }
        Config.save();
        try { Files.write(Path.of("acr-bench.csv"), rows); } catch (IOException ignored) {}
    }
}
