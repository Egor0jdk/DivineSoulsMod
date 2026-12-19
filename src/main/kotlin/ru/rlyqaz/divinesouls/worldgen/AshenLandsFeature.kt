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
