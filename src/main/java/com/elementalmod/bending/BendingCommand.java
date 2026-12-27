package com.elementalmod.bending;

import com.elementalmod.ability.Element;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /bending points <element> <amount>} gives skill points, for trying things out. It needs cheats. */
public final class BendingCommand {
	private static final SimpleCommandExceptionType HIGHEST_LEVEL =
			new SimpleCommandExceptionType(Component.translatable("commands.elementalmod.points.highest_level"));

	private BendingCommand() {
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> {
			LiteralArgumentBuilder<CommandSourceStack> points = Commands.literal("points");
			for (Element element : Element.values()) {
				points.then(Commands.literal(element.id())
						.then(Commands.argument("amount", IntegerArgumentType.integer(1, BendingData.MAX_LEVEL))
								.executes(context -> givePoints(context.getSource(), element, IntegerArgumentType.getInteger(context, "amount")))));
			}
			dispatcher.register(Commands.literal("bending")
					.requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.then(points));
		});
	}

	/** A point is a level, so this gives the practice of that many levels. It ends at the last level. */
	private static int givePoints(CommandSourceStack source, Element element, int amount) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		BendingData data = BendingManager.get(player);
		int before = data.level(element);
		int after = Math.min(before + amount, BendingData.MAX_LEVEL);
		if (after == before) {
			throw HIGHEST_LEVEL.create();
		}
		BendingData more = data.withPractice(element, BendingData.practiceFor(after) - BendingData.practiceFor(before));
		BendingManager.set(player, more);
		source.sendSuccess(() -> Component.translatable("commands.elementalmod.points.given", after - before,
				Component.translatable("element.elementalmod." + element.id()), more.points(element)), true);
		return after - before;
	}
}
