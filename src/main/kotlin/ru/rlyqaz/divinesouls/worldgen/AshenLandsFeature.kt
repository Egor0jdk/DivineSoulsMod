package ru.rlyqaz.divinesouls.worldgen

import com.mojang.serialization.Codec
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.RotatedPillarBlock
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration
import ru.rlyqaz.divinesouls.block.ModBlocks

/** AshenLandsFeature — Генерация Усопших земель, пепельного дёрна и обугленных деревьев */
class AshenLandsFeature(codec: Codec<NoneFeatureConfiguration>) : Feature<NoneFeatureConfiguration>(codec) {

    override fun place(context: FeaturePlaceContext<NoneFeatureConfiguration>): Boolean {
        val level: WorldGenLevel = context.level()
        val random = context.random()
        val origin = context.origin()

        val chunkStartX = origin.x and -16
        val chunkStartZ = origin.z and -16

        val ashenTurf = ModBlocks.ASHEN_TURF.get().defaultBlockState()
        val charredBush = ModBlocks.CHARRED_BUSH.get().defaultBlockState()
        val witherRose = Blocks.WITHER_ROSE.defaultBlockState()
        val surfaceSpots = mutableListOf<BlockPos>()

        // 1. Покрываем открытую поверхность Камня Бездны слоем Пепельного дёрна (1 блок)
        for (dx in 0..15) {
            for (dz in 0..15) {
                val wx = chunkStartX + dx
                val wz = chunkStartZ + dz

                for (y in 232 downTo 18) {
                    val pos = BlockPos(wx, y, wz)
                    if (level.getBlockState(pos).`is`(ModBlocks.ABYSSAL_STONE.get()) &&
                        level.isEmptyBlock(pos.above())
                    ) {
                        level.setBlock(pos, ashenTurf, 2)
                        surfaceSpots.add(pos)

                        // Растительность на пепле: Обугленные кусты (9%) и Розы иссушения (4%)
                        val roll = random.nextFloat()
                        if (roll < 0.09f) {
                            level.setBlock(pos.above(), charredBush, 2)
                        } else if (roll < 0.13f) {
                            level.setBlock(pos.above(), witherRose, 2)
                        }
                    }
                }
            }
        }

        // 2. Выращиваем 1–3 обугленных мёртвых дерева без листвы на чанк
        if (surfaceSpots.isNotEmpty() && random.nextFloat() < 0.65f) {
            val treeCount = 1 + random.nextInt(3)
            surfaceSpots.shuffle()
            var placedTrees = 0

            for (spot in surfaceSpots) {
                if (placedTrees >= treeCount) break
                val lx = spot.x and 15
                val lz = spot.z and 15
                // Держим отступ от краёв чанка, чтобы ветки не вылезали за границу
                if (lx < 3 || lx > 12 || lz < 3 || lz > 12) continue

                val baseAir = spot.above()
                if (!level.isEmptyBlock(baseAir)) continue

                // Проверяем, нет ли другого обугленного ствола в радиусе 5 блоков
                var tooClose = false
                for (ox in -5..5) {
                    for (oz in -5..5) {
                        for (oy in 0..5) {
                            if (level.getBlockState(baseAir.offset(ox, oy, oz)).`is`(ModBlocks.CHARRED_LOG.get())) {
                                tooClose = true
                                break
                            }
                        }
                        if (tooClose) break
                    }
                    if (tooClose) break
                }
                if (tooClose) continue

                if (growCharredDeadTree(level, baseAir, random)) {
                    placedTrees++
                }
            }
        }

        val stoneState = ModBlocks.ABYSSAL_STONE.get().defaultBlockState()
        val tuffState = ModBlocks.ABYSSAL_TUFF.get().defaultBlockState()
        val oreState = ModBlocks.ABYSSAL_ORE.get().defaultBlockState()
        val rawBlockState = ModBlocks.RAW_ABYSSAL_BLOCK.get().defaultBlockState()

        // 3. Выветренные выходы Туфа Бездны сквозь пепел на поверхности (3-4 пятна на чанк)
        if (surfaceSpots.isNotEmpty()) {
            val tuffPatches = 3 + random.nextInt(2)
            repeat(tuffPatches) {
                val center = surfaceSpots[random.nextInt(surfaceSpots.size)]
                val r = 2 + random.nextInt(2)
                for (dx in -r..r) {
                    for (dz in -r..r) {
                        if (dx * dx + dz * dz > r * r + random.nextInt(3)) continue
                        for (dy in -2..2) {
                            val check = center.offset(dx, dy, dz)
                            if (level.getBlockState(check).`is`(ModBlocks.ASHEN_TURF.get())) {
                                level.setBlock(check, tuffState, 2)
                                val aboveState = level.getBlockState(check.above())
                                if (aboveState.`is`(ModBlocks.CHARRED_BUSH.get()) || aboveState.`is`(Blocks.WITHER_ROSE)) {
                                    level.setBlock(check.above(), Blocks.AIR.defaultBlockState(), 2)
                                }
                                if (random.nextFloat() < 0.45f && level.getBlockState(check.below()).`is`(ModBlocks.ABYSSAL_STONE.get())) {
                                    level.setBlock(check.below(), tuffState, 2)
                                }
                                break
                            }
                        }
                    }
                }
            }
        }

        // 4. Подземные вкрапления Туфа Бездны (4 жилы на чанк)
        repeat(4) {
            val vx = chunkStartX + 2 + random.nextInt(12)
            val vy = 20 + random.nextInt(215)
            val vz = chunkStartZ + 2 + random.nextInt(12)
            val rx = 2 + random.nextInt(3)
            val ry = 2 + random.nextInt(2)
            val rz = 2 + random.nextInt(3)
            for (dx in -rx..rx) {
                for (dy in -ry..ry) {
                    for (dz in -rz..rz) {
                        val norm = (dx.toDouble() / rx) * (dx.toDouble() / rx) +
                            (dy.toDouble() / ry) * (dy.toDouble() / ry) +
                            (dz.toDouble() / rz) * (dz.toDouble() / rz)
                        if (norm <= 1.0) {
                            val pos = BlockPos(vx + dx, vy + dy, vz + dz)
                            if (level.getBlockState(pos).`is`(ModBlocks.ABYSSAL_STONE.get())) {
                                level.setBlock(pos, tuffState, 2)
                            }
                        }
                    }
                }
            }
        }

        // 5. Жилы Руды Абиссалита (11 жил по 4-7 блоков на чанк)
        repeat(11) {
            var ox = chunkStartX + 2 + random.nextInt(12)
            var oy = 25 + random.nextInt(215)
            var oz = chunkStartZ + 2 + random.nextInt(12)
            val veinSize = 4 + random.nextInt(4)
            repeat(veinSize) {
                val pos = BlockPos(ox, oy, oz)
                val targetState = level.getBlockState(pos)
                if (targetState.`is`(ModBlocks.ABYSSAL_STONE.get()) || targetState.`is`(ModBlocks.ABYSSAL_TUFF.get())) {
                    level.setBlock(pos, oreState, 2)
                }
                ox += random.nextInt(3) - 1
                oy += random.nextInt(3) - 1
                oz += random.nextInt(3) - 1
            }
        }

        // 6. Редкая гигантская рудная жила Абиссалита (1 на 28 чанков)
        if (random.nextInt(28) == 0) {
            var vx = chunkStartX + 4 + random.nextInt(8)
            var vy = 45 + random.nextInt(175)
            var vz = chunkStartZ + 4 + random.nextInt(8)
            val steps = 22 + random.nextInt(12)
            val maxRawBlocks = if (random.nextInt(4) == 0) 2 else 1
            var rawBlocksPlaced = 0
            repeat(steps) {
                for (dx in -1..1) {
                    for (dy in -1..1) {
                        for (dz in -1..1) {
                            if (dx * dx + dy * dy + dz * dz > 2) continue
                            val pos = BlockPos(vx + dx, vy + dy, vz + dz)
                            val st = level.getBlockState(pos)
                            if (st.`is`(ModBlocks.ABYSSAL_STONE.get()) || st.`is`(ModBlocks.ABYSSAL_TUFF.get())) {
                                val roll = random.nextFloat()
                                val blockToSet = when {
                                    roll < 0.02f && rawBlocksPlaced < maxRawBlocks -> {
                                        rawBlocksPlaced++
                                        rawBlockState
                                    }
                                    roll < 0.36f -> oreState
                                    else -> tuffState
                                }
                                level.setBlock(pos, blockToSet, 2)
                            }
                        }
                    }
                }
                vx += random.nextInt(3) - 1
                vy += random.nextInt(3) - 1
                vz += random.nextInt(3) - 1
            }
        }

        // 7. Блочные сталактиты на потолке и нижних гранях островов (4 на чанк)
        repeat(4) {
            val sx = chunkStartX + 3 + random.nextInt(10)
            val sz = chunkStartZ + 3 + random.nextInt(10)
            val startY = 70 + random.nextInt(175)
            for (y in startY downTo 35) {
                val ceilingPos = BlockPos(sx, y, sz)
                if (level.getBlockState(ceilingPos).`is`(ModBlocks.ABYSSAL_STONE.get()) &&
                    level.isEmptyBlock(ceilingPos.below())
                ) {
                    val length = 6 + random.nextInt(9)
                    for (dy in 1..length) {
                        val tipPos = ceilingPos.below(dy)
                        if (!level.isEmptyBlock(tipPos)) break
                        val progress = dy.toDouble() / length.toDouble()
                        val blockToUse = if (random.nextFloat() < 0.30f) tuffState else stoneState
                        level.setBlock(tipPos, blockToUse, 2)

                        if (progress < 0.45) {
                            val arms = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
                            for ((ox, oz) in arms) {
                                val sidePos = tipPos.offset(ox, 0, oz)
                                if (level.isEmptyBlock(sidePos) && random.nextFloat() < 0.75f) {
                                    level.setBlock(sidePos, blockToUse, 2)
                                }
                            }
                        }
                    }
                    break
                }
            }
        }

        // 7.5. Небольшие озёра вязкой Пепельной смолы с каменным бордюром и защитой от висячих краёв
        if (surfaceSpots.isNotEmpty() && random.nextFloat() < 0.45f) {
            val tarState = ModBlocks.ASHEN_TAR_BLOCK.get().defaultBlockState()
            val candidate = surfaceSpots[random.nextInt(surfaceSpots.size)]
            val lx = candidate.x and 15
            val lz = candidate.z and 15
            if (lx in 4..11 && lz in 4..11) {
                val rx = 3 + random.nextInt(2)
                val rz = 3 + random.nextInt(2)
                val maxDepth = 2 + random.nextInt(2)
                // Лёгкая проверка: центр и 4 кардинальные точки должны иметь опору под собой, чтобы озеро не висело в пустоте
                val hasGroundSupport = level.getBlockState(candidate.below(2)).blocksMotion() &&
                    level.getBlockState(candidate.offset(rx, -1, 0)).blocksMotion() &&
                    level.getBlockState(candidate.offset(-rx, -1, 0)).blocksMotion() &&
                    level.getBlockState(candidate.offset(0, -1, rz)).blocksMotion() &&
                    level.getBlockState(candidate.offset(0, -1, -rz)).blocksMotion()

                if (hasGroundSupport) {
                    for (dx in -(rx + 1)..(rx + 1)) {
                        for (dz in -(rz + 1)..(rz + 1)) {
                            val norm = (dx.toDouble() / rx) * (dx.toDouble() / rx) +
                                (dz.toDouble() / rz) * (dz.toDouble() / rz)
                            val jitter = (random.nextDouble() - 0.5) * 0.25
                            if (norm + jitter <= 1.0) {
                                val depth = ((1.0 - norm) * maxDepth + 1.0).toInt().coerceIn(1, maxDepth)
                                for (dy in 1..5) {
                                    val airAbove = BlockPos(candidate.x + dx, candidate.y + dy, candidate.z + dz)
                                    if (!level.isEmptyBlock(airAbove)) level.setBlock(airAbove, Blocks.AIR.defaultBlockState(), 2)
                                }
                                for (d in 0 until depth) {
                                    val tarPos = BlockPos(candidate.x + dx, candidate.y - d, candidate.z + dz)
                                    level.setBlock(tarPos, tarState, 2)
                                    for (dir in Direction.Plane.HORIZONTAL) {
                                        val wallPos = tarPos.relative(dir)
                                        val wallSt = level.getBlockState(wallPos)
                                        if (!wallSt.`is`(ModBlocks.ASHEN_TAR_BLOCK.get()) && !wallSt.blocksMotion()) {
                                            level.setBlock(wallPos, tuffState, 2)
                                            for (wy in 1..4) {
                                                val aboveWall = wallPos.above(wy)
                                                if (!level.getBlockState(aboveWall).blocksMotion()) {
                                                    level.setBlock(aboveWall, Blocks.AIR.defaultBlockState(), 2)
                                                }
                                            }
                                        }
                                    }
                                }
                                val bedPos = BlockPos(candidate.x + dx, candidate.y - depth, candidate.z + dz)
                                if (!level.getBlockState(bedPos).blocksMotion()) level.setBlock(bedPos, tuffState, 2)
                            } else if (norm <= 1.45) {
                                val bankPos = BlockPos(candidate.x + dx, candidate.y, candidate.z + dz)
                                if (level.getBlockState(bankPos).`is`(ModBlocks.ASHEN_TURF.get()) && random.nextFloat() < 0.55f) {
                                    level.setBlock(bankPos, tuffState, 2)
                                    for (by in 1..4) {
                                        val aboveBank = bankPos.above(by)
                                        if (!level.getBlockState(aboveBank).blocksMotion()) {
                                            level.setBlock(aboveBank, Blocks.AIR.defaultBlockState(), 2)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. Финальная зачистка кустов и роз на туфе/камне по всему чанку (включая границы соседних чанков)
        for (dx in -2..17) {
            for (dz in -2..17) {
                val wx = chunkStartX + dx
                val wz = chunkStartZ + dz
                for (y in 233 downTo 18) {
                    val pCheck = BlockPos(wx, y, wz)
                    val st = level.getBlockState(pCheck)
                    if (st.`is`(ModBlocks.CHARRED_BUSH.get()) || st.`is`(Blocks.WITHER_ROSE)) {
                        val below = level.getBlockState(pCheck.below())
                        if (below.`is`(ModBlocks.ABYSSAL_TUFF.get()) || below.`is`(ModBlocks.ABYSSAL_STONE.get())) {
                            level.setBlock(pCheck, Blocks.AIR.defaultBlockState(), 2)
                        }
                    }
                }
            }
        }

        return true
    }

    private fun growCharredDeadTree(level: WorldGenLevel, basePos: BlockPos, random: net.minecraft.util.RandomSource): Boolean {
        val height = 4 + random.nextInt(4) // 4..7 блоков высотой
        for (dy in 0..height) {
            if (!level.isEmptyBlock(basePos.above(dy))) return false
        }

        val logY = ModBlocks.CHARRED_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y)
        for (dy in 0 until height) {
            level.setBlock(basePos.above(dy), logY, 2)
        }

        // Голые обугленные ветки по сторонам без листвы
        val dirs = listOf(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST).shuffled()
        val branchCount = 2 + random.nextInt(2)
        for (i in 0 until branchCount) {
            val dir = dirs[i]
            val branchY = (height - 2 - i).coerceAtLeast(2)
            val branchStart = basePos.above(branchY).relative(dir)
            val horizontalState = ModBlocks.CHARRED_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, dir.axis)

            if (level.isEmptyBlock(branchStart)) {
                level.setBlock(branchStart, horizontalState, 2)
                if (random.nextBoolean() && level.isEmptyBlock(branchStart.above())) {
                    level.setBlock(branchStart.above(), logY, 2)
                } else if (random.nextBoolean() && level.isEmptyBlock(branchStart.relative(dir))) {
                    level.setBlock(branchStart.relative(dir), horizontalState, 2)
                }
            }
        }

        return true
    }
}
