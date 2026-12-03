package ru.rlyqaz.divinesouls.compat

import mezz.jei.api.IModPlugin
import mezz.jei.api.JeiPlugin
import mezz.jei.api.constants.RecipeTypes
import mezz.jei.api.registration.IRecipeRegistration
import net.minecraft.core.NonNullList
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ArrowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.crafting.CraftingBookCategory
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.item.crafting.RecipeHolder
import net.minecraft.world.item.crafting.ShapedRecipe
import net.minecraft.world.item.crafting.ShapedRecipePattern
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.item.custom.FlorabyssMagazineItem

@JeiPlugin
class DivineSoulsJeiPlugin : IModPlugin {

    override fun getPluginUid(): ResourceLocation =
        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_plugin")

    override fun registerRecipes(registration: IRecipeRegistration) {
        registerFlorabyssAlloyAnvilRecipe(registration)
        registerMagazineReloadRecipe(registration)
    }

    // 1. Показываем ковку Сплава Флорабис на Наковальне (Слиток абиссалита + Слиток виридита -> Сплав Флорабис)
    private fun registerFlorabyssAlloyAnvilRecipe(registration: IRecipeRegistration) {
        val anvilFactory = registration.vanillaRecipeFactory
        val leftInput = listOf(ItemStack(ModItems.ABYSSAL_INGOT.get()))
        val rightInput = listOf(ItemStack(ModItems.VIRIDITE_INGOT.get()))
        val output = listOf(ItemStack(ModItems.FLORABYSS_ALLOY.get()))

        val anvilRecipe = anvilFactory.createAnvilRecipe(
            leftInput,
            rightInput,
            output,
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_florabyss_alloy_anvil")
        )
        registration.addRecipes(RecipeTypes.ANVIL, listOf(anvilRecipe))
    }

    // 2. Показываем набивку пустой Обоймы Флорабис на верстаке (вокруг обоймы циклично меняются все виды стрел!)
    private fun registerMagazineReloadRecipe(registration: IRecipeRegistration) {
        val allArrows = BuiltInRegistries.ITEM
            .filterIsInstance<ArrowItem>()
            .map { ItemStack(it) }
            .ifEmpty { listOf(ItemStack(Items.ARROW), ItemStack(ModItems.VIRIDITE_ARROW.get())) }

        val arrowIngredient = Ingredient.of(allArrows.stream())
        val emptyMagazineIngredient = Ingredient.of(ItemStack(ModItems.FLORABYSS_MAGAZINE.get()))

        val ingredients = NonNullList.withSize(9, arrowIngredient)
        ingredients[4] = emptyMagazineIngredient // Центр 3x3 — пустая Обойма Флорабис

        val pattern = ShapedRecipePattern(3, 3, ingredients, java.util.Optional.empty())

        val loadedPreview = ItemStack(ModItems.FLORABYSS_MAGAZINE.get())
        FlorabyssMagazineItem.setContents(loadedPreview, ItemStack(ModItems.VIRIDITE_ARROW.get()), 8)

        val shapedRecipe = ShapedRecipe(
            "florabyss_magazine_reload",
            CraftingBookCategory.EQUIPMENT,
            pattern,
            loadedPreview
        )

        val holder = RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_florabyss_magazine_reload"),
            shapedRecipe
        )
        registration.addRecipes(RecipeTypes.CRAFTING, listOf(holder))
    }
}
