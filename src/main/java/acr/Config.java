package acr;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Runtime flags, persisted to config/adaptive_chunk_render.properties. */
public final class Config {
    public static boolean stabilizer = true, throttle = true, entityLod = true, guiOpt = true;
    /** Experimental, off by default, no implementation shipped until a test harness shows a win. */
    public static boolean tiling = false;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("adaptive_chunk_render.properties");
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(f)) {
            p.load(r);
        } catch (IOException e) {
            return;
        }
        stabilizer = Boolean.parseBoolean(p.getProperty("stabilizer", "true"));
        throttle = Boolean.parseBoolean(p.getProperty("throttle", "true"));
        entityLod = Boolean.parseBoolean(p.getProperty("entityLod", "true"));
        guiOpt = Boolean.parseBoolean(p.getProperty("guiOpt", "true"));
        tiling = Boolean.parseBoolean(p.getProperty("tiling", "false"));
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("stabilizer", Boolean.toString(stabilizer));
        p.setProperty("throttle", Boolean.toString(throttle));
        p.setProperty("entityLod", Boolean.toString(entityLod));
        p.setProperty("guiOpt", Boolean.toString(guiOpt));
        p.setProperty("tiling", Boolean.toString(tiling));
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Adaptive Chunk Render");
        } catch (IOException ignored) {
        }
    }
}
