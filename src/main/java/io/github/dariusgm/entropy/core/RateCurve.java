package io.github.dariusgm.entropy.core;

/**
 * Exponential rate curve in blocks per second.
 *
 * <p>{@code rate(t) = min(cap, start * exp(t / tau))} with {@code tau = duration / ln(cap / start)},
 * so the curve reaches {@code cap} exactly after {@code durationSeconds}.
 */
public record RateCurve(double start, double cap, double durationSeconds) {

	public RateCurve {
		if (!(start > 0.0) || !Double.isFinite(start)) {
			throw new IllegalArgumentException("start must be a positive finite number: " + start);
		}
		if (!(cap >= start) || !Double.isFinite(cap)) {
			throw new IllegalArgumentException("cap must be finite and >= start: " + cap);
		}
		if (!(durationSeconds > 0.0) || !Double.isFinite(durationSeconds)) {
			throw new IllegalArgumentException("duration must be a positive finite number: " + durationSeconds);
		}
	}

	/** Base rate (without boosts) after {@code elapsedSeconds} of play. */
	public double rateAt(double elapsedSeconds) {
		if (cap == start) {
			return cap;
		}
		double tau = durationSeconds / Math.log(cap / start);
		double t = Math.max(0.0, elapsedSeconds);
		return Math.min(cap, start * Math.exp(t / tau));
	}
}
