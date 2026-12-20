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
	void unbreakableSurvivalBlocksAreAlwaysProtected() {
		Set<String> all = ProtectedBlocks.merged(List.of());
		for (String id : List.of("minecraft:reinforced_deepslate", "minecraft:barrier", "minecraft:command_block",
				"minecraft:chain_command_block", "minecraft:repeating_command_block", "minecraft:structure_block",
				"minecraft:jigsaw", "minecraft:structure_void")) {
			assertTrue(all.contains(id), id + " must be protected");
		}
	}

	@Test
	void beaconsAndEnderChestsAreAlwaysProtected() {
		Set<String> all = ProtectedBlocks.merged(List.of());
		assertTrue(all.contains("minecraft:beacon"));
		assertTrue(all.contains("minecraft:ender_chest"));
	}

	@Test
	void dragonEggIsAlwaysProtected() {
		assertTrue(ProtectedBlocks.merged(List.of()).contains("minecraft:dragon_egg"));
	}

	@Test
	void waterLavaAndObsidianAreConsumedNotProtected() {
		Set<String> all = ProtectedBlocks.merged(List.of());
		for (String id : List.of("minecraft:water", "minecraft:lava", "minecraft:obsidian")) {
			assertFalse(all.contains(id), id + " must not be protected");
			assertTrue(ConsumedBlocks.ALWAYS.contains(id), id + " must be consumed");
		}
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
