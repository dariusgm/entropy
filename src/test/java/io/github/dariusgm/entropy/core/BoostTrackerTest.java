package io.github.dariusgm.entropy.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BoostTrackerTest {

	@Test
	void linearBoostFadesToOneOverDecayTime() {
		BoostTracker boosts = new BoostTracker();
		boosts.add(2.0, 100.0);
		assertEquals(2.0, boosts.multiplier(100.0, 30.0, DecayMode.LINEAR), 1e-12);
		assertEquals(1.5, boosts.multiplier(115.0, 30.0, DecayMode.LINEAR), 1e-12);
		assertEquals(1.0, boosts.multiplier(130.0, 30.0, DecayMode.LINEAR), 1e-12);
		assertEquals(1.0, boosts.multiplier(500.0, 30.0, DecayMode.LINEAR), 1e-12);
	}

	@Test
	void exponentialBoostDecreasesMonotonically() {
		BoostTracker boosts = new BoostTracker();
		boosts.add(3.0, 0.0);
		double previous = boosts.multiplier(0.0, 30.0, DecayMode.EXPONENTIAL);
		assertEquals(3.0, previous, 1e-12);
		for (double t = 1.0; t <= 300.0; t += 1.0) {
			double m = boosts.multiplier(t, 30.0, DecayMode.EXPONENTIAL);
			assertTrue(m < previous && m >= 1.0, "not decreasing at t=" + t);
			previous = m;
		}
	}

	@Test
	void overlappingBoostsMultiply() {
		BoostTracker boosts = new BoostTracker();
		boosts.add(2.0, 0.0);
		boosts.add(1.5, 0.0);
		assertEquals(3.0, boosts.multiplier(0.0, 30.0, DecayMode.LINEAR), 1e-12);
	}

	@Test
	void pruneRemovesFadedBoosts() {
		BoostTracker boosts = new BoostTracker();
		boosts.add(2.0, 0.0);
		boosts.prune(60.0, 30.0, DecayMode.LINEAR);
		assertTrue(boosts.active().isEmpty());
	}

	@Test
	void factorOfOneIsIgnoredAndBelowOneRejected() {
		BoostTracker boosts = new BoostTracker();
		boosts.add(1.0, 0.0);
		assertTrue(boosts.active().isEmpty());
		assertThrows(IllegalArgumentException.class, () -> boosts.add(0.5, 0.0));
	}

	@Test
	void zeroDecayTimeEndsBoostAfterTheFirstTick() {
		BoostTracker boosts = new BoostTracker();
		boosts.add(2.0, 0.0);
		assertEquals(2.0, boosts.multiplier(0.0, 0.0, DecayMode.LINEAR), 1e-12);
		assertEquals(1.0, boosts.multiplier(0.5, 0.0, DecayMode.LINEAR), 1e-12);
		assertEquals(1.0, boosts.multiplier(0.5, 0.0, DecayMode.EXPONENTIAL), 1e-12);
	}

	@Test
	void exponentialFadeAtOneDecayTimeIsOneOverE() {
		BoostTracker boosts = new BoostTracker();
		boosts.add(3.0, 0.0);
		double expected = 1.0 + 2.0 * Math.exp(-1.0);
		assertEquals(expected, boosts.multiplier(30.0, 30.0, DecayMode.EXPONENTIAL), 1e-12);
	}
}
