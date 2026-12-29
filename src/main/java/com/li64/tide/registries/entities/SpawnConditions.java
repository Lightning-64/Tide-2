package com.li64.tide.registries.entities;

import com.li64.tide.Tide;
import com.li64.tide.data.fishing.FishData;
import com.li64.tide.data.fishing.FishingContext;
import com.li64.tide.data.fishing.chunks.ChunkType;
import com.li64.tide.data.fishing.conditions.FishingCondition;
import com.li64.tide.data.fishing.conditions.types.*;
import com.li64.tide.data.fishing.modifiers.types.ConditionalModifier;
import com.li64.tide.data.fishing.selector.FishingEntry;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class SpawnConditions {
    private static final Set<Class<? extends FishingCondition>> SUPPORTED_CONDITIONS = Set.of(
            AboveCondition.class,
            BelowCondition.class,
            BiomeWhitelistCondition.class,
            BlockNearbyCondition.class,
            ChunkTypeCondition.class,
            DepthRangeCondition.class,
            DimensionsCondition.class,
            EitherCondition.class,
            FishingMediumCondition.class,
            FreshwaterCondition.class,
            MoonPhaseCondition.class,
            NotCondition.class,
            SaltwaterCondition.class,
            SeasonsCondition.class,
            StructuresCondition.class,
            TimeOfDayCondition.class,
            WeatherCondition.class
    );

    private SpawnConditions() {}

    /// Report unsupported conditions once per fish during reload, including nested modifiers.
    static void warnUnsupported(FishData data) {
        Set<String> unsupported = new HashSet<>();
        for (var condition : data.conditions()) collectUnsupported(condition, unsupported);
        for (var modifier : data.modifiers()) {
            if (modifier instanceof ConditionalModifier conditional) collectUnsupported(conditional.getCondition(), unsupported);
        }
        if (!unsupported.isEmpty()) {
            Tide.LOG.warn("Unsupported natural spawn conditions for '{}': {}", BuiltInRegistries.ITEM.getKey(data.fish().value()), unsupported);
        }
    }

    private static void collectUnsupported(FishingCondition condition, Set<String> unsupported) {
        if (!SUPPORTED_CONDITIONS.contains(condition.getClass())) {
            unsupported.add(condition.getClass().getSimpleName());
            return;
        }

        if (condition instanceof NotCondition negated) {
            collectUnsupported(negated.getConditionA(), unsupported);
            return;
        }

        if (condition instanceof EitherCondition either) {
            collectUnsupported(either.getConditionA(), unsupported);
            collectUnsupported(either.getConditionB(), unsupported);
            return;
        }

        if (condition instanceof ChunkTypeCondition chunks) {
            for (String id : chunks.getChunkTypesIds()) {
                if (ChunkType.get(id) == null) unsupported.add("chunk type " + id);
            }
        }
    }

    /// Apply conditional multipliers only when the spawn context confirms their condition.
    static double spawnWeight(FishData data, FishingContext context) {
        double weight = FishingEntry.modifyWeight(data.weight(), data.quality(), context);
        for (var modifier : data.modifiers()) {
            if (weight <= 0) return 0;
            if (modifier instanceof ConditionalModifier conditional) {
                if (evaluateCondition(conditional.getCondition(), context) == ConditionResult.TRUE) weight *= conditional.getMultiplier();
            } else {
                weight = modifier.apply(weight, context);
            }
        }
        return Double.isFinite(weight) && weight > 0 ? weight : 0;
    }

    /// Keep unsupported player conditions distinct from false when evaluating negation.
    private enum ConditionResult { TRUE, FALSE, UNSUPPORTED }

    static boolean matchesConditions(List<FishingCondition> conditions, FishingContext context) {
        for (FishingCondition condition : conditions) {
            if (evaluateCondition(condition, context) != ConditionResult.TRUE) return false;
        }
        return true;
    }

    private static ConditionResult evaluateCondition(FishingCondition condition, FishingContext context) {
        if (!SUPPORTED_CONDITIONS.contains(condition.getClass())) return ConditionResult.UNSUPPORTED;
        if (condition instanceof NotCondition negated) {
            return switch (evaluateCondition(negated.getConditionA(), context)) {
                case TRUE -> ConditionResult.FALSE;
                case FALSE -> ConditionResult.TRUE;
                case UNSUPPORTED -> ConditionResult.UNSUPPORTED;
            };
        }
        if (condition instanceof EitherCondition either) {
            ConditionResult firstResult = evaluateCondition(either.getConditionA(), context);
            if (firstResult == ConditionResult.TRUE) return ConditionResult.TRUE;
            ConditionResult secondResult = evaluateCondition(either.getConditionB(), context);
            if (secondResult == ConditionResult.TRUE) return ConditionResult.TRUE;
            if (firstResult == ConditionResult.UNSUPPORTED) return ConditionResult.UNSUPPORTED;
            return secondResult;
        }
        if (condition instanceof ChunkTypeCondition chunks) {
            for (String id : chunks.getChunkTypesIds()) {
                ChunkType type = ChunkType.get(id);
                if (type == null) return ConditionResult.UNSUPPORTED;
                if (!type.matches(context)) return ConditionResult.FALSE;
            }
            return ConditionResult.TRUE;
        }
        return condition.test(context) ? ConditionResult.TRUE : ConditionResult.FALSE;
    }
}
