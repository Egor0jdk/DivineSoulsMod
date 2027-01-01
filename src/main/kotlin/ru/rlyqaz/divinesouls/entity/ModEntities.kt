package ru.rlyqaz.divinesouls.entity

import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobCategory
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.VoidDragonEntity
import ru.rlyqaz.divinesouls.entity.custom.SorrowWraithEntity
import ru.rlyqaz.divinesouls.entity.custom.TwinWitherSkeletonEntity
import ru.rlyqaz.divinesouls.entity.custom.MeadowSlimeEntity
import ru.rlyqaz.divinesouls.entity.custom.SandyCrabEntity
import ru.rlyqaz.divinesouls.entity.custom.CaveGoblinEntity
import ru.rlyqaz.divinesouls.entity.custom.SwampSpiritEntity
import ru.rlyqaz.divinesouls.entity.custom.GiantWaspEntity
import ru.rlyqaz.divinesouls.entity.custom.PoisonDaggerEntity
import ru.rlyqaz.divinesouls.entity.custom.IceElementalEntity
import ru.rlyqaz.divinesouls.entity.custom.IceShardEntity
import ru.rlyqaz.divinesouls.entity.custom.JungleSpiderEntity
import ru.rlyqaz.divinesouls.entity.custom.ForestEntEntity
import ru.rlyqaz.divinesouls.entity.custom.SculkCrawlerEntity
import ru.rlyqaz.divinesouls.entity.custom.SculkStalkerEntity
import ru.rlyqaz.divinesouls.entity.custom.UnicornEntity
import ru.rlyqaz.divinesouls.entity.custom.AstralWandererEntity
import ru.rlyqaz.divinesouls.entity.custom.LavaGolemEntity
import ru.rlyqaz.divinesouls.entity.custom.PurpurGuardianEntity
import ru.rlyqaz.divinesouls.entity.custom.LocatorEyeEntity
import ru.rlyqaz.divinesouls.entity.custom.AbyssalShadowEntity
import ru.rlyqaz.divinesouls.entity.custom.AbyssalSporelingEntity
import ru.rlyqaz.divinesouls.entity.custom.AbyssalWalkerEntity
import ru.rlyqaz.divinesouls.entity.custom.AbyssalRayEntity
import ru.rlyqaz.divinesouls.entity.custom.MechaWitherEntity
import ru.rlyqaz.divinesouls.entity.custom.MechaLaserBoltEntity
import ru.rlyqaz.divinesouls.entity.custom.MechaRocketEntity
import ru.rlyqaz.divinesouls.entity.custom.JungleBasiliskEntity
import ru.rlyqaz.divinesouls.entity.custom.NetherDemonEntity
import ru.rlyqaz.divinesouls.entity.custom.ViriditeArrowEntity
import ru.rlyqaz.divinesouls.entity.custom.FallenSeraphEntity
import ru.rlyqaz.divinesouls.entity.custom.FallenApostleEntity
import ru.rlyqaz.divinesouls.entity.custom.AbyssalLurkerEntity
import ru.rlyqaz.divinesouls.entity.custom.DeepslateArmadilloEntity
import ru.rlyqaz.divinesouls.entity.custom.MidnightStagEntity
import ru.rlyqaz.divinesouls.entity.custom.SomniHopperEntity
import ru.rlyqaz.divinesouls.entity.custom.FiendEntity
import ru.rlyqaz.divinesouls.entity.custom.NightmareSpitterEntity
import ru.rlyqaz.divinesouls.entity.custom.NightmareSpitEntity
import ru.rlyqaz.divinesouls.entity.custom.FlorabyssKnifeEntity
import ru.rlyqaz.divinesouls.entity.custom.NightmareOrbEntity
import ru.rlyqaz.divinesouls.entity.custom.TwilightTwinAxeEntity
import ru.rlyqaz.divinesouls.entity.custom.TwilightTwinBowEntity
import ru.rlyqaz.divinesouls.entity.custom.SpectralKnightEntity
import ru.rlyqaz.divinesouls.entity.custom.DreamerEntity
import ru.rlyqaz.divinesouls.entity.custom.DreamBeamEntity
import ru.rlyqaz.divinesouls.entity.custom.OneiriteBoltEntity
import ru.rlyqaz.divinesouls.entity.custom.AetherDrifterEntity
import ru.rlyqaz.divinesouls.entity.custom.AetherFinchEntity
import ru.rlyqaz.divinesouls.entity.custom.StarlightWeaverEntity
import ru.rlyqaz.divinesouls.entity.custom.AstralColossusEntity
import ru.rlyqaz.divinesouls.entity.custom.MimicEntity

import java.util.function.Supplier

/** ModEntities — Регистратор всех мобов, боссов и снарядов мода */
object ModEntities {
    private val REGISTRY: DeferredRegister<EntityType<*>> =
        DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, DivineSoulsMod.MOD_ID)

    // ФИКС: Переписали через явный Supplier, чтобы убрать ошибку Overload resolution ambiguity на первой строчке!
    val VOID_DRAGON: Supplier<EntityType<VoidDragonEntity>> = REGISTRY.register("void_dragon", Supplier {
        EntityType.Builder.of({ type: EntityType<VoidDragonEntity>, level ->
            VoidDragonEntity(type, level)
        }, MobCategory.MONSTER)
            .sized(1.2f, 1.2f)
            .build("void_dragon")
    })

    // БАГФИКС: Используем явную обёртку Supplier, чтобы намертво уничтожить Overload resolution ambiguity!
    val SORROW_WRAITH = REGISTRY.register("sorrow_wraith", java.util.function.Supplier {
        net.minecraft.world.entity.EntityType.Builder.of({ type: net.minecraft.world.entity.EntityType<SorrowWraithEntity>, level ->
            SorrowWraithEntity(type, level)
        }, net.minecraft.world.entity.MobCategory.MONSTER)
            .sized(0.6f, 1.8f)
            .build("sorrow_wraith")
    })

    val TWIN_WITHER_SKELETON: Supplier<EntityType<TwinWitherSkeletonEntity>> = REGISTRY.register("twin_wither_skeleton", Supplier {
        EntityType.Builder.of(::TwinWitherSkeletonEntity, MobCategory.MONSTER)
            .sized(0.95f, 3.1f)
            .fireImmune()
            .build("twin_wither_skeleton")
    })

    val MEADOW_SLIME: Supplier<EntityType<MeadowSlimeEntity>> = REGISTRY.register("meadow_slime", Supplier {
        EntityType.Builder.of(::MeadowSlimeEntity, MobCategory.MONSTER)
            .sized(0.52f, 0.52f)
            .clientTrackingRange(10)
            .build("meadow_slime")
    })

    val SANDY_CRAB: Supplier<EntityType<SandyCrabEntity>> = REGISTRY.register("sandy_crab", Supplier {
        EntityType.Builder.of(::SandyCrabEntity, MobCategory.MONSTER)
            .sized(0.85f, 0.55f)
            .clientTrackingRange(10)
            .build("sandy_crab")
    })

    val CAVE_GOBLIN: Supplier<EntityType<CaveGoblinEntity>> = REGISTRY.register("cave_goblin", Supplier {
        EntityType.Builder.of(::CaveGoblinEntity, MobCategory.MONSTER)
            .sized(0.6f, 1.4f)
            .clientTrackingRange(10)
            .build("cave_goblin")
    })

    val SWAMP_SPIRIT: Supplier<EntityType<SwampSpiritEntity>> = REGISTRY.register("swamp_spirit", Supplier {
        EntityType.Builder.of(::SwampSpiritEntity, MobCategory.MONSTER)
            .sized(0.65f, 0.65f)
            .clientTrackingRange(12)
            .build("swamp_spirit")
    })

    val GIANT_WASP: Supplier<EntityType<GiantWaspEntity>> = REGISTRY.register("giant_wasp", Supplier {
        EntityType.Builder.of(::GiantWaspEntity, MobCategory.MONSTER)
            .sized(0.85f, 0.95f)
            .clientTrackingRange(10)
            .build("giant_wasp")
    })

    val POISON_DAGGER: Supplier<EntityType<PoisonDaggerEntity>> = REGISTRY.register("poison_dagger", Supplier {
        EntityType.Builder.of(::PoisonDaggerEntity, MobCategory.MISC)
            .sized(0.25f, 0.25f)
            .clientTrackingRange(4)
            .updateInterval(10)
            .build("poison_dagger")
    })

    val ICE_ELEMENTAL: Supplier<EntityType<IceElementalEntity>> = REGISTRY.register("ice_elemental", Supplier {
        EntityType.Builder.of(::IceElementalEntity, MobCategory.MONSTER)
            .sized(0.95f, 1.35f)
            .clientTrackingRange(12)
            .build("ice_elemental")
    })

    val ICE_SHARD: Supplier<EntityType<IceShardEntity>> = REGISTRY.register("ice_shard", Supplier {
        EntityType.Builder.of(::IceShardEntity, MobCategory.MISC)
            .sized(0.3f, 0.3f)
            .clientTrackingRange(6)
            .updateInterval(10)
            .build("ice_shard")
    })

    val JUNGLE_SPIDER: Supplier<EntityType<JungleSpiderEntity>> = REGISTRY.register("jungle_spider", Supplier {
        EntityType.Builder.of(::JungleSpiderEntity, MobCategory.MONSTER)
            .sized(1.25f, 0.8f)
            .clientTrackingRange(8)
            .build("jungle_spider")
    })

    val FOREST_ENT: Supplier<EntityType<ForestEntEntity>> = REGISTRY.register("forest_ent", Supplier {
        EntityType.Builder.of(::ForestEntEntity, MobCategory.MONSTER)
            .sized(1.0f, 4.0f)
            .clientTrackingRange(10)
            .build("forest_ent")
    })

    val SCULK_CRAWLER: Supplier<EntityType<SculkCrawlerEntity>> = REGISTRY.register("sculk_crawler", Supplier {
        EntityType.Builder.of(::SculkCrawlerEntity, MobCategory.MONSTER)
            .sized(1.15f, 0.75f)
            .clientTrackingRange(10)
            .build("sculk_crawler")
    })

    val SCULK_STALKER: Supplier<EntityType<SculkStalkerEntity>> = REGISTRY.register("sculk_stalker", Supplier {
        EntityType.Builder.of(::SculkStalkerEntity, MobCategory.MONSTER)
            .sized(0.85f, 1.95f)
            .clientTrackingRange(12)
            .build("sculk_stalker")
    })

    val UNICORN: Supplier<EntityType<UnicornEntity>> = REGISTRY.register("unicorn", Supplier {
        EntityType.Builder.of(::UnicornEntity, MobCategory.MONSTER)
            .sized(1.35f, 1.6f)
            .clientTrackingRange(12)
            .build("unicorn")
    })

    val ASTRAL_WANDERER: Supplier<EntityType<AstralWandererEntity>> = REGISTRY.register("astral_wanderer", Supplier {
        EntityType.Builder.of(::AstralWandererEntity, MobCategory.MONSTER)
            .sized(0.75f, 1.85f)
            .clientTrackingRange(12)
            .build("astral_wanderer")
    })

    val LAVA_GOLEM: Supplier<EntityType<LavaGolemEntity>> = REGISTRY.register("lava_golem", Supplier {
        EntityType.Builder.of(::LavaGolemEntity, MobCategory.MONSTER)
            .sized(1.85f, 2.95f)
            .fireImmune()
            .clientTrackingRange(12)
            .build("lava_golem")
    })

    val PURPUR_GUARDIAN: Supplier<EntityType<PurpurGuardianEntity>> = REGISTRY.register("purpur_guardian", Supplier {
        EntityType.Builder.of(::PurpurGuardianEntity, MobCategory.MONSTER)
            .sized(1.05f, 2.25f)
            .clientTrackingRange(12)
            .build("purpur_guardian")
    })

    val LOCATOR_EYE: Supplier<EntityType<LocatorEyeEntity>> = REGISTRY.register("locator_eye", Supplier {
        EntityType.Builder.of(::LocatorEyeEntity, MobCategory.MISC)
            .sized(0.25f, 0.25f)
            .clientTrackingRange(4)
            .updateInterval(4)
            .build("locator_eye")
    })

    val ABYSSAL_SHADOW: Supplier<EntityType<AbyssalShadowEntity>> = REGISTRY.register("abyssal_shadow", Supplier {
        EntityType.Builder.of(::AbyssalShadowEntity, MobCategory.MONSTER)
            .sized(0.65f, 1.85f)
            .clientTrackingRange(12)
            .build("abyssal_shadow")
    })

    val ABYSSAL_SPORELING: Supplier<EntityType<AbyssalSporelingEntity>> = REGISTRY.register("abyssal_sporeling", Supplier {
        EntityType.Builder.of(::AbyssalSporelingEntity, MobCategory.MONSTER)
            .sized(0.75f, 1.15f)
            .clientTrackingRange(10)
            .build("abyssal_sporeling")
    })

    val ABYSSAL_WALKER: Supplier<EntityType<AbyssalWalkerEntity>> = REGISTRY.register("abyssal_walker", Supplier {
        EntityType.Builder.of(::AbyssalWalkerEntity, MobCategory.MONSTER)
            .sized(0.75f, 2.25f)
            .clientTrackingRange(12)
            .build("abyssal_walker")
    })

    val ABYSSAL_RAY: Supplier<EntityType<AbyssalRayEntity>> = REGISTRY.register("abyssal_ray", Supplier {
        EntityType.Builder.of(::AbyssalRayEntity, MobCategory.MONSTER)
            .sized(2.35f, 0.85f)
            .clientTrackingRange(14)
            .build("abyssal_ray")
    })

    val MECHA_WITHER: Supplier<EntityType<MechaWitherEntity>> = REGISTRY.register("mecha_wither", Supplier {
        EntityType.Builder.of(::MechaWitherEntity, MobCategory.MONSTER)
            .sized(1.1f, 3.2f)
            .fireImmune()
            .clientTrackingRange(16)
            .build("mecha_wither")
    })

    val MECHA_LASER_BOLT: Supplier<EntityType<MechaLaserBoltEntity>> = REGISTRY.register("mecha_laser_bolt", Supplier {
        EntityType.Builder.of(::MechaLaserBoltEntity, MobCategory.MISC)
            .sized(0.3f, 0.3f)
            .clientTrackingRange(12)
            .updateInterval(4)
            .build("mecha_laser_bolt")
    })

    val MECHA_ROCKET: Supplier<EntityType<MechaRocketEntity>> = REGISTRY.register("mecha_rocket", Supplier {
        EntityType.Builder.of(::MechaRocketEntity, MobCategory.MISC)
            .sized(0.45f, 0.45f)
            .clientTrackingRange(12)
            .updateInterval(4)
            .build("mecha_rocket")
    })

    val JUNGLE_BASILISK: Supplier<EntityType<JungleBasiliskEntity>> = REGISTRY.register("jungle_basilisk", Supplier {
        EntityType.Builder.of(::JungleBasiliskEntity, MobCategory.MONSTER)
            .sized(1.25f, 1.1f)
            .clientTrackingRange(12)
            .build("jungle_basilisk")
    })

    val NETHER_DEMON: Supplier<EntityType<NetherDemonEntity>> = REGISTRY.register("nether_demon", Supplier {
        EntityType.Builder.of(::NetherDemonEntity, MobCategory.MONSTER)
            .sized(0.85f, 2.1f)
            .fireImmune()
            .clientTrackingRange(14)
            .build("nether_demon")
    })

    val VIRIDITE_ARROW: Supplier<EntityType<ViriditeArrowEntity>> = REGISTRY.register("viridite_arrow", Supplier {
        EntityType.Builder.of(::ViriditeArrowEntity, MobCategory.MISC)
            .sized(0.5f, 0.5f)
            .clientTrackingRange(4)
            .updateInterval(20)
            .build("viridite_arrow")
    })

    val FALLEN_SERAPH: Supplier<EntityType<FallenSeraphEntity>> = REGISTRY.register("fallen_seraph", Supplier {
        EntityType.Builder.of(::FallenSeraphEntity, MobCategory.MONSTER)
            .sized(1.4f, 3.0f)
            .fireImmune()
            .clientTrackingRange(16)
            .build("fallen_seraph")
    })

    val FALLEN_APOSTLE: Supplier<EntityType<FallenApostleEntity>> = REGISTRY.register("fallen_apostle", Supplier {
        EntityType.Builder.of(::FallenApostleEntity, MobCategory.MONSTER)
            .sized(0.8f, 2.2f)
            .fireImmune()
            .clientTrackingRange(14)
            .build("fallen_apostle")
    })

    val ABYSSAL_LURKER: Supplier<EntityType<AbyssalLurkerEntity>> = REGISTRY.register("abyssal_lurker", Supplier {
        EntityType.Builder.of(::AbyssalLurkerEntity, MobCategory.MONSTER)
            .sized(0.75f, 2.0f)
            .clientTrackingRange(10)
            .build("abyssal_lurker")
    })

    val DEEPSLATE_ARMADILLO: Supplier<EntityType<DeepslateArmadilloEntity>> = REGISTRY.register("deepslate_armadillo", Supplier {
        EntityType.Builder.of(::DeepslateArmadilloEntity, MobCategory.MONSTER)
            .sized(1.05f, 0.95f)
            .clientTrackingRange(10)
            .build("deepslate_armadillo")
    })

    val MIDNIGHT_STAG: Supplier<EntityType<MidnightStagEntity>> = REGISTRY.register("midnight_stag", Supplier {
        EntityType.Builder.of(::MidnightStagEntity, MobCategory.CREATURE)
            .sized(1.05f, 1.65f)
            .clientTrackingRange(10)
            .build("midnight_stag")
    })

    val SOMNI_HOPPER: Supplier<EntityType<SomniHopperEntity>> = REGISTRY.register("somni_hopper", Supplier {
        EntityType.Builder.of(::SomniHopperEntity, MobCategory.CREATURE)
            .sized(0.65f, 0.75f)
            .clientTrackingRange(10)
            .build("somni_hopper")
    })

    val FIEND: Supplier<EntityType<FiendEntity>> = REGISTRY.register("fiend", Supplier {
        EntityType.Builder.of(::FiendEntity, MobCategory.MONSTER)
            .sized(0.85f, 2.15f)
            .clientTrackingRange(10)
            .build("fiend")
    })

    val NIGHTMARE_SPITTER: Supplier<EntityType<NightmareSpitterEntity>> = REGISTRY.register("nightmare_spitter", Supplier {
        EntityType.Builder.of(::NightmareSpitterEntity, MobCategory.MONSTER)
            .sized(0.75f, 2.0f)
            .clientTrackingRange(12)
            .build("nightmare_spitter")
    })
    val NIGHTMARE_SPIT: Supplier<EntityType<NightmareSpitEntity>> = REGISTRY.register("nightmare_spit", Supplier {
        EntityType.Builder.of(::NightmareSpitEntity, MobCategory.MISC)
            .sized(0.35f, 0.35f)
            .clientTrackingRange(10)
            .updateInterval(4)
            .build("nightmare_spit")
    })

    val FLORABYSS_KNIFE: Supplier<EntityType<FlorabyssKnifeEntity>> = REGISTRY.register("florabyss_knife", Supplier {
        EntityType.Builder.of(::FlorabyssKnifeEntity, MobCategory.MISC)
            .sized(0.4f, 0.4f)
            .clientTrackingRange(10)
            .updateInterval(4)
            .build("florabyss_knife")
    })
    val NIGHTMARE_ORB: Supplier<EntityType<NightmareOrbEntity>> = REGISTRY.register("nightmare_orb", Supplier {
        EntityType.Builder.of(::NightmareOrbEntity, MobCategory.MISC)
            .sized(0.4f, 0.4f)
            .clientTrackingRange(10)
            .updateInterval(4)
            .build("nightmare_orb")
    })

    val TWILIGHT_TWIN_AXE: Supplier<EntityType<TwilightTwinAxeEntity>> = REGISTRY.register("twilight_twin_axe", Supplier {
        EntityType.Builder.of(::TwilightTwinAxeEntity, MobCategory.MONSTER)
            .sized(0.95f, 2.8f)
            .fireImmune()
            .clientTrackingRange(16)
            .build("twilight_twin_axe")
    })
    val TWILIGHT_TWIN_BOW: Supplier<EntityType<TwilightTwinBowEntity>> = REGISTRY.register("twilight_twin_bow", Supplier {
        EntityType.Builder.of(::TwilightTwinBowEntity, MobCategory.MONSTER)
            .sized(0.95f, 2.8f)
            .fireImmune()
            .clientTrackingRange(16)
            .build("twilight_twin_bow")
    })

    val SPECTRAL_KNIGHT: Supplier<EntityType<SpectralKnightEntity>> = REGISTRY.register("spectral_knight", Supplier {
        EntityType.Builder.of(::SpectralKnightEntity, MobCategory.MONSTER)
            .sized(0.85f, 2.25f)
            .fireImmune()
            .clientTrackingRange(14)
            .build("spectral_knight")
    })

    val DREAMER: Supplier<EntityType<DreamerEntity>> = REGISTRY.register("dreamer", Supplier {
        EntityType.Builder.of(::DreamerEntity, MobCategory.MONSTER)
            .sized(1.1f, 3.2f)
            .fireImmune()
            .clientTrackingRange(18)
            .build("dreamer")
    })

    val DREAM_BEAM: Supplier<EntityType<DreamBeamEntity>> = REGISTRY.register("dream_beam", Supplier {
        EntityType.Builder.of(::DreamBeamEntity, MobCategory.MISC)
            .sized(0.5f, 16.0f)
            .fireImmune()
            .noSummon()
            .clientTrackingRange(16)
            .updateInterval(2)
            .build("dream_beam")
    })
    val ONEIRITE_BOLT: Supplier<EntityType<OneiriteBoltEntity>> = REGISTRY.register("oneirite_bolt", Supplier {
        EntityType.Builder.of(::OneiriteBoltEntity, MobCategory.MISC)
            .sized(0.35f, 0.35f)
            .fireImmune()
            .noSummon()
            .clientTrackingRange(12)
            .updateInterval(1)
            .build("oneirite_bolt")
    })
    val AETHER_DRIFTER: Supplier<EntityType<AetherDrifterEntity>> = REGISTRY.register("aether_drifter", Supplier {
        EntityType.Builder.of(::AetherDrifterEntity, MobCategory.MONSTER)
            .sized(0.7f, 2.2f)
            .fireImmune()
            .clientTrackingRange(10)
            .build("aether_drifter")
    })
    val STARLIGHT_WEAVER: Supplier<EntityType<StarlightWeaverEntity>> = REGISTRY.register("starlight_weaver", Supplier {
        EntityType.Builder.of(::StarlightWeaverEntity, MobCategory.MONSTER)
            .sized(0.75f, 2.1f)
            .fireImmune()
            .clientTrackingRange(10)
            .build("starlight_weaver")
    })
    val ASTRAL_COLOSSUS: Supplier<EntityType<AstralColossusEntity>> = REGISTRY.register("astral_colossus", Supplier {
        EntityType.Builder.of(::AstralColossusEntity, MobCategory.MONSTER)
            .sized(1.45f, 2.85f)
            .fireImmune()
            .clientTrackingRange(10)
            .build("astral_colossus")
    })

    val INFERNAL_PITCHFORK: Supplier<EntityType<ru.rlyqaz.divinesouls.entity.custom.InfernalPitchforkEntity>> = REGISTRY.register("infernal_pitchfork", Supplier {
        EntityType.Builder.of({ type, level -> ru.rlyqaz.divinesouls.entity.custom.InfernalPitchforkEntity(type, level) }, MobCategory.MISC)
            .sized(0.5f, 0.5f)
            .fireImmune()
            .clientTrackingRange(8)
            .updateInterval(10)
            .build("infernal_pitchfork")
    })

    val AETHER_FINCH: Supplier<EntityType<AetherFinchEntity>> = REGISTRY.register("aether_finch", Supplier {
        EntityType.Builder.of(::AetherFinchEntity, MobCategory.AMBIENT)
            .sized(0.45f, 0.5f)
            .clientTrackingRange(10)
            .build("aether_finch")
    })
    val MIMIC: Supplier<EntityType<MimicEntity>> = REGISTRY.register("mimic", Supplier {
        EntityType.Builder.of(::MimicEntity, MobCategory.MONSTER)
            .sized(0.875f, 0.875f)
            .clientTrackingRange(8)
            .build("mimic")
    })

    fun register(eventBus: IEventBus) {
        REGISTRY.register(eventBus)
    }

    val ETERNITY_SLASH: Supplier<EntityType<ru.rlyqaz.divinesouls.entity.custom.EternitySlashEntity>> = REGISTRY.register("eternity_slash", Supplier {
        EntityType.Builder.of({ type, level -> ru.rlyqaz.divinesouls.entity.custom.EternitySlashEntity(type, level) }, MobCategory.MISC)
            .sized(1.6f, 0.75f)
            .fireImmune()
            .noSummon()
            .clientTrackingRange(12)
            .updateInterval(1)
            .build("eternity_slash")
    })

    val ETERNITY_CUT: Supplier<EntityType<ru.rlyqaz.divinesouls.entity.custom.EternityCutEntity>> = REGISTRY.register("eternity_cut", Supplier {
        EntityType.Builder.of({ type, level -> ru.rlyqaz.divinesouls.entity.custom.EternityCutEntity(type, level) }, MobCategory.MISC)
            .sized(0.1f, 0.1f)
            .fireImmune()
            .noSummon()
            .clientTrackingRange(8)
            .updateInterval(1)
            .build("eternity_cut")
    })

    val PRIMORDIAL_OPHANIM: Supplier<EntityType<ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity>> = REGISTRY.register("primordial_ophanim", Supplier {
        EntityType.Builder.of({ type, level -> ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity(type, level) }, MobCategory.MONSTER)
            .sized(1.4f, 3.1f).fireImmune().clientTrackingRange(24).build("primordial_ophanim")
    })
    val CREATION_CRYSTAL: Supplier<EntityType<ru.rlyqaz.divinesouls.entity.custom.CreationCrystalEntity>> = REGISTRY.register("creation_crystal", Supplier {
        EntityType.Builder.of({ type, level -> ru.rlyqaz.divinesouls.entity.custom.CreationCrystalEntity(type, level) }, MobCategory.MONSTER)
            .sized(1.4f, 1.8f).fireImmune().clientTrackingRange(16).build("creation_crystal")
    })

    val CELESTIAL_PILLAR: Supplier<EntityType<ru.rlyqaz.divinesouls.entity.custom.CelestialPillarEntity>> = REGISTRY.register("celestial_pillar", Supplier {
        EntityType.Builder.of({ type, level -> ru.rlyqaz.divinesouls.entity.custom.CelestialPillarEntity(type, level) }, MobCategory.MISC)
            .sized(2.8f, 16.0f).fireImmune().clientTrackingRange(16).build("celestial_pillar")
    })
}
