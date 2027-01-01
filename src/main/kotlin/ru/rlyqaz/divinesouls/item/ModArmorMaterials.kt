package ru.rlyqaz.divinesouls.item

import net.minecraft.core.Holder
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.item.ArmorItem
import net.minecraft.world.item.ArmorMaterial
import net.minecraft.world.item.crafting.Ingredient
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.DivineSoulsMod
import java.util.EnumMap
import java.util.function.Supplier

/** ModArmorMaterials — Материалы и защитные характеристики брони */
object ModArmorMaterials {
    val REGISTRY: DeferredRegister<ArmorMaterial> = DeferredRegister.create(Registries.ARMOR_MATERIAL, DivineSoulsMod.MOD_ID)

    val END_CRYSTAL: Holder<ArmorMaterial> = REGISTRY.register("end_crystal", Supplier<ArmorMaterial> {
        val defenseMap = EnumMap<ArmorItem.Type, Int>(ArmorItem.Type::class.java).apply {
            put(ArmorItem.Type.BOOTS, 3)
            put(ArmorItem.Type.LEGGINGS, 6)
            put(ArmorItem.Type.CHESTPLATE, 8)
            put(ArmorItem.Type.HELMET, 3)
        }
        val layers = listOf(
            ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "end_crystal"), "", true)
        )
        ArmorMaterial(
            defenseMap,
            22,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            Supplier<Ingredient> { Ingredient.of(ModItems.END_CRYSTAL_GEM.get()) },
            layers,
            5.0f,
            0.20f
        )
    })

    val ENRICHED_ABYSSALITE: Holder<ArmorMaterial> = REGISTRY.register("enriched_abyssalite", Supplier<ArmorMaterial> {
        val defenseMap = EnumMap<ArmorItem.Type, Int>(ArmorItem.Type::class.java).apply {
            put(ArmorItem.Type.BOOTS, 6)
            put(ArmorItem.Type.LEGGINGS, 9)
            put(ArmorItem.Type.CHESTPLATE, 12)
            put(ArmorItem.Type.HELMET, 5)
        }
        val layers = listOf(
            ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "enriched_abyssalite"), "", true)
        )
        ArmorMaterial(
            defenseMap,
            25,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            Supplier<Ingredient> { Ingredient.of(ModItems.ENRICHED_ABYSSALITE_INGOT.get()) },
            layers,
            8.5f,
            0.35f
        )
    })
    val ONEIRITE: Holder<ArmorMaterial> = REGISTRY.register("oneirite", Supplier<ArmorMaterial> {
        val defenseMap = EnumMap<ArmorItem.Type, Int>(ArmorItem.Type::class.java).apply {
            put(ArmorItem.Type.BOOTS, 7)
            put(ArmorItem.Type.LEGGINGS, 11)
            put(ArmorItem.Type.CHESTPLATE, 14)
            put(ArmorItem.Type.HELMET, 6)
        }
        val layers = listOf(
            ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "oneirite"), "", true)
        )
        ArmorMaterial(
            defenseMap,
            28,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            Supplier<Ingredient> { Ingredient.EMPTY },
            layers,
            11.0f,
            0.45f
        )
    })

    val DEEPSLATE_WOLF: Holder<ArmorMaterial> = REGISTRY.register("deepslate_wolf", Supplier<ArmorMaterial> {
        val defenseMap = EnumMap<ArmorItem.Type, Int>(ArmorItem.Type::class.java).apply {
            put(ArmorItem.Type.BODY, 16)
        }
        val layers = listOf(
            ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "deepslate_wolf"), "", true)
        )
        ArmorMaterial(
            defenseMap,
            0,
            SoundEvents.ARMOR_EQUIP_WOLF,
            Supplier<Ingredient> { Ingredient.of(ModItems.DEEPSLATE_PLATE.get()) },
            layers,
            3.5f,
            0.50f
        )
    })

    fun register(eventBus: IEventBus) {
        REGISTRY.register(eventBus)
    }
}
