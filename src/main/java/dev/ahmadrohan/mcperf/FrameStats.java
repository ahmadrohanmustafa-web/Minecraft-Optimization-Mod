package dev.ahmadrohan.mcperf;

import java.util.Arrays;

/** Frame-time summary. Pure Java, so it is testable without Minecraft. */
public record FrameStats(int frames, double averageFps, double medianMs, double p95Ms,
		double p99Ms, double maxMs, double onePercentLowFps, int framesOver50Ms) {

	/** Summarises the first {@code count} frame durations (nanoseconds). The input is not modified. */
	public static FrameStats of(long[] nanos, int count) {
		if (count <= 0) throw new IllegalArgumentException("no frames");
		long[] sorted = Arrays.copyOf(nanos, count);
		Arrays.sort(sorted);
		long total = 0;
		int slow = 0;
		for (long n : sorted) {
			total += n;
			if (n > 50_000_000L) slow++;
		}
		// "1% low": average FPS over the slowest 1% of frames (at least one frame).
		int worst = Math.max(1, count / 100);
		long worstTotal = 0;
		for (int i = count - worst; i < count; i++) worstTotal += sorted[i];
		return new FrameStats(count, count * 1e9 / total, ms(sorted, 50), ms(sorted, 95),
				ms(sorted, 99), sorted[count - 1] / 1e6, worst * 1e9 / worstTotal, slow);
	}

	/** Nearest-rank percentile. */
	private static double ms(long[] sorted, int percentile) {
		int rank = (int) ((percentile * (long) sorted.length + 99) / 100);
		return sorted[Math.max(0, rank - 1)] / 1e6;
	}
}
