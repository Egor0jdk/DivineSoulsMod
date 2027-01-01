package ru.rlyqaz.divinesouls

import net.minecraft.core.registries.Registries
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EndPortalFrameBlock
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration
import net.neoforged.bus.api.IEventBus
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.Mod
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import net.neoforged.neoforge.event.level.BlockEvent
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.entity.ModEntities
import ru.rlyqaz.divinesouls.item.ModCreativeModeTabs
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.item.ModWeapons
import ru.rlyqaz.divinesouls.item.ModArmorMaterials
import ru.rlyqaz.divinesouls.item.ModArmor
import ru.rlyqaz.divinesouls.worldgen.EndOasisFeature
import ru.rlyqaz.divinesouls.worldgen.EndTreeFeature
import thedarkcolour.kotlinforforge.neoforge.forge.MOD_BUS
import java.util.function.Supplier

/** DivineSoulsMod — Главный класс и центральное ядро инициализации мода */
@Mod(DivineSoulsMod.MOD_ID)
object DivineSoulsMod {
    const val MOD_ID = "divinesouls"
    val LOGGER: org.apache.logging.log4j.Logger = org.apache.logging.log4j.LogManager.getLogger()

    val BLOCKS: DeferredRegister.Blocks = DeferredRegister.createBlocks(MOD_ID)
    val ITEMS: DeferredRegister.Items = DeferredRegister.createItems(MOD_ID)
    val FEATURES: DeferredRegister<Feature<*>> = DeferredRegister.create(Registries.FEATURE, MOD_ID)

    // Фича покрытия поляны
    val END_OASIS_FEATURE: Supplier<Feature<NoneFeatureConfiguration>> = FEATURES.register("end_oasis", Supplier<Feature<*>> {
        EndOasisFeature(NoneFeatureConfiguration.CODEC)
    }) as Supplier<Feature<NoneFeatureConfiguration>>

    // Новая фича отдельно для самого Дерева Края!
    val END_TREE_FEATURE: Supplier<Feature<NoneFeatureConfiguration>> = FEATURES.register("end_tree", Supplier<Feature<*>> {
        EndTreeFeature(NoneFeatureConfiguration.CODEC)
    }) as Supplier<Feature<NoneFeatureConfiguration>>

    val SPIDER_NEST_FEATURE: Supplier<Feature<NoneFeatureConfiguration>> = FEATURES.register("spider_nest", Supplier<Feature<*>> {
        ru.rlyqaz.divinesouls.worldgen.SpiderNestFeature(NoneFeatureConfiguration.CODEC)
    }) as Supplier<Feature<NoneFeatureConfiguration>>

    val CAVE_SCULK_PATCH_FEATURE: Supplier<Feature<NoneFeatureConfiguration>> = FEATURES.register("cave_sculk_patch", Supplier<Feature<*>> {
        ru.rlyqaz.divinesouls.worldgen.CaveSculkPatchFeature(NoneFeatureConfiguration.CODEC)
    }) as Supplier<Feature<NoneFeatureConfiguration>>

    val LIFE_CRYSTAL_FEATURE: Supplier<Feature<NoneFeatureConfiguration>> = FEATURES.register("life_crystal_cluster", Supplier<Feature<*>> {
        ru.rlyqaz.divinesouls.worldgen.LifeCrystalFeature(NoneFeatureConfiguration.CODEC)
    }) as Supplier<Feature<NoneFeatureConfiguration>>

    val ABYSSAL_MUSHROOM_FEATURE: Supplier<Feature<NoneFeatureConfiguration>> = FEATURES.register("abyssal_mushroom", Supplier<Feature<*>> {
        ru.rlyqaz.divinesouls.worldgen.AbyssalMushroomFeature(NoneFeatureConfiguration.CODEC)
    }) as Supplier<Feature<NoneFeatureConfiguration>>

    val ABYSS_DECORATION_FEATURE: Supplier<Feature<NoneFeatureConfiguration>> = FEATURES.register("abyss_decoration", Supplier<Feature<*>> {
        ru.rlyqaz.divinesouls.worldgen.AbyssDecorationFeature(NoneFeatureConfiguration.CODEC)
    }) as Supplier<Feature<NoneFeatureConfiguration>>

    val ASHEN_LANDS_FEATURE: Supplier<Feature<NoneFeatureConfiguration>> = FEATURES.register("ashen_lands", Supplier<Feature<*>> {
        ru.rlyqaz.divinesouls.worldgen.AshenLandsFeature(NoneFeatureConfiguration.CODEC)
    }) as Supplier<Feature<NoneFeatureConfiguration>>

    val INSOMNIA_FEATURE: Supplier<Feature<NoneFeatureConfiguration>> = FEATURES.register("insomnia_feature", Supplier<Feature<*>> {
        ru.rlyqaz.divinesouls.worldgen.InsomniaFeature(NoneFeatureConfiguration.CODEC)
    }) as Supplier<Feature<NoneFeatureConfiguration>>

    val DEAD_GLOOM_FEATURE: Supplier<Feature<NoneFeatureConfiguration>> = FEATURES.register("dead_gloom", Supplier<Feature<*>> {
        ru.rlyqaz.divinesouls.worldgen.DeadGloomFeature(NoneFeatureConfiguration.CODEC)
    }) as Supplier<Feature<NoneFeatureConfiguration>>

    val TWILIGHT_ALLEY_FEATURE: Supplier<Feature<NoneFeatureConfiguration>> = FEATURES.register("twilight_alley", Supplier<Feature<*>> {
        ru.rlyqaz.divinesouls.worldgen.TwilightAlleyFeature(NoneFeatureConfiguration.CODEC)
    }) as Supplier<Feature<NoneFeatureConfiguration>>
    val FINAL_ALLEY_FEATURE: Supplier<Feature<NoneFeatureConfiguration>> = FEATURES.register("final_alley_feature", Supplier<Feature<*>> {
        ru.rlyqaz.divinesouls.worldgen.FinalAlleyFeature(NoneFeatureConfiguration.CODEC)
    }) as Supplier<Feature<NoneFeatureConfiguration>>

    init {
        val modEventBus: IEventBus = MOD_BUS

        BLOCKS.register(modEventBus)
        ITEMS.register(modEventBus)
        FEATURES.register(modEventBus)

        // Прописываем регистрацию кастомных звуков перед предметами
        ru.rlyqaz.divinesouls.sound.ModSounds.register(modEventBus)
        ModWeapons.register(modEventBus)
        ru.rlyqaz.divinesouls.fluid.ModFluids.register(modEventBus)
        ModBlocks.register(modEventBus)
        ru.rlyqaz.divinesouls.block.ModBlockEntities.register(modEventBus)
        ModItems.register(modEventBus)
        ModEntities.register(modEventBus)
        ru.rlyqaz.divinesouls.recipe.ModShieldBannerRecipe.Reg.SERIALIZERS.register(modEventBus)
        ru.rlyqaz.divinesouls.entity.ModEntityEvents.register(modEventBus)
        ModCreativeModeTabs.register(modEventBus)
        ModArmorMaterials.register(modEventBus) // РЕГИСТРИРУЕМ МАТЕРИАЛЫ СТРОГО ДО КЛАССА БРОНИ!
        ModArmor.register(modEventBus)
        ru.rlyqaz.divinesouls.mana.ModAttachments.register(modEventBus)
        NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.mana.ManaManager)
        NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.item.custom.FrostStaffItem.Companion)
        ru.rlyqaz.divinesouls.potion.ModPotions.register(modEventBus)
        NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.potion.ModPotions)

        NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.item.custom.EndCrystalEquipmentHandler)
        NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.event.WardenBalanceHandler)

        NeoForge.EVENT_BUS.addListener { event: net.neoforged.neoforge.event.server.ServerStoppedEvent ->
            ru.rlyqaz.divinesouls.event.WardenBalanceHandler.clearAllBars()
            ru.rlyqaz.divinesouls.worldgen.FortressTwinsInjector.clearQueue()
            ru.rlyqaz.divinesouls.worldgen.PillagerOutpostIllusionerInjector.clearQueue()
        }

        NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.event.EndAuraHandler)
        NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.event.AlleyAuraHandler)
        NeoForge.EVENT_BUS.register(this)
        ru.rlyqaz.divinesouls.worldgen.structure.ModStructures.register(modEventBus)
        ru.rlyqaz.divinesouls.worldgen.AlleyBiomeSource.register(modEventBus)

        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient) {
            modEventBus.addListener(ru.rlyqaz.divinesouls.mana.ManaHudOverlay::registerGuiLayer)
        }

        modEventBus.addListener { event: net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent ->
            event.enqueueWork {
                net.minecraft.world.item.Item.BY_BLOCK[ModBlocks.LIFE_FRUIT_POD.get()] = ModItems.LIFE_FRUIT.get()
                val pot = Blocks.FLOWER_POT as net.minecraft.world.level.block.FlowerPotBlock
                pot.addPlant(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ModBlocks.END_SAPLING.get()), ModBlocks.POTTED_END_SAPLING)
                pot.addPlant(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ModBlocks.END_BUSH_GRASS.get()), ModBlocks.POTTED_END_BUSH_GRASS)
                pot.addPlant(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ModBlocks.WITHERED_END_BUSH.get()), ModBlocks.POTTED_WITHER_END_BUSH)
                pot.addPlant(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ModBlocks.SCULK_FLOWER.get()), ModBlocks.POTTED_SCULK_FLOWER)
                pot.addPlant(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ModBlocks.ABYSSAL_MUSHROOM.get()), ModBlocks.POTTED_ABYSSAL_MUSHROOM)
                pot.addPlant(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ModBlocks.CHARRED_BUSH.get()), ModBlocks.POTTED_CHARRED_BUSH)
                pot.addPlant(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ModBlocks.MIDNIGHT_SAPLING.get()), ModBlocks.POTTED_MIDNIGHT_SAPLING)
                pot.addPlant(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ModBlocks.MIDNIGHT_FLOWER.get()), ModBlocks.POTTED_MIDNIGHT_FLOWER)
            }
        }
        modEventBus.addListener { event: net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent ->
            if (event.tabKey == net.minecraft.world.item.CreativeModeTabs.SPAWN_EGGS) {
                event.accept(ModItems.ILLUSIONER_SPAWN_EGG.get())
                event.accept(ModItems.WITHER_SPAWN_EGG.get())
                event.accept(ModItems.ENDER_DRAGON_SPAWN_EGG.get())
                event.accept(ModItems.GIANT_SPAWN_EGG.get())
            }
        }

        // Регистрируем сетевой пакет для тарана Кристальным щитом при рывке
        modEventBus.addListener { event: net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent ->
            val registrar = event.registrar(MOD_ID)
            registrar.playToServer(
                ru.rlyqaz.divinesouls.network.DashAttackPayload.TYPE,
                ru.rlyqaz.divinesouls.network.DashAttackPayload.STREAM_CODEC,
                ru.rlyqaz.divinesouls.network.DashAttackPayload::handleServer
            )
        registrar.playToServer(
            ru.rlyqaz.divinesouls.network.SideDashPayload.TYPE,
            ru.rlyqaz.divinesouls.network.SideDashPayload.STREAM_CODEC,
            ru.rlyqaz.divinesouls.network.SideDashPayload::handleServer
        )
            registrar.playToClient(
                ru.rlyqaz.divinesouls.mana.ManaSyncPayload.TYPE,
                ru.rlyqaz.divinesouls.mana.ManaSyncPayload.STREAM_CODEC,
                ru.rlyqaz.divinesouls.mana.ManaSyncPayload::handleClient
            )
            registrar.playToClient(
                ru.rlyqaz.divinesouls.network.HardmodeSyncPayload.TYPE,
                ru.rlyqaz.divinesouls.network.HardmodeSyncPayload.STREAM_CODEC,
                ru.rlyqaz.divinesouls.network.HardmodeSyncPayload::handleClient
            )
            registrar.playToClient(
                ru.rlyqaz.divinesouls.network.CompassSyncPayload.TYPE,
                ru.rlyqaz.divinesouls.network.CompassSyncPayload.STREAM_CODEC,
                ru.rlyqaz.divinesouls.network.CompassSyncPayload::handleClient
            )
        }

        // Регистрируем наш кастомный строитель обсидианового пьедестала в Энде
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.event.EndPlatformModifier)
        // Регистрируем наш новый класс общих событий (дроп с гастов и плачущий обсидиан)
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.event.ModCommonEvents)
        // Регистрируем обработчик физики полёта Крыльев Ветра
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.event.WingsFlightHandler)

        NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.event.WitherSummonHandler)
        NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.event.ElderGuardianBossBarHandler)
        NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.worldgen.FortressTwinsInjector)
        NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.worldgen.PillagerOutpostIllusionerInjector)
        NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.worldgen.SculkInfectionManager)
        NeoForge.EVENT_BUS.register(ru.rlyqaz.divinesouls.worldgen.DevilAltarManager)

        LOGGER.info("Divine Souls: The main class has been successfully initialized under the name DivineSoulsMod!")
    }

    @SubscribeEvent
    fun onPortalSpawn(event: BlockEvent.PortalSpawnEvent) {
        event.isCanceled = true
    }

    @SubscribeEvent
    fun onEndPortalActivate(event: PlayerInteractEvent.RightClickBlock) {
        val level = event.level
        val pos = event.pos

        if (!level.isClientSide && event.itemStack.`is`(Items.ENDER_EYE)) {
            val state = level.getBlockState(pos)

            if (state.`is`(Blocks.END_PORTAL_FRAME) && !state.getValue(EndPortalFrameBlock.HAS_EYE)) {
                var eyeCount = 0

                for (x in -5..5) {
                    for (z in -5..5) {
                        val checkPos = pos.offset(x, 0, z)
                        if (level.getBlockState(checkPos).`is`(Blocks.END_PORTAL_FRAME)) {
                            if (level.getBlockState(checkPos).getValue(EndPortalFrameBlock.HAS_EYE)) {
                                eyeCount++
                            }
                        }
                    }
                }

                if (eyeCount >= 11) {
                    event.isCanceled = true

                    level.setBlock(pos, state.setValue(EndPortalFrameBlock.HAS_EYE, true), 2)
                    level.levelEvent(null, 1038, pos, 0)

                    val player = event.entity
                    if (player != null && !player.isCreative) {
                        event.itemStack.shrink(1)
                    }

                    LOGGER.info("Divine Souls: Vanilla End portal generation is disabled!")
                }
            }
        }
    }
}
