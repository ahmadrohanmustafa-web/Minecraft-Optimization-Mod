package dev.ahmadrohan.mcperf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class FrameStatsTest {
	@Test
	void summarisesSteadyFramesWithOneSpike() {
		long[] frames = new long[100];
		java.util.Arrays.fill(frames, 10_000_000L);
		frames[0] = 100_000_000L;
		FrameStats s = FrameStats.of(frames, 100);
		assertEquals(100 / 1.09, s.averageFps(), 1e-9);
		assertEquals(10.0, s.p99Ms(), 1e-9);
		assertEquals(100.0, s.maxMs(), 1e-9);
		assertEquals(10.0, s.onePercentLowFps(), 1e-9);
		assertEquals(1, s.framesOver50Ms());
		assertEquals(100_000_000L, frames[0]); // input untouched
	}

	@Test
	void ignoresUnusedSlotsAndRejectsEmpty() {
		assertEquals(1, FrameStats.of(new long[] {5_000_000L, 0L}, 1).frames());
		assertThrows(IllegalArgumentException.class, () -> FrameStats.of(new long[1], 0));
	}
}
