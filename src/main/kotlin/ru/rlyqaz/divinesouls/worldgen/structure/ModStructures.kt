package ru.rlyqaz.divinesouls.worldgen.structure

import net.minecraft.core.registries.Registries
import net.minecraft.world.level.levelgen.structure.StructureType
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.DivineSoulsMod
import java.util.function.Supplier

/** ModStructures — Регистратор всех структур и частей структур мода */
object ModStructures {
    val STRUCTURE_TYPES: DeferredRegister<StructureType<*>> =
        DeferredRegister.create(Registries.STRUCTURE_TYPE, DivineSoulsMod.MOD_ID)
    val PIECE_TYPES: DeferredRegister<StructurePieceType> =
        DeferredRegister.create(Registries.STRUCTURE_PIECE, DivineSoulsMod.MOD_ID)

    val BROKEN_BRIDGE: Supplier<StructureType<BrokenBridgeStructure>> =
        STRUCTURE_TYPES.register("broken_bridge", Supplier { StructureType { BrokenBridgeStructure.CODEC } })

    val BROKEN_BRIDGE_PIECE: Supplier<StructurePieceType> =
        PIECE_TYPES.register("broken_bridge_piece", Supplier {
            StructurePieceType.StructureTemplateType { ctx, tag -> BrokenBridgeStructure.Piece(ctx, tag) }
        })

    val RUINED_INSOMNIA_PORTAL: Supplier<StructureType<RuinedInsomniaPortalStructure>> =
        STRUCTURE_TYPES.register("ruined_insomnia_portal", Supplier { StructureType { RuinedInsomniaPortalStructure.CODEC } })

    val RUINED_INSOMNIA_PORTAL_PIECE: Supplier<StructurePieceType> =
        PIECE_TYPES.register("ruined_insomnia_portal_piece", Supplier {
            StructurePieceType { ctx, tag -> RuinedInsomniaPortalStructure.Piece(ctx, tag) }
        })

    val OVERHANG_RIDGE: Supplier<StructureType<OverhangRidgeStructure>> =
        STRUCTURE_TYPES.register("overhang_ridge", Supplier { StructureType { OverhangRidgeStructure.CODEC } })

    val OVERHANG_RIDGE_PIECE: Supplier<StructurePieceType> =
        PIECE_TYPES.register("overhang_ridge_piece", Supplier {
            StructurePieceType { ctx, tag -> OverhangRidgeStructure.Piece(ctx, tag) }
        })

    val SKY_ISLAND: Supplier<StructureType<SkyIslandStructure>> =
        STRUCTURE_TYPES.register("sky_island", Supplier { StructureType { SkyIslandStructure.CODEC } })

    val SKY_ISLAND_PIECE: Supplier<StructurePieceType> =
        PIECE_TYPES.register("sky_island_piece", Supplier {
            StructurePieceType { ctx, tag -> SkyIslandStructure.Piece(ctx, tag) }
        })

    val TWILIGHT_SANCTUARY: Supplier<StructureType<TwilightSanctuaryStructure>> =
        STRUCTURE_TYPES.register("twilight_sanctuary", Supplier { StructureType { TwilightSanctuaryStructure.CODEC } })

    val TWILIGHT_SANCTUARY_PIECE: Supplier<StructurePieceType> =
        PIECE_TYPES.register("twilight_sanctuary_piece", Supplier {
            StructurePieceType { ctx, tag -> TwilightSanctuaryStructure.Piece(ctx, tag) }
        })

    val INSOMNIA_RUINS: Supplier<StructureType<InsomniaRuinsStructure>> =
        STRUCTURE_TYPES.register("insomnia_ruins", Supplier { StructureType { InsomniaRuinsStructure.CODEC } })

    val INSOMNIA_RUINS_PIECE: Supplier<StructurePieceType> =
        PIECE_TYPES.register("insomnia_ruins_piece", Supplier {
            StructurePieceType { ctx, tag -> InsomniaRuinsStructure.Piece(ctx, tag) }
        })

    val DREAMER_CATACOMBS: Supplier<StructureType<DreamerCatacombsStructure>> =
        STRUCTURE_TYPES.register("dreamer_catacombs", Supplier {
            StructureType { DreamerCatacombsStructure.CODEC }
        })

    val DREAMER_CATACOMBS_PIECE: Supplier<StructurePieceType> =
        PIECE_TYPES.register("dreamer_catacombs_piece", Supplier {
            StructurePieceType { ctx, tag -> DreamerCatacombsStructure.DreamerCatacombsPiece(ctx, tag) }
        })
    
    val ABYSS_BRIDGE: Supplier<StructureType<AbyssBridgeStructure>> =
        STRUCTURE_TYPES.register("abyss_bridge", Supplier {
            StructureType { AbyssBridgeStructure.CODEC }
        })
    val ABYSS_BRIDGE_PIECE: Supplier<StructurePieceType> =
        PIECE_TYPES.register("abyss_bridge_piece", Supplier {
            StructurePieceType { ctx, tag -> AbyssBridgeStructure.Piece(ctx, tag) }
        })
    fun register(eventBus: IEventBus) {
        STRUCTURE_TYPES.register(eventBus)
        PIECE_TYPES.register(eventBus)
    }
}
