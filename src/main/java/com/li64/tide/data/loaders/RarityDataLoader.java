package com.li64.tide.data.loaders;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.li64.tide.Tide;
import com.li64.tide.data.SendableDataMap;
import com.li64.tide.data.fishing.rarity.RarityFormula;
import com.li64.tide.data.journal.FishRarity;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import com.google.gson.JsonPrimitive;

import java.io.Reader;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class RarityDataLoader extends LayeredDataLoader<RarityFormula> {
    private List<FishRarity> orderedRarities = List.of();
    private final Set<ResourceLocation> unknownRarities = ConcurrentHashMap.newKeySet();

    public RarityDataLoader(String directory) {
        super(directory);
    }

    @Override
    protected Codec<RarityFormula> getEntryCodec() {
        return RarityFormula.CODEC;
    }

    @Override
    protected void parseOrLog(ResourceLocation key, Reader reader, Consumer<RarityFormula> onSuccess) {
        JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
        if (!isWholeNumber(json, "priority") || !isWholeNumber(json, "stars")) {
            Tide.LOG.error("Invalid rarity '{}': priority and stars must be non-negative integers", key);
            return;
        }
        var result = getEntryCodec().parse(JsonOps.INSTANCE, json);
        result.error().ifPresent(error -> Tide.LOG.error("Invalid rarity '{}': {}", key, error.message()));
        result.result().ifPresent(definition -> {
            if (json.has("formula") && definition.formula().isEmpty()) {
                Tide.LOG.error("Invalid formula for rarity '{}'", key);
                return;
            }
            if (json.has("translation_key") && definition.translationKey().isEmpty()) {
                Tide.LOG.error("Invalid translation key for rarity '{}'", key);
                return;
            }
            onSuccess.accept(definition);
        });
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean isWholeNumber(JsonObject json, String field) {
        var value = json.get(field);
        if (!(value instanceof JsonPrimitive number) || !number.isNumber()) return false;

        double result = number.getAsDouble();
        return result >= 0 && result <= Integer.MAX_VALUE && result % 1 == 0;
    }

    @Override
    public void onDataUpdated() {
        Map<ResourceLocation, RarityFormula> validRarities = new LinkedHashMap<>();
        Set<Integer> priorities = new HashSet<>();

        Comparator<Map.Entry<ResourceLocation, RarityFormula>> byPriority = Comparator.comparingInt(entry -> entry.getValue().priority());
        var sortedEntries = data.data.entrySet().stream().sorted(byPriority.thenComparing(Map.Entry::getKey)).toList();

        for (var entry : sortedEntries) {
            RarityFormula definition = entry.getValue();
            if (priorities.contains(definition.priority())) {
                Tide.LOG.error("Skipping rarity '{}': duplicate priority {}", entry.getKey(), definition.priority());
                continue;
            }
            if (!validRarities.isEmpty() && definition.formula().isEmpty()) {
                Tide.LOG.error("Skipping rarity '{}': only the lowest priority rarity may omit its formula", entry.getKey());
                continue;
            }
            priorities.add(definition.priority());
            validRarities.put(entry.getKey(), definition);
        }
        this.data = new SendableDataMap<>(validRarities, getEntryCodec());
        this.orderedRarities = validRarities.keySet().stream().map(FishRarity::new).toList();
        this.unknownRarities.clear();
        if (orderedRarities.isEmpty()) Tide.LOG.error("No valid fishing rarities loaded; fish selection is unavailable");
    }

    public List<FishRarity> orderedRarities() {
        return orderedRarities;
    }

    public Optional<RarityFormula> getDefinition(ResourceLocation key) {
        var definition = data.getEntryOptional(key);
        if (definition.isEmpty() && unknownRarities.add(key)) Tide.LOG.error("Fish references unknown rarity '{}'; it cannot be selected", key);
        return definition;
    }
}
