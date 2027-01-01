package ru.rlyqaz.divinesouls.item

import net.minecraft.world.item.Item
import net.minecraft.world.item.Rarity
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.custom.AncientRuneItem
import ru.rlyqaz.divinesouls.item.custom.WitherCoreItem
import ru.rlyqaz.divinesouls.entity.ModEntities
import java.util.function.Supplier

/** ModItems — Регистратор ресурсов, реликвий, локаторов, душ и яиц призыва */
object ModItems {
    private val REGISTRY: DeferredRegister.Items = DivineSoulsMod.ITEMS

    // --- АКТИВАТОРЫ ПРОГРЕССИИ (ЭРЫ СЮЖЕТА) ---
    // Древняя руна: Открывает проход в Незер при клике по Обсидиану (AncientRuneItem)
    val ANCIENT_RUNE: Supplier<Item> = registerItem("ancient_rune") {
        AncientRuneItem(Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))
    }

    // Ядро Визера: Вручную зажигает портал Энда 3х3 после проверки всех 12 глаз (WitherCoreItem)
    val WITHER_CORE: Supplier<Item> = registerItem("wither_core") {
        WitherCoreItem(Item.Properties().fireResistant().stacksTo(1).rarity(Rarity.EPIC))
    }

    // --- СЫРЫЕ МАТЕРИАЛЫ И КРАФТ-КОМПОНЕНТЫ ---
    // Кристальный гем Энда: Главный материал для крафта тира брони и инструментов End Crystal
    val END_CRYSTAL_GEM: Supplier<Item> = registerItem("end_crystal_gem") {
        Item(Item.Properties().rarity(Rarity.RARE))
    }

    // Палка из дерева Края: Основа для кастомных инструментов Ксен-биомов
    val END_WOOD_STICK: Supplier<Item> = registerItem("end_wood_stick") {
        Item(Item.Properties())
    }

    // Душа Вардена (RPG Материал)
    val WARDEN_SOUL: Supplier<Item> = registerItem("warden_soul") {
        Item(Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC))
    }

    // Древнее Око (Дроп с Древнего Стража)
    val ANCIENT_EYE: Supplier<Item> = registerItem("ancient_eye") {
        Item(Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE))
    }

    // Осколок Древнего Ока (Материал крафта руны)
    val ANCIENT_EYE_SHARD: Supplier<Item> = registerItem("ancient_eye_shard") {
        Item(Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE))
    }

    // Вспомогательная функция регистрации
    private fun <T : Item> registerItem(name: String, itemSupplier: () -> T): Supplier<T> {
        return REGISTRY.register(name, itemSupplier)
    }

    // Эссенция Нижнего Мира (Промежуточный материал)
    val NETHER_ESSENCE: Supplier<Item> = registerItem("nether_essence") {
        Item(Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.RARE))
    }

    // Артефакт-батарейка (Ядро Адского Пламени)
    val INFERNAL_CORE: Supplier<Item> = registerItem("infernal_core") {
        Item(Item.Properties().fireResistant().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC))
    }

    // Осколок Души Дракона (из Яйца)
    val DRAGON_SOUL_SHARD: Supplier<Item> = registerItem("dragon_soul_shard") {
        Item(Item.Properties().fireResistant().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC))
    }

    val BURNING_SOUL: Supplier<Item> = registerItem("burning_soul") {
        Item(Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.UNCOMMON))
    }

    // Яйцо спавна для Духа Скорби (Светло-серая основа савана, бирюзовые крапинки огня душ!)
    val SORROW_WRAITH_SPAWN_EGG: Supplier<Item> = registerItem("sorrow_wraith_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.SORROW_WRAITH,
            0xD3D3D3,                  // Светло-серый цвет (Light Gray)
            0x00FFFF,                  // Ярко-бирюзовый/голубой (Cyan / Soul Fire)
            Item.Properties()
        )
    }

    // Душа полёта остаётся как была
    val SOUL_OF_FLIGHT: java.util.function.Supplier<Item> = registerItem("soul_of_flight") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    // БАГФИКС: Создаём крылья как кастомный объект ICurioItem, чтобы Curios мгновенно открыл слот на спине!
    val WINGS_OF_WIND: java.util.function.Supplier<Item> = registerItem("wings_of_wind") {
        object : Item(Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)), top.theillusivec4.curios.api.type.capability.ICurioItem {
            // Код Curios автоматически понимает, что этот предмет принадлежит слоту 'back'
        }
    }

    // Печать Иссушения (выпадает с Двуглавого Визер-скелета, нужна для крафта блока призыва)
    val WITHER_SEAL: Supplier<Item> = registerItem("wither_seal") {
        Item(Item.Properties().fireResistant().stacksTo(1).rarity(Rarity.RARE))
    }

    // Иссушённая кость (падает с обычных визер-скелетов с шансом 25%, нужна для Блока Печати)
    val WITHER_BONE: Supplier<Item> = registerItem("wither_bone") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    // Яйцо призыва Близнецов Иссушения
    val TWIN_WITHER_SKELETON_SPAWN_EGG: Supplier<Item> = registerItem("twin_wither_skeleton_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ru.rlyqaz.divinesouls.entity.ModEntities.TWIN_WITHER_SKELETON,
            0x141414,
            0x5A1A1A,
            Item.Properties()
        )
    }

    val MEADOW_SLIME_SPAWN_EGG: Supplier<Item> = registerItem("meadow_slime_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ru.rlyqaz.divinesouls.entity.ModEntities.MEADOW_SLIME,
            0xD9A426, // Основной цвет (насыщенный янтарно-жёлтый)
            0xFFE66D, // Цвет пятен (светлый медово-жёлтый)
            Item.Properties()
        )
    }

    val SANDY_CRAB_SPAWN_EGG: Supplier<Item> = registerItem("sandy_crab_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ru.rlyqaz.divinesouls.entity.ModEntities.SANDY_CRAB,
            0xD8B47C, // Основной цвет яйца (песчаный панцирь)
            0x8C583A, // Цвет крапинок (тёмно-охристые клешни)
            Item.Properties()
        )
    }

    val RAW_CRAB_MEAT: Supplier<Item> = registerItem("raw_crab_meat") {
        Item(
            Item.Properties().food(
                net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(2)
                    .saturationModifier(0.2f)
                    .build()
            )
        )
    }

    val COOKED_CRAB_MEAT: Supplier<Item> = registerItem("cooked_crab_meat") {
        Item(
            Item.Properties().food(
                net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(5)
                    .saturationModifier(0.6f)
                    .build()
            )
        )
    }

    val CAVE_GOBLIN_SPAWN_EGG: Supplier<Item> = registerItem("cave_goblin_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ru.rlyqaz.divinesouls.entity.ModEntities.CAVE_GOBLIN,
            0x4A6B3E,
            0x2D332B,
            Item.Properties()
        )
    }

    // Эктоплазма — хардмодный трофей с Болотного духа для активации портала Древнего города
    val ECTOPLASM: Supplier<Item> = registerItem("ectoplasm") {
        Item(Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE))
    }

    val SWAMP_SPIRIT_SPAWN_EGG: Supplier<Item> = registerItem("swamp_spirit_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ru.rlyqaz.divinesouls.entity.ModEntities.SWAMP_SPIRIT,
            0x27C4D6,
            0x0F3D4C,
            Item.Properties()
        )
    }

    val AWOKEN_WARDEN_SOUL: Supplier<Item> = registerItem("awoken_warden_soul") {
        Item(Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC))
    }

    // Жало осы — выпадает с Гигантской осы, используется для крафта отравленных стрел
    val WASP_STINGER: Supplier<Item> = registerItem("wasp_stinger") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    val GIANT_WASP_SPAWN_EGG: Supplier<Item> = registerItem("giant_wasp_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ru.rlyqaz.divinesouls.entity.ModEntities.GIANT_WASP,
            0xE3B41C,
            0x1F1B18,
            Item.Properties()
        )
    }

    // Ледяное ядро — выпадает с Ледяного элементаля, идёт в крафт Ледяного посоха
    val ICE_CORE: Supplier<Item> = registerItem("ice_core") {
        Item(Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON))
    }

    // Визуальный предмет ледяного осколка для рендера снаряда (можно не добавлять в креатив-вкладку)
    val ICE_SHARD_ITEM: Supplier<Item> = registerItem("ice_shard_item") {
        Item(Item.Properties())
    }

    val ICE_ELEMENTAL_SPAWN_EGG: Supplier<Item> = registerItem("ice_elemental_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ru.rlyqaz.divinesouls.entity.ModEntities.ICE_ELEMENTAL,
            0x7CD7F7,
            0x2B6CB0,
            Item.Properties()
        )
    }

    val JUNGLE_SPIDER_SPAWN_EGG: Supplier<Item> = registerItem("jungle_spider_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ru.rlyqaz.divinesouls.entity.ModEntities.JUNGLE_SPIDER,
            0x2D6A2E,
            0xB8E986,
            Item.Properties()
        )
    }

    val LIFE_CRYSTAL: Supplier<Item> = registerItem("life_crystal") {
        ru.rlyqaz.divinesouls.item.custom.HealthUpgradeItem(
            Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.RARE),
            healthGain = 2.0f,
            maxBonusHealthCap = 10.0f
        )
    }

    val LIFE_FRUIT: Supplier<Item> = registerItem("life_fruit") {
        ru.rlyqaz.divinesouls.item.custom.HealthUpgradeItem(
            Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC),
            healthGain = 2.0f,
            maxBonusHealthCap = 20.0f,
            requiredPreviousBonus = 10.0f,
            isEdibleFruit = true
        )
    }

    val DIVINE_HEART: Supplier<Item> = registerItem("divine_heart") {
        ru.rlyqaz.divinesouls.item.custom.HealthUpgradeItem(
            Item.Properties().fireResistant().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC),
            healthGain = 4.0f,
            maxBonusHealthCap = 40.0f,
            requiredPreviousBonus = 20.0f
        )
    }

    val MANA_CRYSTAL: Supplier<Item> = registerItem("mana_crystal") {
        ru.rlyqaz.divinesouls.item.custom.ManaUpgradeItem(
            Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.RARE),
            manaGain = 10,
            maxManaCap = 150
        )
    }

    val ASTRAL_STAR: Supplier<Item> = registerItem("astral_star") {
        ru.rlyqaz.divinesouls.item.custom.ManaUpgradeItem(
            Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC),
            manaGain = 10,
            maxManaCap = 200,
            requiredPreviousMana = 150
        )
    }

    val LIVING_BARK: Supplier<Item> = registerItem("living_bark") {
        ru.rlyqaz.divinesouls.item.custom.LivingBarkItem(
            Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)
        )
    }

    val FOREST_ENT_SPAWN_EGG: Supplier<Item> = registerItem("forest_ent_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ru.rlyqaz.divinesouls.entity.ModEntities.FOREST_ENT,
            0x4A3219,
            0x3B7A28,
            Item.Properties()
        )
    }

    val VOID_DRAGON_SPAWN_EGG: Supplier<Item> = registerItem("void_dragon_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.VOID_DRAGON,
            0x140E1C,
            0x9B30FF,
            Item.Properties()
        )
    }

    // Сенсорный клык (дроп со Скалкового ползуна -> центр Резонирующего ядра)
    val SENSOR_FANG: Supplier<Item> = registerItem("sensor_fang") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    // Скалковый хитин (дроп со Скалкового охотника -> углы Резонирующего ядра)
    val SCULK_CHITIN: Supplier<Item> = registerItem("sculk_chitin") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    // Резонирующий узел (угловой компонент активатора портала: Сенсорный клык + Эхо-осколки + Скалковый хитин)
    val RESONANT_NODE: Supplier<Item> = registerItem("resonant_node") {
        Item(Item.Properties().rarity(Rarity.RARE))
    }

    // Сердце Бездны (финальный активатор портала Древнего города)
    val ABYSSAL_HEART: Supplier<Item> = registerItem("abyssal_heart") {
        Item(Item.Properties().fireResistant().stacksTo(1).rarity(Rarity.EPIC))
    }

    val SCULK_CRAWLER_SPAWN_EGG: Supplier<Item> = registerItem("sculk_crawler_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.SCULK_CRAWLER,
            0x0B1E26,
            0x29DFEB,
            Item.Properties()
        )
    }

    val SCULK_STALKER_SPAWN_EGG: Supplier<Item> = registerItem("sculk_stalker_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.SCULK_STALKER,
            0x091318,
            0x18B5C4,
            Item.Properties()
        )
    }

    val UNICORN_HORN: Supplier<Item> = registerItem("unicorn_horn") {
        Item(Item.Properties().rarity(Rarity.RARE))
    }

    val UNICORN_SPAWN_EGG: Supplier<Item> = registerItem("unicorn_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.UNICORN,
            0xF8FAFC,
            0x93C5FD,
            Item.Properties()
        )
    }

    val ASTRAL_WANDERER_SPAWN_EGG: Supplier<Item> = registerItem("astral_wanderer_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.ASTRAL_WANDERER,
            0x38BDF8,
            0xFDE047,
            Item.Properties()
        )
    }

    val LAVA_GOLEM_SPAWN_EGG: Supplier<Item> = registerItem("lava_golem_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.LAVA_GOLEM,
            0x27272A,
            0xF97316,
            Item.Properties()
        )
    }

    val PURPUR_GUARDIAN_SPAWN_EGG: Supplier<Item> = registerItem("purpur_guardian_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.PURPUR_GUARDIAN,
            0xA855F7,
            0xE879F9,
            Item.Properties()
        )
    }

    // Астральная пыль (дроп с Астрального скитальца -> крафт Кристалла маны)
    val ASTRAL_DUST: Supplier<Item> = registerItem("astral_dust") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    // Осколок кристалла жизни (добывается из красных кристаллов на островах Энда -> крафт Кристалла жизни)
    val LIFE_CRYSTAL_SHARD: Supplier<Item> = registerItem("life_crystal_shard") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    // Яйцо призыва ванильного Иллюзора (добавляется в ванильную вкладку Яиц призыва)
    val ILLUSIONER_SPAWN_EGG: Supplier<Item> = registerItem("illusioner_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            { net.minecraft.world.entity.EntityType.ILLUSIONER },
            0x1E3A8A,
            0x94A3B8,
            Item.Properties()
        )
    }

    // Яйцо призыва ванильного Гиганта
    val GIANT_SPAWN_EGG: Supplier<Item> = registerItem("giant_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            { net.minecraft.world.entity.EntityType.GIANT },
            0x00AFAF,
            0x4C763B,
            Item.Properties()
        )
    }

    // Яйцо призыва ванильного Эндер-дракона
    val ENDER_DRAGON_SPAWN_EGG: Supplier<Item> = registerItem("ender_dragon_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            { net.minecraft.world.entity.EntityType.ENDER_DRAGON },
            0x161616,
            0xE079FA,
            Item.Properties()
        )
    }

    // Яйцо призыва ванильного Визера
    val WITHER_SPAWN_EGG: Supplier<Item> = registerItem("wither_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            { net.minecraft.world.entity.EntityType.WITHER },
            0x141414,
            0x4D5B64,
            Item.Properties()
        )
    }

    // Кузнечный шаблон улучшения незеритовой брони в броню Самоцвета Энда
    val END_CRYSTAL_UPGRADE_SMITHING_TEMPLATE: Supplier<Item> = registerItem("end_crystal_upgrade_smithing_template") {
        net.minecraft.world.item.SmithingTemplateItem(
            net.minecraft.network.chat.Component.translatable("item.divinesouls.smithing_template.end_crystal_upgrade.applies_to")
                .withStyle(net.minecraft.ChatFormatting.BLUE),
            net.minecraft.network.chat.Component.translatable("item.divinesouls.smithing_template.end_crystal_upgrade.ingredients")
                .withStyle(net.minecraft.ChatFormatting.BLUE),
            net.minecraft.network.chat.Component.translatable("upgrade.divinesouls.end_crystal_upgrade")
                .withStyle(net.minecraft.ChatFormatting.GRAY),
            net.minecraft.network.chat.Component.translatable("item.divinesouls.smithing_template.end_crystal_upgrade.base_slot_description"),
            net.minecraft.network.chat.Component.translatable("item.divinesouls.smithing_template.end_crystal_upgrade.additions_slot_description"),
            listOf(
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_armor_slot_helmet"),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_armor_slot_chestplate"),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_armor_slot_leggings"),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_armor_slot_boots")
            ),
            listOf(
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_slot_diamond")
            )
        )
    }

    // 1. Базовый корпус искателя (как в Calamity) — остаётся до 64
    val LOCATOR_CORE: Supplier<Item> = registerItem("locator_core") {
        Item(Item.Properties().rarity(Rarity.COMMON))
    }

    // 2. Компас Древнего города (многоразовый, настраивается ПКМ на ближайший Древний город)
    val ANCIENT_CITY_LOCATOR: Supplier<Item> = registerItem("ancient_city_locator") {
        ru.rlyqaz.divinesouls.item.custom.AncientCityCompassItem(
            Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
        )
    }

    // 3. Искатель Болота (Эссенция Незера + грязь вокруг ядра) — стак до 16
    val SWAMP_LOCATOR: Supplier<Item> = registerItem("swamp_locator") {
        ru.rlyqaz.divinesouls.item.custom.SingleUseLocatorItem(
            properties = Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
            tooltipKey = "tooltip.divinesouls.swamp_locator",
            biomeTag = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.BIOME,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "swamp_locator")
            )
        )
    }

    // 4. Искатель Города Энда (4 Пурпурных блока по углам + 4 Самоцвета Энда крестом вокруг ядра) — стак до 16
    val END_CITY_LOCATOR: Supplier<Item> = registerItem("end_city_locator") {
        ru.rlyqaz.divinesouls.item.custom.SingleUseLocatorItem(
            properties = Item.Properties().stacksTo(16).rarity(Rarity.RARE),
            tooltipKey = "tooltip.divinesouls.end_city_locator",
            structureTag = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.STRUCTURE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "end_city_locator")
            )
        )
    }

    // 5. Искатель камер испытаний (Светокамень крестом + Медные блоки по углам вокруг ядра -> после входа в Незер)
    val TRIAL_CHAMBERS_LOCATOR: Supplier<Item> = registerItem("trial_chambers_locator") {
        ru.rlyqaz.divinesouls.item.custom.SingleUseLocatorItem(
            properties = Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
            tooltipKey = "tooltip.divinesouls.trial_chambers_locator",
            structureTag = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.STRUCTURE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "trial_chambers_locator")
            )
        )
    }

    // 6. Искатель адской крепости (Почва душ крестом + Адские кирпичи по углам вокруг ядра)
    val FORTRESS_LOCATOR: Supplier<Item> = registerItem("fortress_locator") {
        ru.rlyqaz.divinesouls.item.custom.SingleUseLocatorItem(
            properties = Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
            tooltipKey = "tooltip.divinesouls.fortress_locator",
            structureTag = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.STRUCTURE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "fortress_locator")
            )
        )
    }

    // 7. Искатель бастиона (8 незеритовых ломов вокруг ядра)
    val BASTION_LOCATOR: Supplier<Item> = registerItem("bastion_locator") {
        ru.rlyqaz.divinesouls.item.custom.SingleUseLocatorItem(
            properties = Item.Properties().stacksTo(16).rarity(Rarity.RARE),
            tooltipKey = "tooltip.divinesouls.bastion_locator",
            structureTag = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.STRUCTURE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "bastion_locator")
            )
        )
    }

    // Рудный абиссалит (добывается из Руды Абиссалита, переплавляется в Слиток Абиссалита)
    val RAW_ABYSSAL_ORE: Supplier<Item> = registerItem("raw_abyssal_ore") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    // Слиток Абиссалита (переплавка Рудного абиссалита -> Блок Абиссалита)
    val ABYSSAL_INGOT: Supplier<Item> = registerItem("abyssal_ingot") {
        Item(Item.Properties().rarity(Rarity.RARE))
    }

    // Эссенция Бездны (дроп с Тени Бездны -> крафт Механического ядра Иссушения)
    val ABYSS_ESSENCE: Supplier<Item> = registerItem("abyss_essence") {
        Item(Item.Properties().rarity(Rarity.RARE))
    }

    // Яйцо призыва Тени Бездны
    val ABYSSAL_SHADOW_SPAWN_EGG: Supplier<Item> = registerItem("abyssal_shadow_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.ABYSSAL_SHADOW,
            0x0B132B,
            0x3A86FF,
            Item.Properties()
        )
    }

    // Спора Бездны (дроп со Споровика Бездны -> крафт апгрейда Живой коры)
    val ABYSSAL_SPORE: Supplier<Item> = registerItem("abyssal_spore") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    // Яйцо призыва Споровика Бездны
    val ABYSSAL_SPORELING_SPAWN_EGG: Supplier<Item> = registerItem("abyssal_sporeling_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.ABYSSAL_SPORELING,
            0x4A1D6E,
            0xE040FB,
            Item.Properties()
        )
    }

    // Живой мицелий (дроп с Грибного скитальца -> крафт апгрейда Живой коры)
    val LIVING_MYCELIUM: Supplier<Item> = registerItem("living_mycelium") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    // Яйцо призыва Грибного скитальца
    val ABYSSAL_WALKER_SPAWN_EGG: Supplier<Item> = registerItem("abyssal_walker_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.ABYSSAL_WALKER,
            0x2B193D,
            0x9C27B0,
            Item.Properties()
        )
    }

    val MYCELIAL_BARK: Supplier<Item> = registerItem("mycelial_bark") {
        ru.rlyqaz.divinesouls.item.custom.MycelialBarkItem(
            Item.Properties().stacksTo(1).rarity(Rarity.RARE)
        )
    }

    // Мембрана Бездны (будущий дроп с Парящего ската Бездны)
    val ABYSSAL_MEMBRANE: Supplier<Item> = registerItem("abyssal_membrane") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    // Яйцо призыва Парящего ската Бездны
    val ABYSSAL_RAY_SPAWN_EGG: Supplier<Item> = registerItem("abyssal_ray_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.ABYSSAL_RAY,
            0x0F172A,
            0x38BDF8,
            Item.Properties()
        )
    }

    val RAW_RAY_MEAT: Supplier<Item> = registerItem("raw_ray_meat") {
        Item(
            Item.Properties().food(
                net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(3)
                    .saturationModifier(0.3f)
                    .effect(
                        { net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONFUSION, 80, 0) },
                        0.15f
                    )
                    .build()
            )
        )
    }

    val COOKED_RAY_MEAT: Supplier<Item> = registerItem("cooked_ray_meat") {
        Item(
            Item.Properties().food(
                net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(8)
                    .saturationModifier(0.8f)
                    .build()
            )
        )
    }

    // Яйцо призыва Мех-Визера
    val MECHA_WITHER_SPAWN_EGG: Supplier<Item> = registerItem("mecha_wither_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.MECHA_WITHER,
            0x1E293B,
            0xEF4444,
            Item.Properties()
        )
    }

    // Механическая душа (100% дроп с Мех-Визера -> призывалка финального босса Бездны)
    val MECHA_SOUL: Supplier<Item> = registerItem("mecha_soul") {
        Item(Item.Properties().fireResistant().rarity(Rarity.EPIC))
    }

    // Расплавленное сердце (дроп с Лавового голема после победы над Мех-Визером)
    val MOLTEN_HEART: Supplier<Item> = registerItem("molten_heart") {
        Item(Item.Properties().fireResistant().rarity(Rarity.RARE))
    }

    // Искатель джунглей (Слитки абиссалита по углам + Лианы крестом + Ядро искателя)
    val JUNGLE_LOCATOR: Supplier<Item> = registerItem("jungle_locator") {
        ru.rlyqaz.divinesouls.item.custom.SingleUseLocatorItem(
            properties = Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
            tooltipKey = "tooltip.divinesouls.jungle_locator",
            biomeTag = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.BIOME,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jungle_locator")
            )
        )
    }

    // Рудный виридит (добывается из Виридитовой руды)
    val RAW_VIRIDITE: Supplier<Item> = registerItem("raw_viridite") {
        Item(Item.Properties().rarity(Rarity.RARE))
    }

    // Слиток виридита (переплавка Рудного виридита)
    val VIRIDITE_INGOT: Supplier<Item> = registerItem("viridite_ingot") {
        Item(Item.Properties().rarity(Rarity.RARE))
    }

    // Сплав Флорабис (ковка на наковальне: Слиток абиссалита + Слиток виридита)
    val FLORABYSS_ALLOY: Supplier<Item> = registerItem("florabyss_alloy") {
        Item(Item.Properties().rarity(Rarity.EPIC))
    }

    // Чешуя василиска (дроп с Древнего василиска в пробуждённых джунглях)
    val BASILISK_SCALE: Supplier<Item> = registerItem("basilisk_scale") {
        Item(Item.Properties().rarity(Rarity.RARE))
    }

    // Яйцо призыва Древнего василиска
    val JUNGLE_BASILISK_SPAWN_EGG: Supplier<Item> = registerItem("jungle_basilisk_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.JUNGLE_BASILISK,
            0x14532D,
            0x4ADE80,
            Item.Properties()
        )
    }

    // Эгида василиска (9 чешуй василиска -> иммунитет к яду/иссушению + барьер маны до 25%)
    val BASILISK_AEGIS: Supplier<Item> = registerItem("basilisk_aegis") {
        ru.rlyqaz.divinesouls.item.custom.BasiliskAegisItem(
            Item.Properties().fireResistant().stacksTo(1).rarity(Rarity.EPIC)
        )
    }

    // Осквернённый крест (вставляется в рамку Алтаря Дьявола в Усопших землях и переворачивается)
    val PROFANED_CROSS: Supplier<Item> = registerItem("profaned_cross") {
        Item(Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant())
    }

    // Пепельный компас (указывает в Бездне направление к ближайшему Алтарю Дьявола в Усопших землях)
    val ASHEN_COMPASS: Supplier<Item> = registerItem("ashen_compass") {
        Item(Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant())
    }

    // Яйцо призыва Демона Незера
    val NETHER_DEMON_SPAWN_EGG: Supplier<Item> = registerItem("nether_demon_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.NETHER_DEMON,
            0x450A0A,
            0xF97316,
            Item.Properties()
        )
    }

    // Виридитовая стрела (мягкая самонаводка на ближайшего врага в конусе полёта)
    val VIRIDITE_ARROW: Supplier<Item> = registerItem("viridite_arrow") {
        ru.rlyqaz.divinesouls.item.custom.ViriditeArrowItem(Item.Properties().rarity(Rarity.RARE))
    }

    // Обойма Флорабис (вмещает до 8 стрел одного типа, набивается на верстаке когда пуста)
    val FLORABYSS_MAGAZINE: Supplier<Item> = registerItem("florabyss_magazine") {
        ru.rlyqaz.divinesouls.item.custom.FlorabyssMagazineItem(
            Item.Properties()
                .stacksTo(1)
                .component(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 16)
                .rarity(Rarity.EPIC)
                .fireResistant()
        )
    }

    // Яйцо призыва Падшего Серафима
    val FALLEN_SERAPH_SPAWN_EGG: Supplier<Item> = registerItem("fallen_seraph_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.FALLEN_SERAPH,
            0x2B0909,
            0xF59E0B,
            Item.Properties()
        )
    }

    // Душа Серафима (100% трофей с Падшего Серафима -> крафт активатора портала в Insomnia)
    val SERAPH_SOUL: Supplier<Item> = registerItem("seraph_soul") {
        Item(Item.Properties().fireResistant().rarity(Rarity.EPIC))
    }

    // Кузнечный шаблон Обогащённого абиссалита (100% трофей с Падшего Серафима)
    val ENRICHED_ABYSSALITE_UPGRADE_SMITHING_TEMPLATE: Supplier<Item> = registerItem("enriched_abyssalite_upgrade_smithing_template") {
        net.minecraft.world.item.SmithingTemplateItem(
            net.minecraft.network.chat.Component.translatable("item.divinesouls.smithing_template.enriched_abyssalite_upgrade.applies_to")
                .withStyle(net.minecraft.ChatFormatting.BLUE),
            net.minecraft.network.chat.Component.translatable("item.divinesouls.smithing_template.enriched_abyssalite_upgrade.ingredients")
                .withStyle(net.minecraft.ChatFormatting.BLUE),
            net.minecraft.network.chat.Component.translatable("upgrade.divinesouls.enriched_abyssalite_upgrade")
                .withStyle(net.minecraft.ChatFormatting.GRAY),
            net.minecraft.network.chat.Component.translatable("item.divinesouls.smithing_template.enriched_abyssalite_upgrade.base_slot_description"),
            net.minecraft.network.chat.Component.translatable("item.divinesouls.smithing_template.enriched_abyssalite_upgrade.additions_slot_description"),
            listOf(
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_armor_slot_helmet"),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_armor_slot_chestplate"),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_armor_slot_leggings"),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_armor_slot_boots")
            ),
            listOf(
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_slot_ingot")
            )
        )
    }

    // Падшая душа (редкий дроп с Падшего апостола в Усопших землях -> центр блока рамки портала Insomnia)
    val FALLEN_SOUL: Supplier<Item> = registerItem("fallen_soul") {
        Item(Item.Properties().fireResistant().rarity(Rarity.RARE))
    }

    // Яйцо призыва Падшего апостола
    val FALLEN_APOSTLE_SPAWN_EGG: Supplier<Item> = registerItem("fallen_apostle_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.FALLEN_APOSTLE,
            0x1E1B24,
            0x38BDF8,
            Item.Properties()
        )
    }

    // Сгусток Бездны (5 слитков абиссалита + 4 эссенции Бездны -> Ядро Мех-Визера и Ключ полуночника)
    val ABYSSAL_CLOT: Supplier<Item> = registerItem("abyssal_clot") {
        Item(Item.Properties().rarity(Rarity.RARE))
    }

    // Демонический пепел (дроп с Демонов Незера -> крестом в Пепел душ)
    val DEMONIC_ASH: Supplier<Item> = registerItem("demonic_ash") {
        Item(Item.Properties().fireResistant().rarity(Rarity.UNCOMMON))
    }

    // Адский осколок трезубца (редкий дроп с Демона Незера -> апгрейд и починка Адских вил)
    val INFERNAL_TRIDENT_SHARD: Supplier<Item> = registerItem("infernal_trident_shard") {
        Item(Item.Properties().fireResistant().rarity(Rarity.EPIC))
    }

    val NETHERITE_TEMPLATE_SHARD: Supplier<Item> = registerItem("netherite_template_shard") {
        Item(Item.Properties().fireResistant())
    }

    // Осколок кошмара (дроп с Abyssal Lurker на нижних слоях пещер после Серафима -> крестом в Ключ полуночника)
    val NIGHTMARE_SHARD: Supplier<Item> = registerItem("nightmare_shard") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    // Ключ полуночника (бесконечный активатор портала в измерение Insomnia)
    val MIDNIGHT_KEY: Supplier<Item> = registerItem("midnight_key") {
        ru.rlyqaz.divinesouls.item.custom.MidnightKeyItem(Item.Properties().fireResistant().stacksTo(1).rarity(Rarity.EPIC))
    }

    // Яйцо призыва Abyssal Lurker
    val ABYSSAL_LURKER_SPAWN_EGG: Supplier<Item> = registerItem("abyssal_lurker_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.ABYSSAL_LURKER,
            0x0B0E17,
            0x7E22CE,
            Item.Properties()
        )
    }

    // Рудный сомнит (добывается из Сомнитовой руды в Insomnia)
    val RAW_SOMNITE: Supplier<Item> = registerItem("raw_somnite") {
        Item(Item.Properties().rarity(Rarity.RARE))
    }

    // Слиток сомнита (переплавка Рудного сомнита)
    val SOMNITE_INGOT: Supplier<Item> = registerItem("somnite_ingot") {
        Item(Item.Properties().rarity(Rarity.RARE))
    }

    // Слиток обогащённого абиссалита (4 слитка абиссалита + 4 слитка сомнита)
    val ENRICHED_ABYSSALITE_INGOT: Supplier<Item> = registerItem("enriched_abyssalite_ingot") {
        Item(Item.Properties().rarity(Rarity.EPIC).fireResistant())
    }
    val ENRICHED_ABYSSALITE_NUGGET: Supplier<Item> = registerItem("enriched_abyssalite_nugget") {
        Item(Item.Properties().rarity(Rarity.EPIC).fireResistant())
    }
    val ONEIRITE: Supplier<Item> = registerItem("oneirite") {
        Item(Item.Properties().rarity(Rarity.EPIC).fireResistant())
    }
    val ONEIRITE_CLUSTER: Supplier<Item> = registerItem("oneirite_cluster") {
        Item(Item.Properties().rarity(Rarity.EPIC).fireResistant())
    }
    val ONEIRITE_UPGRADE_SMITHING_TEMPLATE: Supplier<Item> = registerItem("oneirite_upgrade_smithing_template") {
        net.minecraft.world.item.SmithingTemplateItem(
            net.minecraft.network.chat.Component.translatable("item.divinesouls.smithing_template.oneirite_upgrade.applies_to").withStyle(net.minecraft.ChatFormatting.AQUA),
            net.minecraft.network.chat.Component.translatable("item.divinesouls.smithing_template.oneirite_upgrade.ingredients").withStyle(net.minecraft.ChatFormatting.AQUA),
            net.minecraft.network.chat.Component.translatable("upgrade.divinesouls.oneirite_upgrade").withStyle(net.minecraft.ChatFormatting.GRAY),
            net.minecraft.network.chat.Component.translatable("item.divinesouls.smithing_template.oneirite_upgrade.base_slot_description"),
            net.minecraft.network.chat.Component.translatable("item.divinesouls.smithing_template.oneirite_upgrade.additions_slot_description"),
            listOf(
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_slot_sword"),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_slot_pickaxe"),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_slot_axe"),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_slot_shovel"),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_slot_hoe")
            ),
            listOf(net.minecraft.resources.ResourceLocation.withDefaultNamespace("item/empty_slot_diamond"))
        )
    }

    // Скалковый панцирь (промежуточный защитный талисман Хардмода -> центр Эгиды василиска)
    val SCULK_SHELL: Supplier<Item> = registerItem("sculk_shell") {
        ru.rlyqaz.divinesouls.item.custom.SculkShellItem(Item.Properties().stacksTo(1).rarity(Rarity.RARE))
    }

    // Сланцевая пластина (дроп с Глубинного панцирника -> крестом в крафт Скалкового панциря)
    val DEEPSLATE_PLATE: Supplier<Item> = registerItem("deepslate_plate") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    // Яйцо призыва Глубинного панцирника
    val DEEPSLATE_ARMADILLO_SPAWN_EGG: Supplier<Item> = registerItem("deepslate_armadillo_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.DEEPSLATE_ARMADILLO,
            0x27272A,
            0x64748B,
            Item.Properties()
        )
    }

    val RAW_MIDNIGHT_VENISON: Supplier<Item> = registerItem("raw_midnight_venison") {
        Item(
            Item.Properties().food(
                net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(4)
                    .saturationModifier(0.35f)
                    .build()
            )
        )
    }
    val COOKED_MIDNIGHT_VENISON: Supplier<Item> = registerItem("cooked_midnight_venison") {
        Item(
            Item.Properties().food(
                net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(9)
                    .saturationModifier(0.9f)
                    .effect({ net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 200, 0) }, 1.0f)
                    .build()
            )
        )
    }
    val ABYSSAL_STEW: Supplier<Item> = registerItem("abyssal_stew") {
        Item(
            Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.UNCOMMON)
                .food(
                    net.minecraft.world.food.FoodProperties.Builder()
                        .nutrition(8)
                        .saturationModifier(0.8f)
                        .usingConvertsTo(net.minecraft.world.item.Items.BOWL)
                        .effect({ net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 1200, 0) }, 1.0f)
                        .effect({ net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 160, 0) }, 1.0f)
                        .alwaysEdible()
                        .build()
                )
        )
    }

    val MIDNIGHT_STAG_SPAWN_EGG: Supplier<Item> = registerItem("midnight_stag_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.MIDNIGHT_STAG,
            0x2E1A47,
            0x38BDF8,
            Item.Properties()
        )
    }

    val DREAM_PAW: Supplier<Item> = registerItem("dream_paw") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }
    val SOMNI_HOPPER_SPAWN_EGG: Supplier<Item> = registerItem("somni_hopper_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.SOMNI_HOPPER,
            0x6B3FA0,
            0x67E8F9,
            Item.Properties()
        )
    }

    val MONUMENT_LOCATOR: Supplier<Item> = registerItem("monument_locator") {
        ru.rlyqaz.divinesouls.item.custom.SingleUseLocatorItem(
            properties = Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
            tooltipKey = "tooltip.divinesouls.monument_locator",
            structureTag = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.STRUCTURE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "monument_locator")
            )
        )
    }

    val FIEND_HORN: Supplier<Item> = registerItem("fiend_horn") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }
    val FIEND_SPAWN_EGG: Supplier<Item> = registerItem("fiend_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.FIEND,
            0x180C26,
            0xE11D48,
            Item.Properties()
        )
    }

    val NIGHTMARE_SPITTER_SPAWN_EGG: Supplier<Item> = registerItem("nightmare_spitter_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.NIGHTMARE_SPITTER,
            0x2E1065,
            0xE879F9,
            Item.Properties()
        )
    }

    val NIGHTMARE_GLOB: Supplier<Item> = registerItem("nightmare_glob") {
        Item(Item.Properties().rarity(Rarity.UNCOMMON))
    }

    val MIDNIGHT_STICK: Supplier<Item> = registerItem("midnight_stick") {
        Item(Item.Properties())
    }

    val TWILIGHT_ALLEY_LOCATOR: Supplier<Item> = registerItem("twilight_alley_locator") {
        ru.rlyqaz.divinesouls.item.custom.SingleUseLocatorItem(
            properties = Item.Properties().stacksTo(16).rarity(Rarity.RARE),
            tooltipKey = "tooltip.divinesouls.twilight_alley_locator",
            structureTag = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.STRUCTURE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "twilight_alley_locator")
            )
        )
    }
    val TWINS_SIGIL: Supplier<Item> = registerItem("twins_sigil") {
        ru.rlyqaz.divinesouls.item.custom.BossSummonRelicItem(
            Item.Properties().durability(3).rarity(Rarity.EPIC).fireResistant(),
            { NIGHTMARE_GLOB.get() }
        )
    }

    val SOMNITE_NUGGET: Supplier<Item> = registerItem("somnite_nugget") {
        Item(Item.Properties())
    }

    val LEFT_TWIN_SOUL: Supplier<Item> = registerItem("left_twin_soul") {
        Item(Item.Properties().rarity(Rarity.EPIC).fireResistant())
    }
    val RIGHT_TWIN_SOUL: Supplier<Item> = registerItem("right_twin_soul") {
        Item(Item.Properties().rarity(Rarity.EPIC).fireResistant())
    }
    val TWINS_SOUL: Supplier<Item> = registerItem("twins_soul") {
        Item(Item.Properties().rarity(Rarity.EPIC).fireResistant())
    }

    val TWILIGHT_TWIN_AXE_SPAWN_EGG: Supplier<Item> = registerItem("twilight_twin_axe_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.TWILIGHT_TWIN_AXE,
            0x2A0815,
            0xF43F5E,
            Item.Properties()
        )
    }
    val TWILIGHT_TWIN_BOW_SPAWN_EGG: Supplier<Item> = registerItem("twilight_twin_bow_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.TWILIGHT_TWIN_BOW,
            0x0B192C,
            0x38BDF8,
            Item.Properties()
        )
    }

    val PHANTOM_PLASMA: Supplier<Item> = registerItem("phantom_plasma") {
        Item(Item.Properties().rarity(Rarity.RARE).fireResistant())
    }
    val SPECTRAL_KNIGHT_SPAWN_EGG: Supplier<Item> = registerItem("spectral_knight_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.SPECTRAL_KNIGHT,
            0x1E1B4B,
            0x38BDF8,
            Item.Properties()
        )
    }

    val DREAMER_CALL: Supplier<Item> = registerItem("dreamer_call") {
        ru.rlyqaz.divinesouls.item.custom.DreamerCallItem(
            Item.Properties().durability(4).rarity(Rarity.EPIC).fireResistant()
        )
    }
    val DREAMER_SOUL: Supplier<Item> = registerItem("dreamer_soul") {
        Item(Item.Properties().rarity(Rarity.EPIC).fireResistant())
    }
    val ASTRAL_KEY: Supplier<Item> = registerItem("astral_key") {
        ru.rlyqaz.divinesouls.item.custom.AstralKeyItem(
            Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()
        )
    }
    val AETHER: Supplier<Item> = registerItem("aether") {
        Item(Item.Properties().rarity(Rarity.RARE).fireResistant())
    }
    val ASTRAL_RIME: Supplier<Item> = registerItem("astral_rime") {
        Item(Item.Properties().rarity(Rarity.RARE).fireResistant())
    }
    val PRIMORDIAL_SHARD: Supplier<Item> = registerItem("primordial_shard") {
        Item(Item.Properties().rarity(Rarity.RARE).fireResistant())
    }
    val STARLIGHT_SHARD: Supplier<Item> = registerItem("starlight_shard") {
        Item(Item.Properties().rarity(Rarity.RARE).fireResistant())
    }
    val CREATION_FRAGMENT: Supplier<Item> = registerItem("creation_fragment") {
        Item(Item.Properties().rarity(Rarity.EPIC).fireResistant())
    }
    val CREATION_HEART: Supplier<Item> = registerItem("creation_heart") {
        ru.rlyqaz.divinesouls.item.custom.BossSummonRelicItem(
            Item.Properties().durability(2).rarity(Rarity.EPIC).fireResistant(),
            { CREATION_FRAGMENT.get() }
        )
    }
    val DIVINE_SOUL: Supplier<Item> = registerItem("divine_soul") {
        Item(Item.Properties().rarity(Rarity.EPIC).fireResistant())
    }
    val SOUL_OF_CREATION: Supplier<Item> = registerItem("soul_of_creation") {
        ru.rlyqaz.divinesouls.item.custom.SoulOfCreationItem(
            Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()
        )
    }
    val PHANTOM_WINGS: Supplier<Item> = registerItem("phantom_wings") {
        object : Item(Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()),
            top.theillusivec4.curios.api.type.capability.ICurioItem {
            override fun appendHoverText(
                stack: net.minecraft.world.item.ItemStack,
                context: TooltipContext,
                tooltipComponents: MutableList<net.minecraft.network.chat.Component>,
                tooltipFlag: net.minecraft.world.item.TooltipFlag
            ) {
                tooltipComponents.add(
                    net.minecraft.network.chat.Component.translatable("tooltip.divinesouls.phantom_wings_1")
                        .withStyle(net.minecraft.ChatFormatting.AQUA)
                )
                tooltipComponents.add(
                    net.minecraft.network.chat.Component.translatable("tooltip.divinesouls.phantom_wings_2")
                        .withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE)
                )
                super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
            }
        }
    }

    val DREAMER_SPAWN_EGG: Supplier<Item> = registerItem("dreamer_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.DREAMER,
            0x1E1B4B,
            0xC084FC,
            Item.Properties()
        )
    }
    val AETHER_DRIFTER_SPAWN_EGG: Supplier<Item> = registerItem("aether_drifter_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.AETHER_DRIFTER,
            0x7DD3FC,
            0xFDE047,
            Item.Properties()
        )
    }
    val STARLIGHT_WEAVER_SPAWN_EGG: Supplier<Item> = registerItem("starlight_weaver_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.STARLIGHT_WEAVER,
            0x581C87,
            0x7DD3FC,
            Item.Properties()
        )
    }
    val ASTRAL_COLOSSUS_SPAWN_EGG: Supplier<Item> = registerItem("astral_colossus_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ModEntities.ASTRAL_COLOSSUS,
            0x18142C,
            0xFDE047,
            Item.Properties()
        )
    }
    val PRIMORDIAL_OPHANIM_SPAWN_EGG: Supplier<Item> = registerItem("primordial_ophanim_spawn_egg") {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.PRIMORDIAL_OPHANIM, 0xFDE047, 0x38BDF8, Item.Properties())
    }

    // Зачарованный мешочек с редкими сокровищными книгами чар (дроп в сокровищницах и данжах)
    val ENCHANTED_POUCH: Supplier<Item> = registerItem("enchanted_pouch") {
        ru.rlyqaz.divinesouls.item.custom.EnchantedPouchItem(
            Item.Properties().stacksTo(16).rarity(Rarity.RARE)
        )
    }

    // Ведро с вязкой Пепельной смолой
    val ASHEN_TAR_BUCKET: Supplier<Item> = registerItem("ashen_tar_bucket") {
        net.minecraft.world.item.BucketItem(
            ru.rlyqaz.divinesouls.fluid.ModFluids.ASHEN_TAR_SOURCE.get(),
            Item.Properties().craftRemainder(net.minecraft.world.item.Items.BUCKET).stacksTo(1).rarity(Rarity.UNCOMMON)
        )
    }

    // Реестр сериализаторов кастомных рецептов (набивка Обоймы Флорабис)
    val RECIPE_SERIALIZERS: DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<*>> =
        DeferredRegister.create(net.minecraft.core.registries.Registries.RECIPE_SERIALIZER, DivineSoulsMod.MOD_ID)

    val MAGAZINE_RELOAD_SERIALIZER: Supplier<net.minecraft.world.item.crafting.RecipeSerializer<ru.rlyqaz.divinesouls.item.custom.MagazineReloadRecipe>> =
        RECIPE_SERIALIZERS.register("magazine_reload", ru.rlyqaz.divinesouls.item.custom.MagazineReloadRecipe.SERIALIZER)

    val AETHER_FINCH_SPAWN_EGG: Supplier<Item> = REGISTRY.register("aether_finch_spawn_egg", Supplier {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ru.rlyqaz.divinesouls.entity.ModEntities.AETHER_FINCH,
            0x7DD3FC,
            0xFDE047,
            Item.Properties()
        )
    })
    val MIMIC_SPAWN_EGG: Supplier<Item> = REGISTRY.register("mimic_spawn_egg", Supplier {
        net.neoforged.neoforge.common.DeferredSpawnEggItem(
            ru.rlyqaz.divinesouls.entity.ModEntities.MIMIC,
            0x8A5A2B,
            0xD93848,
            Item.Properties()
        )
    })
    fun register(eventBus: IEventBus) {
        RECIPE_SERIALIZERS.register(eventBus)
    }
}
