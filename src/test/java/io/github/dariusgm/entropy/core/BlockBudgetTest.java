package io.github.dariusgm.entropy.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BlockBudgetTest {

	private static int[] oneSecond(BlockBudget budget, double n) {
		int[] ticks = new int[BlockBudget.TICKS_PER_SECOND];
		for (int i = 0; i < ticks.length; i++) {
			ticks[i] = budget.nextTick(n);
		}
		return ticks;
	}

	private static int sum(int[] values) {
		int total = 0;
		for (int v : values) {
			total += v;
		}
		return total;
	}

	@Test
	void evenNumberIsSpreadEvenlyOverTwentyTicks() {
		int[] ticks = oneSecond(new BlockBudget(), 100.0);
		for (int count : ticks) {
			assertEquals(5, count);
		}
	}

	@Test
	void remainderGoesToTheFirstTicks() {
		int[] ticks = oneSecond(new BlockBudget(), 107.0);
		assertEquals(107, sum(ticks));
		for (int i = 0; i < ticks.length; i++) {
			assertEquals(i < 7 ? 6 : 5, ticks[i], "tick " + i);
		}
	}

	@Test
	void smallNIsSpreadOverFirstTicksOnly() {
		int[] ticks = oneSecond(new BlockBudget(), 3.0);
		assertEquals(3, sum(ticks));
		assertEquals(1, ticks[0]);
		assertEquals(1, ticks[2]);
		assertEquals(0, ticks[3]);
	}

	@Test
	void fractionalNIsCarriedToTheNextSecond() {
		BlockBudget budget = new BlockBudget();
		assertEquals(10, sum(oneSecond(budget, 10.5)));
		assertEquals(0.5, budget.carry(), 1e-12);
		assertEquals(11, sum(oneSecond(budget, 10.5)));
		assertEquals(0.0, budget.carry(), 1e-12);
	}

	@Test
	void nIsOnlyReadOnTheFirstTickOfEachSecond() {
		BlockBudget budget = new BlockBudget();
		assertEquals(1, budget.nextTick(20.0));
		int total = 1;
		for (int i = 1; i < BlockBudget.TICKS_PER_SECOND; i++) {
			total += budget.nextTick(100_000.0);
		}
		assertEquals(20, total);
		// The new value is picked up in the next second.
		assertTrue(budget.nextTick(100_000.0) > 1);
	}

	@Test
	void carryStaysBelowOne() {
		BlockBudget budget = new BlockBudget();
		for (int tick = 0; tick < 2000; tick++) {
			budget.nextTick(7.3);
			assertTrue(budget.carry() >= 0.0 && budget.carry() < 1.0, "carry=" + budget.carry());
		}
	}

	@Test
	void zeroNegativeAndNonFiniteNProduceNothing() {
		BlockBudget budget = new BlockBudget();
		for (int tick = 0; tick < 100; tick++) {
			assertEquals(0, budget.nextTick(0.0));
		}
		budget.reset();
		assertEquals(0, sum(oneSecond(budget, -5.0)));
		assertEquals(0, sum(oneSecond(budget, Double.NaN)));
		assertEquals(0, sum(oneSecond(budget, Double.POSITIVE_INFINITY)));
	}

	@Test
	void resetClearsCarryAndSecondPhase() {
		BlockBudget budget = new BlockBudget();
		budget.nextTick(10.5);
		assertEquals(0.5, budget.carry(), 1e-12);
		budget.reset();
		assertEquals(0.0, budget.carry(), 1e-12);
		// After a reset the next call starts a new second.
		assertEquals(20, sum(oneSecond(budget, 20.0)));
	}

	@Test
	void curveIntegralReachesExpectedBlockCount() {
		// Integral of 20 -> 500 over 20 minutes: (cap - start) * duration / ln(cap / start).
		RateCurve curve = new RateCurve(20.0, 500.0, 1200.0);
		PlayerEntropy player = new PlayerEntropy();
		long total = 0;
		int ticks = 1200 * BlockBudget.TICKS_PER_SECOND;
		for (int tick = 0; tick < ticks; tick++) {
			total += player.blocksThisTick(curve, 30.0, DecayMode.LINEAR, Integer.MAX_VALUE);
			player.advanceTick();
		}
		double expected = (500.0 - 20.0) * 1200.0 / Math.log(500.0 / 20.0);
		// N is sampled at the start of each second (left Riemann sum), which underestimates the
		// integral by about (cap - start) / 2 = 240 blocks. Allow 0.5 % in total.
		assertEquals(expected, total, expected * 0.005);
	}
}
