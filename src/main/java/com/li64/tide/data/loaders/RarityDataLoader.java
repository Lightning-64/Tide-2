package com.li64.tide.data.loaders;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.li64.tide.Tide;
import com.li64.tide.data.SendableDataMap;
import com.li64.tide.data.fishing.rarity.RarityDefinition;
import com.li64.tide.data.journal.FishRarity;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;

import java.io.Reader;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class RarityDataLoader extends LayeredDataLoader<RarityDefinition> {
    private double[] spawnChances = new double[0];
    private List<FishRarity> orderedRarities = List.of();
    private final Set<ResourceLocation> unknownRarities = ConcurrentHashMap.newKeySet();

    public RarityDataLoader(String directory) { super(directory); }

    @Override
    protected Codec<RarityDefinition> getEntryCodec() { return RarityDefinition.CODEC; }

    @Override
    protected void parseOrLog(ResourceLocation key, Reader reader, Consumer<RarityDefinition> onSuccess) {
        JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
        if (!isWholeNumber(json, "priority", key) || !isWholeNumber(json, "stars", key)) return;
        if (json.has("spawn_chance")) {
            var chance = json.get("spawn_chance");
            if (!(chance instanceof JsonPrimitive number) || !number.isNumber() || !(number.getAsDouble() >= 0 && number.getAsDouble() <= 1)) {
                logInvalidData("Invalid spawn_chance for rarity '{}', expected a number from 0 to 1", key);
                return;
            }
        }
        var result = getEntryCodec().parse(JsonOps.INSTANCE, json);
        result.error().ifPresent(error -> logInvalidData("Invalid rarity '{}': {}", key, error.message()));
        result.result().ifPresent(definition -> {
            if (json.has("formula") && definition.formula().isEmpty()) {
                logInvalidData("Invalid formula for rarity '{}'", key);
                return;
            }
            if (json.has("translation_key") && definition.translationKey().isEmpty()) {
                logInvalidData("Invalid translation key for rarity '{}'", key);
                return;
            }
            onSuccess.accept(definition);
        });
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean isWholeNumber(JsonObject json, String field, ResourceLocation key) {
        var value = json.get(field);
        if (value instanceof JsonPrimitive number && number.isNumber()) {
            double fieldValue = number.getAsDouble();
            if (fieldValue >= 0 && fieldValue <= Integer.MAX_VALUE && fieldValue % 1 == 0) return true;
        }
        logInvalidData("Invalid rarity '{}': {} must be a non-negative integer", key, field);
        return false;
    }

    /// Refresh ordered tiers and spawn chances after reload or network synchronization.
    @Override
    public void onDataUpdated() {
        Map<ResourceLocation, RarityDefinition> validRarities = new LinkedHashMap<>();
        Set<Integer> priorities = new HashSet<>();

        Comparator<Map.Entry<ResourceLocation, RarityDefinition>> byPriority = Comparator.comparingInt(entry -> entry.getValue().priority());
        var sortedEntries = data.data.entrySet().stream().sorted(byPriority.thenComparing(Map.Entry::getKey)).toList();

        for (var entry : sortedEntries) {
            RarityDefinition definition = entry.getValue();
            if (priorities.contains(definition.priority())) {
                logInvalidData("Skipping rarity '{}': duplicate priority {}", entry.getKey(), definition.priority());
                continue;
            }
            if (!validRarities.isEmpty() && definition.formula().isEmpty()) {
                logInvalidData("Skipping rarity '{}': only the lowest priority rarity may omit its formula", entry.getKey());
                continue;
            }
            priorities.add(definition.priority());
            validRarities.put(entry.getKey(), definition);
        }
        this.data = new SendableDataMap<>(validRarities, getEntryCodec());
        this.orderedRarities = validRarities.keySet().stream().map(FishRarity::new).toList();
        this.spawnChances = validRarities.values().stream().mapToDouble(RarityDefinition::spawnChance).toArray();
        this.unknownRarities.clear();
        if (orderedRarities.isEmpty()) Tide.LOG.error("No valid fishing rarities loaded; fish selection is unavailable");
    }

    public List<FishRarity> orderedRarities() { return orderedRarities; }
    public double spawnChance(int rarityIndex) { return spawnChances[rarityIndex]; }

    private static void logInvalidData(String message, Object... arguments) {
        if (Tide.SERVER_CONFIG.general.logDataErrors) Tide.LOG.error(message, arguments);
    }

    public Optional<RarityDefinition> getDefinition(ResourceLocation key) {
        var definition = data.getEntryOptional(key);
        if (definition.isEmpty() && unknownRarities.add(key)) logInvalidData("Fish references unknown rarity '{}'; it cannot be selected", key);
        return definition;
    }
}
