package io.github.dariusgm.entropy.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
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
		RateCurve curve = new RateCurve(20.0, 500.0, 1200.0);
		PlayerEntropy player = new PlayerEntropy();
		player.addTimeJump(1200.0);
		// 500 blocks per second would be 25 per tick; the limit holds it at 3.
		assertEquals(3, player.blocksThisTick(curve, 30.0, DecayMode.LINEAR, 3));
	}

	@Test
	void firstSecondRemovesTheStartN() {
		RateCurve curve = new RateCurve(20.0, 500.0, 1200.0);
		PlayerEntropy player = new PlayerEntropy();
		int total = 0;
		for (int tick = 0; tick < BlockBudget.TICKS_PER_SECOND; tick++) {
			total += player.blocksThisTick(curve, 30.0, DecayMode.LINEAR, Integer.MAX_VALUE);
		}
		assertEquals(20, total);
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
		player.blocksThisTick(CURVE, 30.0, DecayMode.LINEAR, 10);
		assertTrue(player.boosts().active().isEmpty());
	}

	@Test
	void boostFactorBelowOneIsRejected() {
		PlayerEntropy player = new PlayerEntropy();
		assertThrows(IllegalArgumentException.class, () -> player.addBoost(0.9));
	}


}
