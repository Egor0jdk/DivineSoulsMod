package ru.rlyqaz.divinesouls.worldgen.structure

import com.mojang.serialization.MapCodec
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.RandomSource
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.level.block.Mirror
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.levelgen.structure.BoundingBox
import net.minecraft.world.level.levelgen.structure.Structure
import net.minecraft.world.level.levelgen.structure.StructureType
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager
import ru.rlyqaz.divinesouls.DivineSoulsMod
import java.util.Optional

class BrokenBridgeStructure(settings: StructureSettings) : Structure(settings) {
    companion object {
        val CODEC: MapCodec<BrokenBridgeStructure> = simpleCodec(::BrokenBridgeStructure)
        private val TEMPLATES = listOf(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "broken_bridge_1"),
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "broken_bridge_2")
        )
    }

    override fun findGenerationPoint(context: GenerationContext): Optional<GenerationStub> {
        val bx = context.chunkPos().middleBlockX
        val bz = context.chunkPos().middleBlockZ
        val gen = context.chunkGenerator()
        val heightAccessor = context.heightAccessor()
        val randomState = context.randomState()

        val bankTopY = gen.getFirstOccupiedHeight(bx, bz, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
        if (bankTopY.compareTo(64) == -1 || bankTopY.compareTo(116) == 1) return Optional.empty()

        val directions = listOf(Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST)
        val rotations = mapOf(
            Direction.SOUTH to Rotation.NONE,
            Direction.WEST to Rotation.CLOCKWISE_90,
            Direction.NORTH to Rotation.CLOCKWISE_180,
            Direction.EAST to Rotation.COUNTERCLOCKWISE_90
        )

        for (dir in directions) {
            val side = dir.clockWise
            val backY = gen.getFirstOccupiedHeight(bx - dir.stepX * 3, bz - dir.stepZ * 3, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
            val leftY = gen.getFirstOccupiedHeight(bx - side.stepX * 2, bz - side.stepZ * 2, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
            val rightY = gen.getFirstOccupiedHeight(bx + side.stepX * 2, bz + side.stepZ * 2, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
            if (kotlin.math.abs(backY - bankTopY).compareTo(1) == 1 ||
                kotlin.math.abs(leftY - bankTopY).compareTo(1) == 1 ||
                kotlin.math.abs(rightY - bankTopY).compareTo(1) == 1
            ) continue

            val f1 = gen.getFirstOccupiedHeight(bx + dir.stepX * 4, bz + dir.stepZ * 4, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
            val f2 = gen.getFirstOccupiedHeight(bx + dir.stepX * 13, bz + dir.stepZ * 13, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
            val f3 = gen.getFirstOccupiedHeight(bx + dir.stepX * 23, bz + dir.stepZ * 23, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
            if (f1.compareTo(bankTopY - 18) != -1 || f2.compareTo(bankTopY - 18) != -1 || f3.compareTo(bankTopY - 18) != -1) continue

            val rot = rotations[dir] ?: Rotation.NONE
            val templateId = TEMPLATES[context.random().nextInt(TEMPLATES.size)]
            val pivotOffset = StructureTemplate.calculateRelativePosition(Piece.makeSettings(rot), BlockPos(2, 3, 2))
            val placeOrigin = BlockPos(bx - pivotOffset.x, bankTopY - pivotOffset.y, bz - pivotOffset.z)

            return Optional.of(
                GenerationStub(placeOrigin) { builder: StructurePiecesBuilder ->
                    builder.addPiece(Piece(context.structureTemplateManager(), templateId, placeOrigin, rot))
                }
            )
        }
        return Optional.empty()
    }

    override fun type(): StructureType<*> = ModStructures.BROKEN_BRIDGE.get()

    class Piece : TemplateStructurePiece {
        constructor(
            manager: StructureTemplateManager,
            templateId: ResourceLocation,
            pos: BlockPos,
            rotation: Rotation
        ) : super(
            ModStructures.BROKEN_BRIDGE_PIECE.get(),
            0,
            manager,
            templateId,
            templateId.toString(),
            makeSettings(rotation),
            pos
        )

        constructor(manager: StructureTemplateManager, tag: CompoundTag) : super(
            ModStructures.BROKEN_BRIDGE_PIECE.get(),
            tag,
            manager,
            { makeSettings(Rotation.valueOf(tag.getString("Rot"))) }
        )

        override fun addAdditionalSaveData(context: StructurePieceSerializationContext, tag: CompoundTag) {
            super.addAdditionalSaveData(context, tag)
            tag.putString("Rot", this.placeSettings.rotation.name)
        }

        override fun handleDataMarker(
            name: String,
            pos: BlockPos,
            level: ServerLevelAccessor,
            random: RandomSource,
            box: BoundingBox
        ) {
        }

        companion object {
            fun makeSettings(rotation: Rotation): StructurePlaceSettings {
                return StructurePlaceSettings()
                    .setRotation(rotation)
                    .setMirror(Mirror.NONE)
                    .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK)
            }
        }
    }
}
