package ru.rlyqaz.divinesouls.item

import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Blocks
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import java.util.function.Supplier

/** ModCreativeModeTabs — Регистратор творческих вкладок инвентаря мода */
object ModCreativeModeTabs {
    private val REGISTRY = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DivineSoulsMod.MOD_ID)

    val DIVINE_ITEMS: Supplier<CreativeModeTab> = REGISTRY.register("divine_items_tab", Supplier<CreativeModeTab> {
        CreativeModeTab.builder()
            .icon { ItemStack(ModItems.END_CRYSTAL_GEM.get()) }
            .title(Component.translatable("itemGroup.divinesouls.items"))
            .displayItems { params, output ->
                output.accept(ModItems.WASP_STINGER.get())
                output.accept(ModItems.ICE_CORE.get())
                output.accept(ModItems.ANCIENT_EYE.get())
                output.accept(ModItems.ANCIENT_EYE_SHARD.get())
                output.accept(ModItems.NETHERITE_TEMPLATE_SHARD.get())
                output.accept(ModItems.WITHER_BONE.get())
                output.accept(ModItems.WITHER_SEAL.get())
                output.accept(ModItems.DEEPSLATE_PLATE.get())
                output.accept(ModItems.ECTOPLASM.get())
                output.accept(ModItems.UNICORN_HORN.get())
                output.accept(ModItems.ASTRAL_DUST.get())
                output.accept(ModItems.SENSOR_FANG.get())
                output.accept(ModItems.SCULK_CHITIN.get())
                output.accept(ModItems.ABYSSAL_SPORE.get())
                output.accept(ModItems.LIVING_MYCELIUM.get())
                output.accept(ModItems.ABYSS_ESSENCE.get())
                output.accept(ModItems.ABYSSAL_MEMBRANE.get())
                output.accept(ModItems.MOLTEN_HEART.get())
                output.accept(ModItems.BASILISK_SCALE.get())
                output.accept(ModItems.DEMONIC_ASH.get())
                output.accept(ModItems.INFERNAL_TRIDENT_SHARD.get())
                output.accept(ModItems.NIGHTMARE_SHARD.get())
                output.accept(ModItems.DREAM_PAW.get())
                output.accept(ModItems.FIEND_HORN.get())
                output.accept(ModItems.NIGHTMARE_GLOB.get())
                output.accept(ModItems.PHANTOM_PLASMA.get())
                output.accept(ModItems.AETHER.get())
                output.accept(ModItems.PRIMORDIAL_SHARD.get())
                output.accept(ModItems.STARLIGHT_SHARD.get())
                output.accept(ModItems.LOCATOR_CORE.get())
                output.accept(ModItems.NETHER_ESSENCE.get())
                output.accept(ModItems.END_WOOD_STICK.get())
                output.accept(ModItems.MIDNIGHT_STICK.get())
                output.accept(ModItems.RESONANT_NODE.get())
                output.accept(ModItems.ABYSSAL_CLOT.get())
                output.accept(ModItems.LIFE_CRYSTAL_SHARD.get())
                output.accept(ModItems.ASTRAL_RIME.get())
                output.accept(ModItems.END_CRYSTAL_GEM.get())
                output.accept(ModItems.ONEIRITE.get())
                output.accept(ModItems.RAW_ABYSSAL_ORE.get())
                output.accept(ModItems.RAW_VIRIDITE.get())
                output.accept(ModItems.RAW_SOMNITE.get())
                output.accept(ModItems.SOMNITE_NUGGET.get())
                output.accept(ModItems.ENRICHED_ABYSSALITE_NUGGET.get())
                output.accept(ModItems.ABYSSAL_INGOT.get())
                output.accept(ModItems.VIRIDITE_INGOT.get())
                output.accept(ModItems.FLORABYSS_ALLOY.get())
                output.accept(ModItems.SOMNITE_INGOT.get())
                output.accept(ModItems.ENRICHED_ABYSSALITE_INGOT.get())
                output.accept(ModItems.ONEIRITE_CLUSTER.get())
                output.accept(ModItems.LIVING_BARK.get())
                output.accept(ModItems.SCULK_SHELL.get())
                output.accept(ModItems.MYCELIAL_BARK.get())
                output.accept(ModItems.BASILISK_AEGIS.get())
                output.accept(ModItems.SOUL_OF_CREATION.get())
                output.accept(ModItems.ANCIENT_CITY_LOCATOR.get())
                output.accept(ModItems.ASHEN_COMPASS.get())
                output.accept(ModItems.MONUMENT_LOCATOR.get())
                output.accept(ModItems.TRIAL_CHAMBERS_LOCATOR.get())
                output.accept(ModItems.FORTRESS_LOCATOR.get())
                output.accept(ModItems.BASTION_LOCATOR.get())
                output.accept(ModItems.END_CITY_LOCATOR.get())
                output.accept(ModItems.SWAMP_LOCATOR.get())
                output.accept(ModItems.JUNGLE_LOCATOR.get())
                output.accept(ModItems.TWILIGHT_ALLEY_LOCATOR.get())
                output.accept(ModItems.END_CRYSTAL_UPGRADE_SMITHING_TEMPLATE.get())
                output.accept(ModItems.ENRICHED_ABYSSALITE_UPGRADE_SMITHING_TEMPLATE.get())
                output.accept(ModItems.ONEIRITE_UPGRADE_SMITHING_TEMPLATE.get())
                val enchReg = params.holders().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                for ((id, lvl) in listOf("arcane_power" to 5, "mana_flow" to 3)) {
                    val key = net.minecraft.resources.ResourceKey.create(
                        net.minecraft.core.registries.Registries.ENCHANTMENT,
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("divinesouls", id)
                    )
                    enchReg.get(key).ifPresent { holder ->
                        output.accept(net.minecraft.world.item.EnchantedBookItem.createForEnchantment(
                            net.minecraft.world.item.enchantment.EnchantmentInstance(holder, lvl)
                        ))
                    }
                }
                output.accept(ModItems.ENCHANTED_POUCH.get())
                output.accept(ModItems.ASHEN_TAR_BUCKET.get())
                output.accept(ModItems.CREATION_FRAGMENT.get())
                output.accept(ModItems.WARDEN_SOUL.get())
                output.accept(ModItems.SOUL_OF_FLIGHT.get())
                output.accept(ModItems.BURNING_SOUL.get())
                output.accept(ModItems.DRAGON_SOUL_SHARD.get())
                output.accept(ModItems.AWOKEN_WARDEN_SOUL.get())
                output.accept(ModItems.MECHA_SOUL.get())
                output.accept(ModItems.SERAPH_SOUL.get())
                output.accept(ModItems.FALLEN_SOUL.get())
                output.accept(ModItems.LEFT_TWIN_SOUL.get())
                output.accept(ModItems.RIGHT_TWIN_SOUL.get())
                output.accept(ModItems.TWINS_SOUL.get())
                output.accept(ModItems.DREAMER_SOUL.get())
                output.accept(ModItems.DIVINE_SOUL.get())
            }
            .build()
    })

    val DIVINE_WEAPONS: Supplier<CreativeModeTab> = REGISTRY.register("divine_weapons_tab", Supplier<CreativeModeTab> {
        CreativeModeTab.builder()
            .icon { ItemStack(ModWeapons.END_CRYSTAL_SWORD.get()) }
            .title(Component.translatable("itemGroup.divinesouls.weapons"))
            .displayItems { _, output ->
                output.accept(ModWeapons.SPIKED_STONE_CLUB.get())
                output.accept(ModWeapons.WITHER_MACE.get())
                output.accept(ModWeapons.LIGHT_SPEAR.get())
                output.accept(ModWeapons.END_CRYSTAL_SWORD.get())
                output.accept(ModWeapons.VIRIDITE_BATTLEAXE.get())
                output.accept(ModWeapons.ENRICHED_ABYSSALITE_SWORD.get())
                output.accept(ModWeapons.ONEIRITE_SWORD.get())
                output.accept(ModWeapons.ETERNITY_GREATSWORD.get())
                output.accept(ModWeapons.END_CRYSTAL_SHOVEL.get())
                output.accept(ModWeapons.END_CRYSTAL_PICKAXE.get())
                output.accept(ModWeapons.END_CRYSTAL_AXE.get())
                output.accept(ModWeapons.END_CRYSTAL_HOE.get())
                output.accept(ModWeapons.ENRICHED_ABYSSALITE_SHOVEL.get())
                output.accept(ModWeapons.ENRICHED_ABYSSALITE_PICKAXE.get())
                output.accept(ModWeapons.ENRICHED_ABYSSALITE_AXE.get())
                output.accept(ModWeapons.ENRICHED_ABYSSALITE_HOE.get())
                output.accept(ModWeapons.ONEIRITE_SHOVEL.get())
                output.accept(ModWeapons.ONEIRITE_PICKAXE.get())
                output.accept(ModWeapons.ONEIRITE_AXE.get())
                output.accept(ModWeapons.ONEIRITE_HOE.get())
                output.accept(ModWeapons.END_CRYSTAL_SHIELD.get())
                output.accept(ModWeapons.ENRICHED_ABYSSALITE_SHIELD.get())
                output.accept(ModWeapons.ONEIRITE_SHIELD.get())
                output.accept(ModWeapons.FROST_STAFF.get())
                output.accept(ModWeapons.END_STAFF.get())
                output.accept(ModWeapons.NIGHTMARE_STAFF.get())
                output.accept(ModWeapons.ONEIRITE_STAFF.get())
                output.accept(ModWeapons.POISON_THROWING_DAGGER.get())
                output.accept(ModWeapons.FLORABYSS_THROWING_KNIFE.get())
                output.accept(ModWeapons.INFERNAL_PITCHFORK.get())
                output.accept(ModWeapons.FIRE_BOW.get())
                output.accept(ModWeapons.FLORABYSS_CROSSBOW.get())
                output.accept(ModWeapons.TWILIGHT_GREATBOW.get())
                output.accept(ModWeapons.ONEIRITE_CROSSBOW.get())
                output.accept(ModItems.INFERNAL_CORE.get())
                output.accept(ModItems.FLORABYSS_MAGAZINE.get())
                output.accept(ModItems.VIRIDITE_ARROW.get())

                // Стрелы маны (I и II)
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.TIPPED_ARROW,
                    ru.rlyqaz.divinesouls.potion.ModPotions.MANA_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.TIPPED_ARROW,
                    ru.rlyqaz.divinesouls.potion.ModPotions.STRONG_MANA_POTION
                ))

                // Стрелы Сновидца (I и II)
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.TIPPED_ARROW,
                    ru.rlyqaz.divinesouls.potion.ModPotions.SPELUNKER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.TIPPED_ARROW,
                    ru.rlyqaz.divinesouls.potion.ModPotions.LONG_SPELUNKER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.TIPPED_ARROW,
                    ru.rlyqaz.divinesouls.potion.ModPotions.DREAMER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.TIPPED_ARROW,
                    ru.rlyqaz.divinesouls.potion.ModPotions.LONG_DREAMER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.TIPPED_ARROW,
                    ru.rlyqaz.divinesouls.potion.ModPotions.STRONG_DREAMER_POTION
                ))
            }
            .build()
    })

    val DIVINE_ARMOR: Supplier<CreativeModeTab> = REGISTRY.register("divine_armor_tab", Supplier<CreativeModeTab> {
        CreativeModeTab.builder()
            .icon { ItemStack(ModArmor.END_CRYSTAL_CHESTPLATE.get()) }
            .title(Component.translatable("itemGroup.divinesouls.armor"))
            .displayItems { _, output ->
                output.accept(ModArmor.END_CRYSTAL_HELMET.get())
                output.accept(ModArmor.END_CRYSTAL_CHESTPLATE.get())
                output.accept(ModArmor.END_CRYSTAL_LEGGINGS.get())
                output.accept(ModArmor.END_CRYSTAL_BOOTS.get())
                output.accept(ModArmor.ENRICHED_ABYSSALITE_HELMET.get())
                output.accept(ModArmor.ENRICHED_ABYSSALITE_CHESTPLATE.get())
                output.accept(ModArmor.ENRICHED_ABYSSALITE_LEGGINGS.get())
                output.accept(ModArmor.ENRICHED_ABYSSALITE_BOOTS.get())
                output.accept(ModArmor.ONEIRITE_HELMET.get())
                output.accept(ModArmor.ONEIRITE_CHESTPLATE.get())
                output.accept(ModArmor.ONEIRITE_LEGGINGS.get())
                output.accept(ModArmor.ONEIRITE_BOOTS.get())
                output.accept(ModArmor.DEEPSLATE_WOLF_ARMOR.get())
                output.accept(ModItems.WINGS_OF_WIND.get())
                output.accept(ModItems.PHANTOM_WINGS.get())
            }
            .build()
    })

    val DIVINE_MOBS: Supplier<CreativeModeTab> = REGISTRY.register("divine_mobs_tab", Supplier<CreativeModeTab> {
        CreativeModeTab.builder()
            // Ставим наше новое каноничное серо-бирюзовое яйцо призыва на иконку всей вкладки!
            .icon { ItemStack(ModItems.SORROW_WRAITH_SPAWN_EGG.get()) }
            .title(Component.translatable("itemGroup.divinesouls.mobs"))
            .displayItems { _, output ->
                output.accept(ModItems.MEADOW_SLIME_SPAWN_EGG.get())
                output.accept(ModItems.SANDY_CRAB_SPAWN_EGG.get())
                output.accept(ModItems.CAVE_GOBLIN_SPAWN_EGG.get())
                output.accept(ModItems.MIMIC_SPAWN_EGG.get())
                output.accept(ModItems.GIANT_WASP_SPAWN_EGG.get())
                output.accept(ModItems.JUNGLE_SPIDER_SPAWN_EGG.get())
                output.accept(ModItems.ICE_ELEMENTAL_SPAWN_EGG.get())
                output.accept(ModItems.FOREST_ENT_SPAWN_EGG.get())
                output.accept(ModItems.SORROW_WRAITH_SPAWN_EGG.get())
                output.accept(ModItems.PURPUR_GUARDIAN_SPAWN_EGG.get())
                output.accept(ModItems.VOID_DRAGON_SPAWN_EGG.get())
                output.accept(ModItems.DEEPSLATE_ARMADILLO_SPAWN_EGG.get())
                output.accept(ModItems.SWAMP_SPIRIT_SPAWN_EGG.get())
                output.accept(ModItems.UNICORN_SPAWN_EGG.get())
                output.accept(ModItems.ASTRAL_WANDERER_SPAWN_EGG.get())
                output.accept(ModItems.LAVA_GOLEM_SPAWN_EGG.get())
                output.accept(ModItems.SCULK_STALKER_SPAWN_EGG.get())
                output.accept(ModItems.SCULK_CRAWLER_SPAWN_EGG.get())
                output.accept(ModItems.ABYSSAL_SPORELING_SPAWN_EGG.get())
                output.accept(ModItems.ABYSSAL_WALKER_SPAWN_EGG.get())
                output.accept(ModItems.ABYSSAL_SHADOW_SPAWN_EGG.get())
                output.accept(ModItems.ABYSSAL_RAY_SPAWN_EGG.get())
                output.accept(ModItems.JUNGLE_BASILISK_SPAWN_EGG.get())
                output.accept(ModItems.NETHER_DEMON_SPAWN_EGG.get())
                output.accept(ModItems.FALLEN_APOSTLE_SPAWN_EGG.get())
                output.accept(ModItems.ABYSSAL_LURKER_SPAWN_EGG.get())
                output.accept(ModItems.MIDNIGHT_STAG_SPAWN_EGG.get())
                output.accept(ModItems.SOMNI_HOPPER_SPAWN_EGG.get())
                output.accept(ModItems.FIEND_SPAWN_EGG.get())
                output.accept(ModItems.NIGHTMARE_SPITTER_SPAWN_EGG.get())
                output.accept(ModItems.SPECTRAL_KNIGHT_SPAWN_EGG.get())
                output.accept(ModItems.AETHER_FINCH_SPAWN_EGG.get())
                output.accept(ModItems.AETHER_DRIFTER_SPAWN_EGG.get())
                output.accept(ModItems.STARLIGHT_WEAVER_SPAWN_EGG.get())
                output.accept(ModItems.ASTRAL_COLOSSUS_SPAWN_EGG.get())
                output.accept(ModItems.TWIN_WITHER_SKELETON_SPAWN_EGG.get())
                output.accept(ModItems.MECHA_WITHER_SPAWN_EGG.get())
                output.accept(ModItems.FALLEN_SERAPH_SPAWN_EGG.get())
                output.accept(ModItems.TWILIGHT_TWIN_AXE_SPAWN_EGG.get())
                output.accept(ModItems.TWILIGHT_TWIN_BOW_SPAWN_EGG.get())
                output.accept(ModItems.DREAMER_SPAWN_EGG.get())
                output.accept(ModItems.PRIMORDIAL_OPHANIM_SPAWN_EGG.get())
            }
            .build()
    })

    val DIVINE_BLOCKS: Supplier<CreativeModeTab> = REGISTRY.register("divine_blocks_tab", Supplier<CreativeModeTab> {
        CreativeModeTab.builder()
            .icon { ItemStack(ModBlocks.END_GRASS_BLOCK.get()) }
            .title(Component.translatable("itemGroup.divinesouls.blocks"))
            .displayItems { _, output ->
                output.accept(ModBlocks.END_GRASS_BLOCK.get())
                output.accept(ModBlocks.SCULK_GRASS_BLOCK.get())
                output.accept(ModBlocks.ABYSSAL_MYCELIUM.get())
                output.accept(ModBlocks.MIDNIGHT_GRASS_BLOCK.get())
                output.accept(ModBlocks.GREAT_GRASS_BLOCK.get())
                output.accept(ModBlocks.ASHEN_TURF.get())
                output.accept(ModBlocks.MIDNIGHT_DIRT.get())
                output.accept(ModBlocks.GREAT_SOIL.get())
                output.accept(ModBlocks.ABYSSAL_STALAGMITE.get())
                output.accept(ModBlocks.AETHER_CLOUD.get())
                output.accept(ModBlocks.ABYSSAL_STONE.get())
                output.accept(ModBlocks.ABYSSAL_STONE_STAIRS.get())
                output.accept(ModBlocks.ABYSSAL_STONE_SLAB.get())
                output.accept(ModBlocks.ABYSSAL_STONE_PRESSURE_PLATE.get())
                output.accept(ModBlocks.ABYSSAL_STONE_BUTTON.get())
                output.accept(ModBlocks.ABYSSAL_COBBLESTONE.get())
                output.accept(ModBlocks.ABYSSAL_COBBLESTONE_STAIRS.get())
                output.accept(ModBlocks.ABYSSAL_COBBLESTONE_SLAB.get())
                output.accept(ModBlocks.ABYSSAL_COBBLESTONE_WALL.get())
                output.accept(ModBlocks.ABYSSAL_TUFF.get())
                output.accept(ModBlocks.ABYSSAL_TUFF_STAIRS.get())
                output.accept(ModBlocks.ABYSSAL_TUFF_SLAB.get())
                output.accept(ModBlocks.ABYSSAL_TUFF_WALL.get())
                output.accept(ModBlocks.MIDNIGHT_STONE.get())
                output.accept(ModBlocks.MIDNIGHT_STONE_STAIRS.get())
                output.accept(ModBlocks.MIDNIGHT_STONE_SLAB.get())
                output.accept(ModBlocks.MIDNIGHT_STONE_PRESSURE_PLATE.get())
                output.accept(ModBlocks.MIDNIGHT_STONE_BUTTON.get())
                output.accept(ModBlocks.MIDNIGHT_COBBLESTONE.get())
                output.accept(ModBlocks.MIDNIGHT_COBBLESTONE_STAIRS.get())
                output.accept(ModBlocks.MIDNIGHT_COBBLESTONE_SLAB.get())
                output.accept(ModBlocks.MIDNIGHT_COBBLESTONE_WALL.get())
                output.accept(ModBlocks.MIDNIGHT_SLATE.get())
                output.accept(ModBlocks.MIDNIGHT_SLATE_STAIRS.get())
                output.accept(ModBlocks.MIDNIGHT_SLATE_SLAB.get())
                output.accept(ModBlocks.MIDNIGHT_SLATE_WALL.get())
                output.accept(ModBlocks.POLISHED_MIDNIGHT_SLATE.get())
                output.accept(ModBlocks.POLISHED_MIDNIGHT_SLATE_STAIRS.get())
                output.accept(ModBlocks.POLISHED_MIDNIGHT_SLATE_SLAB.get())
                output.accept(ModBlocks.POLISHED_MIDNIGHT_SLATE_WALL.get())
                output.accept(ModBlocks.MIDNIGHT_BRICKS.get())
                output.accept(ModBlocks.CRACKED_MIDNIGHT_BRICKS.get())
                output.accept(ModBlocks.CHISELED_MIDNIGHT_BRICKS.get())
                output.accept(ModBlocks.MIDNIGHT_PILLAR.get())
                output.accept(ModBlocks.MIDNIGHT_BRICK_STAIRS.get())
                output.accept(ModBlocks.MIDNIGHT_BRICK_SLAB.get())
                output.accept(ModBlocks.MIDNIGHT_BRICK_WALL.get())
                output.accept(ModBlocks.END_WOOD_LEAVES.get())
                output.accept(ModBlocks.SCULK_LEAVES.get())
                output.accept(ModBlocks.ABYSSAL_MUSHROOM_CAP.get())
                output.accept(ModBlocks.MIDNIGHT_LEAVES.get())
                output.accept(ModBlocks.END_BUSH_GRASS.get())
                output.accept(ModBlocks.SCULK_GRASS.get())
                output.accept(ModBlocks.MIDNIGHT_GRASS.get())
                output.accept(ModBlocks.WITHERED_END_BUSH.get())
                output.accept(ModBlocks.CHARRED_BUSH.get())
                output.accept(ModBlocks.SCULK_FLOWER.get())
                output.accept(ModBlocks.MIDNIGHT_FLOWER.get())
                output.accept(ModBlocks.MIDNIGHT_THORN.get())
                output.accept(ModBlocks.END_SAPLING.get())
                output.accept(ModBlocks.ABYSSAL_MUSHROOM.get())
                output.accept(ModBlocks.MIDNIGHT_SAPLING.get())
                output.accept(ModBlocks.ABYSSAL_VINE.get())
                output.accept(ModBlocks.END_WOOD_LOG.get())
                output.accept(ModBlocks.END_WOOD_WOOD.get())
                output.accept(ModBlocks.STRIPPED_END_WOOD_LOG.get())
                output.accept(ModBlocks.STRIPPED_END_WOOD_WOOD.get())
                output.accept(ModBlocks.END_WOOD_PLANKS.get())
                output.accept(ModBlocks.END_WOOD_STAIRS.get())
                output.accept(ModBlocks.END_WOOD_SLAB.get())
                output.accept(ModBlocks.END_WOOD_FENCE.get())
                output.accept(ModBlocks.END_WOOD_FENCE_GATE.get())
                output.accept(ModBlocks.END_WOOD_DOOR.get())
                output.accept(ModBlocks.END_WOOD_TRAPDOOR.get())
                output.accept(ModBlocks.END_WOOD_PRESSURE_PLATE.get())
                output.accept(ModBlocks.END_WOOD_BUTTON.get())
                output.accept(ModBlocks.SCULK_LOG.get())
                output.accept(ModBlocks.SCULK_WOOD.get())
                output.accept(ModBlocks.STRIPPED_SCULK_LOG.get())
                output.accept(ModBlocks.STRIPPED_SCULK_WOOD.get())
                output.accept(ModBlocks.SCULK_PLANKS.get())
                output.accept(ModBlocks.SCULK_STAIRS.get())
                output.accept(ModBlocks.SCULK_SLAB.get())
                output.accept(ModBlocks.SCULK_FENCE.get())
                output.accept(ModBlocks.SCULK_FENCE_GATE.get())
                output.accept(ModBlocks.SCULK_DOOR.get())
                output.accept(ModBlocks.SCULK_TRAPDOOR.get())
                output.accept(ModBlocks.SCULK_PRESSURE_PLATE.get())
                output.accept(ModBlocks.SCULK_BUTTON.get())
                output.accept(ModBlocks.ABYSSAL_MUSHROOM_STEM.get())
                output.accept(ModBlocks.CHARRED_LOG.get())
                output.accept(ModBlocks.MIDNIGHT_LOG.get())
                output.accept(ModBlocks.MIDNIGHT_WOOD.get())
                output.accept(ModBlocks.STRIPPED_MIDNIGHT_LOG.get())
                output.accept(ModBlocks.STRIPPED_MIDNIGHT_WOOD.get())
                output.accept(ModBlocks.MIDNIGHT_PLANKS.get())
                output.accept(ModBlocks.MIDNIGHT_STAIRS.get())
                output.accept(ModBlocks.MIDNIGHT_SLAB.get())
                output.accept(ModBlocks.MIDNIGHT_FENCE.get())
                output.accept(ModBlocks.MIDNIGHT_FENCE_GATE.get())
                output.accept(ModBlocks.MIDNIGHT_DOOR.get())
                output.accept(ModBlocks.MIDNIGHT_TRAPDOOR.get())
                output.accept(ModBlocks.MIDNIGHT_PRESSURE_PLATE.get())
                output.accept(ModBlocks.MIDNIGHT_BUTTON.get())
                output.accept(ModBlocks.DREAM_CHEST.get())
                output.accept(ModBlocks.LIFE_CRYSTAL_CLUSTER.get())
                output.accept(ModBlocks.ASTRAL_RIME_CLUSTER.get())
                output.accept(ModBlocks.END_CRYSTAL_ORE.get())
                output.accept(ModBlocks.ABYSSAL_ORE.get())
                output.accept(ModBlocks.VIRIDITE_ORE.get())
                output.accept(ModBlocks.DEEPSLATE_VIRIDITE_ORE.get())
                output.accept(ModBlocks.SOMNITE_ORE.get())
                output.accept(ModBlocks.ONEIRITE_ORE.get())
                output.accept(ModBlocks.RAW_ABYSSAL_BLOCK.get())
                output.accept(ModBlocks.RAW_VIRIDITE_BLOCK.get())
                output.accept(ModBlocks.RAW_SOMNITE_BLOCK.get())
                output.accept(ModBlocks.END_CRYSTAL_BLOCK.get())
                output.accept(ModBlocks.ABYSSAL_BLOCK.get())
                output.accept(ModBlocks.VIRIDITE_BLOCK.get())
                output.accept(ModBlocks.FLORABYSS_BLOCK.get())
                output.accept(ModBlocks.SOMNITE_BLOCK.get())
                output.accept(ModBlocks.ENRICHED_ABYSSALITE_BLOCK.get())
                output.accept(ModBlocks.ONEIRITE_BLOCK.get())
                output.accept(ModBlocks.WITHER_SEAL_BLOCK.get())
                output.accept(ModBlocks.MECHA_WITHER_CORE_BLOCK.get())
                output.accept(ModBlocks.ABYSS_PEDESTAL.get())
                output.accept(ModBlocks.TWIN_ALTAR.get())
                output.accept(ModBlocks.DREAMER_ALTAR.get())
                output.accept(ModBlocks.ALLEY_TRIAL_ANCHOR.get())
                output.accept(ModBlocks.CREATION_ALTAR.get())
                output.accept(ModBlocks.SOUL_ASH.get())
                output.accept(ModBlocks.ALLEY_PORTAL_FRAME.get())
                output.accept(ModBlocks.REINFORCED_DREAMSLATE.get())
                output.accept(ModBlocks.SERAPH_BARRIER_BLOCK.get())
                output.accept(ModBlocks.DREAM_SEAL_BARRIER.get())
            }
            .build()
    })

    val DIVINE_SUMMONS: Supplier<CreativeModeTab> = REGISTRY.register("divine_summons_tab", Supplier<CreativeModeTab> {
        CreativeModeTab.builder()
            .icon { ItemStack(ModItems.ANCIENT_RUNE.get()) }
            .title(Component.translatable("itemGroup.divinesouls.summons"))
            .displayItems { _, output ->
                output.accept(ModItems.ANCIENT_RUNE.get()) // Руна уехала сюда
                output.accept(ModItems.WITHER_CORE.get())
                output.accept(ModItems.ABYSSAL_HEART.get())
                output.accept(ModItems.MIDNIGHT_KEY.get())
                output.accept(ModItems.ASTRAL_KEY.get())
                output.accept(ModItems.PROFANED_CROSS.get())
                output.accept(ModItems.TWINS_SIGIL.get())
                output.accept(ModItems.DREAMER_CALL.get())
                output.accept(ModItems.CREATION_HEART.get())
                output.accept(ModItems.LIFE_CRYSTAL.get())
                output.accept(ModItems.LIFE_FRUIT.get())
                output.accept(ModItems.DIVINE_HEART.get())
                output.accept(ModItems.MANA_CRYSTAL.get())
                output.accept(ModItems.ASTRAL_STAR.get())
            }
            .build()
    })

    val DIVINE_FOOD: Supplier<CreativeModeTab> = REGISTRY.register("divine_food_tab", Supplier<CreativeModeTab> {
        CreativeModeTab.builder()
            .icon { ItemStack(ModItems.COOKED_CRAB_MEAT.get()) }
            .title(Component.translatable("itemGroup.divinesouls.food"))
            .displayItems { _, output ->
                output.accept(ModItems.RAW_CRAB_MEAT.get())
                output.accept(ModItems.COOKED_CRAB_MEAT.get())
                output.accept(ModItems.RAW_RAY_MEAT.get())
                output.accept(ModItems.COOKED_RAY_MEAT.get())
                output.accept(ModItems.RAW_MIDNIGHT_VENISON.get())
                output.accept(ModItems.COOKED_MIDNIGHT_VENISON.get())
                output.accept(ModItems.ABYSSAL_STEW.get())

                // Обычные зелья маны (I и II)
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.MANA_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.STRONG_MANA_POTION
                ))

                // Обычные зелья Сновидца (I и II)
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.SPELUNKER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.LONG_SPELUNKER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.DREAMER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.LONG_DREAMER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.STRONG_DREAMER_POTION
                ))

                // Взрывные зелья маны (I и II)
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.SPLASH_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.MANA_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.SPLASH_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.STRONG_MANA_POTION
                ))

                // Взрывные зелья Сновидца (I и II)
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.SPLASH_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.SPELUNKER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.SPLASH_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.LONG_SPELUNKER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.SPLASH_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.DREAMER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.SPLASH_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.LONG_DREAMER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.SPLASH_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.STRONG_DREAMER_POTION
                ))

                // Туманные зелья маны (I и II)
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.LINGERING_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.MANA_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.LINGERING_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.STRONG_MANA_POTION
                ))

                // Туманные зелья Сновидца (I и II)
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.LINGERING_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.SPELUNKER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.LINGERING_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.LONG_SPELUNKER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.LINGERING_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.DREAMER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.LINGERING_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.LONG_DREAMER_POTION
                ))
                output.accept(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.LINGERING_POTION,
                    ru.rlyqaz.divinesouls.potion.ModPotions.STRONG_DREAMER_POTION
                ))
            }
            .build()
    })

    fun register(eventBus: IEventBus) {
        REGISTRY.register(eventBus)
    }
}
