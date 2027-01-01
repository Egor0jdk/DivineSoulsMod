package ru.rlyqaz.divinesouls.item

import net.minecraft.world.item.ArmorItem
import net.minecraft.world.item.Item
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.DivineSoulsMod
import java.util.function.Supplier

/** ModArmor — Регистратор всех комплектов брони мода */
object ModArmor {
    private val REGISTRY: DeferredRegister.Items = DivineSoulsMod.ITEMS

    // Шлем (11 * 52 = 572 прочности)
    val END_CRYSTAL_HELMET: Supplier<Item> = registerArmor("end_crystal_helmet") {
        ArmorItem(
            ModArmorMaterials.END_CRYSTAL,
            ArmorItem.Type.HELMET,
            Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(52)).fireResistant().rarity(net.minecraft.world.item.Rarity.RARE)
        )
    }

    // Нагрудник (16 * 52 = 832 прочности)
    val END_CRYSTAL_CHESTPLATE: Supplier<Item> = registerArmor("end_crystal_chestplate") {
        ArmorItem(
            ModArmorMaterials.END_CRYSTAL,
            ArmorItem.Type.CHESTPLATE,
            Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(52)).fireResistant().rarity(net.minecraft.world.item.Rarity.RARE)
        )
    }

    // Поножи (15 * 52 = 780 прочности)
    val END_CRYSTAL_LEGGINGS: Supplier<Item> = registerArmor("end_crystal_leggings") {
        ArmorItem(
            ModArmorMaterials.END_CRYSTAL,
            ArmorItem.Type.LEGGINGS,
            Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(52)).fireResistant().rarity(net.minecraft.world.item.Rarity.RARE)
        )
    }

    // Ботинки (13 * 52 = 676 прочности)
    val END_CRYSTAL_BOOTS: Supplier<Item> = registerArmor("end_crystal_boots") {
        ArmorItem(
            ModArmorMaterials.END_CRYSTAL,
            ArmorItem.Type.BOOTS,
            Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(52)).fireResistant().rarity(net.minecraft.world.item.Rarity.RARE)
        )
    }

    val ENRICHED_ABYSSALITE_HELMET: Supplier<Item> = registerArmor("enriched_abyssalite_helmet") {
        ArmorItem(
            ModArmorMaterials.ENRICHED_ABYSSALITE,
            ArmorItem.Type.HELMET,
            Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(82)).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()
        )
    }
    val ENRICHED_ABYSSALITE_CHESTPLATE: Supplier<Item> = registerArmor("enriched_abyssalite_chestplate") {
        ArmorItem(
            ModArmorMaterials.ENRICHED_ABYSSALITE,
            ArmorItem.Type.CHESTPLATE,
            Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(82)).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()
        )
    }
    val ENRICHED_ABYSSALITE_LEGGINGS: Supplier<Item> = registerArmor("enriched_abyssalite_leggings") {
        ArmorItem(
            ModArmorMaterials.ENRICHED_ABYSSALITE,
            ArmorItem.Type.LEGGINGS,
            Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(82)).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()
        )
    }
    val ENRICHED_ABYSSALITE_BOOTS: Supplier<Item> = registerArmor("enriched_abyssalite_boots") {
        ArmorItem(
            ModArmorMaterials.ENRICHED_ABYSSALITE,
            ArmorItem.Type.BOOTS,
            Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(82)).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()
        )
    }
    val ONEIRITE_HELMET: Supplier<Item> = registerArmor("oneirite_helmet") {
        ru.rlyqaz.divinesouls.item.custom.OneiriteArmorItem(
            ModArmorMaterials.ONEIRITE,
            ArmorItem.Type.HELMET,
            Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(105)).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()
        )
    }
    val ONEIRITE_CHESTPLATE: Supplier<Item> = registerArmor("oneirite_chestplate") {
        ru.rlyqaz.divinesouls.item.custom.OneiriteArmorItem(
            ModArmorMaterials.ONEIRITE,
            ArmorItem.Type.CHESTPLATE,
            Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(105)).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()
        )
    }
    val ONEIRITE_LEGGINGS: Supplier<Item> = registerArmor("oneirite_leggings") {
        ru.rlyqaz.divinesouls.item.custom.OneiriteArmorItem(
            ModArmorMaterials.ONEIRITE,
            ArmorItem.Type.LEGGINGS,
            Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(105)).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()
        )
    }
    val ONEIRITE_BOOTS: Supplier<Item> = registerArmor("oneirite_boots") {
        ru.rlyqaz.divinesouls.item.custom.OneiriteArmorItem(
            ModArmorMaterials.ONEIRITE,
            ArmorItem.Type.BOOTS,
            Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(105)).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()
        )
    }

    val DEEPSLATE_WOLF_ARMOR: Supplier<Item> = registerArmor("deepslate_wolf_armor") {
        net.minecraft.world.item.AnimalArmorItem(
            ModArmorMaterials.DEEPSLATE_WOLF,
            net.minecraft.world.item.AnimalArmorItem.BodyType.CANINE,
            true,
            Item.Properties().durability(160).rarity(net.minecraft.world.item.Rarity.UNCOMMON)
        )
    }

    private fun <T : Item> registerArmor(name: String, itemSupplier: () -> T): Supplier<T> {
        return REGISTRY.register(name, itemSupplier)
    }

    fun register(eventBus: IEventBus) {
        // Оставляем пустым для триггера статических полей
    }
}
