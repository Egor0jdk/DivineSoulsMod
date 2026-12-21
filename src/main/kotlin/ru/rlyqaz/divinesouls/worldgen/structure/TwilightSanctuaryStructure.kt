package ru.rlyqaz.divinesouls.worldgen.structure

import com.mojang.serialization.MapCodec
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.util.RandomSource
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.StructureManager
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.RotatedPillarBlock
import net.minecraft.world.level.block.SlabBlock
import net.minecraft.world.level.block.state.properties.SlabType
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** TwilightSanctuaryStructure — Структура Святилища Сумеречной аллеи (арена Близнецов) */
class TwilightSanctuaryStructure(settings: StructureSettings) : Structure(settings) {
    companion object {
        val CODEC: MapCodec<TwilightSanctuaryStructure> = simpleCodec(::TwilightSanctuaryStructure)
        private const val ISLAND_RADIUS = 54
        private const val CLEAR_RADIUS = 68
    }

    override fun findGenerationPoint(context: GenerationContext): Optional<GenerationStub> {
        val baseX = context.chunkPos().middleBlockX
        val baseZ = context.chunkPos().middleBlockZ
        val biomeSource = context.chunkGenerator().biomeSource
        val sampler = context.randomState().sampler()
        val alleyKey = net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.BIOME,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("divinesouls", "twilight_alley")
        )
        val offsets = listOf(
            Pair(58, 0), Pair(-58, 0), Pair(0, 58), Pair(0, -58),
            Pair(41, 41), Pair(-41, 41), Pair(41, -41), Pair(-41, -41)
        )

        for (ox in -64..64 step 16) {
            for (oz in -64..64 step 16) {
                val bx = baseX + ox
                val bz = baseZ + oz
                if (!biomeSource.getNoiseBiome(bx shr 2, 21, bz shr 2, sampler).`is`(alleyKey)) continue
                var fits = true
                for ((dx, dz) in offsets) {
                    val b = biomeSource.getNoiseBiome((bx + dx) shr 2, 21, (bz + dz) shr 2, sampler)
                    if (!b.`is`(alleyKey)) {
                        fits = false
                        break
                    }
                }
                if (fits) {
                    val center = BlockPos(bx, 84, bz)
                    return Optional.of(
                        GenerationStub(center) { builder: StructurePiecesBuilder ->
                            builder.addPiece(Piece(center))
                        }
                    )
                }
            }
        }
        return Optional.empty()
    }

    override fun type(): StructureType<*> = ModStructures.TWILIGHT_SANCTUARY.get()

    class Piece : StructurePiece {
        private val center: BlockPos

        constructor(center: BlockPos) : super(
            ModStructures.TWILIGHT_SANCTUARY_PIECE.get(),
            0,
            BoundingBox(
                center.x - CLEAR_RADIUS, 24, center.z - CLEAR_RADIUS,
                center.x + CLEAR_RADIUS, 126, center.z + CLEAR_RADIUS
            )
        ) {
            this.center = center
        }

        constructor(@Suppress("UNUSED_PARAMETER") context: StructurePieceSerializationContext, tag: CompoundTag) : super(
            ModStructures.TWILIGHT_SANCTUARY_PIECE.get(),
            tag
        ) {
            this.center = BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"))
        }

        override fun addAdditionalSaveData(context: StructurePieceSerializationContext, tag: CompoundTag) {
            tag.putInt("CX", center.x)
            tag.putInt("CY", center.y)
            tag.putInt("CZ", center.z)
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
            val shortGrass = ModBlocks.MIDNIGHT_GRASS.get().defaultBlockState()
            val flower = ModBlocks.MIDNIGHT_FLOWER.get().defaultBlockState()

            val bricks = ModBlocks.MIDNIGHT_BRICKS.get().defaultBlockState()
            val crackedBricks = ModBlocks.CRACKED_MIDNIGHT_BRICKS.get().defaultBlockState()
            val chiseledBricks = ModBlocks.CHISELED_MIDNIGHT_BRICKS.get().defaultBlockState()
            val polishedSlate = ModBlocks.POLISHED_MIDNIGHT_SLATE.get().defaultBlockState()
            val pillarY = ModBlocks.MIDNIGHT_PILLAR.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y)
            val wall = ModBlocks.MIDNIGHT_BRICK_WALL.get().defaultBlockState()
            val slabTop = ModBlocks.MIDNIGHT_BRICK_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP)
            val slabBot = ModBlocks.MIDNIGHT_BRICK_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM)
            val altarState = ModBlocks.TWIN_ALTAR.get().defaultBlockState()
            val lanternState = Blocks.SHROOMLIGHT.defaultBlockState()
            val airState = Blocks.AIR.defaultBlockState()

            fun setIfInside(pos: BlockPos, state: net.minecraft.world.level.block.state.BlockState) {
                if (box.isInside(pos)) {
                    level.setBlock(pos, state, 2)
                }
            }

            fun pickFloor(x: Int, z: Int): net.minecraft.world.level.block.state.BlockState {
                if (x == 0 || z == 0) return polishedSlate
                return if ((x * 7 + z * 13) % 5 == 0) crackedBricks else bricks
            }

            val minX = maxOf(box.minX(), center.x - CLEAR_RADIUS)
            val maxX = minOf(box.maxX(), center.x + CLEAR_RADIUS)
            val minZ = maxOf(box.minZ(), center.z - CLEAR_RADIUS)
            val maxZ = minOf(box.maxZ(), center.z + CLEAR_RADIUS)

            // 1. Формируем почти идеально круглый плоский остров-арену (R = 54) + чистый ров пустоты (R = 55..68)
            for (wx in minX..maxX) {
                for (wz in minZ..maxZ) {
                    val dx = wx - center.x
                    val dz = wz - center.z
                    val dist = sqrt((dx * dx + dz * dz).toDouble())
                    if (dist > CLEAR_RADIUS.toDouble()) continue

                    // Едва заметная органическая шероховатость кромки (+/- 1.5 блока), чтобы круг выглядел живым
                    val angle = atan2(dz.toDouble(), dx.toDouble())
                    val edgeR = ISLAND_RADIUS.toDouble() + 1.2 * sin(angle * 6.0) + 0.8 * cos(angle * 11.0)

                    val topSurfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz).coerceAtMost(140)

                    // Расчищаем только реальные блоки выше арены (вместо сканирования пустого неба до 125)
                    if (topSurfaceY > center.y) {
                        for (ay in (center.y + 1)..topSurfaceY) {
                            val p = BlockPos(wx, ay, wz)
                            if (!level.getBlockState(p).isAir) {
                                level.setBlock(p, airState, 2)
                            }
                        }
                    }

                    if (dist > edgeR) {
                        // В кольце пустоты чистим только если в этой колонке реально есть остров
                        if (topSurfaceY > 24) {
                            for (by in minOf(topSurfaceY, center.y) downTo 24) {
                                val p = BlockPos(wx, by, wz)
                                if (!level.getBlockState(p).isAir) {
                                    level.setBlock(p, airState, 2)
                                }
                            }
                        }
                        continue
                    }

                    val norm = (dist / edgeR).coerceIn(0.0, 1.0)
                    val coneDepth = ((1.0 - norm * norm) * 18.0).toInt().coerceAtLeast(0)

                    // Снизу конуса чистим только до первого пустого блока (не сканируя всю пустоту до Y=50)
                    for (by in (center.y - coneDepth - 1) downTo 24) {
                        val p = BlockPos(wx, by, wz)
                        if (level.getBlockState(p).isAir) break
                        level.setBlock(p, airState, 2)
                    }

                    for (dy in 0..coneDepth) {
                        val pos = BlockPos(wx, center.y - dy, wz)
                        val block = when {
                            dy == 0 -> grassState
                            dy in 1..2 -> dirtState
                            dy >= coneDepth - 1 && (wx + wz) % 3 == 0 -> cobbleState
                            (wx * 3 + dy * 5 + wz * 7) % 4 == 0 -> slateState
                            else -> stoneState
                        }
                        level.setBlock(pos, block, 2)
                    }

                    // Редкие травинки и цветы на красной траве вне центральной площади и дорожек
                    val onPath = (abs(dx) <= 3 || abs(dz) <= 3)
                    val onPlaza = dist <= 14.0
                    if (!onPath && !onPlaza && norm < 0.95) {
                        val rPlant = random.nextFloat()
                        if (rPlant < 0.09f) {
                            level.setBlock(BlockPos(wx, center.y + 1, wz), shortGrass, 2)
                        } else if (rPlant < 0.115f) {
                            level.setBlock(BlockPos(wx, center.y + 1, wz), flower, 2)
                        }
                    }
                }
            }

            // 2. Открытая круглая площадь-ротонда в самом центре острова (радиус 12 блоков)
            for (dx in -12..12) {
                for (dz in -12..12) {
                    val distSq = dx * dx + dz * dz
                    if (distSq > 144) continue

                    val wx = center.x + dx
                    val wz = center.z + dz
                    if (!box.isInside(wx, center.y, wz)) continue

                    val floorPos = BlockPos(wx, center.y, wz)
                    // 4-связный периметр круга: блок считается краем, если сам внутри R<=12, а хотя бы один ортогональный сосед снаружи R>12
                    val nOut = (dx * dx + (dz - 1) * (dz - 1)) > 144
                    val sOut = (dx * dx + (dz + 1) * (dz + 1)) > 144
                    val wOut = ((dx - 1) * (dx - 1) + dz * dz) > 144
                    val eOut = ((dx + 1) * (dx + 1) + dz * dz) > 144
                    val isRim = (nOut || sOut || wOut || eOut) && abs(dx) > 2 && abs(dz) > 2
                    level.setBlock(floorPos, if (isRim) polishedSlate else pickFloor(dx, dz), 2)

                    if (isRim) {
                        level.setBlock(floorPos.above(), wall, 2)
                    }
                }
            }

            // Обновляем соединения всех секций ограды по кругу, чтобы они срослись в единую стену
            for (dx in -12..12) {
                for (dz in -12..12) {
                    val wPos = center.offset(dx, 1, dz)
                    if (!box.isInside(wPos)) continue
                    val cur = level.getBlockState(wPos)
                    if (cur.`is`(ModBlocks.MIDNIGHT_BRICK_WALL.get())) {
                        var updated = cur
                        for (dir in Direction.Plane.HORIZONTAL) {
                            val neighborPos = wPos.relative(dir)
                            updated = updated.updateShape(dir, level.getBlockState(neighborPos), level, wPos, neighborPos)
                        }
                        level.setBlock(wPos, updated, 2)
                    }
                }
            }

            // 3. Двухъярусная 12-колонная аркада с верхним каменным кольцом и висящими фонарями
            val soulLantern = Blocks.SOUL_LANTERN.defaultBlockState()
            val chainState = Blocks.CHAIN.defaultBlockState()
            for (i in 0 until 12) {
                val ang = (i / 12.0) * Math.PI * 2.0
                val px = kotlin.math.round(kotlin.math.cos(ang) * 12.0).toInt()
                val pz = kotlin.math.round(kotlin.math.sin(ang) * 12.0).toInt()
                if (abs(px) <= 2 || abs(pz) <= 2) continue
                val base = center.offset(px, 1, pz)
                setIfInside(base, chiseledBricks)
                for (h in 1..6) {
                    setIfInside(base.above(h), pillarY)
                }
                setIfInside(base.above(7), chiseledBricks)
                setIfInside(base.above(8), wall)
            }
            // Верхнее кольцевое перекрытие аркады (R = 11..13, y = 8) с балюстрадой и фонарями душ
            for (dx in -13..13) {
                for (dz in -13..13) {
                    val dSq = dx * dx + dz * dz
                    if (dSq in 121..169) {
                        val isEntranceSpan = (abs(dx) <= 2 || abs(dz) <= 2)
                        val ringPos = center.offset(dx, 8, dz)
                        setIfInside(ringPos, if (isEntranceSpan) slabTop else chiseledBricks)
                        if (!isEntranceSpan && dSq >= 145 && abs(dx) != 3 && abs(dz) != 3) {
                            setIfInside(ringPos.above(), wall)
                        }
                        if (!isEntranceSpan && dSq in 121..130 && (abs(dx) == 8 && abs(dz) == 8)) {
                            setIfInside(ringPos.below(), chainState)
                            setIfInside(ringPos.below(2), soulLantern)
                        }
                    }
                }
            }
            // 4 парадных портала-арки по сторонам света с пылающими жаровнями
            val portals = listOf(
                Triple(Direction.NORTH, -12, 0),
                Triple(Direction.SOUTH, 12, 0),
                Triple(Direction.WEST, 0, -12),
                Triple(Direction.EAST, 0, 12)
            )
            for ((dir, ox, oz) in portals) {
                val side = dir.clockWise
                val archCenter = center.offset(ox, 8, oz)
                for (sideSign in listOf(-3, 3)) {
                    val jamb = center.offset(ox, 1, oz).relative(side, sideSign)
                    setIfInside(jamb, chiseledBricks)
                    for (h in 1..7) setIfInside(jamb.above(h), pillarY)
                    setIfInside(jamb.above(8), chiseledBricks)
                    setIfInside(jamb.above(9), lanternState)
                }
                for (w in -3..3) {
                    setIfInside(archCenter.relative(side, w), if (w == 0) chiseledBricks else slabTop)
                }
                setIfInside(archCenter.above(1), chiseledBricks)
                setIfInside(archCenter.above(2), lanternState)
                setIfInside(archCenter.above(3), slabBot)
            }

            // 4. Постамент в центре и Алтарь Близнецов
            for (dx in -2..2) {
                for (dz in -2..2) {
                    if (abs(dx) + abs(dz) == 4) continue
                    val stepPos = center.offset(dx, 1, dz)
                    if (abs(dx) <= 1 && abs(dz) <= 1) {
                        setIfInside(stepPos, polishedSlate)
                    } else {
                        setIfInside(stepPos, slabBot)
                    }
                }
            }
            setIfInside(center.above(2), chiseledBricks)
            setIfInside(center.above(3), altarState)

            // 4.5. Четыре угловых ритуальных обелиска на лужайках вокруг Святилища (+/-26, +/-26)
            val soulAsh = ModBlocks.SOUL_ASH.get().defaultBlockState()
            val soulFire = Blocks.SOUL_FIRE.defaultBlockState()
            for (sx in listOf(-26, 26)) {
                for (sz in listOf(-26, 26)) {
                    val obCenter = center.offset(sx, 0, sz)
                    for (ox in -3..3) {
                        for (oz in -3..3) {
                            if (abs(ox) + abs(oz) > 4) continue
                            val floorP = obCenter.offset(ox, 0, oz)
                            setIfInside(floorP, if (abs(ox) <= 1 && abs(oz) <= 1) chiseledBricks else polishedSlate)
                            if (abs(ox) == 2 && abs(oz) == 2) {
                                setIfInside(floorP.above(1), soulAsh)
                                setIfInside(floorP.above(2), soulFire)
                            }
                        }
                    }
                    for (h in 1..7) {
                        setIfInside(obCenter.above(h), if (h == 1 || h == 7) chiseledBricks else pillarY)
                    }
                    setIfInside(obCenter.above(8), lanternState)
                    setIfInside(obCenter.above(9), wall)
                }
            }

            // Двусторонний пересчёт соединений всех секций ограды (MIDNIGHT_BRICK_WALL) на y = 1, 9, 10
            for (dx in -28..28) {
                for (dz in -28..28) {
                    for (wy in listOf(1, 9, 10)) {
                        val wPos = center.offset(dx, wy, dz)
                        if (!box.isInside(wPos)) continue
                        val cur = level.getBlockState(wPos)
                        if (cur.`is`(ModBlocks.MIDNIGHT_BRICK_WALL.get())) {
                            var updated = cur
                            for (dir in Direction.Plane.HORIZONTAL) {
                                val neighborPos = wPos.relative(dir)
                                val nState = level.getBlockState(neighborPos)
                                updated = updated.updateShape(dir, nState, level, wPos, neighborPos)
                                if (nState.`is`(ModBlocks.MIDNIGHT_BRICK_WALL.get())) {
                                    val nUpd = nState.updateShape(dir.opposite, updated, level, neighborPos, wPos)
                                    if (nUpd != nState) {
                                        level.setBlock(neighborPos, nUpd, 2)
                                    }
                                }
                            }
                            if (updated != cur) {
                                level.setBlock(wPos, updated, 2)
                            }
                        }
                    }
                }
            }

            // 5. 4 прямые вымощенные аллеи-дорожки от Святилища до самого края круглого острова (12..52 блока)
            val cardinalDirs = listOf(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST)
            for (dir in cardinalDirs) {
                val side = dir.clockWise
                for (dist in 12..(ISLAND_RADIUS - 2)) {
                    val pathCenterX = center.x + dir.stepX * dist
                    val pathCenterZ = center.z + dir.stepZ * dist

                    for (w in -2..2) {
                        val wx = pathCenterX + side.stepX * w
                        val wz = pathCenterZ + side.stepZ * w
                        if (!box.isInside(wx, center.y, wz)) continue

                        val pPos = BlockPos(wx, center.y, wz)
                        val isBorder = abs(w) == 2
                        val pState = when {
                            isBorder -> polishedSlate
                            w == 0 -> chiseledBricks
                            else -> pickFloor(wx, wz)
                        }
                        level.setBlock(pPos, pState, 2)

                        // Каждые 12 блоков вдоль каждой аллеи стоят каменные арки с фонарями!
                        if (dist % 12 == 0 && isBorder) {
                            setIfInside(pPos.above(1), chiseledBricks)
                            setIfInside(pPos.above(2), pillarY)
                            setIfInside(pPos.above(3), pillarY)
                            setIfInside(pPos.above(4), chiseledBricks)
                            if (w == -2) {
                                for (aw in -1..1) {
                                    val span = BlockPos(pathCenterX + side.stepX * aw, center.y + 4, pathCenterZ + side.stepZ * aw)
                                    setIfInside(span, if (aw == 0) lanternState else slabTop)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
