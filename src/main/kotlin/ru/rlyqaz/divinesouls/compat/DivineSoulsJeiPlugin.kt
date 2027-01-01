package ru.rlyqaz.divinesouls.compat

import mezz.jei.api.IModPlugin
import mezz.jei.api.JeiPlugin
import mezz.jei.api.constants.RecipeTypes
import mezz.jei.api.registration.IRecipeRegistration
import net.minecraft.core.NonNullList
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ArrowItem
import net.minecraft.world.item.BannerItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.alchemy.PotionContents
import net.minecraft.world.item.alchemy.Potions
import net.minecraft.world.item.crafting.CraftingBookCategory
import net.minecraft.world.item.crafting.CraftingRecipe
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.item.crafting.RecipeHolder
import net.minecraft.world.item.crafting.ShapedRecipe
import net.minecraft.world.item.crafting.ShapedRecipePattern
import net.minecraft.world.item.crafting.ShapelessRecipe
import net.minecraft.world.item.crafting.SmithingRecipe
import net.minecraft.world.item.crafting.SmithingTransformRecipe
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.item.ModArmor
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.item.ModWeapons
import ru.rlyqaz.divinesouls.item.custom.CrossbowScopeHelper
import ru.rlyqaz.divinesouls.item.custom.FlorabyssMagazineItem
import ru.rlyqaz.divinesouls.potion.ModPotions

/** DivineSoulsJeiPlugin — Интеграция кастомных рецептов наковальни, кузнеца, обойм, щитов и зелий в JEI */
@JeiPlugin
class DivineSoulsJeiPlugin : IModPlugin {

    override fun getPluginUid(): ResourceLocation =
        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_plugin")

    override fun registerRecipes(registration: IRecipeRegistration) {
        registerFlorabyssAlloyAnvilRecipe(registration)
        registerAnvilRepairs(registration)
        registerMagazineReloadRecipe(registration)
        registerShieldBannerJeiRecipes(registration)
        registerOneiriteSmithingRepairs(registration)
        registerBrewingJeiRecipes(registration)
    }

    private fun registerFlorabyssAlloyAnvilRecipe(registration: IRecipeRegistration) {
        val anvilFactory = registration.vanillaRecipeFactory
        val anvilRecipe = anvilFactory.createAnvilRecipe(
            listOf(ItemStack(ModItems.ABYSSAL_INGOT.get())),
            listOf(ItemStack(ModItems.VIRIDITE_INGOT.get())),
            listOf(ItemStack(ModItems.FLORABYSS_ALLOY.get())),
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_florabyss_alloy_anvil")
        )
        val templateDupRecipe = anvilFactory.createAnvilRecipe(
            listOf(ItemStack(ModItems.ONEIRITE_UPGRADE_SMITHING_TEMPLATE.get())),
            listOf(ItemStack(ModItems.ENRICHED_ABYSSALITE_INGOT.get())),
            listOf(ItemStack(ModItems.ONEIRITE_UPGRADE_SMITHING_TEMPLATE.get(), 2)),
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_oneirite_template_dup_anvil")
        )
        val oneiriteCrossbowRecipe = anvilFactory.createAnvilRecipe(
            listOf(ItemStack(ModWeapons.FLORABYSS_CROSSBOW.get())),
            listOf(ItemStack(ModItems.ONEIRITE_CLUSTER.get())),
            listOf(ItemStack(ModWeapons.ONEIRITE_CROSSBOW.get())),
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_oneirite_crossbow_anvil")
        )
        val scopeRecipes = listOf(
            "vanilla" to Items.CROSSBOW,
            "florabyss" to ModWeapons.FLORABYSS_CROSSBOW.get(),
            "oneirite" to ModWeapons.ONEIRITE_CROSSBOW.get()
        ).map { (tag, cbItem) ->
            val out = ItemStack(cbItem)
            CrossbowScopeHelper.setScoped(out, true)
            anvilFactory.createAnvilRecipe(
                listOf(ItemStack(cbItem)),
                listOf(ItemStack(Items.SPYGLASS)),
                listOf(out),
                ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_scope_crossbow_$tag")
            )
        }
        registration.addRecipes(RecipeTypes.ANVIL, listOf(anvilRecipe, templateDupRecipe, oneiriteCrossbowRecipe) + scopeRecipes)
    }

    private fun registerAnvilRepairs(registration: IRecipeRegistration) {
        val anvilFactory = registration.vanillaRecipeFactory
        val materialRepairs: List<Triple<String, Item, Item>> = listOf(
            Triple("jei_repair_nightmare_staff", ModWeapons.NIGHTMARE_STAFF.get(), ModItems.NIGHTMARE_GLOB.get()),
            Triple("jei_repair_end_staff", ModWeapons.END_STAFF.get(), Items.END_CRYSTAL),
            Triple("jei_repair_frost_staff", ModWeapons.FROST_STAFF.get(), ModItems.ICE_CORE.get()),
            Triple("jei_repair_enriched_shield", ModWeapons.ENRICHED_ABYSSALITE_SHIELD.get(), ModBlocks.MIDNIGHT_PLANKS.get().asItem()),
            Triple("jei_repair_end_crystal_sword", ModWeapons.END_CRYSTAL_SWORD.get(), ModItems.END_CRYSTAL_GEM.get()),
            Triple("jei_repair_end_crystal_pickaxe", ModWeapons.END_CRYSTAL_PICKAXE.get(), ModItems.END_CRYSTAL_GEM.get()),
            Triple("jei_repair_end_crystal_axe", ModWeapons.END_CRYSTAL_AXE.get(), ModItems.END_CRYSTAL_GEM.get()),
            Triple("jei_repair_end_crystal_shovel", ModWeapons.END_CRYSTAL_SHOVEL.get(), ModItems.END_CRYSTAL_GEM.get()),
            Triple("jei_repair_end_crystal_hoe", ModWeapons.END_CRYSTAL_HOE.get(), ModItems.END_CRYSTAL_GEM.get()),
            Triple("jei_repair_end_crystal_helmet", ModArmor.END_CRYSTAL_HELMET.get(), ModItems.END_CRYSTAL_GEM.get()),
            Triple("jei_repair_end_crystal_chestplate", ModArmor.END_CRYSTAL_CHESTPLATE.get(), ModItems.END_CRYSTAL_GEM.get()),
            Triple("jei_repair_end_crystal_leggings", ModArmor.END_CRYSTAL_LEGGINGS.get(), ModItems.END_CRYSTAL_GEM.get()),
            Triple("jei_repair_end_crystal_boots", ModArmor.END_CRYSTAL_BOOTS.get(), ModItems.END_CRYSTAL_GEM.get()),
            Triple("jei_repair_enriched_abyssalite_helmet", ModArmor.ENRICHED_ABYSSALITE_HELMET.get(), ModItems.ENRICHED_ABYSSALITE_INGOT.get()),
            Triple("jei_repair_enriched_abyssalite_chestplate", ModArmor.ENRICHED_ABYSSALITE_CHESTPLATE.get(), ModItems.ENRICHED_ABYSSALITE_INGOT.get()),
            Triple("jei_repair_enriched_abyssalite_leggings", ModArmor.ENRICHED_ABYSSALITE_LEGGINGS.get(), ModItems.ENRICHED_ABYSSALITE_INGOT.get()),
            Triple("jei_repair_enriched_abyssalite_boots", ModArmor.ENRICHED_ABYSSALITE_BOOTS.get(), ModItems.ENRICHED_ABYSSALITE_INGOT.get()),
            Triple("jei_repair_enriched_abyssalite_sword", ModWeapons.ENRICHED_ABYSSALITE_SWORD.get(), ModItems.ENRICHED_ABYSSALITE_INGOT.get()),
            Triple("jei_repair_enriched_abyssalite_pickaxe", ModWeapons.ENRICHED_ABYSSALITE_PICKAXE.get(), ModItems.ENRICHED_ABYSSALITE_INGOT.get()),
            Triple("jei_repair_enriched_abyssalite_axe", ModWeapons.ENRICHED_ABYSSALITE_AXE.get(), ModItems.ENRICHED_ABYSSALITE_INGOT.get()),
            Triple("jei_repair_enriched_abyssalite_shovel", ModWeapons.ENRICHED_ABYSSALITE_SHOVEL.get(), ModItems.ENRICHED_ABYSSALITE_INGOT.get()),
            Triple("jei_repair_enriched_abyssalite_hoe", ModWeapons.ENRICHED_ABYSSALITE_HOE.get(), ModItems.ENRICHED_ABYSSALITE_INGOT.get()),
            Triple("jei_repair_oneirite_pickaxe", ModWeapons.ONEIRITE_PICKAXE.get(), ModItems.ONEIRITE.get()),
            Triple("jei_repair_oneirite_axe", ModWeapons.ONEIRITE_AXE.get(), ModItems.ONEIRITE.get()),
            Triple("jei_repair_oneirite_shovel", ModWeapons.ONEIRITE_SHOVEL.get(), ModItems.ONEIRITE.get()),
            Triple("jei_repair_oneirite_hoe", ModWeapons.ONEIRITE_HOE.get(), ModItems.ONEIRITE.get()),
            Triple("jei_repair_end_crystal_shield", ModWeapons.END_CRYSTAL_SHIELD.get(), ModBlocks.END_WOOD_PLANKS.get().asItem()),
            Triple("jei_repair_florabyss_crossbow", ModWeapons.FLORABYSS_CROSSBOW.get(), ModItems.FLORABYSS_ALLOY.get()),
            Triple("jei_repair_light_spear", ModWeapons.LIGHT_SPEAR.get(), ModItems.UNICORN_HORN.get()),
            Triple("jei_repair_viridite_battleaxe", ModWeapons.VIRIDITE_BATTLEAXE.get(), ModItems.VIRIDITE_INGOT.get()),
            Triple("jei_repair_fire_bow", ModWeapons.FIRE_BOW.get(), ModItems.NETHER_ESSENCE.get()),
            Triple("jei_repair_oneirite_sword", ModWeapons.ONEIRITE_SWORD.get(), ModItems.ONEIRITE.get()),
            Triple("jei_repair_eternity_greatsword", ModWeapons.ETERNITY_GREATSWORD.get(), ModItems.ONEIRITE_CLUSTER.get()),
            Triple("jei_repair_oneirite_staff", ModWeapons.ONEIRITE_STAFF.get(), ModItems.ONEIRITE.get()),
            Triple("jei_repair_oneirite_crossbow", ModWeapons.ONEIRITE_CROSSBOW.get(), ModItems.ONEIRITE.get()),
            Triple("jei_repair_oneirite_shield", ModWeapons.ONEIRITE_SHIELD.get(), ModItems.ONEIRITE.get()),
            Triple("jei_repair_infernal_pitchfork", ModWeapons.INFERNAL_PITCHFORK.get(), ModItems.INFERNAL_TRIDENT_SHARD.get())
        )
        val recipes = mutableListOf<mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe>()
        for ((id, gear, material) in materialRepairs) {
            val damaged = ItemStack(gear).apply { damageValue = maxDamage / 2 }
            val repaired = ItemStack(gear).apply { damageValue = maxDamage / 4 }
            recipes.add(anvilFactory.createAnvilRecipe(listOf(damaged), listOf(ItemStack(material)), listOf(repaired), ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, id)))
        }
        val selfRepairs = listOf(Pair("jei_repair_wither_mace", ModWeapons.WITHER_MACE.get()), Pair("jei_repair_spiked_club", ModWeapons.SPIKED_STONE_CLUB.get()))
        for ((id, gear) in selfRepairs) {
            val damagedA = ItemStack(gear).apply { damageValue = (maxDamage * 0.75).toInt() }
            val damagedB = ItemStack(gear).apply { damageValue = (maxDamage * 0.75).toInt() }
            val repaired = ItemStack(gear).apply { damageValue = (maxDamage * 0.38).toInt() }
            recipes.add(anvilFactory.createAnvilRecipe(listOf(damagedA), listOf(damagedB), listOf(repaired), ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, id)))
        }
        val summonRecharges: List<Triple<String, Item, Item>> = listOf(
            Triple("jei_recharge_twins_sigil", ModItems.TWINS_SIGIL.get(), ModItems.NIGHTMARE_GLOB.get()),
            Triple("jei_recharge_dreamer_call", ModItems.DREAMER_CALL.get(), ModItems.PHANTOM_PLASMA.get()),
            Triple("jei_recharge_creation_heart", ModItems.CREATION_HEART.get(), ModItems.CREATION_FRAGMENT.get())
        )
        for ((id, relic, mat) in summonRecharges) {
            val depleted = ItemStack(relic).apply { damageValue = 1 }
            val recharged = ItemStack(relic).apply { damageValue = 0 }
            recipes.add(anvilFactory.createAnvilRecipe(listOf(depleted), listOf(ItemStack(mat)), listOf(recharged), ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, id)))
        }
        registration.addRecipes(RecipeTypes.ANVIL, recipes)
    }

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

        val shapedRecipe = ShapedRecipe("florabyss_magazine_reload", CraftingBookCategory.EQUIPMENT, pattern, loadedPreview)
        val holder = RecipeHolder<CraftingRecipe>(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_florabyss_magazine_reload"),
            shapedRecipe
        )
        registration.addRecipes(RecipeTypes.CRAFTING, listOf(holder))
    }

    private fun registerShieldBannerJeiRecipes(registration: IRecipeRegistration) {
        val banners = BuiltInRegistries.ITEM.filterIsInstance<BannerItem>()
        if (banners.isEmpty()) return

        val shields = listOf(
            "end_crystal_shield" to ModWeapons.END_CRYSTAL_SHIELD.get(),
            "enriched_abyssalite_shield" to ModWeapons.ENRICHED_ABYSSALITE_SHIELD.get(),
            "oneirite_shield" to ModWeapons.ONEIRITE_SHIELD.get()
        )
        val holders = mutableListOf<RecipeHolder<CraftingRecipe>>()
        for ((id, shieldItem) in shields) {
            for (banner in banners) {
                val preview = ItemStack(shieldItem).apply {
                    set(net.minecraft.core.component.DataComponents.BASE_COLOR, banner.color)
                }
                val inputs = NonNullList.of(
                    Ingredient.EMPTY,
                    Ingredient.of(ItemStack(shieldItem)),
                    Ingredient.of(ItemStack(banner))
                )
                val shapeless = ShapelessRecipe(
                    "",
                    CraftingBookCategory.EQUIPMENT,
                    preview,
                    inputs
                )
                holders.add(
                    RecipeHolder<CraftingRecipe>(
                        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_banner_${id}_${banner.color.getName()}"),
                        shapeless
                    )
                )
            }
        }
        registration.addRecipes(RecipeTypes.CRAFTING, holders)
    }

    private fun registerOneiriteSmithingRepairs(registration: IRecipeRegistration) {
        val pieces = listOf(
            "helmet" to ModArmor.ONEIRITE_HELMET.get(),
            "chestplate" to ModArmor.ONEIRITE_CHESTPLATE.get(),
            "leggings" to ModArmor.ONEIRITE_LEGGINGS.get(),
            "boots" to ModArmor.ONEIRITE_BOOTS.get()
        )
        val recipes = pieces.map { (slotName, armorItem) ->
            val damaged = ItemStack(armorItem).apply { damageValue = maxDamage / 2 }
            val repaired = ItemStack(armorItem).apply { damageValue = maxDamage / 4 }
            val smithing: SmithingRecipe = SmithingTransformRecipe(
                Ingredient.of(ModItems.ONEIRITE.get()),
                Ingredient.of(damaged),
                Ingredient.of(ModItems.ASTRAL_RIME.get()),
                repaired
            )
            RecipeHolder<SmithingRecipe>(
                ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_smithing_repair_oneirite_$slotName"),
                smithing
            )
        }
        val clubDamaged = ItemStack(ModWeapons.SPIKED_STONE_CLUB.get()).apply { damageValue = maxDamage / 2 }
        val clubRepaired = ItemStack(ModWeapons.SPIKED_STONE_CLUB.get()).apply { damageValue = maxDamage / 4 }
        val clubSmithing: SmithingRecipe = SmithingTransformRecipe(
            Ingredient.of(net.minecraft.tags.ItemTags.PLANKS),
            Ingredient.of(clubDamaged),
            Ingredient.of(net.neoforged.neoforge.common.Tags.Items.COBBLESTONES),
            clubRepaired
        )
        registration.addRecipes(
            RecipeTypes.SMITHING,
            recipes + RecipeHolder<SmithingRecipe>(
                ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_smithing_repair_spiked_club"),
                clubSmithing
            )
        )
    }

    private fun registerBrewingJeiRecipes(registration: IRecipeRegistration) {
        val factory = registration.vanillaRecipeFactory
        val awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD)
        val mana1 = PotionContents.createItemStack(Items.POTION, ModPotions.MANA_POTION)
        val mana2 = PotionContents.createItemStack(Items.POTION, ModPotions.STRONG_MANA_POTION)
        val dreamer1 = PotionContents.createItemStack(Items.POTION, ModPotions.DREAMER_POTION)
        val dreamerLong = PotionContents.createItemStack(Items.POTION, ModPotions.LONG_DREAMER_POTION)
        val dreamerStrong = PotionContents.createItemStack(Items.POTION, ModPotions.STRONG_DREAMER_POTION)
        val poison = PotionContents.createItemStack(Items.POTION, Potions.POISON)

        val brews = listOf(
            factory.createBrewingRecipe(listOf(ItemStack(Items.LAPIS_LAZULI)), listOf(awkward), mana1, ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_brew_mana_1")),
            factory.createBrewingRecipe(listOf(ItemStack(Items.GLOWSTONE_DUST)), listOf(mana1), mana2, ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_brew_mana_2")),
            factory.createBrewingRecipe(listOf(ItemStack(ModItems.DREAM_PAW.get())), listOf(awkward), dreamer1, ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_brew_dreamer_1")),
            factory.createBrewingRecipe(listOf(ItemStack(Items.REDSTONE)), listOf(dreamer1), dreamerLong, ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_brew_dreamer_long")),
            factory.createBrewingRecipe(listOf(ItemStack(Items.GLOWSTONE_DUST)), listOf(dreamer1), dreamerStrong, ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_brew_dreamer_strong")),
            factory.createBrewingRecipe(listOf(ItemStack(ModItems.WASP_STINGER.get())), listOf(awkward), poison, ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jei_brew_poison_stinger"))
        )
        registration.addRecipes(RecipeTypes.BREWING, brews)
    }
}
