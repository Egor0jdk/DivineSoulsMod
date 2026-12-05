package ru.rlyqaz.divinesouls.item

import net.minecraft.world.item.ArmorItem
import net.minecraft.world.item.Item
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.custom.EndCrystalArmorItem
import java.util.function.Supplier

/**
 * ====================================================================
 * НАЗВАНИЕ МОДА: Divine Souls (1.21.1 NeoForge)
 * КЛАСС: ModArmor (Комплект Кристальной Брони Энда)
 * ====================================================================
 */
object ModArmor {
    private val REGISTRY: DeferredRegister.Items = DivineSoulsMod.ITEMS

    // Шлем (11 * 52 = 572 прочности)
    val END_CRYSTAL_HELMET: Supplier<Item> = registerArmor("end_crystal_helmet") {
        EndCrystalArmorItem(
            ModArmorMaterials.END_CRYSTAL,
            ArmorItem.Type.HELMET,
            Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(52))
        )
    }

    // Нагрудник (16 * 52 = 832 прочности)
    val END_CRYSTAL_CHESTPLATE: Supplier<Item> = registerArmor("end_crystal_chestplate") {
        EndCrystalArmorItem(
            ModArmorMaterials.END_CRYSTAL,
            ArmorItem.Type.CHESTPLATE,
            Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(52))
        )
    }

    // Поножи (15 * 52 = 780 прочности)
    val END_CRYSTAL_LEGGINGS: Supplier<Item> = registerArmor("end_crystal_leggings") {
        EndCrystalArmorItem(
            ModArmorMaterials.END_CRYSTAL,
            ArmorItem.Type.LEGGINGS,
            Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(52))
        )
    }

    // Ботинки (13 * 52 = 676 прочности)
    val END_CRYSTAL_BOOTS: Supplier<Item> = registerArmor("end_crystal_boots") {
        EndCrystalArmorItem(
            ModArmorMaterials.END_CRYSTAL,
            ArmorItem.Type.BOOTS,
            Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(52))
        )
    }

    val ENRICHED_ABYSSALITE_HELMET: Supplier<Item> = registerArmor("enriched_abyssalite_helmet") {
        EndCrystalArmorItem(
            ModArmorMaterials.ENRICHED_ABYSSALITE,
            ArmorItem.Type.HELMET,
            Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(68)).fireResistant()
        )
    }

    val ENRICHED_ABYSSALITE_CHESTPLATE: Supplier<Item> = registerArmor("enriched_abyssalite_chestplate") {
        EndCrystalArmorItem(
            ModArmorMaterials.ENRICHED_ABYSSALITE,
            ArmorItem.Type.CHESTPLATE,
            Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(68)).fireResistant()
        )
    }

    val ENRICHED_ABYSSALITE_LEGGINGS: Supplier<Item> = registerArmor("enriched_abyssalite_leggings") {
        EndCrystalArmorItem(
            ModArmorMaterials.ENRICHED_ABYSSALITE,
            ArmorItem.Type.LEGGINGS,
            Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(68)).fireResistant()
        )
    }

    val ENRICHED_ABYSSALITE_BOOTS: Supplier<Item> = registerArmor("enriched_abyssalite_boots") {
        EndCrystalArmorItem(
            ModArmorMaterials.ENRICHED_ABYSSALITE,
            ArmorItem.Type.BOOTS,
            Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(68)).fireResistant()
        )
    }

    private fun <T : Item> registerArmor(name: String, itemSupplier: () -> T): Supplier<T> {
        return REGISTRY.register(name, itemSupplier)
    }

    fun register(eventBus: IEventBus) {
        // Оставляем пустым для триггера статических полей
    }
}
