package io.github.dariusgm.entropy.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RateCurveTest {

	@Test
	void startsAtStartRate() {
		RateCurve curve = new RateCurve(0.5, 20.0, 7200.0);
		assertEquals(0.5, curve.rateAt(0.0), 1e-12);
	}

	@Test
	void reachesCapExactlyAfterDuration() {
		RateCurve curve = new RateCurve(0.5, 20.0, 7200.0);
		assertEquals(20.0, curve.rateAt(7200.0), 1e-9);
	}

	@Test
	void staysAtCapAfterDuration() {
		RateCurve curve = new RateCurve(0.5, 20.0, 60.0);
		assertEquals(20.0, curve.rateAt(600.0), 1e-12);
	}

	@Test
	void isMonotonicallyIncreasingUntilCap() {
		RateCurve curve = new RateCurve(0.2, 50.0, 1800.0);
		double previous = curve.rateAt(0.0);
		for (double t = 1.0; t <= 2000.0; t += 1.0) {
			double r = curve.rateAt(t);
			assertTrue(r >= previous, "rate decreased at t=" + t);
			previous = r;
		}
	}

	@Test
	void matchesExponentialFormulaAtMidpoint() {
		// Halfway in time, the rate equals start * sqrt(cap / start).
		RateCurve curve = new RateCurve(1.0, 100.0, 600.0);
		assertEquals(10.0, curve.rateAt(300.0), 1e-9);
	}

	@Test
	void equalStartAndCapGivesConstantRate() {
		RateCurve curve = new RateCurve(5.0, 5.0, 600.0);
		assertEquals(5.0, curve.rateAt(0.0), 1e-12);
		assertEquals(5.0, curve.rateAt(9999.0), 1e-12);
	}

	@Test
	void rejectsInvalidParameters() {
		assertThrows(IllegalArgumentException.class, () -> new RateCurve(0.0, 10.0, 60.0));
		assertThrows(IllegalArgumentException.class, () -> new RateCurve(2.0, 1.0, 60.0));
		assertThrows(IllegalArgumentException.class, () -> new RateCurve(1.0, 10.0, 0.0));
		assertThrows(IllegalArgumentException.class, () -> new RateCurve(Double.NaN, 10.0, 60.0));
	}

	@Test
	void negativeElapsedTimeClampsToStart() {
		RateCurve curve = new RateCurve(2.0, 10.0, 600.0);
		assertEquals(2.0, curve.rateAt(-50.0), 1e-12);
	}

	@Test
	void defaultCurveGoesFrom20To500InTwentyMinutes() {
		RateCurve curve = new RateCurve(20.0, 500.0, 1200.0);
		assertEquals(20.0, curve.rateAt(0.0), 1e-9);
		// Halfway in time: 20 * sqrt(500 / 20) = 100.
		assertEquals(100.0, curve.rateAt(600.0), 1e-9);
		assertEquals(500.0, curve.rateAt(1200.0), 1e-9);
		assertEquals(500.0, curve.rateAt(5000.0), 1e-12);
	}
}
