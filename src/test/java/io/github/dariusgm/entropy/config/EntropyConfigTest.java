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
		assertFalse(blocks.contains("minecraft:obsidian"), "obsidian is consumed, not protected");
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
		assertEquals(EntropyConfig.defaults().durationMinutes, config.durationMinutes, 1e-12);
		assertEquals(2, warnings.size());
	}

	@Test
	void capBelowStartIsRepaired() {
		EntropyConfig config = EntropyConfig.defaults();
		config.startN = 5.0;
		config.cap = 1.0;
		config.normalize(msg -> { });
		assertTrue(config.cap >= config.startN);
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

	@Test
	void customValuesSurviveSaveAndLoad() throws Exception {
		Path file = tempDir.resolve("entropy.json");
		EntropyConfig config = EntropyConfig.defaults();
		config.radius = 7;
		config.cap = 33.5;
		config.visibility = "any";
		config.minDistance = 3;
		config.deleteBlockEntities = true;
		config.includeCreative = true;
		config.items.put("minecraft:emerald", new EntropyConfig.ItemSetting(90.0, 1.8));
		config.protectedBlocks = new ArrayList<>(List.of("minecraft:bedrock"));
		config.save(file);

		EntropyConfig loaded = EntropyConfig.loadOrCreate(file, msg -> { });
		assertEquals(7, loaded.radius);
		assertEquals(33.5, loaded.cap, 1e-12);
		assertEquals("any", loaded.visibility);
		assertEquals(3, loaded.minDistance);
		assertTrue(loaded.deleteBlockEntities);
		assertTrue(loaded.includeCreative);
		assertEquals(1.8, loaded.items.get("minecraft:emerald").boostFactor, 1e-12);
		assertEquals(List.of("minecraft:bedrock"), loaded.protectedBlocks);
	}

	@Test
	void emptyFileFallsBackToDefaultsWithoutWarning() throws Exception {
		Path file = tempDir.resolve("entropy.json");
		Files.writeString(file, "");
		List<String> warnings = new ArrayList<>();
		EntropyConfig config = EntropyConfig.loadOrCreate(file, warnings::add);
		assertEquals(32, config.radius);
		assertTrue(warnings.isEmpty());
	}

	@Test
	void nullItemsAndProtectedListAreRestored() {
		EntropyConfig config = EntropyConfig.defaults();
		config.items = null;
		config.protectedBlocks = null;
		config.normalize(msg -> { });
		assertEquals(EntropyConfig.defaultItems().keySet(), config.items.keySet());
		assertEquals(EntropyConfig.defaultProtectedBlocks(), config.protectedBlocks);
	}

	@Test
	void nullItemEntriesAreDropped() {
		EntropyConfig config = EntropyConfig.defaults();
		config.items.put("minecraft:broken", null);
		config.normalize(msg -> { });
		assertFalse(config.items.containsKey("minecraft:broken"));
		assertTrue(config.items.containsKey("minecraft:diamond"));
	}

	@Test
	void negativeTimeJumpAndSubOneBoostAreRepairedWithWarnings() {
		EntropyConfig config = EntropyConfig.defaults();
		config.items.put("minecraft:diamond", new EntropyConfig.ItemSetting(-5.0, 0.5));
		List<String> warnings = new ArrayList<>();
		config.normalize(warnings::add);
		EntropyConfig.ItemSetting diamond = config.items.get("minecraft:diamond");
		assertEquals(0.0, diamond.timeJumpSeconds, 1e-12);
		assertEquals(1.0, diamond.boostFactor, 1e-12);
		assertEquals(2, warnings.size());
	}

	@Test
	void capAboveMaximumIsReplacedWithDefault() {
		EntropyConfig config = EntropyConfig.defaults();
		config.cap = EntropyConfig.MAX_CAP * 2;
		List<String> warnings = new ArrayList<>();
		config.normalize(warnings::add);
		assertEquals(EntropyConfig.defaults().cap, config.cap, 1e-12);
		assertEquals(1, warnings.size());
	}

	@Test
	void maxBlocksPerTickOutOfRangeIsReplaced() {
		EntropyConfig config = EntropyConfig.defaults();
		config.maxBlocksPerTick = 0;
		List<String> warnings = new ArrayList<>();
		config.normalize(warnings::add);
		assertEquals(EntropyConfig.defaults().maxBlocksPerTick, config.maxBlocksPerTick);
		assertEquals(1, warnings.size());
	}

	@Test
	void validValuesAreNotReportedAsWarnings() {
		EntropyConfig config = EntropyConfig.defaults();
		List<String> warnings = new ArrayList<>();
		config.normalize(warnings::add);
		assertTrue(warnings.isEmpty());
	}

	@Test
	void defaultsMatchTheTwentyToFiveHundredCurve() {
		EntropyConfig config = EntropyConfig.defaults();
		assertEquals(20.0, config.startN, 1e-12);
		assertEquals(500.0, config.cap, 1e-12);
		assertEquals(20.0, config.durationMinutes, 1e-12);
		assertEquals(60, config.maxBlocksPerTick);
		assertEquals("prefer", config.visibility);
		assertEquals(5, config.minDistance);
		assertEquals(1200.0, config.curve().durationSeconds(), 1e-12);
		assertEquals(20.0, config.curve().rateAt(0.0), 1e-9);
		assertEquals(500.0, config.curve().rateAt(1200.0), 1e-9);
	}

	@Test
	void newDefaultsDoNotWriteLegacyFields() {
		String json = EntropyConfig.defaults().toJson();
		assertFalse(json.contains("\"poisson\""));
		assertFalse(json.contains("\"start\""));
		assertTrue(json.contains("\"startN\""));
	}

	@Test
	void oldConfigFileIsMigratedToTheNewRateSettings() throws Exception {
		Path file = tempDir.resolve("entropy.json");
		Files.writeString(file, "{\"radius\": 16, \"start\": 0.2, \"cap\": 20.0, "
				+ "\"durationMinutes\": 120.0, \"poisson\": false, \"maxBlocksPerTick\": 500}");
		List<String> warnings = new ArrayList<>();
		EntropyConfig config = EntropyConfig.loadOrCreate(file, warnings::add);
		assertEquals(1, warnings.size());
		assertTrue(warnings.get(0).contains("Old config format"));
		assertEquals(16, config.radius);
		assertEquals(20.0, config.startN, 1e-12);
		assertEquals(500.0, config.cap, 1e-12);
		assertEquals(20.0, config.durationMinutes, 1e-12);
		assertEquals(60, config.maxBlocksPerTick);
		assertFalse(config.toJson().contains("\"poisson\""));
	}

	@Test
	void startNAboveMaximumIsReplacedWithDefault() {
		EntropyConfig config = EntropyConfig.defaults();
		config.startN = EntropyConfig.MAX_CAP * 2;
		List<String> warnings = new ArrayList<>();
		config.normalize(warnings::add);
		assertEquals(EntropyConfig.defaults().startN, config.startN, 1e-12);
		assertEquals(1, warnings.size());
	}

	@Test
	void unknownVisibilityFallsBackToPrefer() {
		EntropyConfig config = EntropyConfig.defaults();
		config.visibility = "sometimes";
		List<String> warnings = new ArrayList<>();
		config.normalize(warnings::add);
		assertEquals("prefer", config.visibility);
		assertEquals(1, warnings.size());
	}

	@Test
	void minDistanceOutOfRangeIsReplaced() {
		EntropyConfig config = EntropyConfig.defaults();
		config.minDistance = -1;
		List<String> warnings = new ArrayList<>();
		config.normalize(warnings::add);
		assertEquals(5, config.minDistance);
		assertEquals(1, warnings.size());
	}
}
