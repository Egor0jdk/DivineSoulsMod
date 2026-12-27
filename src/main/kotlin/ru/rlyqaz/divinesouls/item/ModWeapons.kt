package ru.rlyqaz.divinesouls.item

import net.minecraft.world.item.*
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.DivineSoulsMod
import java.util.function.Supplier

/** ModWeapons — Регистратор всего оружия ближнего и дальнего боя, щитов и посохов */
object ModWeapons {
    private val REGISTRY: DeferredRegister.Items = DivineSoulsMod.ITEMS

    // --- КРИСТАЛЬНЫЙ ТИР ЭНДА (END CRYSTAL TIER) ---

    // Кристальный меч: 3 (модификатор меча) + 7 (базовый урон материала) = 10 единиц (плюс 1 рука = 11 общего урона!)
    val END_CRYSTAL_SWORD: Supplier<Item> = registerWeapon("end_crystal_sword") {
        SwordItem(ModItemTier.END_CRYSTAL, Item.Properties().fireResistant().rarity(Rarity.RARE).attributes(
            SwordItem.createAttributes(ModItemTier.END_CRYSTAL, 3f, -2.4f)
        ))
    }

    // Кристальная кирка: Урон 8
    val END_CRYSTAL_PICKAXE: Supplier<Item> = registerWeapon("end_crystal_pickaxe") {
        PickaxeItem(ModItemTier.END_CRYSTAL, Item.Properties().fireResistant().rarity(Rarity.RARE).attributes(
            PickaxeItem.createAttributes(ModItemTier.END_CRYSTAL, 1f, -2.8f)
        ))
    }

    // Кристальный топор: Урон 12
    val END_CRYSTAL_AXE: Supplier<Item> = registerWeapon("end_crystal_axe") {
        AxeItem(ModItemTier.END_CRYSTAL, Item.Properties().fireResistant().rarity(Rarity.RARE).attributes(
            AxeItem.createAttributes(ModItemTier.END_CRYSTAL, 5f, -3.0f)
        ))
    }

    // Кристальная лопата: Урон 8.5
    val END_CRYSTAL_SHOVEL: Supplier<Item> = registerWeapon("end_crystal_shovel") {
        ShovelItem(ModItemTier.END_CRYSTAL, Item.Properties().fireResistant().rarity(Rarity.RARE).attributes(
            ShovelItem.createAttributes(ModItemTier.END_CRYSTAL, 1.5f, -3.0f)
        ))
    }

    // Кристальная мотыга: 1 урон (-7f + 7f + 1 = 1) и 5 скорость атаки (4.0 + 1.0f = 5)
    val END_CRYSTAL_HOE: Supplier<Item> = registerWeapon("end_crystal_hoe") {
        HoeItem(ModItemTier.END_CRYSTAL, Item.Properties().fireResistant().rarity(Rarity.RARE).attributes(
            HoeItem.createAttributes(ModItemTier.END_CRYSTAL, -7f, 1.0f)
        ))
    }

    // Кристальный щит Энда (для тарана при рывке на Элитрах)
    val END_CRYSTAL_SHIELD: Supplier<Item> = registerWeapon("end_crystal_shield") {
        object : ShieldItem(Item.Properties().fireResistant().durability(1008).rarity(Rarity.RARE)) {
            override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean {
                return repair.`is`(ru.rlyqaz.divinesouls.block.ModBlocks.END_WOOD_PLANKS.get().asItem())
            }
        }
    }

    // Огненный Лук из DivineRPG
    val FIRE_BOW: Supplier<Item> = registerWeapon("fire_bow") {
        ru.rlyqaz.divinesouls.item.custom.FireBowItem(Item.Properties().fireResistant().durability(584).rarity(net.minecraft.world.item.Rarity.RARE))
    }

    // --- ОРУЖИЕ БОССОВ И МИНИ-БОССОВ ---

    // Булава Скорби: 10 (бонус) + 4 (базовый урон незерита) + 1 (рука) = 15 общего урона, перезарядка ~2.2 сек (-3.55f)
    val WITHER_MACE: Supplier<Item> = registerWeapon("wither_mace") {
        object : SwordItem(
            Tiers.NETHERITE,
            Item.Properties().fireResistant()
                .durability(1200)
                .rarity(Rarity.EPIC)
                .attributes(
                    SwordItem.createAttributes(Tiers.NETHERITE, 10, -3.55f)
                )
        ) {
            override fun postHurtEnemy(
                stack: ItemStack,
                target: net.minecraft.world.entity.LivingEntity,
                attacker: net.minecraft.world.entity.LivingEntity
            ) {
                target.addEffect(
                    net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.WITHER,
                        80,
                        1
                    )
                )
                super.postHurtEnemy(stack, target, attacker)
            }
        }
    }

    // Дубинка с каменными шипами: аналог каменного топора (9 урона, скорость 0.8), лёгкое отбрасывание и 30% шанс замедления
    val SPIKED_STONE_CLUB: Supplier<Item> = registerWeapon("spiked_stone_club") {
        object : SwordItem(
            Tiers.STONE,
            Item.Properties()
                .durability(160)
                .attributes(
                    SwordItem.createAttributes(Tiers.STONE, 7, -3.2f)
                )
        ) {
            override fun postHurtEnemy(
                stack: ItemStack,
                target: net.minecraft.world.entity.LivingEntity,
                attacker: net.minecraft.world.entity.LivingEntity
            ) {
                // Лёгкое дополнительное отбрасывание
                val look = attacker.lookAngle
                target.knockback(0.35, -look.x, -look.z)

                // 30% шанс оглушить (Замедление I на 2 секунды)
                if (attacker.random.nextFloat() < 0.30f) {
                    target.addEffect(
                        net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,
                            40,
                            0
                        )
                    )
                }
                super.postHurtEnemy(stack, target, attacker)
            }
        }
    }

    val POISON_THROWING_DAGGER: Supplier<Item> = registerWeapon("poison_throwing_dagger") {
        ru.rlyqaz.divinesouls.item.custom.PoisonThrowingDaggerItem(
            Item.Properties().stacksTo(32).attributes(ru.rlyqaz.divinesouls.item.custom.PoisonThrowingDaggerItem.createAttributes())
        )
    }

    val FROST_STAFF: Supplier<Item> = registerWeapon("frost_staff") {
        ru.rlyqaz.divinesouls.item.custom.FrostStaffItem(
            Item.Properties().durability(280).rarity(net.minecraft.world.item.Rarity.UNCOMMON)
        )
    }

    val END_STAFF: Supplier<Item> = registerWeapon("end_staff") {
        ru.rlyqaz.divinesouls.item.custom.EndStaffItem(
            Item.Properties().durability(750).rarity(Rarity.RARE)
        )
    }

    // Световое копьё (из Рога единорога, +1.5 блока дальности атаки и световой выпад на ПКМ)
    val LIGHT_SPEAR: Supplier<Item> = registerWeapon("light_spear") {
        ru.rlyqaz.divinesouls.item.custom.LightSpearItem(
            Item.Properties().fireResistant()
                .durability(650)
                .rarity(Rarity.RARE)
        )
    }

    // Арбалет Флорабис (скорострельный арбалет с поддержкой Обоймы Флорабис)
    val FLORABYSS_CROSSBOW: Supplier<Item> = registerWeapon("florabyss_crossbow") {
        ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem(
            Item.Properties().stacksTo(1).durability(980).rarity(Rarity.EPIC).fireResistant()
        )
    }

    // Огромный Виридитовый боевой топор (текстура 32x32, +0.75 дальности удара, накладывает Яд II)
    val VIRIDITE_BATTLEAXE: Supplier<Item> = registerWeapon("viridite_battleaxe") {
        ru.rlyqaz.divinesouls.item.custom.ViriditeBattleaxeItem(
            Item.Properties()
                .stacksTo(1)
                .durability(1280)
                .rarity(Rarity.RARE)
                .attributes(ru.rlyqaz.divinesouls.item.custom.ViriditeBattleaxeItem.createAttributes())
        )
    }

    val ENRICHED_ABYSSALITE_SWORD: Supplier<Item> = registerWeapon("enriched_abyssalite_sword") {
        SwordItem(
            ModItemTier.ENRICHED_ABYSSALITE,
            Item.Properties().rarity(Rarity.EPIC).fireResistant().attributes(
                SwordItem.createAttributes(ModItemTier.ENRICHED_ABYSSALITE, 4f, -2.15f)
            )
        )
    }

    val ENRICHED_ABYSSALITE_PICKAXE: Supplier<Item> = registerWeapon("enriched_abyssalite_pickaxe") {
        PickaxeItem(
            ModItemTier.ENRICHED_ABYSSALITE,
            Item.Properties().rarity(Rarity.EPIC).fireResistant().attributes(
                PickaxeItem.createAttributes(ModItemTier.ENRICHED_ABYSSALITE, 1.5f, -2.75f)
            )
        )
    }

    val ENRICHED_ABYSSALITE_AXE: Supplier<Item> = registerWeapon("enriched_abyssalite_axe") {
        AxeItem(
            ModItemTier.ENRICHED_ABYSSALITE,
            Item.Properties().rarity(Rarity.EPIC).fireResistant().attributes(
                AxeItem.createAttributes(ModItemTier.ENRICHED_ABYSSALITE, 5.5f, -2.9f)
            )
        )
    }

    val ENRICHED_ABYSSALITE_SHOVEL: Supplier<Item> = registerWeapon("enriched_abyssalite_shovel") {
        ShovelItem(
            ModItemTier.ENRICHED_ABYSSALITE,
            Item.Properties().rarity(Rarity.EPIC).fireResistant().attributes(
                ShovelItem.createAttributes(ModItemTier.ENRICHED_ABYSSALITE, 2.0f, -3.0f)
            )
        )
    }

    val ENRICHED_ABYSSALITE_HOE: Supplier<Item> = registerWeapon("enriched_abyssalite_hoe") {
        HoeItem(
            ModItemTier.ENRICHED_ABYSSALITE,
            Item.Properties().rarity(Rarity.EPIC).fireResistant().attributes(
                HoeItem.createAttributes(ModItemTier.ENRICHED_ABYSSALITE, -11.5f, 1.0f)
            )
        )
    }

    val ENRICHED_ABYSSALITE_SHIELD: Supplier<Item> = registerWeapon("enriched_abyssalite_shield") {
        object : ShieldItem(Item.Properties().durability(2200).rarity(Rarity.EPIC).fireResistant()) {
            override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean {
                return repair.`is`(ru.rlyqaz.divinesouls.block.ModBlocks.MIDNIGHT_PLANKS.get().asItem())
            }
        }
    }

    val FLORABYSS_THROWING_KNIFE: Supplier<Item> = registerWeapon("florabyss_throwing_knife") {
        ru.rlyqaz.divinesouls.item.custom.FlorabyssThrowingKnifeItem(
            Item.Properties().fireResistant().stacksTo(64).rarity(Rarity.EPIC).attributes(ru.rlyqaz.divinesouls.item.custom.FlorabyssThrowingKnifeItem.createAttributes())
        )
    }

    val NIGHTMARE_STAFF: Supplier<Item> = registerWeapon("nightmare_staff") {
        ru.rlyqaz.divinesouls.item.custom.NightmareStaffItem(
            Item.Properties().stacksTo(1).durability(1250).rarity(Rarity.EPIC).fireResistant()
        )
    }

    val TWILIGHT_GREATBOW: Supplier<Item> = registerWeapon("twilight_greatbow") {
        ru.rlyqaz.divinesouls.item.custom.TwilightGreatbowItem(
            Item.Properties().durability(1950).rarity(Rarity.EPIC).fireResistant()
        )
    }
    val ONEIRITE_SWORD: Supplier<Item> = registerWeapon("oneirite_sword") {
        SwordItem(ModItemTier.ONEIRITE, Item.Properties().rarity(Rarity.EPIC).fireResistant().attributes(SwordItem.createAttributes(ModItemTier.ONEIRITE, 5f, -2.05f)))
    }
    val ETERNITY_GREATSWORD: Supplier<Item> = registerWeapon("eternity_greatsword") {
        ru.rlyqaz.divinesouls.item.custom.EternityGreatswordItem(ModItemTier.ONEIRITE, Item.Properties().rarity(Rarity.EPIC).attributes(ru.rlyqaz.divinesouls.item.custom.EternityGreatswordItem.createGreatswordAttributes()).fireResistant())
    }
    val ONEIRITE_PICKAXE: Supplier<Item> = registerWeapon("oneirite_pickaxe") {
        PickaxeItem(ModItemTier.ONEIRITE, Item.Properties().rarity(Rarity.EPIC).fireResistant().attributes(PickaxeItem.createAttributes(ModItemTier.ONEIRITE, 2f, -2.7f)))
    }
    val ONEIRITE_AXE: Supplier<Item> = registerWeapon("oneirite_axe") {
        AxeItem(ModItemTier.ONEIRITE, Item.Properties().rarity(Rarity.EPIC).fireResistant().attributes(AxeItem.createAttributes(ModItemTier.ONEIRITE, 6.5f, -2.85f)))
    }
    val ONEIRITE_SHOVEL: Supplier<Item> = registerWeapon("oneirite_shovel") {
        ShovelItem(ModItemTier.ONEIRITE, Item.Properties().rarity(Rarity.EPIC).fireResistant().attributes(ShovelItem.createAttributes(ModItemTier.ONEIRITE, 2.5f, -2.95f)))
    }
    val ONEIRITE_HOE: Supplier<Item> = registerWeapon("oneirite_hoe") {
        HoeItem(ModItemTier.ONEIRITE, Item.Properties().rarity(Rarity.EPIC).fireResistant().attributes(HoeItem.createAttributes(ModItemTier.ONEIRITE, -15.0f, 1.0f)))
    }
    val ONEIRITE_SHIELD: Supplier<Item> = registerWeapon("oneirite_shield") {
        object : ShieldItem(Item.Properties().durability(2800).rarity(Rarity.EPIC).fireResistant()) {
            override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean = repair.`is`(ModItems.ONEIRITE.get())
        }
    }
    val ONEIRITE_STAFF: Supplier<Item> = registerWeapon("oneirite_staff") {
        ru.rlyqaz.divinesouls.item.custom.OneiriteStaffItem(Item.Properties().stacksTo(1).durability(1650).rarity(Rarity.EPIC).fireResistant())
    }
    val ONEIRITE_CROSSBOW: Supplier<Item> = registerWeapon("oneirite_crossbow") {
        ru.rlyqaz.divinesouls.item.custom.OneiriteCrossbowItem(Item.Properties().stacksTo(1).durability(1650).rarity(Rarity.EPIC).fireResistant())
    }

    // Адские вилы (пост-Серафим апгрейд трезубца на столе кузнеца)
    val INFERNAL_PITCHFORK: Supplier<Item> = registerWeapon("infernal_pitchfork") {
        ru.rlyqaz.divinesouls.item.custom.InfernalPitchforkItem(
            Item.Properties().fireResistant().durability(1450).rarity(Rarity.EPIC)
                .attributes(ru.rlyqaz.divinesouls.item.custom.InfernalPitchforkItem.createPitchforkAttributes())
        )
    }

    // Хелпер для чистой регистрации
    private fun <T : Item> registerWeapon(name: String, itemSupplier: () -> T): Supplier<T> {
        return REGISTRY.register(name, itemSupplier)
    }

    fun register(eventBus: IEventBus) {
        // Оставляем пустым для триггера загрузки полей мода
    }
}
