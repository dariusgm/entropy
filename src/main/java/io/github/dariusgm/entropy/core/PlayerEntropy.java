package io.github.dariusgm.entropy.core;

import java.util.Map;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Pure per-player state: elapsed time, block budget, boosts and item peaks.
 * Contains no Minecraft types, so it can be tested without a game.
 */
public final class PlayerEntropy {

	private final BlockBudget budget = new BlockBudget();
	private final BoostTracker boosts = new BoostTracker();
	private final MilestoneTracker milestones = new MilestoneTracker();
	private double elapsedSeconds;

	public double elapsedSeconds() {
		return elapsedSeconds;
	}

	/** Advances the clock by one server tick. */
	public void advanceTick() {
		elapsedSeconds += 1.0 / BlockBudget.TICKS_PER_SECOND;
	}

	/** Effective rate in blocks per second: base curve times the current boost multiplier. */
	public double effectiveRate(RateCurve curve, double boostDecaySeconds, DecayMode mode) {
		return curve.rateAt(elapsedSeconds) * boosts.multiplier(elapsedSeconds, boostDecaySeconds, mode);
	}

	/** Number of blocks to attempt this tick, capped by {@code maxBlocksPerTick}. */
	public int blocksThisTick(RateCurve curve, double boostDecaySeconds, DecayMode mode,
			boolean poisson, int maxBlocksPerTick, RandomGenerator random) {
		boosts.prune(elapsedSeconds, boostDecaySeconds, mode);
		int n = budget.nextTick(effectiveRate(curve, boostDecaySeconds, mode), poisson, random);
		return Math.min(n, maxBlocksPerTick);
	}

	public void addTimeJump(double seconds) {
		if (seconds > 0.0) {
			elapsedSeconds += seconds;
		}
	}

	public void addBoost(double factor) {
		boosts.add(factor, elapsedSeconds);
	}

	/** Applies the rewards for one inventory gain: time jump and boost. */
	public void applyReward(double timeJumpSeconds, double boostFactor) {
		addTimeJump(timeJumpSeconds);
		if (boostFactor > 1.0) {
			addBoost(boostFactor);
		}
	}

	/** Checks inventory counts; returns the gains that were detected. */
	public List<MilestoneTracker.Gain> observeInventory(Map<String, Integer> counts) {
		return milestones.observe(counts);
	}

	public void baselineInventory(Map<String, Integer> counts) {
		milestones.baseline(counts);
	}

	public BoostTracker boosts() {
		return boosts;
	}

	public void reset() {
		elapsedSeconds = 0.0;
		budget.reset();
		boosts.clear();
		milestones.reset();
	}
}
