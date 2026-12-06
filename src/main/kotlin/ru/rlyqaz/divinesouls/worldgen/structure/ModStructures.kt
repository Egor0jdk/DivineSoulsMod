package ru.rlyqaz.divinesouls.worldgen.structure

import net.minecraft.core.registries.Registries
import net.minecraft.world.level.levelgen.structure.StructureType
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.DivineSoulsMod
import java.util.function.Supplier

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

    fun register(eventBus: IEventBus) {
        STRUCTURE_TYPES.register(eventBus)
        PIECE_TYPES.register(eventBus)
    }
}
