package io.github.dariusgm.entropy.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.dariusgm.entropy.core.DecayMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EntropyConfigTest {

	@TempDir
	Path tempDir;

	@Test
	void missingFileIsCreatedWithDefaults() throws Exception {
		Path file = tempDir.resolve("entropy.json");
		List<String> warnings = new ArrayList<>();
		EntropyConfig config = EntropyConfig.loadOrCreate(file, warnings::add);
		assertTrue(Files.exists(file));
		assertEquals(32, config.radius);
		assertTrue(warnings.isEmpty());
	}

	@Test
	void defaultsRoundTripThroughJson() throws Exception {
		Path file = tempDir.resolve("entropy.json");
		EntropyConfig.defaults().save(file);
		EntropyConfig loaded = EntropyConfig.loadOrCreate(file, msg -> { });
		assertEquals(EntropyConfig.defaults().toJson(), loaded.toJson());
	}

	@Test
	void defaultProtectedBlocksCoverPortalsAndCommandBlocks() {
		List<String> blocks = EntropyConfig.defaultProtectedBlocks();
		assertTrue(blocks.contains("minecraft:bedrock"));
		assertTrue(blocks.contains("minecraft:nether_portal"));
		assertTrue(blocks.contains("minecraft:end_portal_frame"));
		assertTrue(blocks.contains("minecraft:command_block"));
		assertTrue(blocks.contains("minecraft:structure_block"));
		assertFalse(blocks.contains("minecraft:chest"));
	}

	@Test
	void invalidValuesFallBackWithWarning() {
		EntropyConfig config = EntropyConfig.defaults();
		config.radius = 0;
		config.durationMinutes = -1;
		List<String> warnings = new ArrayList<>();
		config.normalize(warnings::add);
		assertEquals(32, config.radius);
		assertEquals(120.0, config.durationMinutes, 1e-12);
		assertEquals(2, warnings.size());
	}

	@Test
	void capBelowStartIsRepaired() {
		EntropyConfig config = EntropyConfig.defaults();
		config.start = 5.0;
		config.cap = 1.0;
		config.normalize(msg -> { });
		assertTrue(config.cap >= config.start);
	}

	@Test
	void unknownDecayModeFallsBackToLinear() {
		EntropyConfig config = EntropyConfig.defaults();
		config.boostDecayMode = "wobbly";
		config.normalize(msg -> { });
		assertEquals(DecayMode.LINEAR, config.decayMode());
	}

	@Test
	void curveUsesMinutesFromConfig() {
		EntropyConfig config = EntropyConfig.defaults();
		config.durationMinutes = 10.0;
		assertEquals(600.0, config.curve().durationSeconds(), 1e-12);
	}

	@Test
	void corruptFileFallsBackToDefaults() throws Exception {
		Path file = tempDir.resolve("entropy.json");
		Files.writeString(file, "{ this is not json");
		List<String> warnings = new ArrayList<>();
		EntropyConfig config = EntropyConfig.loadOrCreate(file, warnings::add);
		assertEquals(32, config.radius);
		assertEquals(1, warnings.size());
	}
}
