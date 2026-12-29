//? if forge {
/*package com.li64.tide.datagen.forge;

import com.li64.tide.Tide;
import com.li64.tide.data.loot.modifiers.SingleItemLootModifier;
import com.li64.tide.registries.TideItems;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.data.GlobalLootModifierProvider;
import net.minecraftforge.common.loot.LootTableIdCondition;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Tide.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ForgeDataGenerator {
    private ForgeDataGenerator() {}

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();

        generator.addProvider(true, new GlobalLootModifierProvider(output, Tide.MOD_ID) {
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

    private static LootItemCondition[] singleLootTableCondition(ResourceLocation table) {
        return new LootItemCondition[] { new LootTableIdCondition.Builder(table).build() };
    }
}
*///?}