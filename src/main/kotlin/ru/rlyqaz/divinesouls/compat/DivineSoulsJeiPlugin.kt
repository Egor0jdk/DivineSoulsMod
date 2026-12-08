package ru.rlyqaz.divinesouls.compat

import mezz.jei.api.IModPlugin
import mezz.jei.api.JeiPlugin
import mezz.jei.api.constants.RecipeTypes
import mezz.jei.api.registration.IRecipeRegistration
import net.minecraft.core.NonNullList
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ArrowItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.crafting.CraftingBookCategory
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.item.crafting.RecipeHolder
import net.minecraft.world.item.crafting.ShapedRecipe
import net.minecraft.world.item.crafting.ShapedRecipePattern
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.item.ModWeapons
import ru.rlyqaz.divinesouls.item.custom.FlorabyssMagazineItem

@JeiPlugin
class DivineSoulsJeiPlugin : IModPlugin {

    override fun getPluginUid(): ResourceLocation =
        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_plugin")

    override fun registerRecipes(registration: IRecipeRegistration) {
        registerFlorabyssAlloyAnvilRecipe(registration)
        registerAnvilRepairs(registration)
        registerMagazineReloadRecipe(registration)
    }

    // 1. Ковка Сплава Флорабис на Наковальне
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

    // 2. Рецепты ремонта на Наковальне для всех кастомных оружий, посохов и щитов
    private fun registerAnvilRepairs(registration: IRecipeRegistration) {
        val anvilFactory = registration.vanillaRecipeFactory
        val materialRepairs: List<Triple<String, Item, Item>> = listOf(
            Triple("jei_repair_nightmare_staff", ModWeapons.NIGHTMARE_STAFF.get(), ModItems.NIGHTMARE_GLOB.get()),
            Triple("jei_repair_end_staff", ModWeapons.END_STAFF.get(), Items.END_CRYSTAL),
            Triple("jei_repair_frost_staff", ModWeapons.FROST_STAFF.get(), ModItems.ICE_CORE.get()),
            Triple("jei_repair_enriched_shield", ModWeapons.ENRICHED_ABYSSALITE_SHIELD.get(), ModBlocks.MIDNIGHT_PLANKS.get().asItem()),
            Triple("jei_repair_end_crystal_shield", ModWeapons.END_CRYSTAL_SHIELD.get(), ModBlocks.END_WOOD_PLANKS.get().asItem()),
            Triple("jei_repair_florabyss_crossbow", ModWeapons.FLORABYSS_CROSSBOW.get(), ModItems.FLORABYSS_ALLOY.get()),
            Triple("jei_repair_light_spear", ModWeapons.LIGHT_SPEAR.get(), ModItems.UNICORN_HORN.get()),
            Triple("jei_repair_viridite_battleaxe", ModWeapons.VIRIDITE_BATTLEAXE.get(), ModItems.VIRIDITE_INGOT.get()),
            Triple("jei_repair_fire_bow", ModWeapons.FIRE_BOW.get(), Items.BLAZE_ROD)
        )

        val recipes = mutableListOf<mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe>()
        for ((id, gear, material) in materialRepairs) {
            val damaged = ItemStack(gear).apply { damageValue = maxDamage / 2 }
            val repaired = ItemStack(gear).apply { damageValue = maxDamage / 4 }
            recipes.add(
                anvilFactory.createAnvilRecipe(
                    listOf(damaged),
                    listOf(ItemStack(material)),
                    listOf(repaired),
                    ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, id)
                )
            )
        }

        // Ремонт объединением двух повреждённых предметов (для Булавы Скорби и Дубинки с шипами)
        val selfRepairs = listOf(
            Pair("jei_repair_wither_mace", ModWeapons.WITHER_MACE.get()),
            Pair("jei_repair_spiked_club", ModWeapons.SPIKED_STONE_CLUB.get())
        )
        for ((id, gear) in selfRepairs) {
            val damagedA = ItemStack(gear).apply { damageValue = (maxDamage * 0.75).toInt() }
            val damagedB = ItemStack(gear).apply { damageValue = (maxDamage * 0.75).toInt() }
            val repaired = ItemStack(gear).apply { damageValue = (maxDamage * 0.38).toInt() }
            recipes.add(
                anvilFactory.createAnvilRecipe(
                    listOf(damagedA),
                    listOf(damagedB),
                    listOf(repaired),
                    ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, id)
                )
            )
        }

        registration.addRecipes(RecipeTypes.ANVIL, recipes)
    }

    // 3. Набивка пустой Обоймы Флорабис на верстаке
    private fun registerMagazineReloadRecipe(registration: IRecipeRegistration) {
        val allArrows = BuiltInRegistries.ITEM
            .filterIsInstance<ArrowItem>()
            .map { ItemStack(it) }
            .ifEmpty { listOf(ItemStack(Items.ARROW), ItemStack(ModItems.VIRIDITE_ARROW.get())) }

        val arrowIngredient = Ingredient.of(allArrows.stream())
        val emptyMagazineIngredient = Ingredient.of(ItemStack(ModItems.FLORABYSS_MAGAZINE.get()))

        val ingredients = NonNullList.withSize(9, arrowIngredient)
        ingredients[4] = emptyMagazineIngredient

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
