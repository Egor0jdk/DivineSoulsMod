package ru.rlyqaz.divinesouls.item

import net.minecraft.tags.BlockTags
import net.minecraft.world.item.crafting.Ingredient
import net.neoforged.neoforge.common.SimpleTier

/** ModItemTier — Тиры прочности, скорости и урона инструментов и оружия */
object ModItemTier {

    // Твой оригинальный Кристальный Тир Энда (Сильнее и быстрее Незерита!)
    val END_CRYSTAL: SimpleTier = SimpleTier(
        ru.rlyqaz.divinesouls.util.ModTags.Blocks.INCORRECT_FOR_END_CRYSTAL_TOOL, // Уровень добычи 4 (копает абсолютно всё в игре)
        3000,        // Прочность (maxUses)
        12.0f,       // Скорость копания (efficiency) — у ванильного незерита всего 9.0!
        7.0f,        // Бонус урона материала (attackDamage)
        22,          // Зачаровываемость (enchantability)
        { Ingredient.of(ModItems.END_CRYSTAL_GEM.get()) } // Материал ремонта на наковальне
    )

    val ENRICHED_ABYSSALITE: SimpleTier = SimpleTier(
        ru.rlyqaz.divinesouls.util.ModTags.Blocks.INCORRECT_FOR_ENRICHED_ABYSSALITE_TOOL,
        5200,
        18.0f,
        11.5f,
        25,
        { Ingredient.of(ModItems.ENRICHED_ABYSSALITE_INGOT.get()) }
    )
    val ONEIRITE: SimpleTier = SimpleTier(
        ru.rlyqaz.divinesouls.util.ModTags.Blocks.INCORRECT_FOR_ONEIRITE_TOOL,
        6800,
        22.0f,
        15.0f,
        28,
        { Ingredient.of(ModItems.ONEIRITE.get()) }
    )
}
