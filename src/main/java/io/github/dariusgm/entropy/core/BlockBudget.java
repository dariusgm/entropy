package io.github.dariusgm.entropy.core;

import java.util.random.RandomGenerator;

/**
 * Turns a rate in blocks per second into a whole number of blocks per server tick.
 *
 * <p>Default mode carries the fractional remainder over to the next tick. Poisson mode draws the
 * count from a Poisson distribution with the expected value {@code rate / 20}.
 */
public final class BlockBudget {

	public static final double TICKS_PER_SECOND = 20.0;

	private double carry;

	/** Number of blocks to process this tick. */
	public int nextTick(double ratePerSecond, boolean poisson, RandomGenerator random) {
		double expected = Math.max(0.0, ratePerSecond) / TICKS_PER_SECOND;
		if (poisson) {
			return PoissonSampler.sample(expected, random);
		}
		carry += expected;
		int n = (int) Math.floor(carry);
		carry -= n;
		return n;
	}

	/** Fractional blocks not yet emitted (always in [0, 1) in accumulator mode). */
	public double carry() {
		return carry;
	}

	public void reset() {
		carry = 0.0;
	}
}
