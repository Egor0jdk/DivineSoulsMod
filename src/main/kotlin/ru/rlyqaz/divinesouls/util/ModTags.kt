package ru.rlyqaz.divinesouls.util

import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.BlockTags
import net.minecraft.tags.ItemTags
import net.minecraft.tags.TagKey
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Block
import ru.rlyqaz.divinesouls.DivineSoulsMod

/** ModTags — Кастомные теги блоков и предметов мода */
object ModTags {

    object Blocks {
        val SCULK_SURFACE_BLOCKS: TagKey<Block> = createTag("sculk_surface_blocks")
        val NEEDS_END_CRYSTAL_TOOL: TagKey<Block> = createTag("needs_end_crystal_tool")
        val NEEDS_ENRICHED_ABYSSALITE_TOOL: TagKey<Block> = createTag("needs_enriched_abyssalite_tool")
        val NEEDS_ONEIRITE_TOOL: TagKey<Block> = createTag("needs_oneirite_tool")
        val INCORRECT_FOR_END_CRYSTAL_TOOL: TagKey<Block> = createTag("incorrect_for_end_crystal_tool")
        val INCORRECT_FOR_ENRICHED_ABYSSALITE_TOOL: TagKey<Block> = createTag("incorrect_for_enriched_abyssalite_tool")
        val INCORRECT_FOR_ONEIRITE_TOOL: TagKey<Block> = createTag("incorrect_for_oneirite_tool")
        val DREAM_CHESTS: TagKey<Block> = BlockTags.create(ResourceLocation.fromNamespaceAndPath("c", "chests/dream"))
        val CLUSTERS: TagKey<Block> = BlockTags.create(ResourceLocation.fromNamespaceAndPath("c", "clusters"))

        private fun createTag(name: String): TagKey<Block> {
            return BlockTags.create(ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, name))
        }
    }

    object Items {
        val MAGIC_STAFFS: TagKey<Item> = createTag("magic_staffs")
        val SOULS: TagKey<Item> = createTag("souls")
        val STAT_UPGRADES: TagKey<Item> = createTag("stat_upgrades")
        val ACCESSORIES: TagKey<Item> = createTag("accessories")
        val THROWING_WEAPONS: TagKey<Item> = createTag("throwing_weapons")
        val DREAM_CHESTS: TagKey<Item> = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "chests/dream"))
        val CLUSTERS: TagKey<Item> = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "clusters"))
        val ENCHANTABLE_MAGIC_STAFFS: TagKey<Item> = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "enchantable/magic_staffs"))
        val MAGIC_WEAPONS: TagKey<Item> = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "tools/magic_weapon"))

        private fun createTag(name: String): TagKey<Item> {
            return ItemTags.create(ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, name))
        }
    }

    object Fluids {
        val ASHEN_TAR: TagKey<net.minecraft.world.level.material.Fluid> =
            net.minecraft.tags.FluidTags.create(ResourceLocation.fromNamespaceAndPath("c", "ashen_tar"))
    }
}
