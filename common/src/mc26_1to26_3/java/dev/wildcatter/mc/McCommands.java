package dev.wildcatter.mc;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;

/**
 * What a command is built from. 26.4 has its own argument and suggestion classes and refuses the Brigadier ones as a world loads;
 * reading an argument's value ({@code StringArgumentType.getString} and the like) is the same on every line.
 */
public final class McCommands {
	private McCommands() {
	}

	/** Operators only, as {@code /gamerule}. */
	public static Predicate<CommandSourceStack> gamemasters() {
		return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
	}

	public static ArgumentType<String> word() {
		return StringArgumentType.word();
	}

	public static ArgumentType<Boolean> bool() {
		return BoolArgumentType.bool();
	}

	public static ArgumentType<Integer> integer(int min, int max) {
		return IntegerArgumentType.integer(min, max);
	}

	/** Suggests these words, asked for each time. */
	public static SuggestionProvider<CommandSourceStack> suggest(Supplier<Stream<String>> words) {
		return (context, builder) -> SharedSuggestionProvider.suggest(words.get(), builder);
	}
}
