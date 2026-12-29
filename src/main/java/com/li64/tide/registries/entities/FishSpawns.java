package com.li64.tide.registries.entities;

import com.li64.tide.Tide;
import com.li64.tide.util.TideUtils;
import net.minecraft.util.Mth;
import java.util.HashSet;
import com.li64.tide.compat.seasons.SeasonsCompat;
import com.li64.tide.data.TideData;
import com.li64.tide.data.fishing.FishData;
import com.li64.tide.data.fishing.FishingContext;
import com.li64.tide.data.fishing.conditions.FishingCondition;
import com.li64.tide.data.fishing.conditions.types.DimensionsCondition;
import com.li64.tide.data.fishing.mediums.FishingMedium;
import com.li64.tide.data.fishing.selector.FishSelector;
import com.li64.tide.data.journal.FishRarity;
import com.li64.tide.registries.entities.fish.TideFishEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class FishSpawns {
    private static final int MIN_FISH_POOL_WEIGHT = 10;
    private static final Map<MobCategory, Set<EntityType<?>>> WARNED_ENTRIES = new EnumMap<>(MobCategory.class);
    private static final Map<EntityType<?>, SpawnerData> CACHED_SCHOOL_SIZES = new HashMap<>();
    private static Map<EntityType<?>, SpawnCandidate> managedFish = Map.of();
    private static Map<MobCategory, List<SpawnCandidate>> fishByCategory = Map.of();

    private FishSpawns() {}

    /// Separate only a direct dimension check so nested conditions retain their meaning.
    private record SpawnCandidate(FishData data, SpawnerData entry, @Nullable FishingMedium medium, boolean overridePlacement, @Nullable DimensionsCondition dimension, List<FishingCondition> conditions) {
        static SpawnCandidate create(FishData data, SpawnerData entry, @Nullable FishingMedium medium, boolean overridePlacement) {
            var conditions = data.conditions();
            for (int conditionIndex = 0; conditionIndex < conditions.size(); conditionIndex++) {
                if (conditions.get(conditionIndex).getClass() != DimensionsCondition.class) continue;
                var remaining = new ArrayList<>(conditions);
                var dimension = (DimensionsCondition) remaining.remove(conditionIndex);
                return new SpawnCandidate(data, entry, medium, overridePlacement, dimension, List.copyOf(remaining));
            }
            return new SpawnCandidate(data, entry, medium, overridePlacement, null, conditions);
        }

        double spawnWeight(FishingContext context, FishingMedium spawnMedium) {
            if (medium != null && medium != spawnMedium) return 0;
            if (dimension != null && !dimension.getDimensions().contains(context.dimension())) return 0;
            if (!SpawnConditions.matchesConditions(conditions, context)) return 0;
            return SpawnConditions.spawnWeight(data, context);
        }
    }

    /// Rebuild managed species and inherited fishing rules after fish data changes.
    public static void rebuild() {
        Map<EntityType<?>, SpawnCandidate> entries = new HashMap<>();
        TideSpawnConfigs.onRegisterSpawnConfigs(config -> FishData.get(config.entityType()).ifPresent(data -> {
            if (!data.isOriginal()) return;
            var spawn = new SpawnerData(config.entityType(), MIN_FISH_POOL_WEIGHT, config.minGroup(), config.maxGroup());
            entries.put(spawn.type, SpawnCandidate.create(data, spawn, config.medium(), false));
        }));
        Map<EntityType<?>, ResourceLocation> sourceFiles = new HashMap<>();
        var definitions = TideData.FISH.get();
        for (ResourceLocation file : definitions.getKeys().stream().sorted().toList()) {
            FishData data = definitions.getEntry(file);
            ResourceLocation item = BuiltInRegistries.ITEM.getKey(data.fish().value());
            if (item.getNamespace().equals(Tide.MOD_ID)) continue;
            ResourceLocation id = data.display().map(display -> display.entityKey().location()).orElse(item);
            if (id.getNamespace().equals(Tide.MOD_ID)) continue;
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            if (type == null || type.getCategory() == MobCategory.MISC || !type.canSummon()) continue;
            boolean vanilla = isVanillaFish(type);
            if (!vanilla && (id.getNamespace().equals("minecraft") || !data.applyTideSpawnConditions())) continue;
            FishData rules = data.isOriginal() ? data : FishData.get(data.fish().value()).orElse(null);
            if (rules == null || !rules.isOriginal()) continue;
            ResourceLocation previous = sourceFiles.putIfAbsent(type, file);
            if (previous != null) {
                Tide.LOG.warn("Duplicate spawn definitions for '{}'. Using '{}', skipping '{}'", id, previous, file);
                continue;
            }
            var spawn = new SpawnerData(type, MIN_FISH_POOL_WEIGHT, 1, 1);
            boolean overridePlacement = vanilla || data.ignoreForeignSpawnRestrictions();
            entries.put(type, SpawnCandidate.create(rules, spawn, null, overridePlacement));
        }
        entries.values().stream().map(SpawnCandidate::data).distinct().forEach(SpawnConditions::warnUnsupported);
        Map<MobCategory, List<SpawnCandidate>> groups = new EnumMap<>(MobCategory.class);
        entries.forEach((type, entry) -> groups.computeIfAbsent(type.getCategory(), key -> new ArrayList<>()).add(entry));
        managedFish = Map.copyOf(entries);
        fishByCategory = Map.copyOf(groups);
        CACHED_SCHOOL_SIZES.clear();
        WARNED_ENTRIES.clear();
    }

    private static boolean isVanillaFish(EntityType<?> type) {
        return type == EntityType.COD || type == EntityType.SALMON || type == EntityType.PUFFERFISH || type == EntityType.TROPICAL_FISH;
    }

    /// Foreign fish keep their original fluid restrictions unless placement is explicitly overridden.
    public static boolean usesTidePlacement(EntityType<?> type) {
        SpawnCandidate candidate = managedFish.get(type);
        return candidate != null && (candidate.medium != null || candidate.overridePlacement);
    }

    /// Only opted-in foreign fish may bypass their registered placement type.
    public static boolean overridesForeignPlacement(EntityType<?> type) {
        SpawnCandidate candidate = managedFish.get(type);
        return candidate != null && candidate.overridePlacement && !isVanillaFish(type);
    }

    /// Use each foreign species' own placement flag even when its fishing rules come from a parent.
    @Nullable
    public static <T extends Mob> Boolean checkPlacement(EntityType<T> type, ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        SpawnCandidate candidate = managedFish.get(type);
        if (candidate == null || !candidate.overridePlacement) return null;
        if (isVanillaFish(type)) return TideFishEntity.checkWaterFishSpawnRules(type, level, MobSpawnType.NATURAL, pos, random);

        FishingMedium medium = findMedium(level.getLevel(), pos);
        if (medium == null) return false;
        if (medium == FishingMedium.WATER) return TideFishEntity.checkWaterFishSpawnRules(type, level, MobSpawnType.NATURAL, pos, random);
        if (medium == FishingMedium.LAVA) return TideFishEntity.checkLavaFishSpawnRules(type, level, MobSpawnType.NATURAL, pos, random);
        if (medium == FishingMedium.VOID) return TideFishEntity.checkVoidFishSpawnRules(type, level, MobSpawnType.NATURAL, pos, random);
        return medium.isAt(pos.below(), level.getLevel()) && medium.isAt(pos.above(), level.getLevel());
    }

    /// Preserve the selected school's local range or use a registered range outside its original biomes.
    private static SpawnerData resolveSchool(ServerLevel level, SpawnCandidate candidate, List<SpawnerData> entries) {
        if (candidate.medium != null) return candidate.entry;
        for (var spawn : entries) {
            if (spawn.type == candidate.entry.type) return spawn;
        }
        return CACHED_SCHOOL_SIZES.computeIfAbsent(candidate.entry.type, type -> {
            for (var biome : level.registryAccess().registryOrThrow(Registries.BIOME)) {
                for (var spawn : biome.getMobSettings().getMobs(type.getCategory()).unwrap()) {
                    if (spawn.type == type) return spawn;
                }
            }
            return candidate.entry;
        });
    }

    /// Give all managed species one shared chance against the remaining entries in this category.
    public static Optional<SpawnerData> select(WeightedRandomList<SpawnerData> entries, RandomSource random,
                                               ServerLevel level, MobCategory category, BlockPos pos) {
        var candidates = fishByCategory.get(category);
        if (candidates == null) return entries.getRandom(random);

        FishingMedium medium = findMedium(level, pos);
        var localEntries = entries.unwrap();
        long competingWeight = 0;
        for (var spawn : localEntries) {
            if (managedFish.containsKey(spawn.type)) continue;
            int entryWeight = spawn.getWeight().asInt();
            competingWeight += entryWeight;
            if (medium != null && WARNED_ENTRIES.computeIfAbsent(category, ignored -> new HashSet<>()).add(spawn.type)) {
                Tide.LOG.warn("Spawn entry '{}' (weight {}) competes with 'tide:fish_pool' (minimum weight {}) in category '{}'", BuiltInRegistries.ENTITY_TYPE.getKey(spawn.type), entryWeight, MIN_FISH_POOL_WEIGHT, category.getName());
            }
        }

        // Match the competition so the pool gets at least half of eligible selections.
        long poolWeight = medium == null ? 0 : Math.max(MIN_FISH_POOL_WEIGHT, competingWeight);
        long totalWeight = competingWeight + poolWeight;
        if (totalWeight == 0) return Optional.empty();
        double roll = random.nextDouble() * totalWeight;
        for (var spawn : localEntries) {
            if (managedFish.containsKey(spawn.type)) continue;
            roll -= spawn.getWeight().asInt();
            if (roll < 0) return Optional.of(spawn);
        }
        if (medium == null) return Optional.empty();

        var context = createContext(level, pos, medium);
        return FishSelector.selectSpawn(random, rarity -> selectSpecies(candidates, rarity, medium, context, random)).map(candidate -> resolveSchool(level, candidate, localEntries));
    }

    /// Sample a tier in one pass by replacing the current choice with probability weight / running total.
    @Nullable
    private static SpawnCandidate selectSpecies(List<SpawnCandidate> candidates, FishRarity rarity, FishingMedium medium,
                                           FishingContext context, RandomSource random) {
        SpawnCandidate selected = null;
        double totalWeight = 0;
        for (SpawnCandidate candidate : candidates) {
            if (!candidate.data.profile().rarity().equals(rarity)) continue;
            double weight = candidate.spawnWeight(context, medium);
            if (weight == 0) continue;
            totalWeight += weight;
            if (selected == null || random.nextDouble() * totalWeight < weight) selected = candidate;
        }
        return selected;
    }

    /// Recheck the selected species at each school position without rerolling or comparing biome entry identities.
    @Nullable
    public static Boolean canSpawnSchoolMember(ServerLevel level, SpawnerData spawn, BlockPos pos) {
        SpawnCandidate candidate = managedFish.get(spawn.type);
        if (candidate == null) return null;
        FishingMedium medium = findMedium(level, pos);
        return medium != null && candidate.spawnWeight(createContext(level, pos, medium), medium) > 0;
    }

    @Nullable
    private static FishingMedium findMedium(ServerLevel level, BlockPos pos) {
        if (level.getFluidState(pos).isEmpty()) {
            return FishingMedium.VOID.isAt(pos, level) && level.getBlockState(pos).isAir() ? FishingMedium.VOID : null;
        }
        for (FishingMedium medium : FishingMedium.MEDIUMS) {
            if (medium != FishingMedium.VOID && medium.isAt(pos, level)) return medium;
        }
        return null;
    }

    private static FishingContext createContext(ServerLevel level, BlockPos pos, FishingMedium spawnMedium) {
        var spawnBiome = level.getBiome(pos);
        float temperature = Mth.clamp(TideUtils.getTemperatureAt(pos, level), -1.0f, 1.0f);
        return new FishingContext(level, null, null, level.getRandom(), pos.getCenter(), pos, 0, spawnMedium.id().getPath(), spawnBiome, spawnBiome, level.dimension(), temperature, level.getMoonPhase(), SeasonsCompat.getSeason(level));
    }
}
