package io.github.dariusgm.entropy.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class PoissonSamplerTest {

	@Test
	void zeroMeanIsZero() {
		Random random = new Random(3);
		for (int i = 0; i < 100; i++) {
			assertEquals(0, PoissonSampler.sample(0.0, random));
		}
	}

	@Test
	void smallMeanMatchesExpectation() {
		Random random = new Random(11);
		long sum = 0;
		int n = 200_000;
		for (int i = 0; i < n; i++) {
			sum += PoissonSampler.sample(3.0, random);
		}
		assertEquals(3.0, sum / (double) n, 0.02);
	}

	@Test
	void largeMeanMatchesExpectation() {
		Random random = new Random(13);
		long sum = 0;
		int n = 100_000;
		for (int i = 0; i < n; i++) {
			sum += PoissonSampler.sample(120.0, random);
		}
		assertEquals(120.0, sum / (double) n, 0.5);
	}

	@Test
	void negativeOrNanMeanIsZero() {
		Random random = new Random(4);
		assertEquals(0, PoissonSampler.sample(-3.0, random));
		assertEquals(0, PoissonSampler.sample(Double.NaN, random));
	}

	@Test
	void normalApproximationNeverReturnsNegative() {
		// Mean just above the Knuth limit, where the Gaussian branch is used and tails can dip below zero.
		Random random = new Random(21);
		for (int i = 0; i < 100_000; i++) {
			assertTrue(PoissonSampler.sample(31.0, random) >= 0);
		}
	}
}
