//? if neoforge {
/*package com.li64.tide.datagen.forge;

import com.li64.tide.Tide;
import com.li64.tide.data.loot.modifiers.SingleItemLootModifier;
import com.li64.tide.registries.TideItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;
import net.neoforged.neoforge.common.loot.LootTableIdCondition;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = Tide.MOD_ID)
public final class NeoforgeDataGenerator {
    private NeoforgeDataGenerator() {}

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        CompletableFuture<HolderLookup.Provider> registries = event.getLookupProvider();

        generator.addProvider(true, new GlobalLootModifierProvider(output, registries, Tide.MOD_ID) {
            @Override
            protected void start() {
                this.add(
                        "add_echo_fishing_rod",
                        new SingleItemLootModifier(
                                singleLootTableCondition(BuiltInLootTables.ANCIENT_CITY),
                                TideItems.ECHO_FISHING_ROD, 0.1f
                        )
                );

                this.add(
                        "add_blazing_fishing_rod",
                        new SingleItemLootModifier(
                                singleLootTableCondition(BuiltInLootTables.NETHER_BRIDGE),
                                TideItems.BLAZING_FISHING_ROD, 0.3f
                        )
                );

                this.add(
                        "add_prismarine_fishing_rod",
                        new SingleItemLootModifier(
                                singleLootTableCondition(EntityType.ELDER_GUARDIAN.getDefaultLootTable()),
                                TideItems.PRISMARINE_FISHING_ROD, 0.5f
                        )
                );
            }
        });
    }

    private static LootItemCondition[] singleLootTableCondition(ResourceKey<LootTable> table) {
        return new LootItemCondition[] { new LootTableIdCondition.Builder(table.location()).build() };
    }
}
*///?}