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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** SkyIslandStructure — Структура парящих небесных островов Инсомнии */
class SkyIslandStructure(settings: StructureSettings) : Structure(settings) {
    companion object {
        val CODEC: MapCodec<SkyIslandStructure> = simpleCodec(::SkyIslandStructure)
    }

    override fun findGenerationPoint(context: GenerationContext): Optional<GenerationStub> {
        val bx = context.chunkPos().middleBlockX
        val bz = context.chunkPos().middleBlockZ
        val gen = context.chunkGenerator()
        val heightAccessor = context.heightAccessor()
        val randomState = context.randomState()

        val groundY = gen.getFirstOccupiedHeight(bx, bz, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
        if (groundY < 60 || groundY > 118) return Optional.empty()

        val isLarge = context.random().nextFloat() < 0.45f
        val radius = if (isLarge) (10 + context.random().nextInt(4)) else (5 + context.random().nextInt(3))
        val coneDepth = if (isLarge) (10 + context.random().nextInt(5)) else (6 + context.random().nextInt(3))
        val skyY = (groundY + 22 + context.random().nextInt(14)).coerceAtMost(146)
        val seed = context.random().nextInt(10000)

        val center = BlockPos(bx, skyY, bz)
        return Optional.of(
            GenerationStub(center) { builder: StructurePiecesBuilder ->
                builder.addPiece(Piece(center, radius, coneDepth, seed))
            }
        )
    }

    override fun type(): StructureType<*> = ModStructures.SKY_ISLAND.get()

    class Piece : StructurePiece {
        private val center: BlockPos
        private val radius: Int
        private val coneDepth: Int
        private val shapeSeed: Int

        constructor(center: BlockPos, radius: Int, coneDepth: Int, shapeSeed: Int) : super(
            ModStructures.SKY_ISLAND_PIECE.get(),
            0,
            BoundingBox(
                center.x - radius - 4, center.y - coneDepth - 4, center.z - radius - 4,
                center.x + radius + 4, center.y + 6, center.z + radius + 4
            )
        ) {
            this.center = center
            this.radius = radius
            this.coneDepth = coneDepth
            this.shapeSeed = shapeSeed
        }

        constructor(@Suppress("UNUSED_PARAMETER") context: StructurePieceSerializationContext, tag: CompoundTag) : super(
            ModStructures.SKY_ISLAND_PIECE.get(),
            tag
        ) {
            this.center = BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"))
            this.radius = tag.getInt("Rad")
            this.coneDepth = tag.getInt("Depth")
            this.shapeSeed = tag.getInt("Seed")
        }

        override fun addAdditionalSaveData(context: StructurePieceSerializationContext, tag: CompoundTag) {
            tag.putInt("CX", center.x)
            tag.putInt("CY", center.y)
            tag.putInt("CZ", center.z)
            tag.putInt("Rad", radius)
            tag.putInt("Depth", coneDepth)
            tag.putInt("Seed", shapeSeed)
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
            val grassBlock = ModBlocks.MIDNIGHT_GRASS_BLOCK.get()
            val grassState = grassBlock.defaultBlockState()
            val dirtState = ModBlocks.MIDNIGHT_DIRT.get().defaultBlockState()
            val stoneState = ModBlocks.MIDNIGHT_STONE.get().defaultBlockState()
            val slateState = ModBlocks.MIDNIGHT_SLATE.get().defaultBlockState()
            val cobbleState = ModBlocks.MIDNIGHT_COBBLESTONE.get().defaultBlockState()
            val somniteOre = ModBlocks.SOMNITE_ORE.get().defaultBlockState()
            val dryGrass = ModBlocks.MIDNIGHT_GRASS.get().defaultBlockState()
            val charredBush = ModBlocks.CHARRED_BUSH.get().defaultBlockState()

            val minX = maxOf(box.minX(), center.x - radius - 3)
            val maxX = minOf(box.maxX(), center.x + radius + 3)
            val minZ = maxOf(box.minZ(), center.z - radius - 3)
            val maxZ = minOf(box.maxZ(), center.z + radius + 3)

            for (wx in minX..maxX) {
                for (wz in minZ..maxZ) {
                    val ox = (wx - center.x).toDouble()
                    val oz = (wz - center.z).toDouble()
                    val angle = atan2(oz, ox)
                    val wobble = 1.0 +
                            0.22 * sin(angle * 3.0 + shapeSeed * 0.13) +
                            0.14 * cos(angle * 5.0 - shapeSeed * 0.07)
                    val dist = sqrt(ox * ox + oz * oz)
                    val localR = radius * wobble
                    if (dist > localR) continue

                    val norm = (dist / localR).coerceIn(0.0, 1.0)
                    // Главный конус + вторичные свисающие пики-сталактиты снизу
                    val stalactite = 0.25 * sin(wx * 0.55 + shapeSeed) * cos(wz * 0.55 - shapeSeed)
                    val bottomRatio = ((1.0 - norm * norm) + stalactite * (1.0 - norm)).coerceIn(0.05, 1.25)
                    val coneBottom = -(bottomRatio * coneDepth).toInt()

                    // Плавный естественный рельеф верхушки острова
                    val hillWave = sin(wx * 0.28 + shapeSeed * 0.3) * cos(wz * 0.28 + shapeSeed * 0.2)
                    val topOffset = if (norm < 0.75) {
                        ((1.0 - norm) * (1.5 + hillWave * 1.4)).toInt().coerceIn(0, 3)
                    } else {
                        0
                    }

                    for (dy in coneBottom..topOffset) {
                        val pos = BlockPos(wx, center.y + dy, wz)
                        if (!level.isEmptyBlock(pos)) continue

                        val depthFromTop = topOffset - dy
                        val block = when {
                            depthFromTop == 0 -> if (random.nextFloat() < 0.15f) slateState else grassState
                            depthFromTop in 1..2 -> dirtState
                            dy <= coneBottom + 1 && random.nextFloat() < 0.35f -> cobbleState
                            random.nextFloat() < 0.05f -> somniteOre
                            (wx * 3 + dy * 5 + wz * 7) % 4 == 0 -> slateState
                            else -> stoneState
                        }
                        level.setBlock(pos, block, 2)
                    }

                    val aboveTop = BlockPos(wx, center.y + topOffset + 1, wz)
                    if (level.getBlockState(aboveTop.below()).`is`(grassBlock) && level.isEmptyBlock(aboveTop)) {
                        val rPlant = random.nextFloat()
                        if (rPlant < 0.13f) {
                            level.setBlock(aboveTop, dryGrass, 2)
                        } else if (rPlant < 0.16f) {
                            level.setBlock(aboveTop, charredBush, 2)
                        }
                    }
                }
            }

            // На верхних парящих островах в биоме dead_gloom формируем герметичный водоём Пепельной смолы в центре острова
            val inDeadGloom = level.getBiome(center).unwrapKey().map { it.location().toString() == "divinesouls:dead_gloom" }.orElse(false)
            if (inDeadGloom && random.nextFloat() < 0.70f) {
                val tarState = ModBlocks.ASHEN_TAR_BLOCK.get().defaultBlockState()
                val airState = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                val poolR = (radius - 3).coerceIn(2, 4)
                val poolDepth = 2
                val rimY = center.y

                for (wx in maxOf(box.minX(), center.x - poolR - 1)..minOf(box.maxX(), center.x + poolR + 1)) {
                    for (wz in maxOf(box.minZ(), center.z - poolR - 1)..minOf(box.maxZ(), center.z + poolR + 1)) {
                        val dx = wx - center.x
                        val dz = wz - center.z
                        val dSq = dx * dx + dz * dz
                        if (dSq <= poolR * poolR) {
                            // Расчищаем воздух над поверхностью смолы
                            for (dy in 1..4) {
                                val up = BlockPos(wx, rimY + dy, wz)
                                if (!level.isEmptyBlock(up)) level.setBlock(up, airState, 2)
                            }
                            // Заливаем вязкую смолу строго внутри острова
                            for (d in 0 until poolDepth) {
                                val tarPos = BlockPos(wx, rimY - d, wz)
                                level.setBlock(tarPos, tarState, 2)
                                for (dir in net.minecraft.core.Direction.Plane.HORIZONTAL) {
                                    val wall = tarPos.relative(dir)
                                    val wallSt = level.getBlockState(wall)
                                    if (!wallSt.`is`(ModBlocks.ASHEN_TAR_BLOCK.get()) && !wallSt.blocksMotion()) {
                                        level.setBlock(wall, slateState, 2)
                                    }
                                }
                            }
                            // Герметичное дно под смолой, чтобы она не протекала сквозь конус острова
                            val bed = BlockPos(wx, rimY - poolDepth, wz)
                            if (!level.getBlockState(bed).blocksMotion()) {
                                level.setBlock(bed, slateState, 2)
                            }
                        } else if (dSq <= (poolR + 1) * (poolR + 1)) {
                            // Укрепляем берег водоёма сланцем
                            val rimPos = BlockPos(wx, rimY, wz)
                            if (!level.getBlockState(rimPos).blocksMotion()) {
                                level.setBlock(rimPos, slateState, 2)
                            }
                            for (ry in 1..4) {
                                val aboveRim = rimPos.above(ry)
                                if (!level.getBlockState(aboveRim).blocksMotion()) {
                                    level.setBlock(aboveRim, airState, 2)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
