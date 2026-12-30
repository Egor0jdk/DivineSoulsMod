package ru.rlyqaz.divinesouls.event

import net.minecraft.world.level.storage.loot.LootPool
import net.minecraft.world.level.storage.loot.entries.LootItem
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.LootTableLoadEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModItems

/** DungeonLootHandler — Добавляет Зачарованный мешочек в лут-таблицы сокровищниц, данжей и структур */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
object DungeonLootHandler {

    private val COMMON_DUNGEON_CHESTS = setOf(
        "minecraft:chests/simple_dungeon",
        "minecraft:chests/abandoned_mineshaft",
        "minecraft:chests/desert_pyramid",
        "minecraft:chests/jungle_temple",
        "minecraft:chests/pillager_outpost",
        "minecraft:chests/buried_treasure",
        "minecraft:chests/shipwreck_treasure",
        "minecraft:chests/underwater_ruin_big",
        "minecraft:chests/woodland_mansion",
        "minecraft:chests/stronghold_corridor",
        "minecraft:chests/stronghold_crossing",
        "minecraft:chests/nether_bridge"
    )

    private val HIGH_TIER_CHESTS = setOf(
        "minecraft:chests/ancient_city",
        "minecraft:chests/bastion_treasure",
        "minecraft:chests/bastion_other",
        "minecraft:chests/end_city_treasure",
        "minecraft:chests/trial_chambers/reward",
        "minecraft:chests/trial_chambers/reward_common",
        "minecraft:chests/trial_chambers/reward_rare",
        "minecraft:chests/trial_chambers/reward_unique",
        "minecraft:chests/trial_chambers/reward_ominous",
        "divinesouls:chests/abyss_bridge",
        "divinesouls:chests/insomnia_ruins",
        "divinesouls:chests/dream_catacombs"
    )

    @SubscribeEvent
    fun onLootTableLoad(event: LootTableLoadEvent) {
        val id = event.name.toString()
        val chance = when {
            id in HIGH_TIER_CHESTS -> 0.45f
            id in COMMON_DUNGEON_CHESTS -> 0.30f
            else -> return
        }

        val pool = LootPool.lootPool()
            .name("divinesouls_enchanted_pouch_pool")
            .setRolls(ConstantValue.exactly(1.0f))
            .`when`(LootItemRandomChanceCondition.randomChance(chance))
            .add(LootItem.lootTableItem(ModItems.ENCHANTED_POUCH.get()).setWeight(1))
            .build()

        event.table.addPool(pool)
    }
}
