package com.li64.tide.registries.entities;

import com.li64.tide.Tide;
import com.li64.tide.data.fishing.mediums.FishingMedium;
import com.li64.tide.registries.entities.fish.TideFishEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.*;

import java.util.function.Consumer;

//? if >=1.21 {
import static net.minecraft.world.entity.SpawnPlacementTypes.IN_LAVA;
import static net.minecraft.world.entity.SpawnPlacementTypes.IN_WATER;
import static net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS;
//?} else {
/*import static net.minecraft.world.entity.SpawnPlacements.Type.IN_LAVA;
import static net.minecraft.world.entity.SpawnPlacements.Type.IN_WATER;
import static net.minecraft.world.entity.SpawnPlacements.Type.NO_RESTRICTIONS;
*///?}

public final class TideSpawnConfigs {
    private TideSpawnConfigs() {}

    /// Register the physical placement and school size of each native species.
    public static void onRegisterSpawnConfigs(Consumer<SpawnConfig> registry) {
        registry.accept(waterSpawnConfig("rainbow_trout", 3, 5));
        registry.accept(waterSpawnConfig("brook_trout", 3, 5));
        registry.accept(waterSpawnConfig("largemouth_bass", 3, 5));
        registry.accept(waterSpawnConfig("smallmouth_bass", 3, 5));
        registry.accept(waterSpawnConfig("white_crappie", 3, 5));
        registry.accept(waterSpawnConfig("black_crappie", 3, 5));
        registry.accept(waterSpawnConfig("yellow_perch", 3, 5));
        registry.accept(waterSpawnConfig("carp", 2, 3));
        registry.accept(waterSpawnConfig("pike", 1, 3));
        registry.accept(waterSpawnConfig("bluegill", 3, 5));
        registry.accept(waterSpawnConfig("guppy", 2, 3));
        registry.accept(waterSpawnConfig("catfish", 2, 3));
        registry.accept(waterSpawnConfig("walleye", 2, 3));
        registry.accept(waterSpawnConfig("arapaima", 1, 1));
        registry.accept(waterSpawnConfig("mirage_catfish", 1, 1));
        registry.accept(waterSpawnConfig("sand_tiger_shark", 1, 1));
        registry.accept(waterSpawnConfig("slimy_salmon", 1, 2));
        registry.accept(waterSpawnConfig("frostbite_flounder", 1, 1));
        registry.accept(waterSpawnConfig("blossom_bass", 1, 1));
        registry.accept(waterSpawnConfig("sturgeon", 1, 1));
        registry.accept(waterSpawnConfig("mooneye", 1, 1));
        registry.accept(waterSpawnConfig("bull_shark", 1, 1));

        registry.accept(waterSpawnConfig("ocean_perch", 3, 5));
        registry.accept(waterSpawnConfig("red_snapper", 3, 5));
        registry.accept(waterSpawnConfig("flounder", 2, 3));
        registry.accept(waterSpawnConfig("anchovy", 6, 6));
        registry.accept(waterSpawnConfig("tuna", 2, 4));
        registry.accept(waterSpawnConfig("mackerel", 3, 5));
        registry.accept(waterSpawnConfig("snook", 3, 5));
        registry.accept(waterSpawnConfig("angelfish", 3, 5));
        registry.accept(waterSpawnConfig("mahi_mahi", 1, 2));
        registry.accept(waterSpawnConfig("sailfish", 1, 2));
        registry.accept(waterSpawnConfig("swordfish", 1, 2));
        registry.accept(waterSpawnConfig("manta_ray", 1, 1));
        registry.accept(waterSpawnConfig("aquathorn", 3, 5));
        registry.accept(waterSpawnConfig("great_white_shark", 1, 1));

        registry.accept(waterSpawnConfig("cave_eel", 1, 1));
        registry.accept(waterSpawnConfig("cave_crawler", 2, 3));
        registry.accept(waterSpawnConfig("deep_grouper", 3, 5));
        registry.accept(waterSpawnConfig("shadow_snapper", 2, 4));
        registry.accept(waterSpawnConfig("glowfish", 3, 5));
        registry.accept(waterSpawnConfig("anglerfish", 1, 1));
        registry.accept(waterSpawnConfig("abyss_angler", 1, 1));
        registry.accept(waterSpawnConfig("iron_tetra", 3, 5));
        registry.accept(waterSpawnConfig("lapis_lanternfish", 3, 5));
        registry.accept(waterSpawnConfig("crystal_shrimp", 2, 3));
        registry.accept(waterSpawnConfig("luminescent_jellyfish", 3, 5));
        registry.accept(waterSpawnConfig("crystalline_carp", 3, 5));
        registry.accept(waterSpawnConfig("gilded_minnow", 3, 5));
        registry.accept(waterSpawnConfig("bedrock_tetra", 3, 5));
        registry.accept(waterSpawnConfig("dripstone_darter", 2, 3));

        registry.accept(lavaSpawnConfig("magma_mackerel", 3, 5));
        registry.accept(lavaSpawnConfig("ember_koi", 3, 5));
        registry.accept(lavaSpawnConfig("ash_perch", 3, 5));
        registry.accept(lavaSpawnConfig("obsidian_pike", 2, 4));
        registry.accept(lavaSpawnConfig("volcano_tuna", 3, 5));
        registry.accept(lavaSpawnConfig("inferno_guppy", 3, 5));
        registry.accept(lavaSpawnConfig("warped_guppy", 3, 5));
        registry.accept(lavaSpawnConfig("crimson_fangjaw", 2, 4));
        registry.accept(lavaSpawnConfig("soulscale", 3, 5));
        registry.accept(lavaSpawnConfig("witherfin", 2, 4));
        registry.accept(lavaSpawnConfig("blazing_swordfish", 1, 1));

        registry.accept(voidSpawnConfig("pale_clubfish", 3, 5));
        registry.accept(voidSpawnConfig("amber_rockfish", 3, 5));
        registry.accept(voidSpawnConfig("enderfin", 3, 5));
        registry.accept(voidSpawnConfig("chorus_cod", 3, 5));
        registry.accept(voidSpawnConfig("ender_glider", 2, 4));
        registry.accept(voidSpawnConfig("endergazer", 3, 5));
        registry.accept(voidSpawnConfig("violet_carp", 2, 4));
        registry.accept(voidSpawnConfig("red_40", 3, 5));
        registry.accept(voidSpawnConfig("dutchman_sock", 3, 5));
        registry.accept(voidSpawnConfig("elytrout", 2, 4));
        registry.accept(voidSpawnConfig("mantyvern", 1, 1));
        registry.accept(voidSpawnConfig("snatcher_squid", 1, 1));

        registry.accept(waterSpawnConfig("coelacanth", 1, 1));
        registry.accept(waterSpawnConfig("marstilus", 1, 1));
        registry.accept(waterSpawnConfig("neptune_koi", 1, 1));
        registry.accept(waterSpawnConfig("pluto_snail", 1, 1));
        registry.accept(waterSpawnConfig("saturn_cuttlefish", 1, 1));
        registry.accept(waterSpawnConfig("shooting_starfish", 1, 1));
        registry.accept(waterSpawnConfig("spore_stalker", 1, 1));
        registry.accept(waterSpawnConfig("sun_emblem", 1, 1));
        registry.accept(waterSpawnConfig("uranias_pisces", 1, 1));
        registry.accept(waterSpawnConfig("chasm_eel", 1, 1));
        registry.accept(waterSpawnConfig("devils_hole_pupfish", 1, 1));
        registry.accept(waterSpawnConfig("echo_snapper", 1, 1));
        //? if >=1.21 {
        registry.accept(waterSpawnConfig("windbass", 1, 1));
        //?}
        registry.accept(voidSpawnConfig("alpha_fish", 1, 1));
        registry.accept(voidSpawnConfig("bedrock_bug", 1, 1));
        registry.accept(voidSpawnConfig("blue_neonfish", 1, 1));
        registry.accept(voidSpawnConfig("darkness_eater", 1, 1));
        registry.accept(voidSpawnConfig("deep_blue", 1, 1));
        registry.accept(voidSpawnConfig("dragon_fish", 1, 1));
        registry.accept(voidSpawnConfig("incandescent_larva", 1, 1));
        registry.accept(voidSpawnConfig("judgment_fish", 1, 1));
        registry.accept(voidSpawnConfig("nephrosilu", 1, 1));
        registry.accept(voidSpawnConfig("pentapus", 1, 1));
        registry.accept(voidSpawnConfig("shadow_shark", 1, 1));
        registry.accept(voidSpawnConfig("sleepy_carp", 1, 1));
        registry.accept(voidSpawnConfig("vengeance", 1, 1));
        registry.accept(voidSpawnConfig("voidseeker", 1, 1));
    }

    private static SpawnConfig waterSpawnConfig(String entity, int minGroupSize, int maxGroupSize) {
        return new SpawnConfig(
                entity, minGroupSize, maxGroupSize,
                FishingMedium.WATER,
                IN_WATER,
                TideFishEntity::checkWaterFishSpawnRules
        );
    }

    private static SpawnConfig lavaSpawnConfig(String entity, int minGroupSize, int maxGroupSize) {
        return new SpawnConfig(
                entity, minGroupSize, maxGroupSize,
                FishingMedium.LAVA,
                IN_LAVA,
                TideFishEntity::checkLavaFishSpawnRules
        );
    }

    private static SpawnConfig voidSpawnConfig(String entity, int minGroupSize, int maxGroupSize) {
        return new SpawnConfig(
                entity, minGroupSize, maxGroupSize,
                FishingMedium.VOID,
                NO_RESTRICTIONS,
                TideFishEntity::checkVoidFishSpawnRules
        );
    }

    public record SpawnConfig(
            EntityType<Mob> entityType,
            int minGroup,
            int maxGroup,
            FishingMedium medium,
            //? if >=1.21 {
            SpawnPlacementType placementType,
            //?} else {
            /*SpawnPlacements.Type placementType,
            *///?}
            SpawnPlacements.SpawnPredicate<Mob> spawnPredicate
    ) {
        @SuppressWarnings("unchecked")
        public SpawnConfig(
                String entity,
                int minGroupSize,
                int maxGroupSize,
                FishingMedium medium,
                //? if >=1.21 {
                SpawnPlacementType placementType,
                //?} else {
                /*SpawnPlacements.Type placementType,
                *///?}
                SpawnPlacements.SpawnPredicate<Mob> predicate) {
            this(
                    (EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.get(Tide.resource(entity)),
                    minGroupSize,
                    maxGroupSize,
                    medium,
                    placementType,
                    predicate
            );
        }
    }
}
