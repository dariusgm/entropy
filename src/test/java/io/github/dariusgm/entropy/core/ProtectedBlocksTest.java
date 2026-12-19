package io.github.dariusgm.entropy.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ProtectedBlocksTest {

	@Test
	void bedrockAndPortalsAreAlwaysProtected() {
		Set<String> all = ProtectedBlocks.merged(List.of());
		assertTrue(all.contains("minecraft:bedrock"));
		assertTrue(all.contains("minecraft:nether_portal"));
		assertTrue(all.contains("minecraft:end_portal"));
		assertTrue(all.contains("minecraft:end_portal_frame"));
		assertTrue(all.contains("minecraft:end_gateway"));
	}

	@Test
	void lavaIsAlwaysProtected() {
		assertTrue(ProtectedBlocks.merged(List.of("minecraft:bedrock")).contains("minecraft:lava"));
	}

	@Test
	void waterAndObsidianAreConsumedNotProtected() {
		Set<String> all = ProtectedBlocks.merged(List.of());
		assertFalse(all.contains("minecraft:water"));
		assertFalse(all.contains("minecraft:obsidian"));
		assertTrue(ConsumedBlocks.ALWAYS.contains("minecraft:water"));
		assertTrue(ConsumedBlocks.ALWAYS.contains("minecraft:obsidian"));
	}

	@Test
	void configuredBlocksAreAdded() {
		Set<String> all = ProtectedBlocks.merged(List.of("minecraft:chest"));
		assertTrue(all.contains("minecraft:chest"));
		assertEquals(ProtectedBlocks.ALWAYS.size() + 1, all.size());
	}

	@Test
	void nullConfigListIsTreatedAsEmpty() {
		assertEquals(ProtectedBlocks.ALWAYS, ProtectedBlocks.merged(null));
	}

	@Test
	void visibilityParsingIsCaseInsensitiveAndStrict() {
		assertEquals(Visibility.PREFER, Visibility.parse("Prefer"));
		assertEquals(Visibility.ONLY, Visibility.parse("ONLY"));
		assertEquals(Visibility.ANY, Visibility.parse("any"));
		assertThrows(IllegalArgumentException.class, () -> Visibility.parse("maybe"));
	}
}
