package dev.ahmadrohan.mcperf;

import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.loader.api.FabricLoader;

/** Records frame times on request. Changes no game setting or behaviour. */
public final class McPerfClient implements ClientModInitializer {
	private static final int MAX_FPS = 1000;

	private long[] samples; // null while idle
	private int count;
	private long last;
	private long endAt;
	private Map<String, long[]> gcStart;

	@Override
	public void onInitializeClient() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
				ClientCommands.literal("mcperf").then(ClientCommands.argument("seconds", IntegerArgumentType.integer(10, 300))
						.executes(command -> {
							start(IntegerArgumentType.getInteger(command, "seconds"));
							command.getSource().sendFeedback(Component.literal("Recording. Close chat and do not open menus."));
							return 1;
						}))));

		LevelRenderEvents.END_MAIN.register(context -> {
			if (samples == null) return;
			long now = System.nanoTime();
			if (last != 0 && count < samples.length) samples[count++] = now - last;
			last = now;
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (samples == null) return;
			if (client.level == null) {
				samples = null; // left the world: discard
			} else if (System.nanoTime() >= endAt) {
				finish(client);
			}
		});
	}

	private void start(int seconds) {
		samples = new long[seconds * MAX_FPS]; // allocated up front, none per frame
		count = 0;
		last = 0;
		endAt = System.nanoTime() + seconds * 1_000_000_000L;
		gcStart = gc();
	}

	private void finish(Minecraft client) {
		long[] data = samples;
		samples = null;
		if (count == 0) return;
		FrameStats s = FrameStats.of(data, count);
		String summary = String.format(Locale.ROOT,
				"frames=%d%naverage_fps=%.1f%none_percent_low_fps=%.1f%nmedian_ms=%.2f%np95_ms=%.2f%np99_ms=%.2f%n"
						+ "max_ms=%.2f%nframes_over_50ms=%d%nrender_distance=%d%njava=%s%nheap_max_mb=%d%n%s",
				s.frames(), s.averageFps(), s.onePercentLowFps(), s.medianMs(), s.p95Ms(), s.p99Ms(), s.maxMs(),
				s.framesOver50Ms(), client.options.renderDistance().get(), System.getProperty("java.version"),
				Runtime.getRuntime().maxMemory() / (1024 * 1024), gcReport());
		String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
		Path dir = FabricLoader.getInstance().getGameDir().resolve("mcperf");
		String message;
		try {
			Files.createDirectories(dir);
			Files.writeString(dir.resolve(stamp + ".txt"), summary);
			StringBuilder csv = new StringBuilder("frame_ms\n");
			for (int i = 0; i < count; i++) csv.append(data[i] / 1e6).append('\n');
			Files.writeString(dir.resolve(stamp + ".csv"), csv);
			message = String.format(Locale.ROOT, "Saved mcperf/%s: %.1f FPS average, %.1f FPS 1%% low",
					stamp, s.averageFps(), s.onePercentLowFps());
		} catch (IOException e) {
			message = "Could not save recording: " + e.getMessage();
		}
		if (client.player != null) client.player.sendSystemMessage(Component.literal(message));
	}

	private String gcReport() {
		StringBuilder report = new StringBuilder();
		gc().forEach((name, now) -> {
			long[] before = gcStart.getOrDefault(name, new long[2]);
			report.append("gc[").append(name).append("] count=").append(now[0] - before[0])
					.append(" ms=").append(now[1] - before[1]).append(System.lineSeparator());
		});
		return report.toString();
	}

	private static Map<String, long[]> gc() {
		Map<String, long[]> beans = new LinkedHashMap<>();
		for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
			beans.put(bean.getName(), new long[] {bean.getCollectionCount(), bean.getCollectionTime()});
		}
		return beans;
	}
}
