package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.core.HolderLookup
import net.minecraft.world.item.ArrowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.CraftingBookCategory
import net.minecraft.world.item.crafting.CraftingInput
import net.minecraft.world.item.crafting.CustomRecipe
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer
import net.minecraft.world.level.Level
import ru.rlyqaz.divinesouls.item.ModItems
import java.util.function.Supplier

/** MagazineReloadRecipe — Кастомный рецепт снаряжения Обоймы Флорабис на верстаке */
class MagazineReloadRecipe(category: CraftingBookCategory) : CustomRecipe(category) {

    companion object {
        val SERIALIZER: Supplier<RecipeSerializer<MagazineReloadRecipe>> = Supplier {
            SimpleCraftingRecipeSerializer(::MagazineReloadRecipe)
        }
    }

    override fun matches(input: CraftingInput, level: Level): Boolean {
        if (input.width() < 3 || input.height() < 3) return false

        // Центр 3x3 (индекс 4) должен быть строго пустой Обоймой Флорабис (0/8)
        val center = input.getItem(1, 1)
        if (!center.`is`(ModItems.FLORABYSS_MAGAZINE.get())) return false
        if (FlorabyssMagazineItem.getAmmo(center) > 0) return false

        var arrowTemplate: ItemStack = ItemStack.EMPTY
        var arrowCount = 0

        for (y in 0 until input.height()) {
            for (x in 0 until input.width()) {
                if (x == 1 && y == 1) continue
                val slotStack = input.getItem(x, y)
                if (slotStack.isEmpty) continue

                if (slotStack.item !is ArrowItem) return false
                if (arrowTemplate.isEmpty) {
                    arrowTemplate = slotStack.copyWithCount(1)
                } else if (!ItemStack.isSameItemSameComponents(arrowTemplate, slotStack)) {
                    return false
                }
                arrowCount++
            }
        }

        return arrowCount == FlorabyssMagazineItem.MAX_AMMO
    }

    override fun assemble(input: CraftingInput, registries: HolderLookup.Provider): ItemStack {
        val center = input.getItem(1, 1).copyWithCount(1)
        var arrowTemplate: ItemStack = ItemStack.EMPTY
        var arrowCount = 0

        for (y in 0 until input.height()) {
            for (x in 0 until input.width()) {
                if (x == 1 && y == 1) continue
                val slotStack = input.getItem(x, y)
                if (!slotStack.isEmpty) {
                    if (arrowTemplate.isEmpty) arrowTemplate = slotStack.copyWithCount(1)
                    arrowCount++
                }
            }
        }

        FlorabyssMagazineItem.setContents(center, arrowTemplate, arrowCount, registries)
        return center
    }

    override fun canCraftInDimensions(width: Int, height: Int): Boolean = width >= 3 && height >= 3

    override fun getSerializer(): RecipeSerializer<*> = ModItems.MAGAZINE_RELOAD_SERIALIZER.get()
}
