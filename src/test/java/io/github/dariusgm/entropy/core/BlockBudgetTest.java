package io.github.dariusgm.entropy.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class BlockBudgetTest {

	@Test
	void accumulatesFractionalBlocksAcrossTicks() {
		BlockBudget budget = new BlockBudget();
		Random random = new Random(1);
		// 10 blocks per second = 0.5 per tick, so every second tick yields one block.
		int total = 0;
		for (int tick = 0; tick < 40; tick++) {
			total += budget.nextTick(10.0, false, random);
		}
		assertEquals(20, total);
	}

	@Test
	void carryStaysBelowOne() {
		BlockBudget budget = new BlockBudget();
		Random random = new Random(1);
		for (int tick = 0; tick < 1000; tick++) {
			budget.nextTick(7.3, false, random);
			assertTrue(budget.carry() >= 0.0 && budget.carry() < 1.0, "carry=" + budget.carry());
		}
	}

	@Test
	void zeroRateProducesNothing() {
		BlockBudget budget = new BlockBudget();
		Random random = new Random(1);
		for (int tick = 0; tick < 100; tick++) {
			assertEquals(0, budget.nextTick(0.0, false, random));
			assertEquals(0, budget.nextTick(0.0, true, random));
		}
	}

	@Test
	void curveIntegralReachesExpectedBlockCount() {
		// Integral of the curve over the duration: (cap - start) * duration / ln(cap / start).
		RateCurve curve = new RateCurve(1.0, 100.0, 600.0);
		PlayerEntropy player = new PlayerEntropy();
		Random random = new Random(7);
		long total = 0;
		int ticks = 600 * 20;
		for (int tick = 0; tick < ticks; tick++) {
			total += player.blocksThisTick(curve, 30.0, DecayMode.LINEAR, false, Integer.MAX_VALUE, random);
			player.advanceTick();
		}
		double expected = (100.0 - 1.0) * 600.0 / Math.log(100.0);
		// The per-tick rate is sampled at the start of each tick (left Riemann sum), which
		// underestimates by about dt/2 * (cap - start) = 2.5 blocks. Allow 0.1 % in total.
		assertEquals(expected, total, expected * 0.001);
	}

	@Test
	void poissonModeHasExpectedMeanPerTick() {
		BlockBudget budget = new BlockBudget();
		Random random = new Random(42);
		// 100 blocks per second = mean 5 per tick.
		long total = 0;
		int ticks = 20000;
		for (int tick = 0; tick < ticks; tick++) {
			total += budget.nextTick(100.0, true, random);
		}
		assertEquals(5.0, total / (double) ticks, 0.1);
	}

	@Test
	void resetClearsCarry() {
		BlockBudget budget = new BlockBudget();
		Random random = new Random(1);
		budget.nextTick(10.0, false, random); // 0.5 carried
		assertEquals(0.5, budget.carry(), 1e-12);
		budget.reset();
		assertEquals(0.0, budget.carry(), 1e-12);
	}

	@Test
	void poissonModeLeavesCarryUntouched() {
		BlockBudget budget = new BlockBudget();
		Random random = new Random(1);
		budget.nextTick(10.0, false, random); // carry = 0.5
		budget.nextTick(100.0, true, random);
		assertEquals(0.5, budget.carry(), 1e-12);
	}
}
