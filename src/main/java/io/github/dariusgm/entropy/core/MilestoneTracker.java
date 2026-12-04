package io.github.dariusgm.entropy.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Detects new inventory peaks per item. A gain is reported only when an item count exceeds the
 * highest count seen before, so dropping and picking items up again pays nothing.
 */
public final class MilestoneTracker {

	public record Gain(String item, int from, int to) {
	}

	private final Map<String, Integer> peaks = new HashMap<>();

	/** Sets the current counts as the baseline without reporting gains (e.g. on join or reset). */
	public void baseline(Map<String, Integer> counts) {
		peaks.clear();
		peaks.putAll(counts);
	}

	/** Reports every item whose count rose above its previous peak and raises that peak. */
	public List<Gain> observe(Map<String, Integer> counts) {
		List<Gain> gains = new ArrayList<>();
		for (Map.Entry<String, Integer> e : counts.entrySet()) {
			int old = peaks.getOrDefault(e.getKey(), 0);
			int now = e.getValue();
			if (now > old) {
				gains.add(new Gain(e.getKey(), old, now));
				peaks.put(e.getKey(), now);
			}
		}
		return gains;
	}

	public int peak(String item) {
		return peaks.getOrDefault(item, 0);
	}

	public void reset() {
		peaks.clear();
	}
}
