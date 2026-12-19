package io.github.dariusgm.entropy;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.github.dariusgm.entropy.config.EntropyConfig;
import io.github.dariusgm.entropy.core.Visibility;
import java.io.IOException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** The {@code /entropy} command tree. Requires permission level 2 (game master). */
final class EntropyCommands {

	private EntropyCommands() {
	}

	static void register(CommandDispatcher<CommandSourceStack> dispatcher, EntropyManager manager) {
		dispatcher.register(Commands.literal("entropy")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("start").executes(ctx -> {
					manager.start();
					return ok(ctx, "Entropy started");
				}))
				.then(Commands.literal("stop").executes(ctx -> {
					manager.stop();
					return ok(ctx, "Entropy stopped");
				}))
				.then(Commands.literal("reset").executes(ctx -> {
					manager.resetAll();
					return ok(ctx, "Entropy state reset for all players");
				}))
				.then(Commands.literal("status").executes(EntropyCommands::status))
				.then(Commands.literal("save").executes(ctx -> {
					try {
						manager.save();
						return ok(ctx, "Config saved");
					} catch (IOException e) {
						Entropy.LOGGER.error("Could not save config", e);
						return fail(ctx, "Could not save config: " + e.getMessage());
					}
				}))
				.then(Commands.literal("debug")
						.then(Commands.literal("on").executes(ctx -> {
							manager.setDebug(true);
							return ok(ctx, "Debug logging on");
						}))
						.then(Commands.literal("off").executes(ctx -> {
							manager.setDebug(false);
							return ok(ctx, "Debug logging off");
						})))
				.then(Commands.literal("radius")
						.then(Commands.argument("blocks", IntegerArgumentType.integer(1, 128)).executes(ctx -> {
							manager.setRadius(IntegerArgumentType.getInteger(ctx, "blocks"));
							return ok(ctx, "Radius set to " + manager.config().radius);
						})))
				.then(Commands.literal("cap")
						.then(Commands.argument("blocksPerSecond",
								DoubleArgumentType.doubleArg(0.0001, EntropyConfig.MAX_CAP)).executes(ctx -> {
									double cap = DoubleArgumentType.getDouble(ctx, "blocksPerSecond");
									if (!manager.setCap(cap)) {
										return fail(ctx, "Cap must be >= startN (" + manager.config().startN + ")");
									}
									return ok(ctx, "Cap set to " + cap + " blocks/s");
								})))
				.then(Commands.literal("start-n")
						.then(Commands.argument("blocksPerSecond",
								DoubleArgumentType.doubleArg(0.0001, EntropyConfig.MAX_CAP)).executes(ctx -> {
									double startN = DoubleArgumentType.getDouble(ctx, "blocksPerSecond");
									if (!manager.setStartN(startN)) {
										return fail(ctx, "startN must be <= cap (" + manager.config().cap + ")");
									}
									return ok(ctx, "Start N set to " + startN + " blocks/s");
								})))
				.then(Commands.literal("visible")
						.then(visibilityLiteral(manager, "prefer", Visibility.PREFER,
								"Visible blocks first, buried ones as a fallback"))
						.then(visibilityLiteral(manager, "only", Visibility.ONLY, "Only visible blocks are removed"))
						.then(visibilityLiteral(manager, "any", Visibility.ANY, "Any block may be removed")))
				.then(Commands.literal("distance")
						.then(Commands.argument("blocks", IntegerArgumentType.integer(0, 64)).executes(ctx -> {
							int blocks = IntegerArgumentType.getInteger(ctx, "blocks");
							if (!manager.setMinDistance(blocks)) {
								return fail(ctx, "Distance must be smaller than the radius (" + manager.config().radius + ")");
							}
							return ok(ctx, "No blocks are removed within " + blocks + " blocks of the player");
						})))
				.then(Commands.literal("duration")
						.then(Commands.argument("minutes", DoubleArgumentType.doubleArg(0.01, 100_000.0))
								.executes(ctx -> {
									double minutes = DoubleArgumentType.getDouble(ctx, "minutes");
									manager.setDurationMinutes(minutes);
									return ok(ctx, "Duration to cap set to " + minutes + " min");
								})))
				.then(Commands.literal("boost")
						.then(Commands.argument("item", StringArgumentType.string())
								.then(Commands.argument("factor", DoubleArgumentType.doubleArg(1.0, 100.0))
										.executes(EntropyCommands::boost)))));
	}

	private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> visibilityLiteral(
			EntropyManager manager, String name, Visibility visibility, String message) {
		return Commands.literal(name).executes(ctx -> {
			manager.setVisibility(visibility);
			return ok(ctx, message);
		});
	}

	private static int boost(CommandContext<CommandSourceStack> ctx) {
		String raw = StringArgumentType.getString(ctx, "item");
		Identifier id = Identifier.tryParse(raw);
		if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
			return fail(ctx, "Unknown item: " + raw);
		}
		double factor = DoubleArgumentType.getDouble(ctx, "factor");
		EntropyManager manager = Entropy.manager();
		manager.setBoost(id.toString(), factor);
		return ok(ctx, "Boost for " + id + " set to x" + factor);
	}

	private static int status(CommandContext<CommandSourceStack> ctx) {
		EntropyManager manager = Entropy.manager();
		EntropyConfig c = manager.config();
		CommandSourceStack source = ctx.getSource();
		String header = String.format(
				"Entropy active=%s radius=%d minDistance=%d startN=%.1f cap=%.1f durationMin=%.1f visibility=%s debug=%s",
				manager.isActive(), c.radius, c.minDistance, c.startN, c.cap, c.durationMinutes, c.visibility,
				c.debug);
		source.sendSuccess(() -> Component.literal(header), false);
		ServerPlayer player = source.getPlayer();
		if (player != null) {
			EntropyManager.Status s = manager.statusOf(player);
			String line = String.format("elapsed=%.1fs N=%.1f blocks/s boost=x%.3f activeBoosts=%d",
					s.elapsedSeconds(), s.rate(), s.boost(), s.activeBoosts());
			source.sendSuccess(() -> Component.literal(line), false);
		}
		return 1;
	}

	private static int ok(CommandContext<CommandSourceStack> ctx, String message) {
		ctx.getSource().sendSuccess(() -> Component.literal(message), false);
		return 1;
	}

	private static int fail(CommandContext<CommandSourceStack> ctx, String message) {
		ctx.getSource().sendFailure(Component.literal(message));
		return 0;
	}
}
