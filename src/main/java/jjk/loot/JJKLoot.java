package jjk.loot;

import java.util.HashMap;
import java.util.Map;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.item.JJKItems;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

/** Dedo do Sukuna (raro) e Venda do Gojo (muito rara) em baús de estruturas vanilla, via LootTableEvents.MODIFY. */
public final class JJKLoot {
    private JJKLoot() {}

    /** tabela → chance (0..1) de 1 Dedo do Sukuna. */
    private static final Map<ResourceKey<LootTable>, Float> FINGER = new HashMap<>();
    /** tabela → chance (0..1) de 1 Venda do Gojo. */
    private static final Map<ResourceKey<LootTable>, Float> BLINDFOLD = new HashMap<>();

    private static boolean initialized;

    private static ResourceKey<LootTable> chest(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("chests/" + path));
    }

    public static void init() {
        if (initialized) return;
        initialized = true;

        FINGER.put(chest("ancient_city"), 0.15f);
        FINGER.put(chest("ancient_city_ice_box"), 0.05f);
        FINGER.put(chest("bastion_treasure"), 0.15f);
        FINGER.put(chest("bastion_other"), 0.06f);
        FINGER.put(chest("bastion_bridge"), 0.05f);
        FINGER.put(chest("bastion_hoglin_stable"), 0.05f);
        FINGER.put(chest("stronghold_library"), 0.12f);
        FINGER.put(chest("stronghold_corridor"), 0.04f);
        FINGER.put(chest("stronghold_crossing"), 0.04f);
        FINGER.put(chest("end_city_treasure"), 0.12f);
        FINGER.put(chest("desert_pyramid"), 0.08f);
        FINGER.put(chest("jungle_temple"), 0.08f);
        FINGER.put(chest("nether_bridge"), 0.07f);
        FINGER.put(chest("woodland_mansion"), 0.10f);
        FINGER.put(chest("trial_chambers/reward"), 0.05f);
        FINGER.put(chest("trial_chambers/reward_ominous"), 0.12f);
        FINGER.put(chest("simple_dungeon"), 0.04f);
        FINGER.put(chest("abandoned_mineshaft"), 0.03f);
        FINGER.put(chest("buried_treasure"), 0.10f);
        FINGER.put(chest("pillager_outpost"), 0.05f);
        FINGER.put(chest("ruined_portal"), 0.03f);
        FINGER.put(chest("shipwreck_treasure"), 0.04f);
        FINGER.put(chest("underwater_ruin_big"), 0.04f);
        FINGER.put(chest("igloo_chest"), 0.05f);

        BLINDFOLD.put(chest("end_city_treasure"), 0.04f);
        BLINDFOLD.put(chest("ancient_city"), 0.03f);

        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            try {
                if (!source.isBuiltin()) return; // datapacks que substituem a tabela ficam intactos
                Float finger = FINGER.get(key);
                if (finger != null && JJKItems.FINGER != null) tableBuilder.withPool(pool(JJKItems.FINGER, finger));
                Float blindfold = BLINDFOLD.get(key);
                if (blindfold != null && JJKItems.BLINDFOLD != null) tableBuilder.withPool(pool(JJKItems.BLINDFOLD, blindfold));
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro ao modificar loot table", t);
            }
        });
    }

    private static LootPool.Builder pool(Item item, float chance) {
        return LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0f))
                .when(LootItemRandomChanceCondition.randomChance(chance))
                .add(LootItem.lootTableItem(item));
    }
}
