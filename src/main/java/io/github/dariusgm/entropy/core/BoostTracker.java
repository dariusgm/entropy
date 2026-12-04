package io.github.dariusgm.entropy.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps the boosts a player has collected. Each boost multiplies the rate with
 * {@code 1 + (factor - 1) * fade(age)}, where fade goes from 1 to 0 over the decay time.
 * Several active boosts multiply together.
 */
public final class BoostTracker {

	/** Below this contribution a boost counts as faded out and is dropped. */
	private static final double NEGLIGIBLE = 1.0e-4;

	private final List<Entry> entries = new ArrayList<>();

	public record Entry(double factor, double startedAtSeconds) {
	}

	public void add(double factor, double nowSeconds) {
		if (!(factor >= 1.0) || !Double.isFinite(factor)) {
			throw new IllegalArgumentException("boost factor must be >= 1: " + factor);
		}
		if (factor > 1.0) {
			entries.add(new Entry(factor, nowSeconds));
		}
	}

	/** Product of all active boost multipliers at {@code nowSeconds}. */
	public double multiplier(double nowSeconds, double decaySeconds, DecayMode mode) {
		double product = 1.0;
		for (Entry e : entries) {
			product *= 1.0 + (e.factor() - 1.0) * fade(nowSeconds - e.startedAtSeconds(), decaySeconds, mode);
		}
		return product;
	}

	/** Removes boosts that have faded out, so the list does not grow forever. */
	public void prune(double nowSeconds, double decaySeconds, DecayMode mode) {
		entries.removeIf(e -> (e.factor() - 1.0) * fade(nowSeconds - e.startedAtSeconds(), decaySeconds, mode) < NEGLIGIBLE);
	}

	public List<Entry> active() {
		return List.copyOf(entries);
	}

	public void clear() {
		entries.clear();
	}

	static double fade(double age, double decaySeconds, DecayMode mode) {
		if (age <= 0.0) {
			return 1.0;
		}
		if (!(decaySeconds > 0.0)) {
			return 0.0;
		}
		return switch (mode) {
			case LINEAR -> Math.max(0.0, 1.0 - age / decaySeconds);
			case EXPONENTIAL -> Math.exp(-age / decaySeconds);
		};
	}
}
