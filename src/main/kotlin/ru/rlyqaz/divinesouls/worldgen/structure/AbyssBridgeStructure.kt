package ru.rlyqaz.divinesouls.worldgen.structure

import com.mojang.serialization.MapCodec
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.RandomSource
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.StructureManager
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.ChestBlock
import net.minecraft.world.level.block.WallBlock
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.WallSide
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.levelgen.structure.BoundingBox
import net.minecraft.world.level.levelgen.structure.Structure
import net.minecraft.world.level.levelgen.structure.StructurePiece
import net.minecraft.world.level.levelgen.structure.StructureType
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder
import net.minecraft.world.level.storage.loot.LootTable
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import java.util.Optional
import kotlin.math.abs

/** AbyssBridgeStructure — Структура левитирующего разрушенного перекрёстка Бездны */
class AbyssBridgeStructure(settings: StructureSettings) : Structure(settings) {
    companion object {
        val CODEC: MapCodec<AbyssBridgeStructure> = simpleCodec(::AbyssBridgeStructure)
        val BRIDGE_LOOT: ResourceKey<LootTable> = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "chests/abyss_bridge")
        )
    }

    override fun findGenerationPoint(context: GenerationContext): Optional<GenerationStub> {
        val bx = context.chunkPos().middleBlockX
        val bz = context.chunkPos().middleBlockZ
        val rng = context.random()

        val candidateYs = listOf(152, 126, 100, 174, 80)
        val chosenY = candidateYs[rng.nextInt(candidateYs.size)]
        val armLengths = IntArray(4) { 15 + rng.nextInt(13) }
        val centerPos = BlockPos(bx, chosenY, bz)

        return Optional.of(
            GenerationStub(centerPos) { builder: StructurePiecesBuilder ->
                builder.addPiece(Piece(centerPos, armLengths))
            }
        )
    }

    override fun type(): StructureType<*> = ModStructures.ABYSS_BRIDGE.get()

    class Piece : StructurePiece {
        private val centerPos: BlockPos
        private val armLengths: IntArray

        constructor(centerPos: BlockPos, armLengths: IntArray) : super(
            ModStructures.ABYSS_BRIDGE_PIECE.get(),
            0,
            BoundingBox(
                centerPos.x - 32, centerPos.y - 12, centerPos.z - 32,
                centerPos.x + 32, centerPos.y + 12, centerPos.z + 32
            )
        ) {
            this.centerPos = centerPos
            this.armLengths = armLengths
        }

        constructor(@Suppress("UNUSED_PARAMETER") context: StructurePieceSerializationContext, tag: CompoundTag) : super(
            ModStructures.ABYSS_BRIDGE_PIECE.get(),
            tag
        ) {
            this.centerPos = BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"))
            val arr = tag.getIntArray("Arms")
            this.armLengths = if (arr.size == 4) arr else intArrayOf(18, 22, 16, 20)
        }

        override fun addAdditionalSaveData(context: StructurePieceSerializationContext, tag: CompoundTag) {
            tag.putInt("CX", centerPos.x)
            tag.putInt("CY", centerPos.y)
            tag.putInt("CZ", centerPos.z)
            tag.putIntArray("Arms", armLengths)
        }

        override fun postProcess(
            level: WorldGenLevel,
            structureManager: StructureManager,
            generator: ChunkGenerator,
            random: RandomSource,
            box: BoundingBox,
            chunkPos: ChunkPos,
            pivot: BlockPos
        ) {
            val bricks = Blocks.DEEPSLATE_BRICKS.defaultBlockState()
            val cracked = Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState()
            val tiles = Blocks.DEEPSLATE_TILES.defaultBlockState()
            val chiseled = Blocks.CHISELED_DEEPSLATE.defaultBlockState()
            val polished = Blocks.POLISHED_DEEPSLATE.defaultBlockState()
            val abyssCobble = ModBlocks.ABYSSAL_COBBLESTONE.get().defaultBlockState()
            val vine = ModBlocks.ABYSSAL_VINE.get().defaultBlockState()
            val lantern = Blocks.SOUL_LANTERN.defaultBlockState()
            val air = Blocks.AIR.defaultBlockState()
            val wallBase = Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState()

            fun put(p: BlockPos, st: BlockState) {
                if (box.isInside(p)) level.setBlock(p, st, 2)
            }

            fun clearAbove(p: BlockPos, h: Int) {
                for (dy in 1..h) {
                    val ap = p.above(dy)
                    if (box.isInside(ap) && !level.getBlockState(ap).blocksMotion()) {
                        level.setBlock(ap, air, 2)
                    }
                }
            }

            fun pickFloor(r: RandomSource, isRim: Boolean): BlockState {
                if (isRim) return chiseled
                val roll = r.nextFloat()
                return when {
                    roll < 0.24f -> cracked
                    roll < 0.44f -> abyssCobble
                    roll < 0.72f -> tiles
                    else -> polished
                }
            }

            // 1. Левитирующая центральная площадь-перекрёсток 9x9 со ступенчатым каменным основанием снизу
            for (dx in -4..4) {
                for (dz in -4..4) {
                    val ax = abs(dx)
                    val az = abs(dz)
                    if (ax == 4 && az == 4) continue
                    val p = centerPos.offset(dx, 0, dz)
                    val isCornerTower = (ax == 3 && az == 3)
                    val isEdge = (ax == 4 || az == 4)
                    put(p, if (isCornerTower || (ax in 0..1 && az in 0..1)) chiseled else pickFloor(random, isEdge))
                    put(p.below(), if (isEdge || isCornerTower) bricks else tiles)
                    if (ax in 0..2 && az in 0..2) {
                        put(p.below(2), bricks)
                        if (ax in 0..1 && az in 0..1) {
                            put(p.below(3), chiseled)
                        }
                    }
                    clearAbove(p, 6)

                    if (isCornerTower) {
                        put(p.above(1), chiseled)
                        put(p.above(2), bricks)
                        put(p.above(3), chiseled)
                        if (random.nextFloat() < 0.75f) put(p.above(4), lantern)
                    } else if (isEdge && ax in 3..4 && az in 3..4) {
                        put(p.above(1), wallBase)
                    }
                }
            }

            // Сундук с припасами Бездны у одной из угловых башенок перекрёстка
            val chestPos = centerPos.offset(2, 1, -3)
            if (box.isInside(chestPos)) {
                level.setBlock(chestPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 2)
                (level.getBlockEntity(chestPos) as? RandomizableContainerBlockEntity)?.setLootTable(BRIDGE_LOOT, random.nextLong())
            }

            // 2. Четыре разрушенных левитирующих рукава моста (NORTH, SOUTH, EAST, WEST)
            val dirs = listOf(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)
            for (idx in dirs.indices) {
                val dir = dirs[idx]
                val side = dir.clockWise
                val maxStep = armLengths[idx]
                val holeStep = 7 + (idx * 3) % (maxStep - 8).coerceAtLeast(3)

                val wallAligned = if (dir.axis == Direction.Axis.Z) {
                    wallBase.setValue(WallBlock.NORTH_WALL, WallSide.LOW).setValue(WallBlock.SOUTH_WALL, WallSide.LOW)
                } else {
                    wallBase.setValue(WallBlock.EAST_WALL, WallSide.LOW).setValue(WallBlock.WEST_WALL, WallSide.LOW)
                }

                for (step in 5..maxStep) {
                    val distFromEnd = maxStep - step
                    val isBrokenTip = distFromEnd in 0..3
                    val isHoleZone = abs(step - holeStep) in 0..1
                    val segCenter = centerPos.relative(dir, step)

                    for (w in -2..2) {
                        val ax = abs(w)
                        val isOuter = ax == 2

                        if (isBrokenTip) {
                            val breakChance = (4 - distFromEnd) * 0.22f + (if (isOuter) 0.15f else 0.0f)
                            if (random.nextFloat() < breakChance) continue
                        }
                        if (isHoleZone && ax in 0..1 && random.nextFloat() < 0.55f) continue

                        val deckPos = segCenter.relative(side, w)
                        put(deckPos, pickFloor(random, isOuter))
                        clearAbove(deckPos, 5)
                        put(deckPos.below(), if (isOuter) bricks else tiles)
                        if (ax in 0..1 && step % 3 == 0 && !isBrokenTip) {
                            put(deckPos.below(2), bricks)
                        }
                        if (isOuter && !(isBrokenTip && random.nextFloat() < 0.65f)) {
                            if (step % 7 == 0 && !isBrokenTip) {
                                put(deckPos.above(1), chiseled)
                                put(deckPos.above(2), bricks)
                                if (random.nextFloat() < 0.6f) put(deckPos.above(3), lantern)
                            } else if (random.nextFloat() < 0.82f) {
                                put(deckPos.above(1), wallAligned)
                            }
                        }
                        if (random.nextFloat() < 0.16f) {
                            val vLen = 3 + random.nextInt(8)
                            for (vy in 2..(vLen + 1)) {
                                val vp = deckPos.below(vy)
                                if (!box.isInside(vp) || !level.isEmptyBlock(vp)) break
                                level.setBlock(vp, vine, 2)
                            }
                        }
                    }
                }
            }
        }
    }
}
