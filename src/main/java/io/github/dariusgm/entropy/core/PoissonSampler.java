package io.github.dariusgm.entropy.core;

import java.util.random.RandomGenerator;

/** Draws Poisson-distributed counts. Knuth's method for small means, a normal approximation above 30. */
public final class PoissonSampler {

	private static final double KNUTH_LIMIT = 30.0;

	private PoissonSampler() {
	}

	public static int sample(double mean, RandomGenerator random) {
		if (!(mean > 0.0)) {
			return 0;
		}
		if (mean <= KNUTH_LIMIT) {
			double limit = Math.exp(-mean);
			int k = 0;
			double p = 1.0;
			do {
				k++;
				p *= random.nextDouble();
			} while (p > limit);
			return k - 1;
		}
		double approx = mean + Math.sqrt(mean) * random.nextGaussian();
		return (int) Math.max(0L, Math.round(approx));
	}
}
