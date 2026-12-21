package dev.wildcatter.mc;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;

/**
 * What a command is built from. 26.4 has its own argument and suggestion classes and refuses the Brigadier ones as a world loads;
 * reading an argument's value ({@code StringArgumentType.getString} and the like) is the same on every line.
 */
public final class McCommands {
	private McCommands() {
	}

	/** Operators only, as {@code /gamerule}. */
	public static Predicate<CommandSourceStack> gamemasters() {
		return Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS);
	}

	public static ArgumentType<String> word() {
		return StringArgument.word();
	}

	public static ArgumentType<Boolean> bool() {
		return BooleanArgument.bool();
	}

	public static ArgumentType<Integer> integer(int min, int max) {
		return IntegerArgument.integer(min, max);
	}

	/** Suggests these words, asked for each time. */
	public static SuggestionProvider<CommandSourceStack> suggest(Supplier<Stream<String>> words) {
		return SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(words.get(), builder));
	}
}
