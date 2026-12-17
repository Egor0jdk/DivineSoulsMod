package ru.rlyqaz.divinesouls.worldgen

import com.mojang.serialization.Codec
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.DoublePlantBlock
import net.minecraft.world.level.material.Fluids
import net.minecraft.world.level.block.LeavesBlock
import net.minecraft.world.level.block.RotatedPillarBlock
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration
import ru.rlyqaz.divinesouls.block.ModBlocks
import kotlin.math.abs

class InsomniaFeature(codec: Codec<NoneFeatureConfiguration>) : Feature<NoneFeatureConfiguration>(codec) {
    override fun place(context: FeaturePlaceContext<NoneFeatureConfiguration>): Boolean {
        val level: WorldGenLevel = context.level()
        val random = context.random()
        val origin = context.origin()
        val chunkStartX = origin.x and -16
        val chunkStartZ = origin.z and -16

        val grassBlock = ModBlocks.MIDNIGHT_GRASS_BLOCK.get()
        val grassPlant = ModBlocks.MIDNIGHT_GRASS.get().defaultBlockState()
        val flower = ModBlocks.MIDNIGHT_FLOWER.get().defaultBlockState()
        val thorn = ModBlocks.MIDNIGHT_THORN.get().defaultBlockState()
        val slateState = ModBlocks.MIDNIGHT_SLATE.get().defaultBlockState()
        val midnightStone = ModBlocks.MIDNIGHT_STONE.get()
        val midnightDirt = ModBlocks.MIDNIGHT_DIRT.get()
        val dirtState = midnightDirt.defaultBlockState()

        // 1. Подземные вкрапления Полуночного сланца внутри и снизу острова (8 жил на чанк)
        repeat(8) {
            val vx = chunkStartX + 2 + random.nextInt(12)
            val vy = 22 + random.nextInt(108)
            val vz = chunkStartZ + 2 + random.nextInt(12)
            val rx = 2 + random.nextInt(4)
            val ry = 2 + random.nextInt(3)
            val rz = 2 + random.nextInt(4)
            for (dx in -rx..rx) {
                for (dy in -ry..ry) {
                    for (dz in -rz..rz) {
                        val norm = (dx.toDouble() / rx) * (dx.toDouble() / rx) +
                                (dy.toDouble() / ry) * (dy.toDouble() / ry) +
                                (dz.toDouble() / rz) * (dz.toDouble() / rz)
                        if (norm.compareTo(1.0) != 1) {
                            val p = BlockPos(vx + dx, vy + dy, vz + dz)
                            if (level.getBlockState(p).`is`(midnightStone)) {
                                level.setBlock(p, slateState, 2)
                            }
                        }
                    }
                }
            }
        }

        // 2. Редкие поверхностные выходы породы (шанс 45% на 1 небольшой выход на чанк)
        if (random.nextFloat().compareTo(0.45f) == -1) {
            val sx = chunkStartX + 3 + random.nextInt(10)
            val sz = chunkStartZ + 3 + random.nextInt(10)
            var foundTop: BlockPos? = null
            for (y in 172 downTo 35) {
                val p = BlockPos(sx, y, sz)
                if (level.getBlockState(p).`is`(grassBlock) && level.isEmptyBlock(p.above())) {
                    foundTop = p
                    break
                }
            }
            if (foundTop != null) {
                val rx = 1 + random.nextInt(2)
                val ry = 1 + random.nextInt(2)
                val rz = 1 + random.nextInt(2)
                for (dx in -rx..rx) {
                    for (dy in -ry..ry) {
                        for (dz in -rz..rz) {
                            val norm = (dx.toDouble() / rx) * (dx.toDouble() / rx) +
                                    (dy.toDouble() / ry) * (dy.toDouble() / ry) +
                                    (dz.toDouble() / rz) * (dz.toDouble() / rz)
                            if (norm.compareTo(1.0) != 1) {
                                val p = foundTop.offset(dx, dy, dz)
                                val st = level.getBlockState(p)
                                if (st.`is`(grassBlock) || st.`is`(midnightDirt) || st.`is`(midnightStone)) {
                                    level.setBlock(p, slateState, 2)
                                }
                            }
                        }
                    }
                }
            }
        }

        val surfaceSpots = mutableListOf<BlockPos>()

        // 3. Флора на поверхности (трава, сумеречные цветы, двухблочный терновник)
        for (dx in 0..15) {
            for (dz in 0..15) {
                val wx = chunkStartX + dx
                val wz = chunkStartZ + dz
                val maxScanY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz).coerceIn(45, 165)
                for (y in maxScanY downTo 45) {
                    val ground = BlockPos(wx, y, wz)
                    if (level.getBlockState(ground).`is`(grassBlock) && level.isEmptyBlock(ground.above())) {
                        surfaceSpots.add(ground)
                        val roll = random.nextFloat()
                        if (roll.compareTo(0.24f) == -1) {
                            level.setBlock(ground.above(), grassPlant, 2)
                        } else if (roll.compareTo(0.275f) == -1) {
                            level.setBlock(ground.above(), flower, 2)
                        } else if (roll.compareTo(0.293f) == -1 && level.isEmptyBlock(ground.above(2))) {
                            DoublePlantBlock.placeAt(level, thorn, ground.above(), 2)
                        }
                    }
                }
            }
        }

        // 4. Деревья Полуночника (обычные + гигантские 2x2 деревья)
        if (surfaceSpots.isNotEmpty() && random.nextFloat().compareTo(0.82f) == -1) {
            surfaceSpots.shuffle()

            if (random.nextFloat().compareTo(0.32f) == -1) {
                for (spot in surfaceSpots) {
                    val lx = spot.x and 15
                    val lz = spot.z and 15
                    if (lx < 4 || lx > 10 || lz < 4 || lz > 10) continue
                    val baseAir = spot.above()
                    if (!canPlaceGiantBase(level, baseAir)) continue
                    if (growGiantMidnightTree(level, baseAir, random, natural = true)) {
                        break
                    }
                }
            }

            val treeCount = 1 + random.nextInt(3)
            var placed = 0
            for (spot in surfaceSpots) {
                if (placed >= treeCount) break
                val lx = spot.x and 15
                val lz = spot.z and 15
                if (lx < 3 || lx > 12 || lz < 3 || lz > 12) continue
                val baseAir = spot.above()
                if (!level.isEmptyBlock(baseAir)) continue

                var tooClose = false
                for (ox in -5..5) {
                    for (oz in -5..5) {
                        for (oy in 0..6) {
                            if (level.getBlockState(baseAir.offset(ox, oy, oz)).`is`(ModBlocks.MIDNIGHT_LOG.get())) {
                                tooClose = true
                                break
                            }
                        }
                        if (tooClose) break
                    }
                    if (tooClose) break
                }
                if (tooClose) continue

                if (growMidnightTree(level, baseAir, random, natural = true)) {
                    placed++
                }
            }
        }

        // 4.5. Мелкие водоёмы на полянах и водопады с краёв островов
        val waterState = Blocks.WATER.defaultBlockState()
        val waterDirs = listOf(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)

        // а) Полноценное природное озеро на поляне (радиус 4..6 блоков, глубина 2-3 блока)
        if (surfaceSpots.isNotEmpty() && random.nextFloat().compareTo(0.34f) == -1) {
            val center = surfaceSpots[random.nextInt(surfaceSpots.size)]
            val lx = center.x and 15
            val lz = center.z and 15
            if (lx in 4..11 && lz in 4..11) {
                val radius = 4 + random.nextInt(3)
                var safeRim = true
                for (angIdx in 0 until 12) {
                    val a = angIdx * (Math.PI * 2.0 / 12.0)
                    val rx = kotlin.math.round(kotlin.math.cos(a) * (radius + 1)).toInt()
                    val rz = kotlin.math.round(kotlin.math.sin(a) * (radius + 1)).toInt()
                    val rimPos = center.offset(rx, 0, rz)
                    val hasFloor = level.getBlockState(rimPos).isSolidRender(level, rimPos) ||
                        level.getBlockState(rimPos.below()).isSolidRender(level, rimPos.below())
                    if (!hasFloor) {
                        safeRim = false
                        break
                    }
                }
                if (safeRim) {
                    val phase = random.nextDouble() * 6.28
                    for (dx in -radius..radius) {
                        for (dz in -radius..radius) {
                            val wobble = kotlin.math.sin(dx * 0.7 + phase) * 0.65 + kotlin.math.cos(dz * 0.7 - phase) * 0.65
                            val effR = (radius + wobble).coerceAtLeast(2.5)
                            val distSq = dx * dx + dz * dz
                            if (distSq.toDouble().compareTo(effR * effR) == 1) continue
                            val topP = center.offset(dx, 0, dz)
                            val curSt = level.getBlockState(topP)
                            if (curSt.`is`(ModBlocks.MIDNIGHT_LOG.get()) || level.getBlockState(topP.above()).`is`(ModBlocks.MIDNIGHT_LOG.get())) continue
                            if (level.getBlockState(topP.below()).isSolidRender(level, topP.below())) {
                                for (clearY in 1..4) {
                                    val upP = topP.above(clearY)
                                    val upSt = level.getBlockState(upP)
                                    if (!upSt.isAir && !upSt.`is`(ModBlocks.MIDNIGHT_LOG.get()) && !upSt.`is`(ModBlocks.MIDNIGHT_LEAVES.get())) {
                                        level.setBlock(upP, Blocks.AIR.defaultBlockState(), 2)
                                    }
                                }
                                level.setBlock(topP, waterState, 2)
                                level.scheduleTick(topP, Fluids.WATER, 0)
                                val innerR = (effR - 1.4).coerceAtLeast(1.0)
                                val coreR = (effR - 2.6).coerceAtLeast(0.0)
                                if (distSq.toDouble().compareTo(coreR * coreR) != 1 && level.getBlockState(topP.below(3)).isSolidRender(level, topP.below(3))) {
                                    level.setBlock(topP.below(), waterState, 2)
                                    level.setBlock(topP.below(2), waterState, 2)
                                    level.scheduleTick(topP.below(), Fluids.WATER, 0)
                                    level.scheduleTick(topP.below(2), Fluids.WATER, 0)
                                    level.setBlock(topP.below(3), slateState, 2)
                                } else if (distSq.toDouble().compareTo(innerR * innerR) != 1 && level.getBlockState(topP.below(2)).isSolidRender(level, topP.below(2))) {
                                    level.setBlock(topP.below(), waterState, 2)
                                    level.scheduleTick(topP.below(), Fluids.WATER, 0)
                                    level.setBlock(topP.below(2), slateState, 2)
                                } else {
                                    level.setBlock(topP.below(), dirtState, 2)
                                }
                            }
                        }
                    }
                }
            }
        }

        // б) Водопад с края острова в пустоту (шанс 48% на чанк)
        if (surfaceSpots.isNotEmpty() && random.nextFloat().compareTo(0.48f) == -1) {
            surfaceSpots.shuffle()
            for (spot in surfaceSpots) {
                val lx = spot.x and 15
                val lz = spot.z and 15
                if (lx < 2 || lx > 13 || lz < 2 || lz > 13) continue

                var cliffDir: Direction? = null
                for (dir in waterDirs) {
                    val edgeAir = spot.relative(dir)
                    val backPos = spot.relative(dir.opposite)
                    if (level.isEmptyBlock(edgeAir) &&
                        level.isEmptyBlock(edgeAir.below()) &&
                        level.isEmptyBlock(edgeAir.below(8)) &&
                        level.getBlockState(backPos).isSolidRender(level, backPos)
                    ) {
                        cliffDir = dir
                        break
                    }
                }
                if (cliffDir != null) {
                    val leftDir = cliffDir.clockWise
                    val rightDir = cliffDir.counterClockWise
                    if (level.getBlockState(spot.relative(leftDir)).isSolidRender(level, spot.relative(leftDir)) &&
                        level.getBlockState(spot.relative(rightDir)).isSolidRender(level, spot.relative(rightDir)) &&
                        level.getBlockState(spot.below()).isSolidRender(level, spot.below())
                    ) {
                        level.setBlock(spot, waterState, 2)
                        level.scheduleTick(spot, Fluids.WATER, 0)
                        break
                    }
                }
            }
        }

        // 5. Генерация жил Сомнитовой руды в толще Полуночного камня и сланца (8 жил по 4-7 блоков на чанк)
        val somniteOre = ModBlocks.SOMNITE_ORE.get().defaultBlockState()
        val midnightSlate = ModBlocks.MIDNIGHT_SLATE.get()
        repeat(8) {
            var ox = chunkStartX + 2 + random.nextInt(12)
            var oy = 26 + random.nextInt(118)
            var oz = chunkStartZ + 2 + random.nextInt(12)
            val veinSize = 4 + random.nextInt(4)
            repeat(veinSize) {
                val p = BlockPos(ox, oy, oz)
                val cur = level.getBlockState(p)
                if (cur.`is`(midnightStone) || cur.`is`(midnightSlate)) {
                    level.setBlock(p, somniteOre, 2)
                }
                ox += random.nextInt(3) - 1
                oy += random.nextInt(3) - 1
                oz += random.nextInt(3) - 1
            }
        }

        return true
    }

    companion object {
        private fun canPlaceGiantBase(level: LevelAccessor, pos: BlockPos): Boolean {
            val grass = ModBlocks.MIDNIGHT_GRASS_BLOCK.get()
            val dirt = ModBlocks.MIDNIGHT_DIRT.get()
            for (dx in 0..1) {
                for (dz in 0..1) {
                    val p = pos.offset(dx, 0, dz)
                    val below = level.getBlockState(p.below())
                    if (!below.`is`(grass) && !below.`is`(dirt)) return false
                    val st = level.getBlockState(p)
                    if (!st.isAir && !st.`is`(ModBlocks.MIDNIGHT_SAPLING.get()) &&
                        !st.`is`(ModBlocks.MIDNIGHT_GRASS.get()) && !st.`is`(ModBlocks.MIDNIGHT_FLOWER.get())
                    ) return false
                }
            }
            for (ox in -6..7) {
                for (oz in -6..7) {
                    for (oy in 1..8) {
                        if (level.getBlockState(pos.offset(ox, oy, oz)).`is`(ModBlocks.MIDNIGHT_LOG.get())) return false
                    }
                }
            }
            return true
        }
        fun growGiantMidnightTree(
            level: LevelAccessor,
            pos: BlockPos,
            random: RandomSource,
            natural: Boolean = false
        ): Boolean {
            val height = 14 + random.nextInt(7)
            for (dy in 1..(height + 3)) {
                for (dx in 0..1) {
                    for (dz in 0..1) {
                        val st = level.getBlockState(pos.offset(dx, dy, dz))
                        if (!st.isAir && !st.`is`(ModBlocks.MIDNIGHT_LEAVES.get())) return false
                    }
                }
            }

            val logY = ModBlocks.MIDNIGHT_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y)
            val logX = ModBlocks.MIDNIGHT_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X)
            val logZ = ModBlocks.MIDNIGHT_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z)
            val leavesState = ModBlocks.MIDNIGHT_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, false)

            for (dx in 0..1) {
                for (dz in 0..1) {
                    level.removeBlock(pos.offset(dx, 0, dz), false)
                    for (dy in 0 until height) {
                        level.setBlock(pos.offset(dx, dy, dz), logY, 2)
                    }
                }
            }

            val rootOffsets = listOf(
                Pair(-1, 0), Pair(-1, 1), Pair(2, 0), Pair(2, 1),
                Pair(0, -1), Pair(1, -1), Pair(0, 2), Pair(1, 2)
            )
            for ((rx, rz) in rootOffsets) {
                if (random.nextFloat().compareTo(0.68f) == 1) continue
                val rootH = 1 + random.nextInt(3)
                for (ry in 0 until rootH) {
                    val rp = pos.offset(rx, ry, rz)
                    if (level.isEmptyBlock(rp) || level.getBlockState(rp).`is`(ModBlocks.MIDNIGHT_GRASS.get())) {
                        level.setBlock(rp, logY, 2)
                    }
                }
                val under = pos.offset(rx, -1, rz)
                if (level.isEmptyBlock(under)) {
                    level.setBlock(under, logY, 2)
                }
            }

            val bottomLeaves = mutableListOf<BlockPos>()
            fun placeLeafBlob(cx: Int, cy: Int, cz: Int, rad: Int, heightLayers: Int) {
                for (dy in 0 until heightLayers) {
                    val layerRad = if (dy == heightLayers - 1) (rad - 1).coerceAtLeast(1) else rad
                    for (dx in -layerRad..layerRad) {
                        for (dz in -layerRad..layerRad) {
                            val dSq = dx * dx + dz * dz
                            if (dSq > layerRad * layerRad + 1) continue
                            if (dSq == layerRad * layerRad + 1 && random.nextBoolean()) continue
                            val lp = pos.offset(cx + dx, cy + dy, cz + dz)
                            if (level.isEmptyBlock(lp)) {
                                val dist = (abs(dx) + abs(dz) + dy).coerceIn(1, 6)
                                level.setBlock(lp, leavesState.setValue(LeavesBlock.DISTANCE, dist), 2)
                                if (dy == 0) bottomLeaves.add(lp)
                            }
                        }
                    }
                }
                for (dx in -rad..rad) {
                    for (dz in -rad..rad) {
                        if (dx * dx + dz * dz in ((rad - 1) * (rad - 1))..(rad * rad) && random.nextFloat().compareTo(0.35f) == -1) {
                            val hangLen = 1 + random.nextInt(2)
                            for (hy in 1..hangLen) {
                                val hp = pos.offset(cx + dx, cy - hy, cz + dz)
                                if (level.isEmptyBlock(hp)) {
                                    level.setBlock(hp, leavesState.setValue(LeavesBlock.DISTANCE, 4), 2)
                                    if (hy == hangLen) bottomLeaves.add(hp)
                                } else break
                            }
                        }
                    }
                }
            }

            val branchDirs = listOf(Pair(-1, 0), Pair(1, 0), Pair(0, -1), Pair(0, 1))
            for (idx in branchDirs.indices) {
                val (bxDir, bzDir) = branchDirs[idx]
                val by = height - 6 + (idx % 3) * 2
                val startX = if (bxDir == 1) 1 else 0
                val startZ = if (bzDir == 1) 1 else 0
                val len = 3 + random.nextInt(2)
                var curX = startX
                var curY = by
                var curZ = startZ
                for (step in 1..len) {
                    curX += bxDir
                    curZ += bzDir
                    if (step >= 2) curY++
                    val bp = pos.offset(curX, curY, curZ)
                    if (level.isEmptyBlock(bp) || level.getBlockState(bp).`is`(ModBlocks.MIDNIGHT_LEAVES.get())) {
                        level.setBlock(bp, logY, 2)
                    }
                }
                placeLeafBlob(curX, curY, curZ, rad = 3, heightLayers = 3)
            }

            placeLeafBlob(0, height - 2, 0, rad = 4, heightLayers = 4)
            placeLeafBlob(1, height - 1, 1, rad = 4, heightLayers = 4)

            val fruitChance = if (natural) 0.38f else 0.08f
            if (bottomLeaves.isNotEmpty() && random.nextFloat().compareTo(fruitChance) == -1) {
                bottomLeaves.shuffle()
                val podState = ModBlocks.LIFE_FRUIT_POD.get().defaultBlockState()
                val maxPods = 1
                var spawned = 0
                for (leafPos in bottomLeaves) {
                    if (spawned >= maxPods) break
                    val podPos = leafPos.below()
                    if (level.isEmptyBlock(podPos)) {
                        level.setBlock(podPos, podState, 2)
                        spawned++
                    }
                }
            }
            return true
        }

        fun growMidnightTree(
            level: LevelAccessor,
            pos: BlockPos,
            random: RandomSource,
            natural: Boolean = false
        ): Boolean {
            val height = 5 + random.nextInt(4)
            for (dy in 1..(height + 2)) {
                val st = level.getBlockState(pos.above(dy))
                if (!st.isAir && !st.`is`(ModBlocks.MIDNIGHT_LEAVES.get())) return false
            }

            level.removeBlock(pos, false)
            val logState = ModBlocks.MIDNIGHT_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y)
            val leavesState = ModBlocks.MIDNIGHT_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, false)

            for (dy in 0 until height) {
                level.setBlock(pos.above(dy), logState, 2)
            }

            val bottomLeaves = mutableListOf<BlockPos>()
            for (dy in (height - 2)..(height + 1)) {
                val radius = if (dy == height + 1) 1 else 2
                for (dx in -radius..radius) {
                    for (dz in -radius..radius) {
                        if (dx == 0 && dz == 0 && dy < height) continue
                        if (abs(dx) == radius && abs(dz) == radius && (dy == height + 1 || random.nextBoolean())) continue
                        val lp = pos.offset(dx, dy, dz)
                        if (level.isEmptyBlock(lp)) {
                            val dist = (abs(dx) + abs(dz) + kotlin.math.max(0, dy - (height - 1))).coerceIn(1, 6)
                            level.setBlock(lp, leavesState.setValue(LeavesBlock.DISTANCE, dist), 2)
                            if (dy == height - 2) {
                                bottomLeaves.add(lp)
                            }
                        }
                    }
                }
            }

            // У натуральных деревьев шанс 12%, у выращенных из саженца — редкие 4% (строго 1 плод на крону)
            val fruitChance = if (natural) 0.12f else 0.04f
            if (bottomLeaves.isNotEmpty() && random.nextFloat().compareTo(fruitChance) == -1) {
                bottomLeaves.shuffle()
                val podState = ModBlocks.LIFE_FRUIT_POD.get().defaultBlockState()
                for (leafPos in bottomLeaves) {
                    val podPos = leafPos.below()
                    if (level.isEmptyBlock(podPos)) {
                        level.setBlock(podPos, podState, 2)
                        break
                    }
                }
            }

            return true
        }
    }
}
