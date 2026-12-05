package io.github.dariusgm.entropy.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.github.dariusgm.entropy.core.DecayMode;
import io.github.dariusgm.entropy.core.RateCurve;
import io.github.dariusgm.entropy.core.Visibility;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * User-editable settings, stored as JSON. Field names are part of the file format.
 * Out-of-range values are replaced by their defaults and reported through a callback.
 */
public final class EntropyConfig {

	public static final String FILE_NAME = "entropy.json";

	public static final double MAX_CAP = 10_000.0;

	public int radius = 32;
	/** N, the number of blocks removed per second at the start. */
	public double startN = 20.0;
	/** N after {@link #durationMinutes}; N stays here afterwards. */
	public double cap = 500.0;
	public double durationMinutes = 20.0;
	public int maxBlocksPerTick = 60;
	/**
	 * {@code prefer}: visible blocks first, buried ones if nothing visible is found (works underground).
	 * {@code only}: visible blocks only. {@code any}: any block.
	 */
	public String visibility = "prefer";
	/** Blocks closer than this to the player (in blocks) are never removed. */
	public int minDistance = 5;
	public double boostDecaySeconds = 30.0;
	public String boostDecayMode = "linear";
	public Map<String, ItemSetting> items = defaultItems();
	public List<String> protectedBlocks = defaultProtectedBlocks();
	public boolean deleteBlockEntities = false;
	public boolean includeCreative = false;
	public boolean debug = false;

	/**
	 * Legacy fields of config files written before version 0.2. They are null in new files and only
	 * set when an old file is read; {@link #normalize} then resets the rate settings.
	 */
	public Double start;
	public Boolean poisson;

	public static final class ItemSetting {
		public double timeJumpSeconds;
		public double boostFactor;

		public ItemSetting() {
		}

		public ItemSetting(double timeJumpSeconds, double boostFactor) {
			this.timeJumpSeconds = timeJumpSeconds;
			this.boostFactor = boostFactor;
		}
	}

	public static Map<String, ItemSetting> defaultItems() {
		Map<String, ItemSetting> items = new LinkedHashMap<>();
		items.put("minecraft:cobblestone", new ItemSetting(30.0, 1.1));
		items.put("minecraft:raw_iron", new ItemSetting(120.0, 1.5));
		items.put("minecraft:iron_ore", new ItemSetting(120.0, 1.5));
		items.put("minecraft:diamond", new ItemSetting(600.0, 2.0));
		return items;
	}

	public static List<String> defaultProtectedBlocks() {
		return new ArrayList<>(List.of(
				"minecraft:bedrock",
				"minecraft:obsidian",
				"minecraft:water",
				"minecraft:lava",
				"minecraft:spawner",
				"minecraft:trial_spawner",
				"minecraft:nether_portal",
				"minecraft:end_portal",
				"minecraft:end_gateway",
				"minecraft:end_portal_frame",
				"minecraft:command_block",
				"minecraft:chain_command_block",
				"minecraft:repeating_command_block",
				"minecraft:barrier",
				"minecraft:structure_block"));
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public static EntropyConfig defaults() {
		return new EntropyConfig();
	}

	/** Reads the file, or writes the defaults if it does not exist yet. */
	public static EntropyConfig loadOrCreate(Path file, Consumer<String> warnings) throws IOException {
		if (!Files.exists(file)) {
			EntropyConfig defaults = defaults();
			defaults.save(file);
			return defaults;
		}
		EntropyConfig config;
		try (Reader reader = Files.newBufferedReader(file)) {
			config = GSON.fromJson(reader, EntropyConfig.class);
		} catch (JsonParseException e) {
			warnings.accept("Could not parse " + file + ", using defaults: " + e.getMessage());
			config = defaults();
		}
		if (config == null) {
			config = defaults();
		}
		config.normalize(warnings);
		return config;
	}

	public void save(Path file) throws IOException {
		Files.createDirectories(file.getParent());
		try (Writer writer = Files.newBufferedWriter(file)) {
			GSON.toJson(this, writer);
		}
	}

	public String toJson() {
		return GSON.toJson(this);
	}

	/** Replaces invalid values with defaults and reports each replacement. */
	public void normalize(Consumer<String> warnings) {
		EntropyConfig d = defaults();
		if (start != null || poisson != null) {
			warnings.accept("Old config format (start/poisson) found; the rate settings were reset to "
					+ "startN=" + d.startN + ", cap=" + d.cap + ", durationMinutes=" + d.durationMinutes
					+ ", maxBlocksPerTick=" + d.maxBlocksPerTick);
			start = null;
			poisson = null;
			startN = d.startN;
			cap = d.cap;
			durationMinutes = d.durationMinutes;
			maxBlocksPerTick = d.maxBlocksPerTick;
		}
		if (radius < 1 || radius > 128) {
			warnings.accept("radius must be 1..128, got " + radius + "; using " + d.radius);
			radius = d.radius;
		}
		if (!(startN > 0.0) || !Double.isFinite(startN) || startN > MAX_CAP) {
			warnings.accept("startN must be > 0 and <= " + MAX_CAP + ", got " + startN + "; using " + d.startN);
			startN = d.startN;
		}
		if (!(cap >= startN) || cap > MAX_CAP || !Double.isFinite(cap)) {
			warnings.accept("cap must be >= startN and <= " + MAX_CAP + ", got " + cap + "; using " + d.cap);
			cap = Math.max(d.cap, startN);
		}
		if (!(durationMinutes > 0.0) || !Double.isFinite(durationMinutes)) {
			warnings.accept("durationMinutes must be > 0, got " + durationMinutes + "; using " + d.durationMinutes);
			durationMinutes = d.durationMinutes;
		}
		if (maxBlocksPerTick < 1 || maxBlocksPerTick > 100_000) {
			warnings.accept("maxBlocksPerTick must be 1..100000, got " + maxBlocksPerTick + "; using " + d.maxBlocksPerTick);
			maxBlocksPerTick = d.maxBlocksPerTick;
		}
		if (!(boostDecaySeconds > 0.0) || !Double.isFinite(boostDecaySeconds)) {
			warnings.accept("boostDecaySeconds must be > 0, got " + boostDecaySeconds + "; using " + d.boostDecaySeconds);
			boostDecaySeconds = d.boostDecaySeconds;
		}
		if (minDistance < 0 || minDistance > 64) {
			warnings.accept("minDistance must be 0..64, got " + minDistance + "; using " + d.minDistance);
			minDistance = d.minDistance;
		}
		try {
			Visibility.parse(visibility);
		} catch (IllegalArgumentException | NullPointerException e) {
			warnings.accept("visibility must be any, prefer or only, got " + visibility + "; using " + d.visibility);
			visibility = d.visibility;
		}
		try {
			DecayMode.parse(boostDecayMode);
		} catch (IllegalArgumentException e) {
			warnings.accept("boostDecayMode must be linear or exponential, got " + boostDecayMode + "; using linear");
			boostDecayMode = "linear";
		}
		if (items == null) {
			items = defaultItems();
		}
		items.values().removeIf(Objects::isNull);
		for (Map.Entry<String, ItemSetting> e : items.entrySet()) {
			ItemSetting s = e.getValue();
			if (!(s.timeJumpSeconds >= 0.0) || !Double.isFinite(s.timeJumpSeconds)) {
				warnings.accept("items." + e.getKey() + ".timeJumpSeconds must be >= 0; using 0");
				s.timeJumpSeconds = 0.0;
			}
			if (!(s.boostFactor >= 1.0) || !Double.isFinite(s.boostFactor)) {
				warnings.accept("items." + e.getKey() + ".boostFactor must be >= 1; using 1");
				s.boostFactor = 1.0;
			}
		}
		if (protectedBlocks == null) {
			protectedBlocks = defaultProtectedBlocks();
		}
	}

	public RateCurve curve() {
		return new RateCurve(startN, cap, durationMinutes * 60.0);
	}

	public Visibility visibilityMode() {
		return Visibility.parse(visibility);
	}

	public DecayMode decayMode() {
		return DecayMode.parse(boostDecayMode);
	}
}
