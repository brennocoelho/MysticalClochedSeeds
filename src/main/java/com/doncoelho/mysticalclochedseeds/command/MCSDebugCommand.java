package com.doncoelho.mysticalclochedseeds.command;

import com.doncoelho.mysticalclochedseeds.recipe.RecipeCatalogDiagnostics;
import com.doncoelho.mysticalclochedseeds.recipe.RecipeDiagnostics;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;

public final class MCSDebugCommand {
    private MCSDebugCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mcsdebug")
                .requires(source -> source.hasPermission(2))
                .executes(MCSDebugCommand::chunk)
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(MCSDebugCommand::cloche))
                .then(Commands.literal("recipes")
                        .executes(context -> report(context, "MCS Cloche recipes summarized",
                                RecipeCatalogDiagnostics.dumpSummary(context.getSource().getServer())))
                        .then(Commands.literal("tier")
                                .then(Commands.argument("tier", IntegerArgumentType.integer(1, 6))
                                        .executes(context -> report(context, "Matching MCS recipes",
                                                RecipeCatalogDiagnostics.dumpTier(context.getSource().getServer(),
                                                        IntegerArgumentType.getInteger(context, "tier"))))))
                        .then(Commands.literal("regular")
                                .executes(context -> report(context, "Regular crop recipes logged",
                                        RecipeCatalogDiagnostics.dumpRegular(context.getSource().getServer()))))
                        .then(Commands.literal("all")
                                .executes(context -> report(context, "MCS recipes logged",
                                        RecipeCatalogDiagnostics.dumpAll(context.getSource().getServer()))))
                        .then(Commands.literal("conflicts")
                                .executes(context -> report(context, "Overlapping recipe pairs found",
                                        RecipeCatalogDiagnostics.dumpConflicts(context.getSource().getServer()))))
                        .then(Commands.argument("recipe_id", ResourceLocationArgument.id())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(
                                        RecipeCatalogDiagnostics.recipeIds(context.getSource().getServer()), builder))
                                .executes(MCSDebugCommand::recipe))));
    }

    private static int chunk(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var source = context.getSource();
        var player = source.getPlayerOrException();
        int count = RecipeDiagnostics.dumpChunk(player.serverLevel(), player.chunkPosition(), "MANUAL-CHUNK");
        if (count < 0) {
            source.sendFailure(Component.literal("[MCS] Chunk is not loaded."));
            return 0;
        }
        return report(context, "Garden Cloches diagnosed", count);
    }

    private static int cloche(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var source = context.getSource();
        var position = BlockPosArgument.getLoadedBlockPos(context, "pos");
        if (!RecipeDiagnostics.dump(source.getServer(), source.getLevel(), position, "MANUAL-CLOCHE")) {
            source.sendFailure(Component.literal("[MCS] No valid Garden Cloche at that position."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("[MCS] Cloche diagnostic logged."), false);
        return 1;
    }

    private static int recipe(CommandContext<CommandSourceStack> context) {
        var source = context.getSource();
        var id = ResourceLocationArgument.getId(context, "recipe_id");
        if (!RecipeCatalogDiagnostics.dumpOne(source.getServer(), id)) {
            source.sendFailure(Component.literal("[MCS] No Cloche recipe with id " + id));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("[MCS] Recipe diagnostic logged. See server log."), false);
        return 1;
    }

    private static int report(CommandContext<CommandSourceStack> context, String message, int count) {
        context.getSource().sendSuccess(() -> Component.literal(
                "[MCS] " + message + ": " + count + ". See server log."), false);
        return count;
    }
}
