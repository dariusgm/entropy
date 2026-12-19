package io.github.dariusgm.entropy.core;

/** Which blocks may be removed with respect to being visible from outside. */
public enum Visibility {
	/** Any block, visible or buried. */
	ANY,
	/**
	 * Visible blocks first. If no visible block is found within the attempts, a buried block that
	 * was found on the way is removed instead, so something is removed even deep underground.
	 */
	PREFER,
	/** Only blocks next to air or fluid. Can remove nothing when the player is inside solid rock. */
	ONLY;

	public static Visibility parse(String value) {
		return switch (value.toLowerCase(java.util.Locale.ROOT)) {
			case "any" -> ANY;
			case "prefer" -> PREFER;
			case "only" -> ONLY;
			default -> throw new IllegalArgumentException("unknown visibility: " + value);
		};
	}
}
