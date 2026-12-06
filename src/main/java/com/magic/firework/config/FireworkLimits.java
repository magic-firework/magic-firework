package com.magic.firework.config;

/**
 * Safety limits. The fields a server may tune have a default here; {@link FireworkConfig} replaces
 * them once at startup through the setters, and nothing else writes them. Treat them as read-only
 * after that.
 */
public final class FireworkLimits {
	private FireworkLimits() {
	}

	private static int maxDepth = 3;
	private static int maxChildren = 32;
	private static double maxSpeed = 4.0;
	private static boolean allowLightBlocks = true;
	private static int maxPointsPerShow = 2048;
	private static int maxPointsPerTick = 8192;

	/** Hardest cap on the nesting depth below a rocket, whatever the content asks for. */
	public static int maxDepth() {
		return maxDepth;
	}

	/**
	 * Replaces the depth cap. {@link FireworkConfig#apply()} is the one caller.
	 *
	 * @param value the new cap, already clamped by {@link FireworkConfig}
	 */
	public static void maxDepth(int value) {
		maxDepth = value;
	}

	/**
	 * Children a single rocket may create over its whole life.
	 *
	 * <p>Kept below {@link #MAX_NESTING_NODES} on purpose: a budget of its own, so a split show can
	 * never spend the whole item tree in one generation.
	 */
	public static int maxChildren() {
		return maxChildren;
	}

	/**
	 * Replaces the children budget. {@link FireworkConfig#apply()} is the one caller.
	 *
	 * @param value the new budget, already clamped by {@link FireworkConfig}
	 */
	public static void maxChildren(int value) {
		maxChildren = value;
	}

	/**
	 * Hard ceiling on a rocket's velocity in blocks/tick. A launch moves at the speed its {@code launch}
	 * op or {@code flight.speed} asked for, already clamped to this number; the brake only makes it
	 * smaller. The cap is the backstop that keeps a forged or future velocity from teleporting it
	 * across the world.
	 */
	public static double maxSpeed() {
		return maxSpeed;
	}

	/**
	 * Replaces the velocity ceiling. {@link FireworkConfig#apply()} is the one caller.
	 *
	 * @param value the new ceiling, already clamped by {@link FireworkConfig}
	 */
	public static void maxSpeed(double value) {
		maxSpeed = value;
	}

	/** Whether the {@code light} op may place light blocks in the world. */
	public static boolean allowLightBlocks() {
		return allowLightBlocks;
	}

	/**
	 * Replaces the light switch. {@link FireworkConfig#apply()} is the one caller.
	 *
	 * @param value whether the {@code light} op may place a light block
	 */
	public static void allowLightBlocks(boolean value) {
		allowLightBlocks = value;
	}

	/** Upper bound of points a single baked stroke show may emit. */
	public static int maxPointsPerShow() {
		return maxPointsPerShow;
	}

	/**
	 * Replaces the per-show point bound. {@link FireworkConfig#apply()} is the one caller.
	 *
	 * @param value the new bound, already clamped by {@link FireworkConfig}
	 */
	public static void maxPointsPerShow(int value) {
		maxPointsPerShow = value;
	}

	/** Global cap of baked stroke points per server tick (all shows together). */
	public static int maxPointsPerTick() {
		return maxPointsPerTick;
	}

	/**
	 * Replaces the per-tick point cap. {@link FireworkConfig#apply()} is the one caller.
	 *
	 * @param value the new cap, already clamped by {@link FireworkConfig}
	 */
	public static void maxPointsPerTick(int value) {
		maxPointsPerTick = value;
	}

	/**
	 * Ceiling of the {@code count} a single {@code spawn} op may ask for; anything past the
	 * runtime budget is simply never reached.
	 */
	public static final int MAX_CHILDREN_CEILING = 256;
	/**
	 * Per-tick brake along the flight line, the vanilla gravity value: a rocket slows down at the
	 * rate a falling entity speeds up. The rocket applies it itself ({@code FlightStep}) because
	 * 1.20.1 only applies gravity inside {@code LivingEntity.travel}, which pulls unconditionally
	 * <em>downward</em>; the rocket must hover, and a diagonal shot must brake like a vertical one.
	 */
	public static final double DECELERATION = 0.08;
	/**
	 * Hard cap on how many rockets one item's nesting tree may describe, the root included. A chain
	 * spends one node per level, so a forged stack cannot make the loader walk deeper, and raising it
	 * never raises what a launch may do: how deep a show actually splits is the separate runtime
	 * budget {@link #maxDepth()}.
	 */
	public static final int MAX_NESTING_NODES = 128;
	/** Global cap of rocket entities spawned per server tick. */
	public static final int MAX_SPAWNS_PER_TICK = 64;
	/** Maximum call-stack depth of the instruction interpreter (nested {@code call} ops). */
	public static final int MAX_STACK_DEPTH = 8;
	/**
	 * Longest single {@code wait} an op may express, which is also the longest flight time a
	 * profile can write down. Beyond this a rocket is a world border, not a firework.
	 */
	public static final int MAX_WAIT_TICKS = 400;
	/** Maximum instructions executed per rocket per tick. */
	public static final int MAX_OPS_PER_TICK = 256;
	/** Hard cap on pending scheduled effects across every dimension. */
	public static final int MAX_PENDING_EFFECTS = 1024;
	/** Client-side cap of particle spawns per tick across all playing clouds. */
	public static final int MAX_CLIENT_POINTS_PER_TICK = 4096;
	/** Radius in blocks a burst is sent to; {@code <= 0} disables distance culling. */
	public static final double MAX_SHOW_DISTANCE = 256.0;
}
