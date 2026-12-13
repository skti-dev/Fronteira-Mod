package dev.fronteira.command;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.fronteira.hint.HintService;
import dev.fronteira.journal.JournalService;
import dev.fronteira.player.StaminaService;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Comandos de teste/depuração. Só operadores (nível gamemaster). */
public final class FronteiraCommands {
	private FronteiraCommands() {
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> dispatcher.register(
			Commands.literal("fronteira")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("stamina")
					.then(Commands.literal("spend")
						.then(Commands.argument("amount", FloatArgumentType.floatArg(0))
							.executes(FronteiraCommands::spend)))
					.then(Commands.literal("set")
						.then(Commands.argument("amount", FloatArgumentType.floatArg(0))
							.executes(FronteiraCommands::set))))
				.then(Commands.literal("journal")
					.then(Commands.literal("objective")
						.then(Commands.argument("id", IdentifierArgument.id())
							.executes(ctx -> journalResult(ctx, JournalService.setObjective(
								ctx.getSource().getPlayerOrException(), IdentifierArgument.getId(ctx, "id"))))))
					.then(Commands.literal("unlock")
						.then(Commands.argument("id", IdentifierArgument.id())
							.executes(ctx -> journalResult(ctx, JournalService.unlockEntry(
								ctx.getSource().getPlayerOrException(), IdentifierArgument.getId(ctx, "id")))))))
				.then(Commands.literal("hints")
					.then(Commands.literal("reset")
						.executes(FronteiraCommands::resetHints)))));
	}

	private static int resetHints(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		HintService.reset(ctx.getSource().getPlayerOrException());
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.fronteira.hints.reset"), false);
		return 1;
	}

	private static int journalResult(CommandContext<CommandSourceStack> ctx, boolean changed) {
		if (!changed) {
			ctx.getSource().sendFailure(Component.translatable("commands.fronteira.journal.unchanged"));
			return 0;
		}
		return 1;
	}

	private static int spend(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		float amount = FloatArgumentType.getFloat(ctx, "amount");
		// Mesmo caminho das habilidades: respeita criativo, saldo e atraso de recuperação.
		if (!StaminaService.trySpend(player, amount)) {
			ctx.getSource().sendFailure(Component.translatable("commands.fronteira.stamina.not_enough", format(StaminaService.get(player))));
			return 0;
		}
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.fronteira.stamina.value", format(StaminaService.get(player))), false);
		return 1;
	}

	private static int set(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		StaminaService.set(player, FloatArgumentType.getFloat(ctx, "amount"));
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.fronteira.stamina.value", format(StaminaService.get(player))), false);
		return 1;
	}

	private static String format(float value) {
		return String.format(java.util.Locale.ROOT, "%.1f", value);
	}
}
