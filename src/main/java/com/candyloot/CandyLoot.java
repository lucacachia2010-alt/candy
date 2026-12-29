package com.candyloot;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.Item;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.condition.LocationCheckLootCondition;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.predicate.entity.LocationPredicate;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class CandyLoot implements ModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("candyloot");

    private float chanceL = 0.08f;
    private float chanceXL = 0.03f;
    private boolean vanillaVillageTables = false;

    @Override
    public void onInitialize() {
        loadConfig();
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            Identifier id = key.getValue();
            if (!isTarget(id)) return;
            addCandy(table, "exp_candy_l", chanceL);
            addCandy(table, "exp_candy_xl", chanceXL);
            LOG.info("Added candy to {}", id);
        });
    }

    private boolean isTarget(Identifier id) {
        String path = id.getPath();
        // never touch block drops, mob drops, fishing, etc.
        if (path.startsWith("blocks/") || path.startsWith("entities/")
                || path.startsWith("gameplay/") || path.startsWith("archaeology/")) return false;
        if (id.getNamespace().equals("minecraft")) {
            return vanillaVillageTables && path.startsWith("chests/village/");
        }
        return path.contains("chest") || path.contains("village");
    }

    private void addCandy(LootTable.Builder table, String name, float chance) {
        Identifier itemId = Identifier.of("cobblemon", name);
        Item item = Registries.ITEM.getOrEmpty(itemId).orElse(null);
        if (item == null) {
            LOG.warn("Item {} not found", itemId);
            return;
        }
        table.pool(LootPool.builder()
                .rolls(ConstantLootNumberProvider.create(1))
                .conditionally(RandomChanceLootCondition.builder(chance))
                .conditionally(LocationCheckLootCondition.builder(
                        LocationPredicate.Builder.createDimension(World.OVERWORLD)))
                .with(ItemEntry.builder(item)));
    }

    private void loadConfig() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("candyloot.properties");
        try {
            if (Files.notExists(file)) {
                Files.writeString(file, "chance_l=0.08\nchance_xl=0.03\ninclude_minecraft_village_tables=false\n");
            }
            Properties p = new Properties();
            try (var in = Files.newInputStream(file)) { p.load(in); }
            chanceL = Float.parseFloat(p.getProperty("chance_l", "0.08").trim());
            chanceXL = Float.parseFloat(p.getProperty("chance_xl", "0.03").trim());
            vanillaVillageTables = Boolean.parseBoolean(
                    p.getProperty("include_minecraft_village_tables", "false").trim());
        } catch (IOException | NumberFormatException e) {
            LOG.warn("Could not read config, using defaults where needed", e);
        }
    }
}
