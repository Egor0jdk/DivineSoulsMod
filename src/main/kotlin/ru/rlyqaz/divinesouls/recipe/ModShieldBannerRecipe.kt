package ru.rlyqaz.divinesouls.recipe

import net.minecraft.core.HolderLookup
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.BannerItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.CraftingBookCategory
import net.minecraft.world.item.crafting.CraftingInput
import net.minecraft.world.item.crafting.CustomRecipe
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BannerPatternLayers
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.registries.DeferredHolder
import net.neoforged.neoforge.registries.DeferredRegister
import net.minecraft.core.registries.Registries
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModWeapons

/** ModShieldBannerRecipe — Покраска Кристального и Абиссалитового щитов флагом в верстаке */
class ModShieldBannerRecipe(category: CraftingBookCategory) : CustomRecipe(category) {

    companion object {
        fun isPaintableModShield(stack: ItemStack): Boolean {
            if (stack.isEmpty) return false
            return stack.`is`(ModWeapons.END_CRYSTAL_SHIELD.get()) ||
                stack.`is`(ModWeapons.ENRICHED_ABYSSALITE_SHIELD.get()) ||
                stack.`is`(ModWeapons.ONEIRITE_SHIELD.get())
        }

        fun hasBannerPattern(stack: ItemStack): Boolean {
            val layers = stack.get(DataComponents.BANNER_PATTERNS)
            return (layers != null && layers.layers().isNotEmpty()) || stack.get(DataComponents.BASE_COLOR) != null
        }
    }

    override fun matches(input: CraftingInput, level: Level): Boolean {
        var shield = ItemStack.EMPTY
        var banner = ItemStack.EMPTY
        for (i in 0 until input.size()) {
            val s = input.getItem(i)
            if (s.isEmpty) continue
            if (s.item is BannerItem) {
                if (!banner.isEmpty) return false
                banner = s
            } else if (isPaintableModShield(s)) {
                if (!shield.isEmpty || hasBannerPattern(s)) return false
                shield = s
            } else {
                return false
            }
        }
        return !shield.isEmpty && !banner.isEmpty
    }

    override fun assemble(input: CraftingInput, registries: HolderLookup.Provider): ItemStack {
        var shield = ItemStack.EMPTY
        var banner = ItemStack.EMPTY
        for (i in 0 until input.size()) {
            val s = input.getItem(i)
            if (s.isEmpty) continue
            if (s.item is BannerItem) banner = s
            else if (isPaintableModShield(s)) shield = s
        }
        if (shield.isEmpty || banner.isEmpty) return ItemStack.EMPTY

        val out = shield.copyWithCount(1)
        out.set(DataComponents.BANNER_PATTERNS, banner.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY))
        out.set(DataComponents.BASE_COLOR, (banner.item as BannerItem).color)
        return out
    }

    override fun canCraftInDimensions(width: Int, height: Int): Boolean = width * height >= 2

    override fun getSerializer(): RecipeSerializer<*> = Reg.SERIALIZER.get()

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    object Reg {
        val SERIALIZERS: DeferredRegister<RecipeSerializer<*>> =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, DivineSoulsMod.MOD_ID)

        val SERIALIZER: DeferredHolder<RecipeSerializer<*>, SimpleCraftingRecipeSerializer<ModShieldBannerRecipe>> =
            SERIALIZERS.register("shield_banner") { -> SimpleCraftingRecipeSerializer(::ModShieldBannerRecipe) }

        @SubscribeEvent
        fun onNewRegistry(event: net.neoforged.neoforge.registries.RegisterEvent) {
            // Авто-регистрация через NeoForge
        }
    }
}
