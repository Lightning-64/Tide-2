package com.li64.tide.data.fishing.selector;

import com.li64.tide.data.fishing.CatchResult;
import com.li64.tide.data.fishing.FishingContext;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public final class FishingRandomSelector {
    public static <T extends FishingEntry> CatchResult select(List<T> entries, FishingContext context) {
        return select(entries, context, null, entry -> false);
    }

    public static <T extends FishingEntry> CatchResult select(List<T> entries, FishingContext context, Map<FishingEntry, Double> testResults, Predicate<FishingEntry> entryTest) {
        if (entries.isEmpty()) return CatchResult.empty();

        List<WeightedEntry<T>> weightedValues = entries.stream()
                .filter(entry -> entry.shouldKeep(context))
                .map(entry -> new WeightedEntry<>(entry, entry.weight(context)))
                .filter(weighted -> weighted.weight() > 0)
                .toList();

        if (weightedValues.isEmpty()) return CatchResult.empty();
        if (testResults != null) weightedValues.forEach(weighted -> {
            if (entryTest.test(weighted.entry())) testResults.put(weighted.entry(), weighted.weight());
        });

        return selectWeighted(weightedValues, context, testResults, entryTest);
    }

    static <T extends FishingEntry> CatchResult selectWeighted(List<WeightedEntry<T>> weightedValues, FishingContext context, Map<FishingEntry, Double> testResults, Predicate<FishingEntry> entryTest) {
        double randomValue = context.rng().nextDouble() * weightedValues.stream().mapToDouble(WeightedEntry::weight).sum();
        double cumulativeWeight = 0;

        for (WeightedEntry<T> weighted : weightedValues) {
            cumulativeWeight += weighted.weight();
            if (randomValue <= cumulativeWeight) return weighted.entry().getResult(context, testResults, entryTest);
        }
        return CatchResult.empty();
    }

    record WeightedEntry<T extends FishingEntry>(T entry, double weight) {}
}
