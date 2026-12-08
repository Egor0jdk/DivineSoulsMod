package ru.rlyqaz.divinesouls.worldgen.structure

import com.mojang.serialization.MapCodec
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.util.RandomSource
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.StructureManager
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.levelgen.structure.BoundingBox
import net.minecraft.world.level.levelgen.structure.Structure
import net.minecraft.world.level.levelgen.structure.StructurePiece
import net.minecraft.world.level.levelgen.structure.StructureType
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder
import ru.rlyqaz.divinesouls.block.ModBlocks
import java.util.Optional
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class OverhangRidgeStructure(settings: StructureSettings) : Structure(settings) {
    companion object {
        val CODEC: MapCodec<OverhangRidgeStructure> = simpleCodec(::OverhangRidgeStructure)
    }

    override fun findGenerationPoint(context: GenerationContext): Optional<GenerationStub> {
        val bx = context.chunkPos().middleBlockX
        val bz = context.chunkPos().middleBlockZ
        val gen = context.chunkGenerator()
        val heightAccessor = context.heightAccessor()
        val randomState = context.randomState()

        val groundY = gen.getFirstOccupiedHeight(bx, bz, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
        if (groundY.compareTo(64) == -1 || groundY.compareTo(114) == 1) return Optional.empty()

        // Проверяем 4 стороны на расстоянии 10 блоков, чтобы огромный гребень стоял целиком на острове, а не висел над пропастью
        val y1 = gen.getFirstOccupiedHeight(bx + 8, bz, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
        val y2 = gen.getFirstOccupiedHeight(bx - 8, bz, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
        val y3 = gen.getFirstOccupiedHeight(bx, bz + 8, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
        val y4 = gen.getFirstOccupiedHeight(bx, bz - 8, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
        if (abs(y1 - groundY).compareTo(4) == 1 || abs(y2 - groundY).compareTo(4) == 1 ||
            abs(y3 - groundY).compareTo(4) == 1 || abs(y4 - groundY).compareTo(4) == 1
        ) {
            return Optional.empty()
        }

        val center = BlockPos(bx, groundY, bz)
        val angle = context.random().nextFloat() * (Math.PI.toFloat() * 2.0f)
        val maxHeight = 8 + context.random().nextInt(4) // 8..11 блоков высотой
        val backLen = 26 + context.random().nextInt(7)    // 26..32 блока плавный пологий подъём!
        val overhangLen = 10 + context.random().nextInt(4) // 10..13 блоков нависающий клюв!
        val halfWidth = 15 + context.random().nextInt(6)  // ширина 31..41 блок!

        return Optional.of(
            GenerationStub(center) { builder: StructurePiecesBuilder ->
                builder.addPiece(Piece(center, angle, maxHeight, backLen, overhangLen, halfWidth))
            }
        )
    }

    override fun type(): StructureType<*> = ModStructures.OVERHANG_RIDGE.get()

    class Piece : StructurePiece {
        private val center: BlockPos
        private val angle: Float
        private val maxHeight: Int
        private val backLen: Int
        private val overhangLen: Int
        private val halfWidth: Int

        constructor(
            center: BlockPos,
            angle: Float,
            maxHeight: Int,
            backLen: Int,
            overhangLen: Int,
            halfWidth: Int
        ) : super(
            ModStructures.OVERHANG_RIDGE_PIECE.get(),
            0,
            BoundingBox(
                center.x - 46, center.y - 4, center.z - 46,
                center.x + 46, center.y + maxHeight + 4, center.z + 46
            )
        ) {
            this.center = center
            this.angle = angle
            this.maxHeight = maxHeight
            this.backLen = backLen
            this.overhangLen = overhangLen
            this.halfWidth = halfWidth
        }

        constructor(@Suppress("UNUSED_PARAMETER") context: StructurePieceSerializationContext, tag: CompoundTag) : super(
            ModStructures.OVERHANG_RIDGE_PIECE.get(),
            tag
        ) {
            this.center = BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"))
            this.angle = tag.getFloat("Ang")
            this.maxHeight = tag.getInt("MH")
            this.backLen = tag.getInt("BL")
            this.overhangLen = tag.getInt("OL")
            this.halfWidth = tag.getInt("HW")
        }

        override fun addAdditionalSaveData(context: StructurePieceSerializationContext, tag: CompoundTag) {
            tag.putInt("CX", center.x)
            tag.putInt("CY", center.y)
            tag.putInt("CZ", center.z)
            tag.putFloat("Ang", angle)
            tag.putInt("MH", maxHeight)
            tag.putInt("BL", backLen)
            tag.putInt("OL", overhangLen)
            tag.putInt("HW", halfWidth)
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
            val grassState = ModBlocks.MIDNIGHT_GRASS_BLOCK.get().defaultBlockState()
            val dirtState = ModBlocks.MIDNIGHT_DIRT.get().defaultBlockState()
            val stoneState = ModBlocks.MIDNIGHT_STONE.get().defaultBlockState()
            val slateState = ModBlocks.MIDNIGHT_SLATE.get().defaultBlockState()
            val cobbleState = ModBlocks.MIDNIGHT_COBBLESTONE.get().defaultBlockState()
            val dryGrass = ModBlocks.MIDNIGHT_GRASS.get().defaultBlockState()
            val charredBush = ModBlocks.CHARRED_BUSH.get().defaultBlockState()

            val dirX = cos(angle.toDouble())
            val dirZ = sin(angle.toDouble())
            val sideX = -dirZ
            val sideZ = dirX

            val minX = maxOf(box.minX(), center.x - 44)
            val maxX = minOf(box.maxX(), center.x + 44)
            val minZ = maxOf(box.minZ(), center.z - 44)
            val maxZ = minOf(box.maxZ(), center.z + 44)

            // Проходим по каждой колонке (wx, wz) в пределах текущего чанка с плавным втеканием в рельеф со всех сторон
            for (wx in minX..maxX) {
                for (wz in minZ..maxZ) {
                    val rx = (wx - center.x).toDouble()
                    val rz = (wz - center.z).toDouble()

                    val s = rx * dirX + rz * dirZ
                    val w = rx * sideX + rz * sideZ

                    if (s.compareTo((-backLen).toDouble()) == -1 || s.compareTo(overhangLen.toDouble()) == 1) continue

                    // Плавное сужение ширины спереди и сзади (никаких обрубленных торцов!)
                    val endTaper = if (s.compareTo(0.0) != 1) {
                        val tBack = ((s + backLen) / backLen.toDouble()).coerceIn(0.0, 1.0)
                        kotlin.math.sin(tBack * Math.PI * 0.5)
                    } else {
                        val tFront = (1.0 - s / overhangLen.toDouble()).coerceIn(0.0, 1.0)
                        sqrt(tFront)
                    }

                    val localHalfW = halfWidth * (0.45 + 0.55 * endTaper)
                    if (abs(w).compareTo(localHalfW) == 1) continue

                    // Косинусный колокол по ширине w -> края плавно сходят в ноль без вертикальных стенок!
                    val wNorm = (w / localHalfW).coerceIn(-1.0, 1.0)
                    val wBell = (0.5 * (1.0 + cos(wNorm * Math.PI))).pow(0.55)

                    val rawTop: Double
                    val rawBot: Double
                    if (s.compareTo(0.0) != 1) {
                        val t = ((s + backLen) / backLen.toDouble()).coerceIn(0.0, 1.0)
                        val smooth = t * t * (2.0 - t)
                        rawTop = smooth * maxHeight * wBell
                        rawBot = -3.0
                    } else {
                        val u = (s / overhangLen.toDouble()).coerceIn(0.0, 1.0)
                        val archTop = 1.0 - 0.30 * u * u
                        // Вогнутая ниша снизу у козырька, плавно поднимающаяся к краям крыльев
                        val archBot = u * u * 0.74 + (1.0 - wBell) * 0.45
                        rawTop = maxHeight * archTop * wBell
                        rawBot = maxHeight * archBot
                    }

                    val topOffset = rawTop.toInt()
                    val botOffset = rawBot.toInt()
                    if (topOffset.compareTo(botOffset) == -1) continue

                    // Ищем реальную высоту земли под этой точкой острова
                    var baseGroundY = center.y
                    var foundGround = false
                    for (gy in (center.y + 5) downTo (center.y - 7)) {
                        val checkPos = BlockPos(wx, gy, wz)
                        if (level.getBlockState(checkPos).isSolidRender(level, checkPos)) {
                            baseGroundY = gy
                            foundGround = true
                            break
                        }
                    }
                    if (!foundGround && s.compareTo(0.0) != 1) continue

                    // Врастаем на 3 блока вглубь грунта, чтобы на склонах не было висящих срезов
                    val startY = if (s.compareTo(0.0) != 1) (baseGroundY - 3) else (center.y + botOffset)
                    val endY = (if (s.compareTo(0.0) != 1) baseGroundY else center.y) + topOffset
                    if (endY.compareTo(startY) == -1) continue

                    for (y in startY..endY) {
                        val pos = BlockPos(wx, y, wz)
                        if (!level.isEmptyBlock(pos) && y.compareTo(baseGroundY) == 1) continue

                        val depthFromTop = endY - y
                        val isFrontTip = s.compareTo(overhangLen * 0.55) == 1
                        val surfacePatch = if (depthFromTop == 0 && !isFrontTip) random.nextFloat() else 1.0f
                        val block = when {
                            depthFromTop == 0 && !isFrontTip && surfacePatch.compareTo(0.14f) == -1 -> slateState
                            depthFromTop == 0 && !isFrontTip && surfacePatch.compareTo(0.22f) == -1 -> cobbleState
                            depthFromTop == 0 && !isFrontTip -> grassState
                            depthFromTop in 1..2 && !isFrontTip -> dirtState
                            (wx * 3 + y * 5 + wz * 7) % 5 == 0 -> slateState
                            (wx + y * 2 + wz) % 7 == 0 -> cobbleState
                            else -> stoneState
                        }
                        level.setBlock(pos, block, 2)
                        if (depthFromTop == 0 && !isFrontTip && surfacePatch.compareTo(0.22f) != -1) {
                            val abovePos = pos.above()
                            if (level.isEmptyBlock(abovePos)) {
                                val plantRoll = random.nextFloat()
                                if (plantRoll.compareTo(0.12f) == -1) {
                                    level.setBlock(abovePos, dryGrass, 2)
                                } else if (plantRoll.compareTo(0.16f) == -1) {
                                    level.setBlock(abovePos, charredBush, 2)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}