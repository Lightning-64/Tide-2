package com.li64.tide.data.journal;

import com.li64.tide.Tide;
import com.li64.tide.data.TideData;
import com.li64.tide.data.fishing.rarity.RarityFormula;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

public record FishRarity(ResourceLocation id) {
    public static final Codec<FishRarity> CODEC = Codec.STRING.comapFlatMap(name -> {
        ResourceLocation key = ResourceLocation.tryParse(name.contains(":") ? name : Tide.MOD_ID + ":" + name);
        return key == null ? DataResult.error(() -> "Invalid rarity ID: " + name) : DataResult.success(new FishRarity(key));
    }, rarity -> rarity.id().toString());

    public static final FishRarity COMMON = new FishRarity(Tide.resource("common"));
    public static final FishRarity UNCOMMON = new FishRarity(Tide.resource("uncommon"));
    public static final FishRarity RARE = new FishRarity(Tide.resource("rare"));
    public static final FishRarity VERY_RARE = new FishRarity(Tide.resource("very_rare"));
    public static final FishRarity LEGENDARY = new FishRarity(Tide.resource("legendary"));

    public static FishRarity fallback() {
        var rarities = TideData.RARITIES.orderedRarities();
        return rarities.isEmpty() ? COMMON : rarities.get(0);
    }

    public Optional<RarityFormula> definition() {
        return TideData.RARITIES.getDefinition(id);
    }

    public Component getName() {
        return definition().map(RarityFormula::displayName).orElseGet(() -> Component.literal(id.toString()));
    }

    public int getColor() {
        return definition().map(RarityFormula::color).orElse(0x969696);
    }

    public int getNumStars() {
        return definition().map(RarityFormula::stars).orElse(0);
    }

    public int priority() {
        return definition().map(RarityFormula::priority).orElse(Integer.MAX_VALUE);
    }
}
