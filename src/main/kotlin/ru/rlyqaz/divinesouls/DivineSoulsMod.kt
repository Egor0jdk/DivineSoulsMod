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

/**
 * ====================================================================
 * НАЗВАНИЕ МОДА: Divine Souls (1.21.1 NeoForge)
 * ГЛАВНЫЙ КЛАСС: DivineSoulsMod (Центральное ядро)
 * ====================================================================
 */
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
        ModBlocks.register(modEventBus)
        ru.rlyqaz.divinesouls.block.ModBlockEntities.register(modEventBus)
        ModItems.register(modEventBus)
        ModEntities.register(modEventBus)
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
        NeoForge.EVENT_BUS.register(this)
        ru.rlyqaz.divinesouls.worldgen.structure.ModStructures.register(modEventBus)

        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient) {
            modEventBus.addListener(ru.rlyqaz.divinesouls.mana.ManaHudOverlay::registerGuiLayer)
        }

        modEventBus.addListener { event: net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent ->
            if (event.tabKey.location().namespace == "minecraft") {
                val allStacks = event.parentEntries + event.searchEntries
                val toRemove = allStacks.filter { stack ->
                    val contents = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS)
                    val potionHolder = contents?.potion()?.orElse(null)
                    potionHolder == ru.rlyqaz.divinesouls.potion.ModPotions.MANA_POTION ||
                            potionHolder == ru.rlyqaz.divinesouls.potion.ModPotions.STRONG_MANA_POTION ||
                            potionHolder == ru.rlyqaz.divinesouls.potion.ModPotions.DREAMER_POTION ||
                            potionHolder == ru.rlyqaz.divinesouls.potion.ModPotions.LONG_DREAMER_POTION ||
                            potionHolder == ru.rlyqaz.divinesouls.potion.ModPotions.STRONG_DREAMER_POTION
                }
                toRemove.forEach {
                    event.remove(it, net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS)
                }
            }
            if (event.tabKey == net.minecraft.world.item.CreativeModeTabs.SPAWN_EGGS) {
                event.accept(ModItems.ILLUSIONER_SPAWN_EGG.get())
                event.accept(ModItems.WITHER_SPAWN_EGG.get())
                event.accept(ModItems.ENDER_DRAGON_SPAWN_EGG.get())
                event.accept(ModItems.GIANT_SPAWN_EGG.get())
            }
        }

        // Клиентский фикс анимации 2D-лука (ItemProperties) под 1.21.1
        modEventBus.addListener { event: net.neoforged.fml.event.lifecycle.FMLClientSetupEvent ->
            event.enqueueWork {
                net.minecraft.client.renderer.item.ItemProperties.register(
                    ModWeapons.FIRE_BOW.get(),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("pull")
                ) { stack, _, entity, _ ->
                    if (entity == null) 0.0f
                    else if (entity.useItem != stack) 0.0f
                    // ФИКС: В 1.21.1 используется метод getUseDuration(entity)
                    else (stack.getUseDuration(entity) - entity.useItemRemainingTicks).toFloat() / 20.0f
                }

                net.minecraft.client.renderer.item.ItemProperties.register(
                    ModWeapons.FIRE_BOW.get(),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("pulling")
                ) { stack, _, entity, _ ->
                    if (entity != null && entity.isUsingItem && entity.useItem == stack) 1.0f else 0.0f
                }

                net.minecraft.client.renderer.item.ItemProperties.register(
                    ModWeapons.TWILIGHT_GREATBOW.get(),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("pull")
                ) { stack, _, entity, _ ->
                    if (entity == null || entity.useItem != stack) 0.0f
                    else (stack.getUseDuration(entity) - entity.useItemRemainingTicks).toFloat() / 26.0f
                }
                net.minecraft.client.renderer.item.ItemProperties.register(
                    ModWeapons.TWILIGHT_GREATBOW.get(),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("pulling")
                ) { stack, _, entity, _ ->
                    if (entity != null && entity.isUsingItem && entity.useItem == stack) 1.0f else 0.0f
                }

                net.minecraft.client.renderer.item.ItemProperties.register(
                    ModWeapons.END_CRYSTAL_SHIELD.get(),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("blocking")
                ) { stack, _, entity, _ ->
                    if (entity != null && entity.isUsingItem && entity.useItem == stack) 1.0f else 0.0f
                }

                net.minecraft.client.renderer.item.ItemProperties.register(
                    ModWeapons.ENRICHED_ABYSSALITE_SHIELD.get(),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("blocking")
                ) { stack, _, entity, _ ->
                    if (entity != null && entity.isUsingItem && entity.useItem == stack) 1.0f else 0.0f
                }
                net.minecraft.client.renderer.item.ItemProperties.register(
                    ModWeapons.ONEIRITE_SHIELD.get(),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("blocking")
                ) { stack, _, entity, _ ->
                    if (entity != null && entity.isUsingItem && entity.useItem == stack) 1.0f else 0.0f
                }

                net.minecraft.client.renderer.item.ItemProperties.register(
                    ModWeapons.LIGHT_SPEAR.get(),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("thrusting")
                ) { stack, _, entity, _ ->
                    if (entity != null && entity.isUsingItem && entity.useItem == stack) 1.0f else 0.0f
                }

                // Обычный (не магнетитовый) компас:
                // - в The Abyss указывает на обратный портал (0.5, 0.5)
                // - в Энде указывает на ближайший мини-портал возврата (End Gateway), а без него болтается как в ваниле
                val vanillaCompassProp = net.minecraft.client.renderer.item.ItemProperties.getProperty(
                    net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COMPASS),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("angle")
                )
                net.minecraft.client.renderer.item.ItemProperties.register(
                    net.minecraft.world.item.Items.COMPASS,
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("angle")
                ) { stack, clientLevel, entity, seed ->
                    val holder = entity ?: stack.entityRepresentation
                    val level = clientLevel ?: holder?.level()
                    val isLodestone = stack.has(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER)

                    if (!isLodestone && holder != null && level != null) {
                        val targetXZ: Pair<Double, Double>? = when (level.dimension()) {
                            ru.rlyqaz.divinesouls.block.custom.AbyssPortalBlock.THE_ABYSS_KEY -> 0.5 to 0.5
                            net.minecraft.world.level.Level.END -> {
                                val distCenterSq = holder.x * holder.x + holder.z * holder.z
                                val cachedGateway = ru.rlyqaz.divinesouls.client.AshenAltarClientCache.nearestEndGateway
                                if (distCenterSq >= 250.0 * 250.0 && cachedGateway != null) {
                                    (cachedGateway.x + 0.5) to (cachedGateway.z + 0.5)
                                } else {
                                    null
                                }
                            }
                            else -> null
                        }

                        if (targetXZ != null) {
                            val dx = targetXZ.first - holder.x
                            val dz = targetXZ.second - holder.z
                            val targetAngle = kotlin.math.atan2(dz, dx) / (Math.PI * 2.0)
                            val entityYaw = net.minecraft.util.Mth.positiveModulo((holder.visualRotationYInDegrees / 360.0).toDouble(), 1.0)
                            val rawAngle = 0.5 - (entityYaw - 0.25 - targetAngle)
                            return@register net.minecraft.util.Mth.positiveModulo(rawAngle.toFloat(), 1.0f)
                        }
                    }
                    vanillaCompassProp?.call(stack, clientLevel, entity, seed) ?: 0.0f
                }

                // Пепельный компас: в Бездне указывает на ближайший Алтарь Дьявола в Усопших землях
                net.minecraft.client.renderer.item.ItemProperties.register(
                    ModItems.ASHEN_COMPASS.get(),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("angle")
                ) { stack, clientLevel, entity, _ ->
                    val holder = entity ?: stack.entityRepresentation
                    val level = clientLevel ?: holder?.level()
                    val targetAltar = ru.rlyqaz.divinesouls.client.AshenAltarClientCache.nearestAltar
                    if (holder != null && level != null &&
                        level.dimension() == ru.rlyqaz.divinesouls.block.custom.AbyssPortalBlock.THE_ABYSS_KEY &&
                        targetAltar != null
                    ) {
                        val dx = (targetAltar.x + 0.5) - holder.x
                        val dz = (targetAltar.z + 0.5) - holder.z
                        val targetAngle = kotlin.math.atan2(dz, dx) / (Math.PI * 2.0)
                        val entityYaw = net.minecraft.util.Mth.positiveModulo((holder.visualRotationYInDegrees / 360.0).toDouble(), 1.0)
                        val rawAngle = targetAngle - entityYaw + 0.25
                        net.minecraft.util.Mth.positiveModulo(rawAngle.toFloat(), 1.0f)
                    } else {
                        val gt = level?.gameTime ?: 0L
                        if (gt != ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleLastTick) {
                            ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleLastTick = gt
                            val rnd = level?.random?.nextDouble() ?: Math.random()
                            val d0 = rnd - ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRot
                            val d1 = net.minecraft.util.Mth.positiveModulo(d0 + 0.5, 1.0) - 0.5
                            ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRota += d1 * 0.1
                            ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRota *= 0.8
                            ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRot = net.minecraft.util.Mth.positiveModulo(
                                ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRot + ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRota,
                                1.0
                            )
                        }
                        ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRot.toFloat()
                    }
                }

                // Компас Древнего города: автоматически указывает на ближайший Древний город
                net.minecraft.client.renderer.item.ItemProperties.register(
                    ModItems.ANCIENT_CITY_LOCATOR.get(),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("angle")
                ) { stack, clientLevel, entity, _ ->
                    val holder = entity ?: stack.entityRepresentation
                    val level = clientLevel ?: holder?.level()
                    val targetCity = ru.rlyqaz.divinesouls.client.AshenAltarClientCache.nearestAncientCity
                    if (holder != null && level != null && level.dimension() == net.minecraft.world.level.Level.OVERWORLD && targetCity != null) {
                        val dx = (targetCity.x + 0.5) - holder.x
                        val dz = (targetCity.z + 0.5) - holder.z
                        val targetAngle = kotlin.math.atan2(dz, dx) / (Math.PI * 2.0)
                        val entityYaw = net.minecraft.util.Mth.positiveModulo((holder.visualRotationYInDegrees / 360.0).toDouble(), 1.0)
                        val rawAngle = targetAngle - entityYaw + 0.25
                        net.minecraft.util.Mth.positiveModulo(rawAngle.toFloat(), 1.0f)
                    } else {
                        val gt = level?.gameTime ?: 0L
                        if (gt != ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleLastTick) {
                            ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleLastTick = gt
                            val rnd = level?.random?.nextDouble() ?: Math.random()
                            val d0 = rnd - ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRot
                            val d1 = net.minecraft.util.Mth.positiveModulo(d0 + 0.5, 1.0) - 0.5
                            ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRota += d1 * 0.1
                            ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRota *= 0.8
                            ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRot = net.minecraft.util.Mth.positiveModulo(
                                ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRot + ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRota,
                                1.0
                            )
                        }
                        ru.rlyqaz.divinesouls.client.AshenAltarClientCache.wobbleRot.toFloat()
                    }
                }

                for (cb in listOf(ModWeapons.ONEIRITE_CROSSBOW.get())) {
                    net.minecraft.client.renderer.item.ItemProperties.register(cb, net.minecraft.resources.ResourceLocation.withDefaultNamespace("pull")) { stack, _, entity, _ ->
                        val pl = entity as? net.minecraft.world.entity.player.Player
                        val mm = ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isUsingMagazine(stack) || (pl != null && !ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.findPreferredLoadedMagazine(pl).isEmpty)
                        if (entity == null || (!mm && ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isCharged(stack))) 0.0f
                        else if (mm) { val u = stack.getUseDuration(entity) - entity.useItemRemainingTicks; val ph = u % 9; if (ph in 0..2) 0.0f else ((ph - 3).toFloat() / 5.0f).coerceIn(0.0f, 1.0f) }
                        else ((stack.getUseDuration(entity) - entity.useItemRemainingTicks).toFloat() / 18.0f).coerceIn(0.0f, 1.0f)
                    }
                    net.minecraft.client.renderer.item.ItemProperties.register(cb, net.minecraft.resources.ResourceLocation.withDefaultNamespace("pulling")) { stack, _, entity, _ ->
                        val pl = entity as? net.minecraft.world.entity.player.Player
                        val mm = ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isUsingMagazine(stack) || (pl != null && !ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.findPreferredLoadedMagazine(pl).isEmpty)
                        if (entity == null || !entity.isUsingItem || !entity.useItem.`is`(cb)) 0.0f
                        else if (mm) { if ((stack.getUseDuration(entity) - entity.useItemRemainingTicks) % 9 >= 3) 1.0f else 0.0f }
                        else if (!ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isCharged(stack) && (stack.getUseDuration(entity) - entity.useItemRemainingTicks) >= 1) 1.0f else 0.0f
                    }
                    net.minecraft.client.renderer.item.ItemProperties.register(cb, net.minecraft.resources.ResourceLocation.withDefaultNamespace("charged")) { stack, _, _, _ ->
                        if (!ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isUsingMagazine(stack) && ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isCharged(stack)) 1.0f else 0.0f
                    }
                    net.minecraft.client.renderer.item.ItemProperties.register(cb, net.minecraft.resources.ResourceLocation.withDefaultNamespace("firework")) { stack, _, _, _ ->
                        val ch = stack.get(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES)
                        if (ch != null && ch.contains(net.minecraft.world.item.Items.FIREWORK_ROCKET)) 1.0f else 0.0f
                    }
                }
                // Анимация натяжения и заряда Арбалета Флорабис (чистая кастомная логика)
                val florabyssCrossbow = ModWeapons.FLORABYSS_CROSSBOW.get()
                net.minecraft.client.renderer.item.ItemProperties.register(
                    florabyssCrossbow,
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("pull")
                ) { stack, _, entity, _ ->
                    val player = entity as? net.minecraft.world.entity.player.Player
                    val magMode = ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isUsingMagazine(stack) ||
                            (player != null && !ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.findPreferredLoadedMagazine(player).isEmpty)
                    if (entity == null || (!magMode && ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isCharged(stack))) {
                        0.0f
                    } else if (magMode) {
                        val usedTicks = stack.getUseDuration(entity) - entity.useItemRemainingTicks
                        val phase = usedTicks % 14
                        if (phase in 0..3) 0.0f else ((phase - 4).toFloat() / 9.0f).coerceIn(0.0f, 1.0f)
                    } else {
                        ((stack.getUseDuration(entity) - entity.useItemRemainingTicks).toFloat() / 28.0f).coerceIn(0.0f, 1.0f)
                    }
                }
                net.minecraft.client.renderer.item.ItemProperties.register(
                    florabyssCrossbow,
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("pulling")
                ) { stack, _, entity, _ ->
                    val player = entity as? net.minecraft.world.entity.player.Player
                    val magMode = ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isUsingMagazine(stack) ||
                            (player != null && !ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.findPreferredLoadedMagazine(player).isEmpty)
                    if (entity == null || !entity.isUsingItem || !entity.useItem.`is`(florabyssCrossbow)) {
                        0.0f
                    } else if (magMode) {
                        val usedTicks = stack.getUseDuration(entity) - entity.useItemRemainingTicks
                        if (usedTicks % 14 >= 4) 1.0f else 0.0f
                    } else if (!ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isCharged(stack)) {
                        val usedTicks = stack.getUseDuration(entity) - entity.useItemRemainingTicks
                        if (usedTicks >= 1) 1.0f else 0.0f
                    } else {
                        0.0f
                    }
                }
                net.minecraft.client.renderer.item.ItemProperties.register(
                    florabyssCrossbow,
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("charged")
                ) { stack, _, _, _ ->
                    if (!ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isUsingMagazine(stack) &&
                        ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isCharged(stack)
                    ) 1.0f else 0.0f
                }
                net.minecraft.client.renderer.item.ItemProperties.register(
                    florabyssCrossbow,
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("firework")
                ) { stack, _, _, _ ->
                    val charged = stack.get(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES)
                    if (charged != null && charged.contains(net.minecraft.world.item.Items.FIREWORK_ROCKET)) 1.0f else 0.0f
                }
            }
        }

        modEventBus.addListener { event: net.neoforged.fml.event.lifecycle.FMLClientSetupEvent ->
            event.enqueueWork {
                top.theillusivec4.curios.api.client.CuriosRendererRegistry.register(
                    ru.rlyqaz.divinesouls.item.ModItems.WINGS_OF_WIND.get()
                ) {
                    ru.rlyqaz.divinesouls.client.renderer.WingsCurioRenderer("wings_of_wind")
                }
                top.theillusivec4.curios.api.client.CuriosRendererRegistry.register(
                    ru.rlyqaz.divinesouls.item.ModItems.PHANTOM_WINGS.get()
                ) {
                    ru.rlyqaz.divinesouls.client.renderer.WingsCurioRenderer("phantom_wings")
                }

                // Регистрируем 3D-модель для ванильных Элитр в слоте Curios
                top.theillusivec4.curios.api.client.CuriosRendererRegistry.register(
                    net.minecraft.world.item.Items.ELYTRA
                ) {
                    ru.rlyqaz.divinesouls.client.renderer.WingsCurioRenderer("elytra", isVanillaTexture = true)
                }
            }
        }

        // Подключаем кастомную текстуру 64x64 для Кристального щита Края
        modEventBus.addListener { event: net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent ->
            event.registerItem(
                object : net.neoforged.neoforge.client.extensions.common.IClientItemExtensions {
                    private var renderer: ru.rlyqaz.divinesouls.client.renderer.CrystalShieldRenderer? = null

                    override fun getCustomRenderer(): net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer {
                        if (renderer == null) {
                            renderer = ru.rlyqaz.divinesouls.client.renderer.CrystalShieldRenderer()
                        }
                        return renderer!!
                    }
                },
                ModWeapons.END_CRYSTAL_SHIELD.get()
            )
            event.registerItem(
                object : net.neoforged.neoforge.client.extensions.common.IClientItemExtensions {
                    private var renderer: ru.rlyqaz.divinesouls.client.renderer.CrystalShieldRenderer? = null
                    override fun getCustomRenderer(): net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer {
                        if (renderer == null) {
                            renderer = ru.rlyqaz.divinesouls.client.renderer.CrystalShieldRenderer("enriched_abyssalite_shield")
                        }
                        return renderer!!
                    }
                },
                ModWeapons.ENRICHED_ABYSSALITE_SHIELD.get()
            )
            event.registerItem(
                object : net.neoforged.neoforge.client.extensions.common.IClientItemExtensions {
                    private var renderer: ru.rlyqaz.divinesouls.client.renderer.CrystalShieldRenderer? = null
                    override fun getCustomRenderer(): net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer {
                        if (renderer == null) renderer = ru.rlyqaz.divinesouls.client.renderer.CrystalShieldRenderer("oneirite_shield")
                        return renderer!!
                    }
                },
                ModWeapons.ONEIRITE_SHIELD.get()
            )
            event.registerItem(
                object : net.neoforged.neoforge.client.extensions.common.IClientItemExtensions {
                    override fun getArmPose(
                        entityLiving: net.minecraft.world.entity.LivingEntity,
                        hand: net.minecraft.world.InteractionHand,
                        itemStack: net.minecraft.world.item.ItemStack
                    ): net.minecraft.client.model.HumanoidModel.ArmPose? {
                        if (entityLiving.isUsingItem && entityLiving.usedItemHand == hand) {
                            return net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_HOLD
                        }
                        return null
                    }
                },
                ModWeapons.LIGHT_SPEAR.get()
            )
            event.registerItem(
                object : net.neoforged.neoforge.client.extensions.common.IClientItemExtensions {
                    override fun getArmPose(
                        entityLiving: net.minecraft.world.entity.LivingEntity,
                        hand: net.minecraft.world.InteractionHand,
                        itemStack: net.minecraft.world.item.ItemStack
                    ): net.minecraft.client.model.HumanoidModel.ArmPose? {
                        val magMode = ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isUsingMagazine(itemStack)
                        val charged = ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isCharged(itemStack)
                        if (charged || (entityLiving.isUsingItem && entityLiving.usedItemHand == hand && magMode)) {
                            return net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_HOLD
                        }
                        if (entityLiving.isUsingItem && entityLiving.usedItemHand == hand) {
                            return net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_CHARGE
                        }
                        return null
                    }

                    override fun applyForgeHandTransform(
                        poseStack: com.mojang.blaze3d.vertex.PoseStack,
                        player: net.minecraft.client.player.LocalPlayer,
                        arm: net.minecraft.world.entity.HumanoidArm,
                        itemInHand: net.minecraft.world.item.ItemStack,
                        partialTick: Float,
                        equipProcess: Float,
                        swingProcess: Float
                    ): Boolean {
                        val side = if (arm == net.minecraft.world.entity.HumanoidArm.RIGHT) 1 else -1
                        val hand = if (arm == player.mainArm) net.minecraft.world.InteractionHand.MAIN_HAND else net.minecraft.world.InteractionHand.OFF_HAND
                        val isUsingThisHand = player.isUsingItem && player.usedItemHand == hand
                        val magMode = ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isUsingMagazine(itemInHand) ||
                                !ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.findPreferredLoadedMagazine(player).isEmpty
                        val charged = ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isCharged(itemInHand)

                        // 1. В режиме ОБОЙМЫ: точная центральная поза заряженного ванильного арбалета (X = 0.0 — ровно по центру!)
                        if (isUsingThisHand && magMode && !charged) {
                            poseStack.translate(side * 0.56f, -0.52f + equipProcess * -0.6f, -0.72f)
                            poseStack.translate(side * -0.61f, -0.05f, -0.06f)
                            poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(2.0f))
                            poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(side * 12.0f))
                            poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(0.0f))
                            return true
                        }

                        // 2. Одиночная стрела: пока тянем (до окончания заряда) — держим позу натяжения;
                        // как только зарядился (charged == true), пока кнопка ещё зажата — return false (встаёт в обычную стойку в руке!)
                        if (isUsingThisHand && !charged) {
                            poseStack.translate(side * 0.56f, -0.52f + equipProcess * -0.6f, -0.72f)
                            poseStack.translate(side * -0.478565f, -0.094387f, 0.05731531f)
                            poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-11.935f))
                            poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(side * 65.3f))
                            poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(side * -9.785f))

                            val usedTicks = (itemInHand.getUseDuration(player) - player.useItemRemainingTicks + partialTick).coerceAtMost(28.0f)
                            val pullProgress = (usedTicks / 28.0f).coerceIn(0.0f, 1.0f)
                            poseStack.translate(0.0f, 0.0f, pullProgress * 0.04f)
                            poseStack.scale(1.0f, 1.0f, 1.0f + pullProgress * 0.2f)
                            poseStack.mulPose(com.mojang.math.Axis.YN.rotationDegrees(side * 45.0f))
                            return true
                        }

                        // 3. Когда отпустил кнопку с заряженной одиночной стрелой — ставит ровно по центру!
                        if (!isUsingThisHand && charged) {
                            poseStack.translate(side * 0.56f, -0.52f + equipProcess * -0.6f, -0.72f)
                            poseStack.translate(side * -0.61f, -0.05f, -0.06f)
                            poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(2.0f))
                            poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(side * 12.0f))
                            poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(0.0f))
                            return true
                        }

                        return false
                    }
                },
                ModWeapons.FLORABYSS_CROSSBOW.get(),
                ModWeapons.ONEIRITE_CROSSBOW.get()
            )
        }

        // Регистрируем сетевой пакет для тарана Кристальным щитом при рывке
        modEventBus.addListener { event: net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent ->
            val registrar = event.registrar(MOD_ID)
            registrar.playToServer(
                ru.rlyqaz.divinesouls.network.DashAttackPayload.TYPE,
                ru.rlyqaz.divinesouls.network.DashAttackPayload.STREAM_CODEC,
                ru.rlyqaz.divinesouls.network.DashAttackPayload::handleServer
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
