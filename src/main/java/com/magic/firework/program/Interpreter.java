package com.magic.firework.program;

import java.util.ArrayList;
import java.util.List;

import com.magic.firework.attribute.AttributeBag;
import com.magic.firework.attribute.Attributes;
import com.magic.firework.config.FireworkLimits;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Runs one tick of a program. Ops execute in order until the top frame waits on an {@link Op.Wait}; a
 * frame whose counter leaves the end is popped (implicit {@code end}); at most
 * {@link FireworkLimits#maxOpsPerTick} ops run per tick, so a pathological program cannot stall the
 * server. Ops only mutate {@link ProgramState} or append an {@link Effect}; only {@link Op.Wait} spends time.
 */
public final class Interpreter {
	private Interpreter() {
	}

	public static Effect.TickResult tick(ProgramState state, InterpreterContext ctx) {
		if (state == null || !state.initialized() || state.stackSize() == 0) {
			return new Effect.TickResult(List.of(), true);
		}
		List<Effect> effects = new ArrayList<>();
		int guard = 0;
		while (!state.done() && guard++ < FireworkLimits.MAX_OPS_PER_TICK) {
			// done() is false exactly while a frame is on the stack, so current() cannot be null here.
			Frame frame = state.current();
			if (frame.pc() >= frame.program().size()) {
				state.pop();
				continue;
			}
			Op op = frame.program().op(frame.pc());
			if (op instanceof Op.Wait wait) {
				if (!frame.waiting()) {
					frame.waitUntil(state.age() + waitLength(wait, state.bag()));
				}
				if (state.age() < frame.waitUntil()) {
					// Still waiting: the rocket keeps flying, the program does nothing.
					break;
				}
				frame.clearWait();
			}
			frame.advance();
			apply(op, state, ctx, effects);
		}
		return new Effect.TickResult(List.copyOf(effects), state.done());
	}

	/** {@code wait} reads the flight time the player set; {@code wait ticks} is literal. */
	private static int waitLength(Op.Wait wait, AttributeBag bag) {
		return wait instanceof Op.Wait.Ticks ticks ? ticks.ticks() : Attributes.FLIGHT_TICKS.get(bag);
	}

	// Java 17 target: an instanceof chain instead of a pattern switch.
	private static void apply(Op op, ProgramState state, InterpreterContext ctx, List<Effect> out) {
		AttributeBag bag = state.bag();
		if (op instanceof Op.Launch launch) {
			// launchDirection always returns a point on the unit sphere: pitch 0 is straight up and
			// the horizontal part is unit length everywhere else, so it can never be the zero vector.
			Vec3 direction = launchDirection(bag, ctx.lookDirection());
			// Attribute override wins when present, so an item overlay can change speed
			// without rewriting the profile's launch op.
			float speed = bag.has(Attributes.SPEED.key())
					? Attributes.SPEED.get(bag)
					: Attributes.SPEED.clamp(launch.speed());
			// Do not write the resolved speed back into the bag: the next launch op may
			// want its own speed, and flight.speed is an override input, not an output.
			out.add(new Effect.SetVelocity(direction.normalize().scale(speed)));
		} else if (op instanceof Op.Burst) {
			out.add(new Effect.Burst());
		} else if (op instanceof Op.Call call) {
			state.push(ctx.programs().find(call.profile()));
		} else if (op instanceof Op.Spawn spawn) {
			for (SpawnTarget target : spawn.targets()) {
				if (!state.tryConsumeChild()) {
					break;
				}
				out.add(new Effect.SpawnChild(target, spawn.delayTicks()));
			}
		} else if (op instanceof Op.Sound sound) {
			ResourceLocation id = sound.id();
			if (bag.has(Attributes.SOUND_ID)) {
				ResourceLocation parsed = ResourceLocation.tryParse(bag.raw().getString(Attributes.SOUND_ID));
				if (parsed != null) {
					id = parsed;
				}
			}
			float volume = bag.has(Attributes.SOUND_VOLUME.key())
					? Attributes.SOUND_VOLUME.get(bag)
					: sound.volume();
			float pitch = bag.has(Attributes.SOUND_PITCH.key())
					? Attributes.SOUND_PITCH.get(bag)
					: sound.pitch();
			out.add(new Effect.PlaySound(id, volume, pitch));
		} else if (op instanceof Op.Light light) {
			int ticks = bag.has(Attributes.LIGHT_TICKS.key())
					? Attributes.LIGHT_TICKS.get(bag)
					: light.ticks();
			out.add(new Effect.Light(ticks));
		} else if (op instanceof Op.End) {
			state.pop();
		}
	}

	/**
	 * The bag is the only source of direction, and it is always the crafting table's two dials:
	 * horizontal 0° is straight ahead of whoever launched the rocket and grows toward their
	 * right, while the vertical dial is the polar angle from world up (0° = up). Both at 0° is a
	 * straight ascent, so an untouched firework and an aimed one run the same program.
	 */
	private static Vec3 launchDirection(AttributeBag bag, Vec3 look) {
		double yaw = Math.toRadians(Attributes.DIRECTION_YAW.get(bag));
		double polar = Math.toRadians(Attributes.DIRECTION_PITCH.get(bag));

		double length = Math.hypot(look.x, look.z);
		double forwardX = 0.0;
		double forwardZ = 1.0;
		if (length > 1.0E-4) {
			// Looking straight up or down leaves no heading; fall back to +Z.
			forwardX = look.x / length;
			forwardZ = look.z / length;
		}
		double rightX = -forwardZ;
		double rightZ = forwardX;

		double horizontal = Math.sin(polar);
		return new Vec3(
				horizontal * (Math.cos(yaw) * forwardX + Math.sin(yaw) * rightX),
				Math.cos(polar),
				horizontal * (Math.cos(yaw) * forwardZ + Math.sin(yaw) * rightZ));
	}
}
