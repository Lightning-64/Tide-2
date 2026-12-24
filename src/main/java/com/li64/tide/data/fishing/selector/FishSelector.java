package com.li64.tide.data.fishing.selector;

import com.li64.tide.Tide;
import com.li64.tide.data.TideData;
import com.li64.tide.data.fishing.CatchResult;
import com.li64.tide.data.fishing.FishData;
import com.li64.tide.data.fishing.FishingContext;
import com.li64.tide.data.fishing.rarity.RarityFormula;
import com.li64.tide.data.journal.FishRarity;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public class FishSelector implements FishingEntry {
    private static final FishRarity[] RARITIES = FishRarity.values();

    @Override
    public double weight(FishingContext context) {
        return FishingEntry.modifyWeight(
                Tide.SERVER_CONFIG.general.fishWeight,
                Tide.SERVER_CONFIG.general.fishQuality,
                context);
    }

    @Override
    public boolean shouldKeep(FishingContext context) {
        return TideData.FISH.get().values().stream()
                .anyMatch(fish -> fish.shouldKeep(context) && fish.weight(context) > 0);
    }

    @Override
    public CatchResult getResult(FishingContext context) {
        return this.getResult(context, null, entry -> false);
    }

    @Override
    public CatchResult getResult(FishingContext context, Map<FishingEntry, Double> results, Predicate<FishingEntry> entryTest) {
        var pools = eligibleFish(context);
        if (pools.isEmpty()) return CatchResult.empty();

        double[] chances = rarityChances(context);
        if (results != null) {
            double[] distribution = rarityDistribution(pools, chances);
            pools.forEach((rarity, entries) -> {
                double totalWeight = totalWeight(entries);
                for (var entry : entries) {
                    if (entryTest.test(entry.getFirst()))
                        results.put(entry.getFirst(), distribution[rarity.ordinal()] * (entry.getSecond() / totalWeight));
                }
            });
        }

        FishRarity selected = FishRarity.COMMON;
        for (int index = 1; index < RARITIES.length; index++) {
            if (context.rng().nextDouble() < chances[index]) selected = RARITIES[index];
        }
        var candidates = pools.get(availableRarity(selected, pools));
        return FishingRandomSelector.selectWeighted(candidates, context, null, entry -> false);
    }

    private static Map<FishRarity, List<Pair<FishData, Double>>> eligibleFish(FishingContext context) {
        var pools = new EnumMap<FishRarity, List<Pair<FishData, Double>>>(FishRarity.class);
        for (FishData fish : TideData.FISH.get().values()) {
            if (!fish.shouldKeep(context)) continue;
            double weight = fish.weight(context);
            if (!Double.isFinite(weight) || weight <= 0) continue;
            pools.computeIfAbsent(fish.profile().rarity(), rarity -> new ArrayList<>()).add(Pair.of(fish, weight));
        }
        return pools;
    }

    private static double[] rarityChances(FishingContext context) {
        double[] chances = new double[RARITIES.length];
        for (int i = 1; i < RARITIES.length; i++) {
            String name = RARITIES[i].getKey();
            RarityFormula formula = TideData.RARITY_FORMULAS.get().getEntry(Tide.resource(name));
            if (formula == null) continue;

            double result = formula.evaluate(context.luck(), id -> playerAttribute(context, id));
            chances[i] = !Double.isFinite(result) ? 0 : Mth.clamp(result, 0, 1);
        }
        return chances;
    }

    private static double playerAttribute(FishingContext context, String id) {
        Player player = context.hook() == null ? null : context.hook().getPlayerOwner();
        if (player == null) return 0;
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) return 0;
        //? if >=1.21 {
        var attribute = BuiltInRegistries.ATTRIBUTE.getHolder(key);
        return attribute.isPresent() && player.getAttributes().hasAttribute(attribute.get())
                ? player.getAttributeValue(attribute.get()) : 0;
        //?} else {
        /*var attribute = BuiltInRegistries.ATTRIBUTE.getOptional(key);
        return attribute.isPresent() && player.getAttributes().hasAttribute(attribute.get())
                ? player.getAttributeValue(attribute.get()) : 0;*/
        //?}
    }

    private static FishRarity availableRarity(FishRarity desired, Map<FishRarity, ?> pools) {
        for (int index = desired.ordinal(); index >= 0; index--) {
            if (pools.containsKey(RARITIES[index])) return RARITIES[index];
        }
        for (int index = desired.ordinal() + 1; index < RARITIES.length; index++) {
            if (pools.containsKey(RARITIES[index])) return RARITIES[index];
        }
        throw new IllegalStateException("No eligible rarity");
    }

    public static List<RarityProbability> getProbabilities(FishingContext context) {
        var pools = eligibleFish(context);
        if (pools.isEmpty()) return List.of();

        double[] distribution = rarityDistribution(pools, rarityChances(context));
        return Arrays.stream(RARITIES).map(rarity -> {
            var entries = pools.getOrDefault(rarity, List.of());
            double totalWeight = totalWeight(entries);
            List<FishProbability> fish = entries.stream()
                    .map(entry -> new FishProbability(entry.getFirst(), entry.getSecond() / totalWeight))
                    .sorted(Comparator.comparingDouble(FishProbability::chance).reversed())
                    .toList();
            return new RarityProbability(rarity, distribution[rarity.ordinal()], fish);
        }).toList();
    }

    private static double totalWeight(List<Pair<FishData, Double>> entries) {
        return entries.stream().mapToDouble(Pair::getSecond).sum();
    }

    private static double[] rarityDistribution(Map<FishRarity, ?> pools, double[] chances) {
        double[] distribution = new double[RARITIES.length];
        double remaining = 1.0;
        for (int index = RARITIES.length - 1; index >= 0; index--) {
            FishRarity rarity = availableRarity(RARITIES[index], pools);
            double chance = index == 0 ? 1.0 : chances[index];
            distribution[rarity.ordinal()] += chance * remaining;
            remaining *= 1.0 - chance;
        }
        return distribution;
    }

    public record FishProbability(FishData fish, double chance) {}

    public record RarityProbability(FishRarity rarity, double chance, List<FishProbability> fish) {}

    @Override
    public MutableComponent getTestKey() {
        return Component.translatable("commands.fishing.entries.fish_selector");
    }
}
