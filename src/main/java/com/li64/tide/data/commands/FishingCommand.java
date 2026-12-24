package com.li64.tide.data.commands;

import com.li64.tide.Tide;
import com.li64.tide.data.fishing.selector.FishSelector;
import com.li64.tide.data.fishing.selector.FishingEntry;
import com.li64.tide.registries.entities.misc.fishing.HookAccessor;
import com.li64.tide.registries.entities.misc.fishing.TideFishingHook;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class FishingCommand {
    public FishingCommand(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext) {
        dispatcher.register(Commands.literal("fishing")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("test")
                        .then(Commands.literal("loot").executes(ctx -> test(ctx.getSource(), TestType.LOOT)))
                        .then(Commands.literal("crate").executes(ctx -> test(ctx.getSource(), TestType.CRATES)))
                        .then(Commands.literal("fish").executes(ctx -> test(ctx.getSource(), TestType.FISH)))
                        .then(Commands.literal("rarity").executes(ctx -> testRarities(ctx.getSource())))));
    }

    private int testRarities(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        TideFishingHook hook = HookAccessor.getHook(player);
        if (hook == null) {
            source.sendFailure(Component.translatable("commands.fishing.no_hook"));
            return 0;
        }

        var context = hook.getContext();
        List<FishSelector.RarityProbability> rarities = FishSelector.getProbabilities(context);
        if (rarities.isEmpty()) {
            source.sendFailure(Component.translatable("commands.fishing.nothing_found"));
            return 0;
        }

        source.sendSuccess(() -> Component.translatable("commands.fishing.rarity.title", context.luck()).withStyle(ChatFormatting.GOLD), false);
        source.sendSuccess(() -> Component.translatable("commands.fishing.rarity.description").withStyle(ChatFormatting.GRAY), false);

        for (FishSelector.RarityProbability rarity : rarities) {
            MutableComponent text = Component.translatable("journal.rarity." + rarity.rarity().getKey()).append(" (" + percent(rarity.chance()) + "):").withStyle(style -> style.withColor(rarity.rarity().getColor()));
            if (rarity.fish().isEmpty()) {
                text.append(Component.literal("\n- ").append(Component.translatable("commands.fishing.rarity.empty")).withStyle(ChatFormatting.GRAY));
            } else {
                for (FishSelector.FishProbability fish : rarity.fish()) {
                    text.append(Component.literal("\n- ").withStyle(ChatFormatting.WHITE));
                    text.append(fish.fish().getTestKey().withStyle(ChatFormatting.WHITE));
                    text.append(Component.literal(" (" + percent(fish.chance()) + ")").withStyle(ChatFormatting.AQUA));
                }
            }
            source.sendSuccess(() -> text, false);
        }
        return 1;
    }

    private static String percent(double chance) {
        return String.format(java.util.Locale.ROOT, "%.2f%%", chance * 100.0);
    }

    private int test(CommandSourceStack source, TestType type) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        TideFishingHook hook = HookAccessor.getHook(player);
        if (hook == null) {
            source.sendFailure(Component.translatable("commands.fishing.no_hook"));
            return 0;
        }

        Map<FishingEntry, Double> results = Tide.FISHING_MANAGER.test(hook.getContext(), type);
        if (results == null || results.isEmpty()) {
            source.sendFailure(Component.translatable("commands.fishing.nothing_found"));
            return 0;
        }

        double total = results.values().stream().mapToDouble(d -> d).sum();
        List<Map.Entry<FishingEntry, Double>> sortedResults = results.entrySet().stream()
                .sorted(Comparator.comparing(entry -> -entry.getValue())).toList();

        MutableComponent formattedResults = Component.translatable("commands.fishing.results")
                .withStyle(ChatFormatting.GOLD);
        sortedResults.forEach(entry -> {
            formattedResults.append(Component.literal("\n"));
            formattedResults.append(entry.getKey().getTestKey().withStyle(ChatFormatting.WHITE));
            formattedResults.append(Component.literal(" - ").withStyle(ChatFormatting.WHITE));
            String percent = String.format("%.1f", (entry.getValue() / total) * 100.0) + "%";
            formattedResults.append(Component.literal(percent).withStyle(ChatFormatting.AQUA));
        });

        source.sendSuccess(() -> formattedResults, true);
        return 1;
    }
}