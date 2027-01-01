package ru.rlyqaz.divinesouls.entity

import net.minecraft.world.entity.SpawnPlacementTypes
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.level.levelgen.Heightmap
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.client.event.EntityRenderersEvent
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent
import ru.rlyqaz.divinesouls.entity.client.MeadowSlimeRenderer
import ru.rlyqaz.divinesouls.entity.client.SandyCrabModel
import ru.rlyqaz.divinesouls.entity.client.SandyCrabRenderer
import ru.rlyqaz.divinesouls.entity.client.SorrowWraithModel
import ru.rlyqaz.divinesouls.entity.client.SorrowWraithRenderer
import ru.rlyqaz.divinesouls.entity.client.TwinWitherSkeletonModel
import ru.rlyqaz.divinesouls.entity.client.TwinWitherSkeletonRenderer
import ru.rlyqaz.divinesouls.entity.client.CaveGoblinModel
import ru.rlyqaz.divinesouls.entity.client.CaveGoblinRenderer
import ru.rlyqaz.divinesouls.entity.client.SwampSpiritModel
import ru.rlyqaz.divinesouls.entity.client.SwampSpiritRenderer
import ru.rlyqaz.divinesouls.entity.client.GiantWaspModel
import ru.rlyqaz.divinesouls.entity.client.GiantWaspRenderer
import ru.rlyqaz.divinesouls.entity.client.PoisonDaggerRenderer
import ru.rlyqaz.divinesouls.entity.client.IceElementalModel
import ru.rlyqaz.divinesouls.entity.client.IceElementalRenderer
import ru.rlyqaz.divinesouls.entity.client.IceShardRenderer
import ru.rlyqaz.divinesouls.entity.client.JungleSpiderRenderer
import ru.rlyqaz.divinesouls.entity.client.ForestEntModel
import ru.rlyqaz.divinesouls.entity.client.ForestEntRenderer
import ru.rlyqaz.divinesouls.entity.client.VoidDragonModel
import ru.rlyqaz.divinesouls.entity.client.VoidDragonRenderer
import ru.rlyqaz.divinesouls.entity.client.SculkCrawlerModel
import ru.rlyqaz.divinesouls.entity.client.SculkCrawlerRenderer
import ru.rlyqaz.divinesouls.entity.client.SculkStalkerModel
import ru.rlyqaz.divinesouls.entity.client.SculkStalkerRenderer
import ru.rlyqaz.divinesouls.entity.client.UnicornModel
import ru.rlyqaz.divinesouls.entity.client.UnicornRenderer
import ru.rlyqaz.divinesouls.entity.client.AstralWandererModel
import ru.rlyqaz.divinesouls.entity.client.AstralWandererRenderer
import ru.rlyqaz.divinesouls.entity.client.LavaGolemModel
import ru.rlyqaz.divinesouls.entity.client.LavaGolemRenderer
import ru.rlyqaz.divinesouls.entity.client.PurpurGuardianModel
import ru.rlyqaz.divinesouls.entity.client.PurpurGuardianRenderer
import ru.rlyqaz.divinesouls.entity.client.AbyssalShadowRenderer
import ru.rlyqaz.divinesouls.entity.client.AbyssalSporelingModel
import ru.rlyqaz.divinesouls.entity.client.AbyssalSporelingRenderer
import ru.rlyqaz.divinesouls.entity.client.AbyssalWalkerModel
import ru.rlyqaz.divinesouls.entity.client.AbyssalWalkerRenderer
import ru.rlyqaz.divinesouls.entity.client.AbyssalRayModel
import ru.rlyqaz.divinesouls.entity.client.AbyssalRayRenderer
import ru.rlyqaz.divinesouls.entity.client.MechaWitherModel
import ru.rlyqaz.divinesouls.entity.client.MechaWitherRenderer
import ru.rlyqaz.divinesouls.entity.client.MechaLaserBoltRenderer
import ru.rlyqaz.divinesouls.entity.client.MechaRocketModel
import ru.rlyqaz.divinesouls.entity.client.MechaRocketRenderer
import ru.rlyqaz.divinesouls.entity.client.JungleBasiliskModel
import ru.rlyqaz.divinesouls.entity.client.JungleBasiliskRenderer
import ru.rlyqaz.divinesouls.entity.client.NetherDemonModel
import ru.rlyqaz.divinesouls.entity.client.NetherDemonRenderer
import ru.rlyqaz.divinesouls.entity.client.ViriditeArrowRenderer
import ru.rlyqaz.divinesouls.entity.client.FallenSeraphModel
import ru.rlyqaz.divinesouls.entity.client.FallenSeraphRenderer
import ru.rlyqaz.divinesouls.entity.client.FallenApostleModel
import ru.rlyqaz.divinesouls.entity.client.FallenApostleRenderer
import ru.rlyqaz.divinesouls.entity.client.AbyssalLurkerModel
import ru.rlyqaz.divinesouls.entity.client.AbyssalLurkerRenderer
import ru.rlyqaz.divinesouls.entity.client.DeepslateArmadilloModel
import ru.rlyqaz.divinesouls.entity.client.DeepslateArmadilloRenderer
import ru.rlyqaz.divinesouls.entity.client.MidnightStagModel
import ru.rlyqaz.divinesouls.entity.client.MidnightStagRenderer
import ru.rlyqaz.divinesouls.entity.client.SomniHopperModel
import ru.rlyqaz.divinesouls.entity.client.SomniHopperRenderer
import ru.rlyqaz.divinesouls.entity.client.FiendModel
import ru.rlyqaz.divinesouls.entity.client.FiendRenderer
import ru.rlyqaz.divinesouls.entity.client.NightmareSpitterModel
import ru.rlyqaz.divinesouls.entity.client.NightmareSpitterRenderer
import ru.rlyqaz.divinesouls.entity.client.NightmareSpitRenderer
import ru.rlyqaz.divinesouls.entity.client.NightmareOrbRenderer
import ru.rlyqaz.divinesouls.entity.client.SpectralKnightModel
import ru.rlyqaz.divinesouls.entity.client.SpectralKnightRenderer
import ru.rlyqaz.divinesouls.entity.client.DreamerModel
import ru.rlyqaz.divinesouls.entity.client.DreamerRenderer
import ru.rlyqaz.divinesouls.entity.client.DreamBeamRenderer
import ru.rlyqaz.divinesouls.entity.client.OneiriteBoltRenderer
import ru.rlyqaz.divinesouls.entity.client.AetherDrifterRenderer
import ru.rlyqaz.divinesouls.entity.client.StarlightWeaverRenderer
import ru.rlyqaz.divinesouls.entity.client.AstralColossusRenderer
import ru.rlyqaz.divinesouls.entity.client.EternitySlashRenderer
import ru.rlyqaz.divinesouls.entity.client.EternityCutRenderer
import ru.rlyqaz.divinesouls.entity.client.PrimordialOphanimRenderer
import ru.rlyqaz.divinesouls.entity.client.CreationCrystalRenderer
import ru.rlyqaz.divinesouls.entity.client.CelestialPillarRenderer
import ru.rlyqaz.divinesouls.entity.client.InfernalPitchforkRenderer
import ru.rlyqaz.divinesouls.entity.client.MimicModel
import ru.rlyqaz.divinesouls.entity.client.MimicRenderer
import ru.rlyqaz.divinesouls.entity.custom.MeadowSlimeEntity
import ru.rlyqaz.divinesouls.entity.custom.SandyCrabEntity
import ru.rlyqaz.divinesouls.entity.custom.SorrowWraithEntity
import ru.rlyqaz.divinesouls.entity.custom.TwinWitherSkeletonEntity
import ru.rlyqaz.divinesouls.entity.custom.VoidDragonEntity
import ru.rlyqaz.divinesouls.entity.custom.CaveGoblinEntity
import ru.rlyqaz.divinesouls.entity.custom.SwampSpiritEntity
import ru.rlyqaz.divinesouls.entity.custom.GiantWaspEntity
import ru.rlyqaz.divinesouls.entity.custom.IceElementalEntity
import ru.rlyqaz.divinesouls.entity.custom.JungleSpiderEntity
import ru.rlyqaz.divinesouls.entity.custom.ForestEntEntity
import ru.rlyqaz.divinesouls.entity.custom.SculkCrawlerEntity
import ru.rlyqaz.divinesouls.entity.custom.SculkStalkerEntity
import ru.rlyqaz.divinesouls.entity.custom.UnicornEntity
import ru.rlyqaz.divinesouls.entity.custom.AstralWandererEntity
import ru.rlyqaz.divinesouls.entity.custom.LavaGolemEntity
import ru.rlyqaz.divinesouls.entity.custom.PurpurGuardianEntity
import ru.rlyqaz.divinesouls.entity.custom.AbyssalShadowEntity
import ru.rlyqaz.divinesouls.entity.custom.AbyssalSporelingEntity
import ru.rlyqaz.divinesouls.entity.custom.AbyssalWalkerEntity
import ru.rlyqaz.divinesouls.entity.custom.AbyssalRayEntity
import ru.rlyqaz.divinesouls.entity.custom.MechaWitherEntity
import ru.rlyqaz.divinesouls.entity.custom.JungleBasiliskEntity
import ru.rlyqaz.divinesouls.entity.custom.NetherDemonEntity
import ru.rlyqaz.divinesouls.entity.custom.FallenSeraphEntity
import ru.rlyqaz.divinesouls.entity.custom.FallenApostleEntity
import ru.rlyqaz.divinesouls.entity.custom.AbyssalLurkerEntity
import ru.rlyqaz.divinesouls.entity.custom.DeepslateArmadilloEntity
import ru.rlyqaz.divinesouls.entity.custom.MidnightStagEntity
import ru.rlyqaz.divinesouls.entity.custom.SomniHopperEntity
import ru.rlyqaz.divinesouls.entity.custom.FiendEntity
import ru.rlyqaz.divinesouls.entity.custom.NightmareSpitterEntity
import ru.rlyqaz.divinesouls.entity.custom.SpectralKnightEntity
import ru.rlyqaz.divinesouls.entity.custom.DreamerEntity
import ru.rlyqaz.divinesouls.entity.custom.MimicEntity


/** ModEntityEvents — Регистрация атрибутов, моделей, рендереров и правил спавна сущностей */
object ModEntityEvents {

    fun register(modEventBus: IEventBus) {
        // 1. Атрибуты (здоровье, урон, скорость)
        modEventBus.addListener { event: EntityAttributeCreationEvent ->
            event.put(ModEntities.VOID_DRAGON.get(), VoidDragonEntity.createAttributes().build())
            event.put(ModEntities.SORROW_WRAITH.get(), SorrowWraithEntity.createAttributes().build())
            event.put(ModEntities.TWIN_WITHER_SKELETON.get(), TwinWitherSkeletonEntity.createAttributes().build())
            event.put(ModEntities.MEADOW_SLIME.get(), MeadowSlimeEntity.createAttributes().build())
            event.put(ModEntities.SANDY_CRAB.get(), SandyCrabEntity.createAttributes().build())
            event.put(ModEntities.CAVE_GOBLIN.get(), CaveGoblinEntity.createAttributes().build())
            event.put(ModEntities.SWAMP_SPIRIT.get(), SwampSpiritEntity.createAttributes().build())
            event.put(ModEntities.GIANT_WASP.get(), GiantWaspEntity.createAttributes().build())
            event.put(ModEntities.ICE_ELEMENTAL.get(), IceElementalEntity.createAttributes().build())
            event.put(ModEntities.JUNGLE_SPIDER.get(), JungleSpiderEntity.createAttributes().build())
            event.put(ModEntities.FOREST_ENT.get(), ForestEntEntity.createAttributes().build())
            event.put(ModEntities.SCULK_CRAWLER.get(), SculkCrawlerEntity.createAttributes().build())
            event.put(ModEntities.SCULK_STALKER.get(), SculkStalkerEntity.createAttributes().build())
            event.put(ModEntities.UNICORN.get(), UnicornEntity.createAttributes().build())
            event.put(ModEntities.ASTRAL_WANDERER.get(), AstralWandererEntity.createAttributes().build())
            event.put(ModEntities.LAVA_GOLEM.get(), LavaGolemEntity.createAttributes().build())
            event.put(ModEntities.PURPUR_GUARDIAN.get(), PurpurGuardianEntity.createAttributes().build())
            event.put(ModEntities.ABYSSAL_SHADOW.get(), AbyssalShadowEntity.createAttributes().build())
            event.put(ModEntities.ABYSSAL_SPORELING.get(), AbyssalSporelingEntity.createAttributes().build())
            event.put(ModEntities.ABYSSAL_WALKER.get(), AbyssalWalkerEntity.createAttributes().build())
            event.put(ModEntities.ABYSSAL_RAY.get(), AbyssalRayEntity.createAttributes().build())
            event.put(ModEntities.MECHA_WITHER.get(), MechaWitherEntity.createAttributes().build())
            event.put(ModEntities.JUNGLE_BASILISK.get(), JungleBasiliskEntity.createAttributes().build())
            event.put(ModEntities.NETHER_DEMON.get(), NetherDemonEntity.createAttributes().build())
            event.put(ModEntities.FALLEN_SERAPH.get(), FallenSeraphEntity.createAttributes().build())
            event.put(ModEntities.FALLEN_APOSTLE.get(), FallenApostleEntity.createAttributes().build())
            event.put(ModEntities.ABYSSAL_LURKER.get(), AbyssalLurkerEntity.createAttributes().build())
            event.put(ModEntities.DEEPSLATE_ARMADILLO.get(), DeepslateArmadilloEntity.createAttributes().build())
            event.put(ModEntities.MIDNIGHT_STAG.get(), MidnightStagEntity.createAttributes().build())
            event.put(ModEntities.SOMNI_HOPPER.get(), SomniHopperEntity.createAttributes().build())
            event.put(ModEntities.FIEND.get(), FiendEntity.createAttributes().build())
            event.put(ModEntities.NIGHTMARE_SPITTER.get(), NightmareSpitterEntity.createAttributes().build())
            event.put(ModEntities.TWILIGHT_TWIN_AXE.get(), ru.rlyqaz.divinesouls.entity.custom.TwilightTwinAxeEntity.createAttributes().build())
            event.put(ModEntities.TWILIGHT_TWIN_BOW.get(), ru.rlyqaz.divinesouls.entity.custom.TwilightTwinBowEntity.createAttributes().build())
            event.put(ModEntities.SPECTRAL_KNIGHT.get(), SpectralKnightEntity.createAttributes().build())
            event.put(ModEntities.DREAMER.get(), DreamerEntity.createAttributes().build())
            event.put(ModEntities.AETHER_DRIFTER.get(), ru.rlyqaz.divinesouls.entity.custom.AetherDrifterEntity.createAttributes().build())
            event.put(ModEntities.AETHER_FINCH.get(), ru.rlyqaz.divinesouls.entity.custom.AetherFinchEntity.createAttributes().build())
            event.put(ModEntities.STARLIGHT_WEAVER.get(), ru.rlyqaz.divinesouls.entity.custom.StarlightWeaverEntity.createAttributes().build())
            event.put(ModEntities.ASTRAL_COLOSSUS.get(), ru.rlyqaz.divinesouls.entity.custom.AstralColossusEntity.createAttributes().build())
            event.put(ModEntities.PRIMORDIAL_OPHANIM.get(), ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity.createAttributes().build())
            event.put(ModEntities.CREATION_CRYSTAL.get(), ru.rlyqaz.divinesouls.entity.custom.CreationCrystalEntity.createAttributes().build())
            event.put(ModEntities.MIMIC.get(), MimicEntity.createAttributes().build())

        }

        // 2. Рендереры мобов
        modEventBus.addListener { event: EntityRenderersEvent.RegisterRenderers ->
            event.registerEntityRenderer(ModEntities.SORROW_WRAITH.get(), ::SorrowWraithRenderer)
            event.registerEntityRenderer(ModEntities.TWIN_WITHER_SKELETON.get(), ::TwinWitherSkeletonRenderer)
            event.registerEntityRenderer(ModEntities.MEADOW_SLIME.get(), ::MeadowSlimeRenderer)
            event.registerEntityRenderer(ModEntities.SANDY_CRAB.get(), ::SandyCrabRenderer)
            event.registerEntityRenderer(ModEntities.CAVE_GOBLIN.get(), ::CaveGoblinRenderer)
            event.registerEntityRenderer(ModEntities.SWAMP_SPIRIT.get(), ::SwampSpiritRenderer)
            event.registerEntityRenderer(ModEntities.GIANT_WASP.get(), ::GiantWaspRenderer)
            event.registerEntityRenderer(ModEntities.POISON_DAGGER.get(), ::PoisonDaggerRenderer)
            event.registerEntityRenderer(ModEntities.ICE_ELEMENTAL.get(), ::IceElementalRenderer)
            event.registerEntityRenderer(ModEntities.ICE_SHARD.get(), ::IceShardRenderer)
            event.registerEntityRenderer(ModEntities.JUNGLE_SPIDER.get(), ::JungleSpiderRenderer)
            event.registerEntityRenderer(ModEntities.FOREST_ENT.get(), ::ForestEntRenderer)
            event.registerEntityRenderer(ModEntities.VOID_DRAGON.get(), ::VoidDragonRenderer)
            event.registerEntityRenderer(ModEntities.SCULK_CRAWLER.get(), ::SculkCrawlerRenderer)
            event.registerEntityRenderer(ModEntities.SCULK_STALKER.get(), ::SculkStalkerRenderer)
            event.registerEntityRenderer(ModEntities.UNICORN.get(), ::UnicornRenderer)
            event.registerEntityRenderer(ModEntities.ASTRAL_WANDERER.get(), ::AstralWandererRenderer)
            event.registerEntityRenderer(ModEntities.LAVA_GOLEM.get(), ::LavaGolemRenderer)
            event.registerEntityRenderer(ModEntities.PURPUR_GUARDIAN.get(), ::PurpurGuardianRenderer)
            event.registerEntityRenderer(ModEntities.LOCATOR_EYE.get()) { ctx ->
                net.minecraft.client.renderer.entity.ThrownItemRenderer(ctx, 1.0f, true)
            }
            event.registerEntityRenderer(ModEntities.ABYSSAL_SHADOW.get(), ::AbyssalShadowRenderer)
            event.registerEntityRenderer(ModEntities.ABYSSAL_SPORELING.get(), ::AbyssalSporelingRenderer)
            event.registerEntityRenderer(ModEntities.ABYSSAL_WALKER.get(), ::AbyssalWalkerRenderer)
            event.registerEntityRenderer(ModEntities.ABYSSAL_RAY.get(), ::AbyssalRayRenderer)
            event.registerEntityRenderer(ModEntities.MECHA_WITHER.get(), ::MechaWitherRenderer)
            event.registerEntityRenderer(ModEntities.MECHA_LASER_BOLT.get(), ::MechaLaserBoltRenderer)
            event.registerEntityRenderer(ModEntities.MECHA_ROCKET.get(), ::MechaRocketRenderer)
            event.registerEntityRenderer(ModEntities.JUNGLE_BASILISK.get(), ::JungleBasiliskRenderer)
            event.registerEntityRenderer(ModEntities.NETHER_DEMON.get(), ::NetherDemonRenderer)
            event.registerEntityRenderer(ModEntities.VIRIDITE_ARROW.get(), ::ViriditeArrowRenderer)
            event.registerEntityRenderer(ModEntities.FALLEN_SERAPH.get(), ::FallenSeraphRenderer)
            event.registerEntityRenderer(ModEntities.FALLEN_APOSTLE.get(), ::FallenApostleRenderer)
            event.registerEntityRenderer(ModEntities.ABYSSAL_LURKER.get(), ::AbyssalLurkerRenderer)
            event.registerEntityRenderer(ModEntities.DEEPSLATE_ARMADILLO.get(), ::DeepslateArmadilloRenderer)
            event.registerEntityRenderer(ModEntities.MIDNIGHT_STAG.get(), ::MidnightStagRenderer)
            event.registerEntityRenderer(ModEntities.SOMNI_HOPPER.get(), ::SomniHopperRenderer)
            event.registerEntityRenderer(ModEntities.FIEND.get(), ::FiendRenderer)
            event.registerEntityRenderer(ModEntities.NIGHTMARE_SPITTER.get(), ::NightmareSpitterRenderer)
            event.registerEntityRenderer(ModEntities.NIGHTMARE_SPIT.get(), ::NightmareSpitRenderer)
            event.registerEntityRenderer(ModEntities.FLORABYSS_KNIFE.get()) { ctx ->
                ru.rlyqaz.divinesouls.entity.client.FlorabyssKnifeRenderer(ctx)
            }
            event.registerEntityRenderer(ModEntities.NIGHTMARE_ORB.get(), ::NightmareOrbRenderer)
            event.registerEntityRenderer(ModEntities.TWILIGHT_TWIN_AXE.get()) { ctx ->
                ru.rlyqaz.divinesouls.entity.client.TwilightTwinRenderer(
                    ctx,
                    ru.rlyqaz.divinesouls.entity.client.TwilightTwinAxeModel(
                        ctx.bakeLayer(ru.rlyqaz.divinesouls.entity.client.TwilightTwinAxeModel.LAYER_LOCATION)
                    ),
                    "twilight_twin_axe",
                    1.44f
                )
            }
            event.registerEntityRenderer(ModEntities.TWILIGHT_TWIN_BOW.get()) { ctx ->
                ru.rlyqaz.divinesouls.entity.client.TwilightTwinRenderer(
                    ctx,
                    ru.rlyqaz.divinesouls.entity.client.TwilightTwinBowModel(
                        ctx.bakeLayer(ru.rlyqaz.divinesouls.entity.client.TwilightTwinBowModel.LAYER_LOCATION)
                    ),
                    "twilight_twin_bow",
                    1.40f
                )
            }
            event.registerEntityRenderer(ModEntities.SPECTRAL_KNIGHT.get(), ::SpectralKnightRenderer)
            event.registerEntityRenderer(ModEntities.DREAMER.get(), ::DreamerRenderer)
            event.registerEntityRenderer(ModEntities.DREAM_BEAM.get(), ::DreamBeamRenderer)
            event.registerEntityRenderer(ModEntities.ONEIRITE_BOLT.get(), ::OneiriteBoltRenderer)
            event.registerEntityRenderer(ModEntities.AETHER_DRIFTER.get(), ::AetherDrifterRenderer)
            event.registerEntityRenderer(ModEntities.AETHER_FINCH.get(), { ctx -> ru.rlyqaz.divinesouls.entity.client.AetherFinchRenderer(ctx) })
            event.registerEntityRenderer(ModEntities.STARLIGHT_WEAVER.get(), ::StarlightWeaverRenderer)
            event.registerEntityRenderer(ModEntities.ASTRAL_COLOSSUS.get(), ::AstralColossusRenderer)
            event.registerEntityRenderer(ModEntities.ETERNITY_SLASH.get(), ::EternitySlashRenderer)
            event.registerEntityRenderer(ModEntities.ETERNITY_CUT.get(), ::EternityCutRenderer)
            event.registerEntityRenderer(ModEntities.PRIMORDIAL_OPHANIM.get(), ::PrimordialOphanimRenderer)
            event.registerEntityRenderer(ModEntities.CREATION_CRYSTAL.get(), ::CreationCrystalRenderer)
            event.registerEntityRenderer(ModEntities.CELESTIAL_PILLAR.get(), ::CelestialPillarRenderer)
            event.registerEntityRenderer(ModEntities.INFERNAL_PITCHFORK.get(), ::InfernalPitchforkRenderer)
            event.registerEntityRenderer(ModEntities.MIMIC.get(), ::MimicRenderer)
        }

        // 3. 3D-слои моделей
        modEventBus.addListener { event: EntityRenderersEvent.RegisterLayerDefinitions ->
            event.registerLayerDefinition(SorrowWraithModel.LAYER_LOCATION) {
                SorrowWraithModel.createBodyLayer()
            }
            event.registerLayerDefinition(TwinWitherSkeletonModel.LAYER_LOCATION) {
                TwinWitherSkeletonModel.createBodyLayer()
            }
            event.registerLayerDefinition(SandyCrabModel.LAYER_LOCATION) {
                SandyCrabModel.createBodyLayer()
            }
            event.registerLayerDefinition(CaveGoblinModel.LAYER_LOCATION) {
                CaveGoblinModel.createBodyLayer()
            }
            event.registerLayerDefinition(SwampSpiritModel.LAYER_LOCATION) {
                SwampSpiritModel.createBodyLayer()
            }
            event.registerLayerDefinition(GiantWaspModel.LAYER_LOCATION) {
                GiantWaspModel.createBodyLayer()
            }
            event.registerLayerDefinition(IceElementalModel.LAYER_LOCATION) {
                IceElementalModel.createBodyLayer()
            }
            event.registerLayerDefinition(ForestEntModel.LAYER_LOCATION) {
                ForestEntModel.createBodyLayer()
            }
            event.registerLayerDefinition(VoidDragonModel.LAYER_LOCATION) {
                VoidDragonModel.createBodyLayer()
            }
            event.registerLayerDefinition(SculkCrawlerModel.LAYER_LOCATION) {
                SculkCrawlerModel.createBodyLayer()
            }
            event.registerLayerDefinition(SculkStalkerModel.LAYER_LOCATION) {
                SculkStalkerModel.createBodyLayer()
            }
            event.registerLayerDefinition(UnicornModel.LAYER_LOCATION) {
                UnicornModel.createBodyLayer()
            }
            event.registerLayerDefinition(AstralWandererModel.LAYER_LOCATION) {
                AstralWandererModel.createBodyLayer()
            }
            event.registerLayerDefinition(LavaGolemModel.LAYER_LOCATION) {
                LavaGolemModel.createBodyLayer()
            }
            event.registerLayerDefinition(PurpurGuardianModel.LAYER_LOCATION) {
                PurpurGuardianModel.createBodyLayer()
            }
            event.registerLayerDefinition(AbyssalSporelingModel.LAYER_LOCATION) {
                AbyssalSporelingModel.createBodyLayer()
            }
            event.registerLayerDefinition(AbyssalWalkerModel.LAYER_LOCATION) {
                AbyssalWalkerModel.createBodyLayer()
            }
            event.registerLayerDefinition(AbyssalRayModel.LAYER_LOCATION) {
                AbyssalRayModel.createBodyLayer()
            }
            event.registerLayerDefinition(MechaWitherModel.LAYER_LOCATION) {
                MechaWitherModel.createBodyLayer()
            }
            event.registerLayerDefinition(MechaRocketModel.LAYER_LOCATION) {
                MechaRocketModel.createBodyLayer()
            }
            event.registerLayerDefinition(JungleBasiliskModel.LAYER_LOCATION) {
                JungleBasiliskModel.createBodyLayer()
            }
            event.registerLayerDefinition(NetherDemonModel.LAYER_LOCATION) {
                NetherDemonModel.createBodyLayer()
            }
            event.registerLayerDefinition(FallenSeraphModel.LAYER_LOCATION) {
                FallenSeraphModel.createBodyLayer()
            }
            event.registerLayerDefinition(FallenApostleModel.LAYER_LOCATION) {
                FallenApostleModel.createBodyLayer()
            }
            event.registerLayerDefinition(AbyssalLurkerModel.LAYER_LOCATION) {
                AbyssalLurkerModel.createBodyLayer()
            }
            event.registerLayerDefinition(DeepslateArmadilloModel.LAYER_LOCATION) {
                DeepslateArmadilloModel.createBodyLayer()
            }
            event.registerLayerDefinition(ru.rlyqaz.divinesouls.entity.client.InfernalPitchforkModel.LAYER_LOCATION) {
                ru.rlyqaz.divinesouls.entity.client.InfernalPitchforkModel.createLayer()
            }
            event.registerLayerDefinition(ru.rlyqaz.divinesouls.entity.client.DeepslateArmadilloCurledModel.LAYER_LOCATION) {
                ru.rlyqaz.divinesouls.entity.client.DeepslateArmadilloCurledModel.createBodyLayer()
            }
            event.registerLayerDefinition(MidnightStagModel.LAYER_LOCATION) {
                MidnightStagModel.createBodyLayer()
            }
            event.registerLayerDefinition(SomniHopperModel.LAYER_LOCATION) {
                SomniHopperModel.createBodyLayer()
            }
            event.registerLayerDefinition(FiendModel.LAYER_LOCATION) {
                FiendModel.createBodyLayer()
            }
            event.registerLayerDefinition(NightmareSpitterModel.LAYER_LOCATION) {
                NightmareSpitterModel.createBodyLayer()
            }
            event.registerLayerDefinition(ru.rlyqaz.divinesouls.entity.client.TwilightTwinAxeModel.LAYER_LOCATION) {
                ru.rlyqaz.divinesouls.entity.client.TwilightTwinAxeModel.createBodyLayer()
            }
            event.registerLayerDefinition(ru.rlyqaz.divinesouls.entity.client.TwilightTwinBowModel.LAYER_LOCATION) {
                ru.rlyqaz.divinesouls.entity.client.TwilightTwinBowModel.createBodyLayer()
            }
            event.registerLayerDefinition(SpectralKnightModel.LAYER_LOCATION) {
                SpectralKnightModel.createBodyLayer()
            }
            event.registerLayerDefinition(ru.rlyqaz.divinesouls.entity.client.AetherFinchModel.LAYER_LOCATION) {
                ru.rlyqaz.divinesouls.entity.client.AetherFinchModel.createBodyLayer()
            }
            event.registerLayerDefinition(DreamerModel.LAYER_LOCATION) {
                DreamerModel.createBodyLayer()
            }
            event.registerLayerDefinition(MimicModel.LAYER_LOCATION) {
                MimicModel.createBodyLayer()
            }
        }

        // 4. Правила естественного спавна
        modEventBus.addListener { event: RegisterSpawnPlacementsEvent ->
            event.register(
                ModEntities.SORROW_WRAITH.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR
            )
            event.register(
                ModEntities.MEADOW_SLIME.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MeadowSlimeEntity::checkMeadowSlimeSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.SANDY_CRAB.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SandyCrabEntity::checkSandyCrabSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.CAVE_GOBLIN.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                CaveGoblinEntity::checkCaveGoblinSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.SWAMP_SPIRIT.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SwampSpiritEntity::checkSwampSpiritSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.GIANT_WASP.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                GiantWaspEntity::checkGiantWaspSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.ICE_ELEMENTAL.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                IceElementalEntity::checkIceElementalSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.JUNGLE_SPIDER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                JungleSpiderEntity::checkJungleSpiderSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.FOREST_ENT.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ForestEntEntity::checkForestEntSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.VOID_DRAGON.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                VoidDragonEntity::checkVoidDragonSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.SCULK_CRAWLER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SculkCrawlerEntity::checkSculkCrawlerSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.SCULK_STALKER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SculkStalkerEntity::checkSculkStalkerSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.UNICORN.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                UnicornEntity::checkUnicornSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.ASTRAL_WANDERER.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                AstralWandererEntity::checkAstralWandererSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.LAVA_GOLEM.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                LavaGolemEntity::checkLavaGolemSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.ABYSSAL_SHADOW.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                AbyssalShadowEntity::checkAbyssalShadowSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.ABYSSAL_SPORELING.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                AbyssalSporelingEntity::checkAbyssalSporelingSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.ABYSSAL_WALKER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                AbyssalWalkerEntity::checkAbyssalWalkerSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.ABYSSAL_RAY.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                AbyssalRayEntity::checkAbyssalRaySpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.JUNGLE_BASILISK.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                JungleBasiliskEntity::checkJungleBasiliskSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.FALLEN_APOSTLE.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                FallenApostleEntity::checkFallenApostleSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.ABYSSAL_LURKER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                AbyssalLurkerEntity::checkAbyssalLurkerSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.DEEPSLATE_ARMADILLO.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                DeepslateArmadilloEntity::checkDeepslateArmadilloSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.NETHER_DEMON.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                NetherDemonEntity::checkNetherDemonSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.MIDNIGHT_STAG.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MidnightStagEntity::checkMidnightStagSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.SOMNI_HOPPER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SomniHopperEntity::checkSomniHopperSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.FIEND.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                FiendEntity::checkFiendSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.NIGHTMARE_SPITTER.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                NightmareSpitterEntity::checkNightmareSpitterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.AETHER_FINCH.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ru.rlyqaz.divinesouls.entity.custom.AetherFinchEntity::checkAetherFinchSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.SPECTRAL_KNIGHT.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SpectralKnightEntity::checkSpectralKnightSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
            event.register(
                ModEntities.MIMIC.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MimicEntity::checkMimicSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            )
        }
    }
}
