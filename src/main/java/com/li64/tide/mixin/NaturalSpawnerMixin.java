package com.li64.tide.mixin;

import com.li64.tide.data.TideTags;
import com.li64.tide.registries.entities.FishSpawns;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
//? if >=1.21 {
import net.minecraft.world.entity.SpawnPlacementTypes;
//?}
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.util.RandomSource;
import java.util.Optional;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NaturalSpawner.class)
public class NaturalSpawnerMixin {
    /// Validate managed school members against the new position without repeating selection.
    @Inject(method = "canSpawnMobAt", at = @At("HEAD"), cancellable = true)
    private static void tide$checkSchool(ServerLevel level, StructureManager structures, ChunkGenerator generator, MobCategory category, SpawnerData spawn, BlockPos pos, CallbackInfoReturnable<Boolean> callback) {
        Boolean allowed = FishSpawns.canSpawnSchoolMember(level, spawn, pos);
        if (allowed != null) callback.setReturnValue(allowed);
    }

    /// Tide checks the medium and depth in checkSpawnRules. Minecraft then checks the hitbox.
    //? if >=1.21 {
    @Redirect(method = "isValidSpawnPostitionForType", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/SpawnPlacements;isSpawnPositionOk(" +
            "Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/LevelReader;" +
            "Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean tide$checkPosition(EntityType<?> type, LevelReader level, BlockPos pos) {
        if (FishSpawns.overridesForeignPlacement(type)) return level.getWorldBorder().isWithinBounds(pos);
        if (SpawnPlacements.isSpawnPositionOk(type, level, pos)) return true;
        var placement = SpawnPlacements.getPlacementType(type);
        boolean water = placement == SpawnPlacementTypes.IN_WATER;
        boolean lava = placement == SpawnPlacementTypes.IN_LAVA;
    //?} else {
    /*@Redirect(method = "isValidSpawnPostitionForType", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/NaturalSpawner;isSpawnPositionOk(" +
            "Lnet/minecraft/world/entity/SpawnPlacements$Type;Lnet/minecraft/world/level/LevelReader;" +
            "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/EntityType;)Z"))
    private static boolean tide$checkPosition(SpawnPlacements.Type placement, LevelReader level,
                                              BlockPos pos, EntityType<?> type) {
        if (FishSpawns.overridesForeignPlacement(type)) return level.getWorldBorder().isWithinBounds(pos);
        if (NaturalSpawner.isSpawnPositionOk(placement, level, pos, type)) return true;
        boolean water = placement == SpawnPlacements.Type.IN_WATER;
        boolean lava = placement == SpawnPlacements.Type.IN_LAVA;
    *///?}
        if (!water && !lava) return false;
        if (!FishSpawns.usesTidePlacement(type) || !level.getWorldBorder().isWithinBounds(pos)) return false;

        var fluid = level.getFluidState(pos);
        if (lava) return !fluid.is(FluidTags.LAVA) && fluid.is(TideTags.Fluids.LAVA_FISHING);
        BlockPos above = pos.above();
        return !fluid.is(FluidTags.WATER) && fluid.is(TideTags.Fluids.WATER_FISHING)
                && !level.getBlockState(above).isRedstoneConductor(level, above);
    }

    /// Roll the shared fish pool only when Minecraft selects a new school.
    @Redirect(method = "getRandomSpawnMobAt", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/random/WeightedRandomList;getRandom(Lnet/minecraft/util/RandomSource;)Ljava/util/Optional;"))
    private static Optional<SpawnerData> tide$rollFish(WeightedRandomList<SpawnerData> entries, RandomSource random, ServerLevel level, StructureManager structures, ChunkGenerator generator, MobCategory category, RandomSource source, BlockPos pos) {
        return FishSpawns.select(entries, random, level, category, pos);
    }
}
