package io.github.dariusgm.entropy.core;

/**
 * Turns "N blocks per second" into a whole number of blocks per server tick.
 *
 * <p>Once per second (every 20 ticks) the current N is read and added to the fractional carry from
 * earlier seconds. The whole part is the number of blocks for this second. It is spread evenly over
 * the 20 ticks of the second: every tick gets {@code whole / 20} blocks and the first
 * {@code whole % 20} ticks get one more. The fractional part is carried over, so nothing is lost
 * to rounding over time.
 */
public final class BlockBudget {

	public static final int TICKS_PER_SECOND = 20;

	/** Upper bound for one second, far above any sensible setting; guards the int conversion. */
	private static final double MAX_PER_SECOND = 1.0e9;

	private double carry;
	private int tickInSecond;
	private int base;
	private int remainder;

	/**
	 * Number of blocks to process this tick. {@code blocksPerSecond} is only read on the first tick
	 * of each second, so changes in between take effect at the next second.
	 */
	public int nextTick(double blocksPerSecond) {
		if (tickInSecond == 0) {
			double n = Double.isFinite(blocksPerSecond) ? Math.max(0.0, blocksPerSecond) : 0.0;
			double total = Math.min(MAX_PER_SECOND, carry + n);
			int whole = (int) Math.floor(total);
			carry = total - whole;
			base = whole / TICKS_PER_SECOND;
			remainder = whole % TICKS_PER_SECOND;
		}
		int count = base + (tickInSecond < remainder ? 1 : 0);
		tickInSecond = (tickInSecond + 1) % TICKS_PER_SECOND;
		return count;
	}

	/** Fractional blocks not yet emitted, always in [0, 1). */
	public double carry() {
		return carry;
	}

	public void reset() {
		carry = 0.0;
		tickInSecond = 0;
		base = 0;
		remainder = 0;
	}
}
