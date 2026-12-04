package io.github.dariusgm.entropy.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class PlayerEntropyTest {

	private static final RateCurve CURVE = new RateCurve(0.5, 20.0, 600.0);

	@Test
	void advanceTickAddsFiftyMilliseconds() {
		PlayerEntropy player = new PlayerEntropy();
		player.advanceTick();
		player.advanceTick();
		assertEquals(0.1, player.elapsedSeconds(), 1e-12);
	}

	@Test
	void timeJumpAddsToElapsedAndIgnoresNegatives() {
		PlayerEntropy player = new PlayerEntropy();
		player.addTimeJump(120.0);
		player.addTimeJump(-50.0);
		assertEquals(120.0, player.elapsedSeconds(), 1e-12);
	}

	@Test
	void rewardRaisesRateImmediately() {
		PlayerEntropy player = new PlayerEntropy();
		double before = player.effectiveRate(CURVE, 30.0, DecayMode.LINEAR);
		player.applyReward(300.0, 2.0);
		double after = player.effectiveRate(CURVE, 30.0, DecayMode.LINEAR);
		assertTrue(after > before, "reward should raise the rate");
	}

	@Test
	void blocksPerTickAreCappedByMaximum() {
		PlayerEntropy player = new PlayerEntropy();
		player.addTimeJump(600.0);
		int n = player.blocksThisTick(CURVE, 30.0, DecayMode.LINEAR, true, 3, new Random(5));
		assertTrue(n <= 3);
	}

	@Test
	void resetClearsEverything() {
		PlayerEntropy player = new PlayerEntropy();
		player.addTimeJump(100.0);
		player.applyReward(10.0, 2.0);
		player.observeInventory(Map.of("minecraft:diamond", 4));
		player.reset();
		assertEquals(0.0, player.elapsedSeconds(), 1e-12);
		assertTrue(player.boosts().active().isEmpty());
		assertEquals(1, player.observeInventory(Map.of("minecraft:diamond", 1)).size());
	}

	@Test
	void rewardWithoutBoostAddsOnlyTimeJump() {
		PlayerEntropy player = new PlayerEntropy();
		player.applyReward(45.0, 1.0);
		assertEquals(45.0, player.elapsedSeconds(), 1e-12);
		assertTrue(player.boosts().active().isEmpty());
	}

	@Test
	void blocksThisTickPrunesFadedBoosts() {
		PlayerEntropy player = new PlayerEntropy();
		player.addBoost(2.0);
		player.addTimeJump(1000.0);
		player.blocksThisTick(CURVE, 30.0, DecayMode.LINEAR, false, 10, new Random(2));
		assertTrue(player.boosts().active().isEmpty());
	}

	@Test
	void boostFactorBelowOneIsRejected() {
		PlayerEntropy player = new PlayerEntropy();
		assertThrows(IllegalArgumentException.class, () -> player.addBoost(0.9));
	}


}
