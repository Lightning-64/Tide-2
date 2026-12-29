package com.li64.tide.registries.entities.fish;

import com.li64.tide.data.fishing.mediums.FishingMedium;
import com.li64.tide.data.fishing.mediums.VoidMedium;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@SuppressWarnings("unused")
public class TideFishEntity extends AbstractSchoolingFish {
    private final Item bucketItem;

    public TideFishEntity(EntityType<? extends AbstractSchoolingFish> entityType, Level level) {
        super(entityType, level);
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(entityType);
        this.bucketItem = BuiltInRegistries.ITEM.getOptional(key.withSuffix("_bucket")).orElseThrow();
    }

    @Override
    protected @NotNull SoundEvent getFlopSound() {
        return SoundEvents.COD_FLOP;
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(@NotNull DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    @Override
    public @NotNull ItemStack getBucketItemStack() {
        return bucketItem.getDefaultInstance();
    }

    @Override
    public @NotNull AbstractSchoolingFish startFollowing(AbstractSchoolingFish leader) {
        if (leader.getType() == this.getType()) return super.startFollowing(leader);
        return this;
    }

    @SuppressWarnings("deprecation")
    public static <T extends Mob> boolean checkWaterFishSpawnRules(EntityType<T> entityType, ServerLevelAccessor level,
                                                                   MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.NATURAL && !level.getFluidState(pos).is(Fluids.WATER) && !level.getFluidState(pos).is(Fluids.FLOWING_WATER)) {
            return hasFluidDepth(level, pos, FishingMedium.WATER);
        }
        return level.getFluidState(pos.below()).is(FluidTags.WATER) && level.getBlockState(pos.above()).is(Blocks.WATER);
    }

    @SuppressWarnings("deprecation")
    public static <T extends Mob> boolean checkLavaFishSpawnRules(EntityType<T> entityType, ServerLevelAccessor level,
                                                                   MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.NATURAL && !level.getFluidState(pos).is(Fluids.LAVA) && !level.getFluidState(pos).is(Fluids.FLOWING_LAVA)) {
            return hasFluidDepth(level, pos, FishingMedium.LAVA);
        }
        return level.getFluidState(pos.below()).is(FluidTags.LAVA) && level.getBlockState(pos.above()).is(Blocks.LAVA);
    }

    private static boolean hasFluidDepth(ServerLevelAccessor level, BlockPos pos, FishingMedium medium) {
        var world = level.getLevel();
        BlockPos above = pos.above();
        return medium.isAt(pos, world) && medium.isAt(pos.below(), world) && medium.isAt(above, world) && level.getBlockState(above).getCollisionShape(level, above).isEmpty();
    }

    public static <T extends Mob> boolean checkVoidFishSpawnRules(EntityType<T> entityType, ServerLevelAccessor level,
                                                                   MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos).isAir() && VoidMedium.VOID.isAt(pos, level.getLevel());
    }
}
