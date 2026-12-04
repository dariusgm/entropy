package io.github.dariusgm.entropy.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MilestoneTrackerTest {

	@Test
	void firstPickupCountsAsGain() {
		MilestoneTracker tracker = new MilestoneTracker();
		List<MilestoneTracker.Gain> gains = tracker.observe(Map.of("minecraft:diamond", 3));
		assertEquals(1, gains.size());
		assertEquals(new MilestoneTracker.Gain("minecraft:diamond", 0, 3), gains.get(0));
	}

	@Test
	void droppingAndPickingUpAgainPaysNothing() {
		MilestoneTracker tracker = new MilestoneTracker();
		tracker.observe(Map.of("minecraft:diamond", 5));
		assertTrue(tracker.observe(Map.of("minecraft:diamond", 0)).isEmpty());
		assertTrue(tracker.observe(Map.of("minecraft:diamond", 4)).isEmpty());
		assertTrue(tracker.observe(Map.of("minecraft:diamond", 5)).isEmpty());
		assertEquals(5, tracker.peak("minecraft:diamond"));
	}

	@Test
	void exceedingThePeakCountsAgain() {
		MilestoneTracker tracker = new MilestoneTracker();
		tracker.observe(Map.of("minecraft:diamond", 5));
		List<MilestoneTracker.Gain> gains = tracker.observe(Map.of("minecraft:diamond", 8));
		assertEquals(List.of(new MilestoneTracker.Gain("minecraft:diamond", 5, 8)), gains);
	}

	@Test
	void baselineSuppressesExistingItems() {
		MilestoneTracker tracker = new MilestoneTracker();
		tracker.baseline(Map.of("minecraft:cobblestone", 64));
		assertTrue(tracker.observe(Map.of("minecraft:cobblestone", 64)).isEmpty());
		assertEquals(1, tracker.observe(Map.of("minecraft:cobblestone", 65)).size());
	}

	@Test
	void itemsAreTrackedIndependently() {
		MilestoneTracker tracker = new MilestoneTracker();
		tracker.observe(Map.of("minecraft:diamond", 2, "minecraft:raw_iron", 10));
		List<MilestoneTracker.Gain> gains = tracker.observe(Map.of("minecraft:diamond", 2, "minecraft:raw_iron", 12));
		assertEquals(List.of(new MilestoneTracker.Gain("minecraft:raw_iron", 10, 12)), gains);
	}

	@Test
	void itemMissingFromCountsIsNotAGain() {
		MilestoneTracker tracker = new MilestoneTracker();
		tracker.observe(Map.of("minecraft:diamond", 3));
		assertTrue(tracker.observe(Map.of()).isEmpty());
		assertEquals(3, tracker.peak("minecraft:diamond"));
	}

	@Test
	void baselineReplacesOlderPeaks() {
		MilestoneTracker tracker = new MilestoneTracker();
		tracker.observe(Map.of("minecraft:diamond", 10));
		tracker.baseline(Map.of("minecraft:diamond", 2));
		assertEquals(2, tracker.peak("minecraft:diamond"));
		assertEquals(List.of(new MilestoneTracker.Gain("minecraft:diamond", 2, 3)),
				tracker.observe(Map.of("minecraft:diamond", 3)));
	}

	@Test
	void unknownItemHasZeroPeak() {
		assertEquals(0, new MilestoneTracker().peak("minecraft:netherite_ingot"));
	}
}
