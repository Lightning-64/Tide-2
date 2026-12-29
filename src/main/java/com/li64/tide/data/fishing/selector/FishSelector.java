package com.li64.tide.data.fishing.selector;

import com.li64.tide.Tide;
import com.li64.tide.data.TideData;
import com.li64.tide.data.TideLootTables;
import com.li64.tide.data.fishing.CatchResult;
import com.li64.tide.data.fishing.FishData;
import com.li64.tide.data.fishing.FishingContext;
import com.li64.tide.data.fishing.FishingLootData;
import com.li64.tide.data.fishing.selector.FishingRandomSelector.WeightedEntry;
import com.li64.tide.data.journal.FishRarity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.IntToDoubleFunction;
import java.util.function.Predicate;

public class FishSelector implements FishingEntry {
    private static final FishingLootData FALLBACK_LOOT = FishingLootData.builder().lootTable(TideLootTables.Fishing.RARITY_FALLBACK).build();

    @Override
    public double weight(FishingContext context) {
        return FishingEntry.modifyWeight(
                Tide.SERVER_CONFIG.general.fishWeight,
                Tide.SERVER_CONFIG.general.fishQuality,
                context);
    }

    @Override
    public boolean shouldKeep(FishingContext context) {
        // Keep the fish roll available even when every tier would award fallback loot.
        return true;
    }

    @Override
    public CatchResult getResult(FishingContext context) {
        return this.getResult(context, null, entry -> false);
    }

    @Override
    public CatchResult getResult(FishingContext context, Map<FishingEntry, Double> results, Predicate<FishingEntry> entryTest) {
        if (results != null) {
            getFishProbabilities(context).forEach((entry, chance) -> {
                if (entry instanceof FishData && entryTest.test(entry)) results.put(entry, chance);
            });
            return CatchResult.empty();
        }

        List<RarityPool> pools = createPools(context);
        if (pools.isEmpty()) return FALLBACK_LOOT.getResult(context);

        int selected = rollRarity(context.rng(), index -> pools.get(index).chance());
        int available = availableRarity(pools, selected);
        if (available < 0) return FALLBACK_LOOT.getResult(context);
        return FishingRandomSelector.selectWeighted(pools.get(available).fish(), context, null, entry -> false);
    }

    public static FishDistribution getProbabilities(FishingContext context) {
        return probabilities(createPools(context));
    }

    public static Map<FishingEntry, Double> getFishProbabilities(FishingContext context) {
        FishDistribution distribution = getProbabilities(context);
        Map<FishingEntry, Double> results = new LinkedHashMap<>();
        for (RarityProbability rarity : distribution.rarities()) {
            for (FishProbability share : rarity.fish()) {
                double chance = rarity.chance() * share.chance();
                if (chance > 0) results.put(share.fish(), chance);
            }
        }
        if (distribution.fallbackChance() > 0) results.put(FALLBACK_LOOT, distribution.fallbackChance());
        return results;
    }

    /// Build the same eligible pools for fishing and probability reports.
    private static List<RarityPool> createPools(FishingContext context) {
        Map<FishRarity, RarityPool> pools = new LinkedHashMap<>();
        for (FishRarity rarity : TideData.RARITIES.orderedRarities()) {
            double chance = pools.isEmpty() ? 1 : rarity.definition().orElseThrow().evaluate(context.luck(), id -> playerAttribute(context, id));
            chance = Double.isFinite(chance) ? Mth.clamp(chance, 0, 1) : 0;
            pools.put(rarity, new RarityPool(rarity, chance, new ArrayList<>()));
        }

        for (FishData fish : TideData.FISH.get().data.values()) {
            FishRarity rarity = fish.profile().rarity();
            RarityPool pool = pools.get(rarity);
            if (pool == null) {
                rarity.definition();
                continue;
            }
            if (!fish.shouldKeep(context)) continue;
            double weight = fish.weight(context);
            if (Double.isFinite(weight) && weight > 0) pool.fish().add(new WeightedEntry<>(fish, weight));
        }
        return List.copyOf(pools.values());
    }

    private static List<FishProbability> fishShares(List<WeightedEntry<FishData>> fish) {
        double totalWeight = fish.stream().mapToDouble(WeightedEntry::weight).sum();
        return fish.stream().map(weighted -> new FishProbability(weighted.entry(), weighted.weight() / totalWeight))
                .sorted((first, second) -> Double.compare(second.chance(), first.chance()))
                .toList();
    }

    /// Keep the highest successful sequential roll, starting with the default tier.
    private static int rollRarity(RandomSource random, IntToDoubleFunction chance) {
        int tierCount = TideData.RARITIES.orderedRarities().size();
        int selectedTier = 0;
        for (int rarityIndex = 1; rarityIndex < tierCount; rarityIndex++) {
            if (random.nextDouble() < chance.applyAsDouble(rarityIndex)) selectedTier = rarityIndex;
        }
        return selectedTier;
    }

    public static <T> Optional<T> selectSpawn(RandomSource random, Function<FishRarity, T> selectFish) {
        if (TideData.RARITIES.orderedRarities().isEmpty()) return Optional.empty();
        return findSpawnRarity(rollRarity(random, TideData.RARITIES::spawnChance), selectFish);
    }

    /// Search down from the rolled tier, then upward only if every lower tier is empty.
    private static <T> Optional<T> findSpawnRarity(int desired, Function<FishRarity, T> lookup) {
        var rarities = TideData.RARITIES.orderedRarities();
        for (int rarityIndex = desired; rarityIndex >= 0; rarityIndex--) {
            T selection = lookup.apply(rarities.get(rarityIndex));
            if (selection != null) return Optional.of(selection);
        }
        for (int rarityIndex = desired + 1; rarityIndex < rarities.size(); rarityIndex++) {
            T selection = lookup.apply(rarities.get(rarityIndex));
            if (selection != null) return Optional.of(selection);
        }
        return Optional.empty();
    }

    /// Search only lower fishing tiers before using the fallback loot table.
    private static int availableRarity(List<RarityPool> pools, int selected) {
        for (int i = selected; i >= 0; i--) { if (!pools.get(i).fish().isEmpty()) return i; }
        return -1;
    }

    private static FishDistribution probabilities(List<RarityPool> pools) {
        double[] distribution = new double[pools.size()];
        double remaining = 1;
        double unassigned = pools.isEmpty() ? 1 : 0;
        for (int index = pools.size() - 1; index >= 0; index--) {
            RarityPool pool = pools.get(index);
            double chance = pool.chance();
            unassigned += chance * remaining;
            remaining *= 1 - chance;
            if (!pool.fish().isEmpty()) {
                distribution[index] = unassigned;
                unassigned = 0;
            }
        }
        List<RarityProbability> probabilities = new ArrayList<>();
        for (int i = 0; i < pools.size(); i++) {
            RarityPool pool = pools.get(i);
            probabilities.add(new RarityProbability(pool.rarity(), distribution[i], fishShares(pool.fish())));
        }
        return new FishDistribution(probabilities, unassigned);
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

    @Override
    public MutableComponent getTestKey() {
        return Component.translatable("commands.fishing.entries.fish_selector");
    }

    private record RarityPool(FishRarity rarity, double chance, List<WeightedEntry<FishData>> fish) {}

    public record FishProbability(FishData fish, double chance) {}

    public record RarityProbability(FishRarity rarity, double chance, List<FishProbability> fish) {}

    public record FishDistribution(List<RarityProbability> rarities, double fallbackChance) {}
}
