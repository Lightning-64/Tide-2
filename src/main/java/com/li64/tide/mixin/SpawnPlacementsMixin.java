package com.li64.tide.mixin;

import com.li64.tide.registries.entities.FishSpawns;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpawnPlacements.class)
public class SpawnPlacementsMixin {
    /// Apply Tide placement rules to vanilla fish and opted-in foreign fish during natural spawning.
    @Inject(method = "checkSpawnRules", at = @At("HEAD"), cancellable = true)
    private static <T extends Mob> void tide$checkPlacement(EntityType<T> type, ServerLevelAccessor level, MobSpawnType reason,
                                                        BlockPos pos, RandomSource random, CallbackInfoReturnable<Boolean> callback) {
        if (reason != MobSpawnType.NATURAL) return;
        Boolean allowed = FishSpawns.checkPlacement(type, level, pos, random);
        if (allowed != null) callback.setReturnValue(allowed);
    }
}
