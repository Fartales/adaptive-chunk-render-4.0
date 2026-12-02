package acr;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.text.Text;

public final class AcrMod implements ClientModInitializer {
    public static final FrameStats STATS = new FrameStats();
    public static final Stabilizer STAB = new Stabilizer();

    @Override public void onInitializeClient() {
        Config.load();
        // Fabric API event: no mixin, so it works unchanged with Sodium.
        WorldRenderEvents.START.register(ctx -> {
            STATS.onFrame();
            ChunkThrottle.newFrame();
            long now = System.currentTimeMillis();
            if (Benchmark.running()) Benchmark.tick(now); else STAB.tick(STATS, now);
        });
        ClientCommandRegistrationCallback.EVENT.register((d, r) -> d.register(ClientCommandManager.literal("acr")
            .then(ClientCommandManager.literal("bench").executes(c -> {
                Benchmark.start(System.currentTimeMillis());
                c.getSource().sendFeedback(Text.literal("ACR bench started (~2.5 min). Stand still.")); return 1; }))
            .then(ClientCommandManager.literal("status").executes(c -> {
                c.getSource().sendFeedback(Text.literal(String.format("avg %.0f fps | 1%% low %.0f | p99 %.1f ms | level %d",
                    STATS.avgFps(), STATS.onePercentLowFps(), STATS.p99Ms(), STAB.level()))); return 1; }))));
    }
}
