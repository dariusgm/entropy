package io.github.dariusgm.entropy.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class DecayModeTest {

	@Test
	void parseIsCaseInsensitive() {
		assertEquals(DecayMode.LINEAR, DecayMode.parse("Linear"));
		assertEquals(DecayMode.EXPONENTIAL, DecayMode.parse("EXPONENTIAL"));
	}

	@Test
	void parseRejectsUnknownNames() {
		assertThrows(IllegalArgumentException.class, () -> DecayMode.parse("quadratic"));
		assertThrows(IllegalArgumentException.class, () -> DecayMode.parse(""));
	}
}
