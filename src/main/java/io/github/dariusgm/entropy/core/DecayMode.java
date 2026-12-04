package io.github.dariusgm.entropy.core;

/** How a boost fades back to a factor of 1. */
public enum DecayMode {
	/** Linear fade over the decay time. */
	LINEAR,
	/** Exponential fade with the decay time as e-folding time. */
	EXPONENTIAL;

	public static DecayMode parse(String value) {
		return switch (value.toLowerCase(java.util.Locale.ROOT)) {
			case "linear" -> LINEAR;
			case "exponential" -> EXPONENTIAL;
			default -> throw new IllegalArgumentException("unknown decay mode: " + value);
		};
	}
}
