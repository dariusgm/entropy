package io.github.dariusgm.entropy;

import io.github.dariusgm.entropy.config.EntropyConfig;
import io.github.dariusgm.entropy.config.EntropyConfig.ItemSetting;
import io.github.dariusgm.entropy.core.DecayMode;
import io.github.dariusgm.entropy.core.MilestoneTracker;
import io.github.dariusgm.entropy.core.PlayerEntropy;
import io.github.dariusgm.entropy.core.RateCurve;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Server-side runtime. All methods run on the server thread.
 * Holds the per-player state and performs the block removal once per tick.
 */
public final class EntropyManager {

	private static final int MILESTONE_INTERVAL_TICKS = 5;
	private static final int MAX_ATTEMPTS_PER_BLOCK = 10;
	private static final long SLOW_TICK_NANOS = 5_000_000L;
	private static final long WARN_INTERVAL_NANOS = 5_000_000_000L;
	private static final long DEBUG_INTERVAL_TICKS = 20L;

	private EntropyConfig config;
	private final Path configFile;
	private final Random random = new Random();
	private final Map<UUID, PlayerEntropy> players = new HashMap<>();
	private final Map<UUID, Stats> stats = new HashMap<>();

	private boolean active;
	private long tickCount;
	private long lastSlowWarnNanos;
	private long lastCapWarnNanos;
	private long tickNanosSum;

	private Set<String> protectedBlocks;
	private Set<String> trackedItems;
	private DecayMode decayMode;

	EntropyManager(EntropyConfig config, Path configFile) {
		this.config = config;
		this.configFile = configFile;
		refresh();
	}

	/** Per-player counters for the debug log. */
	private static final class Stats {
		/** Random positions tried, including air and misses. */
		long drawn;
		long hits;
		long removed;
	}

	// ---- lifecycle -------------------------------------------------------------------------------

	void onServerStarting() {
		active = false;
		players.clear();
		stats.clear();
		tickCount = 0;
	}

	void onServerStopped() {
		active = false;
		players.clear();
		stats.clear();
	}

	void onJoin(ServerPlayer player) {
		stateOf(player);
	}

	void onRespawn(ServerPlayer player) {
		resetPlayer(player);
	}

	// ---- control -----------------------------------------------------------------------------------

	boolean isActive() {
		return active;
	}

	void start() {
		active = true;
	}

	void stop() {
		active = false;
	}

	/**
	 * Forgets all per-player state. Online players get a fresh baseline on their next tick,
	 * so their current inventory does not pay out as a gain.
	 */
	void resetAll() {
		players.clear();
		stats.clear();
	}

	void resetPlayer(ServerPlayer player) {
		PlayerEntropy state = players.computeIfAbsent(player.getUUID(), id -> new PlayerEntropy());
		state.reset();
		state.baselineInventory(InventoryCounts.of(player, trackedItems));
		stats.remove(player.getUUID());
	}

	PlayerEntropy stateOf(ServerPlayer player) {
		return players.computeIfAbsent(player.getUUID(), id -> {
			PlayerEntropy state = new PlayerEntropy();
			state.baselineInventory(InventoryCounts.of(player, trackedItems));
			return state;
		});
	}

	PlayerEntropy existingState(ServerPlayer player) {
		return players.get(player.getUUID());
	}

	// ---- configuration -------------------------------------------------------------------------

	EntropyConfig config() {
		return config;
	}

	void save() throws IOException {
		config.save(configFile);
	}

	void setRadius(int radius) {
		config.radius = radius;
	}

	/** Returns false if the cap would fall below the start rate. */
	boolean setCap(double cap) {
		if (cap < config.start) {
			return false;
		}
		config.cap = cap;
		return true;
	}

	void setDurationMinutes(double minutes) {
		config.durationMinutes = minutes;
	}

	void setBoost(String itemId, double factor) {
		ItemSetting existing = config.items.get(itemId);
		double timeJump = existing == null ? 0.0 : existing.timeJumpSeconds;
		config.items.put(itemId, new ItemSetting(timeJump, factor));
		refresh();
	}

	void setDebug(boolean debug) {
		config.debug = debug;
	}

	/** Recomputes caches that depend on the configuration. Call after any config change. */
	void refresh() {
		protectedBlocks = new HashSet<>(config.protectedBlocks);
		trackedItems = new HashSet<>(config.items.keySet());
		decayMode = config.decayMode();
	}

	// ---- tick ------------------------------------------------------------------------------------

	void tick(MinecraftServer server) {
		tickCount++;
		if (!active) {
			return;
		}
		long tickStart = System.nanoTime();
		RateCurve curve = config.curve();
		double decay = config.boostDecaySeconds;
		int max = config.maxBlocksPerTick;

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!eligible(player)) {
				continue;
			}
			PlayerEntropy state = stateOf(player);
			state.advanceTick();
			if (tickCount % MILESTONE_INTERVAL_TICKS == 0) {
				checkMilestones(player, state);
			}
			int n = state.blocksThisTick(curve, decay, decayMode, config.poisson, max, random);
			if (n >= max) {
				warnCapReached(player.getName().getString(), max);
			}
			Stats s = stats.computeIfAbsent(player.getUUID(), id -> new Stats());
			s.removed += removeBlocks(player.level(), player.blockPosition(), n, s);
		}

		long tickNanos = System.nanoTime() - tickStart;
		tickNanosSum += tickNanos;
		if (tickNanos > SLOW_TICK_NANOS) {
			warnSlowTick(tickNanos);
		}
		if (config.debug && tickCount % DEBUG_INTERVAL_TICKS == 0) {
			logDebugLine(server);
		}
	}

	private boolean eligible(ServerPlayer player) {
		if (player.isSpectator()) {
			return false;
		}
		return config.includeCreative || !player.isCreative();
	}

	private void checkMilestones(ServerPlayer player, PlayerEntropy state) {
		Map<String, Integer> counts = InventoryCounts.of(player, trackedItems);
		for (MilestoneTracker.Gain gain : state.observeInventory(counts)) {
			ItemSetting setting = config.items.get(gain.item());
			if (setting == null) {
				continue;
			}
			state.applyReward(setting.timeJumpSeconds, setting.boostFactor);
			if (config.debug) {
				Entropy.LOGGER.info("[entropy] gain player={} item={} {}->{} timeJump={}s boost={}",
						player.getName().getString(), gain.item(), gain.from(), gain.to(),
						setting.timeJumpSeconds, setting.boostFactor);
			}
			player.sendSystemMessage(Component.literal(String.format(
					"[Entropy] %s: +%.0fs, boost x%.2f", gain.item(), setting.timeJumpSeconds, setting.boostFactor)));
		}
	}

	/** Removes up to {@code n} blocks at random positions in the cube around {@code center}. */
	private int removeBlocks(ServerLevel level, BlockPos center, int n, Stats s) {
		int r = config.radius;
		int removed = 0;
		for (int i = 0; i < n; i++) {
			for (int attempt = 0; attempt < MAX_ATTEMPTS_PER_BLOCK; attempt++) {
				BlockPos pos = center.offset(
						random.nextInt(2 * r) - r,
						random.nextInt(2 * r) - r,
						random.nextInt(2 * r) - r);
				s.drawn++;
				if (level.isOutsideBuildHeight(pos) || !level.isLoaded(pos)) {
					continue;
				}
				BlockState state = level.getBlockState(pos);
				if (state.isAir()) {
					continue;
				}
				s.hits++;
				if (protectedBlocks.contains(blockId(state))) {
					continue;
				}
				if (state.hasBlockEntity()) {
					if (!config.deleteBlockEntities) {
						continue;
					}
					level.removeBlockEntity(pos);
				}
				// Flags: UPDATE_CLIENTS only, so neighbours get no shape or physics updates.
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				removed++;
				break;
			}
		}
		return removed;
	}

	private static String blockId(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
	}

	// ---- logging ---------------------------------------------------------------------------------

	private void warnSlowTick(long nanos) {
		long now = System.nanoTime();
		if (now - lastSlowWarnNanos >= WARN_INTERVAL_NANOS) {
			lastSlowWarnNanos = now;
			Entropy.LOGGER.warn("[entropy] mod logic took {} ms in one tick (threshold 5 ms)", nanos / 1_000_000.0);
		}
	}

	private void warnCapReached(String player, int max) {
		long now = System.nanoTime();
		if (now - lastCapWarnNanos >= WARN_INTERVAL_NANOS) {
			lastCapWarnNanos = now;
			Entropy.LOGGER.warn("[entropy] maxBlocksPerTick ({}) reached for {}", max, player);
		}
	}

	private void logDebugLine(MinecraftServer server) {
		double avgMs = tickNanosSum / (double) DEBUG_INTERVAL_TICKS / 1_000_000.0;
		tickNanosSum = 0;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			PlayerEntropy state = existingState(player);
			Stats s = stats.get(player.getUUID());
			if (state == null || s == null) {
				continue;
			}
			double rate = state.effectiveRate(config.curve(), config.boostDecaySeconds, decayMode);
			double boost = state.boosts().multiplier(state.elapsedSeconds(), config.boostDecaySeconds, decayMode);
			Entropy.LOGGER.info(
					"[entropy] player={} elapsed={}s rate={}/s boost=x{} drawn={} hits={} removed={} tickAvg={}ms",
					player.getName().getString(),
					String.format("%.1f", state.elapsedSeconds()),
					String.format("%.2f", rate),
					String.format("%.3f", boost),
					s.drawn, s.hits, s.removed,
					String.format("%.3f", avgMs));
			s.drawn = 0;
			s.hits = 0;
			s.removed = 0;
		}
	}

	/** Snapshot for the status command. */
	record Status(double elapsedSeconds, double rate, double boost, int activeBoosts) {
	}

	Status statusOf(ServerPlayer player) {
		PlayerEntropy state = stateOf(player);
		double rate = state.effectiveRate(config.curve(), config.boostDecaySeconds, decayMode);
		double boost = state.boosts().multiplier(state.elapsedSeconds(), config.boostDecaySeconds, decayMode);
		return new Status(state.elapsedSeconds(), rate, boost, state.boosts().active().size());
	}
}
