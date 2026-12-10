package ru.rlyqaz.divinesouls.worldgen

import com.mojang.serialization.Codec
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration
import net.minecraft.world.level.material.Fluids
import ru.rlyqaz.divinesouls.block.ModBlocks
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class FinalAlleyFeature(codec: Codec<NoneFeatureConfiguration>) : Feature<NoneFeatureConfiguration>(codec) {
    override fun place(context: FeaturePlaceContext<NoneFeatureConfiguration>): Boolean {
        val level: WorldGenLevel = context.level()
        val random = context.random()
        val origin = context.origin()
        val chunkStartX = origin.x and -16
        val chunkStartZ = origin.z and -16

        val stone = ModBlocks.MIDNIGHT_STONE.get().defaultBlockState()
        val slate = ModBlocks.MIDNIGHT_SLATE.get().defaultBlockState()
        val soil = ModBlocks.GREAT_SOIL.get().defaultBlockState()
        val grass = ModBlocks.GREAT_GRASS_BLOCK.get().defaultBlockState()
        val ore = ModBlocks.ONEIRITE_ORE.get().defaultBlockState()
        val plantGrass = ModBlocks.MIDNIGHT_GRASS.get().defaultBlockState()
        val plantFlower = ModBlocks.MIDNIGHT_FLOWER.get().defaultBlockState()

        // 1. ЦЕНТРАЛЬНЫЙ ОСТРОВ (R ~ 104 вокруг 0, 0, высота Y = 96)
        val mainRadius = 104.0
        val centerTops = mutableListOf<BlockPos>()
        for (dx in 0..15) {
            for (dz in 0..15) {
                val wx = chunkStartX + dx
                val wz = chunkStartZ + dz
                val dist = sqrt((wx * wx + wz * wz).toDouble())
                val ang = atan2(wz.toDouble(), wx.toDouble())
                val edgeR = mainRadius + 3.5 * sin(ang * 3.0) + 2.0 * cos(ang * 4.0) + sin(wx * 0.06) * 1.5
                if (dist.compareTo(edgeR) == 1) continue

                val norm = (dist / edgeR).coerceIn(0.0, 1.0)
                val nearPortal = wx in -6..6 && wz in -94..-82
                val hill = if (!nearPortal && norm.compareTo(0.42) == 1) (sin(wx * 0.07) * cos(wz * 0.07) * 2.0).toInt() else 0
                val topY = 96 + hill
                val bottomJagged = (sin(wx * 0.14) * cos(wz * 0.14) * 2.5 + cos((wx + wz) * 0.09) * 1.8).toInt()
                val rawDepth = Math.pow(1.0 - norm, 1.35) * 28.0 + bottomJagged
                val depth = rawDepth.toInt().coerceAtLeast(1)

                for (d in 0..depth) {
                    val pos = BlockPos(wx, topY - d, wz)
                    val blk = when {
                        d == 0 -> grass
                        d in 1..3 -> soil
                        (wx * 3 + d * 5 + wz * 7) % 5 == 0 -> slate
                        else -> stone
                    }
                    level.setBlock(pos, blk, 2)
                }
                centerTops.add(BlockPos(wx, topY, wz))

                val plantRoll = random.nextFloat()
                if (plantRoll.compareTo(0.14f) == -1) {
                    level.setBlock(BlockPos(wx, topY + 1, wz), plantGrass, 2)
                } else if (plantRoll.compareTo(0.17f) == -1) {
                    level.setBlock(BlockPos(wx, topY + 1, wz), plantFlower, 2)
                }
            }
        }

        // Деревья строго по краям центрального острова (dist 68..96) + водопады с обрыва
        if (centerTops.isNotEmpty()) {
            val edgeSpots = centerTops.filter {
                val d = sqrt((it.x * it.x + it.z * it.z).toDouble())
                d.compareTo(68.0) == 1 && d.compareTo(96.0) == -1 && (it.x and 15) in 3..12 && (it.z and 15) in 3..12
            }.shuffled()
            var treesPlaced = 0
            for (spot in edgeSpots) {
                if (treesPlaced >= 2) break
                val baseAir = spot.above()
                if (level.isEmptyBlock(baseAir) && InsomniaFeature.growMidnightTree(level, baseAir, random, natural = false)) {
                    treesPlaced++
                }
            }
            if (random.nextFloat().compareTo(0.42f) == -1) {
                for (spot in centerTops.shuffled()) {
                    val lx = spot.x and 15
                    val lz = spot.z and 15
                    if (lx !in 2..13 || lz !in 2..13) continue
                    for (dir in listOf(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)) {
                        val edgeAir = spot.relative(dir)
                        val back = spot.relative(dir.opposite)
                        if (level.isEmptyBlock(edgeAir) && level.isEmptyBlock(edgeAir.below(6)) && level.getBlockState(back).isSolidRender(level, back)) {
                            level.setBlock(spot, Blocks.WATER.defaultBlockState(), 2)
                            level.scheduleTick(spot, Fluids.WATER, 0)
                            break
                        }
                    }
                }
            }
            return true
        }

        // 2. ДАЛЬНИЕ МЕЛКИЕ ПАРЯЩИЕ ОСТРОВКИ (дальше 125 блоков от центра, без деревьев, с Онейритовой рудой)
        val distFromCenter = sqrt((chunkStartX * chunkStartX + chunkStartZ * chunkStartZ).toDouble())
        if (distFromCenter.compareTo(125.0) == 1 && random.nextInt(7) == 0) {
            val ix = chunkStartX + 8
            val iz = chunkStartZ + 8
            val iy = 78 + random.nextInt(36)
            val rad = 4 + random.nextInt(4)
            val cone = 5 + random.nextInt(5)
            for (ox in -rad..rad) {
                for (oz in -rad..rad) {
                    val d = sqrt((ox * ox + oz * oz).toDouble())
                    if (d.compareTo(rad.toDouble()) == 1) continue
                    val n = (d / rad).coerceIn(0.0, 1.0)
                    val bot = -((1.0 - n * n) * cone).toInt().coerceAtLeast(1)
                    val topIsGrass = random.nextFloat().compareTo(0.45f) == -1
                    for (dy in bot..0) {
                        val p = BlockPos(ix + ox, iy + dy, iz + oz)
                        val blk = when {
                            dy == 0 -> if (topIsGrass) grass else soil
                            dy == -1 -> soil
                            random.nextFloat().compareTo(0.045f) == -1 -> ore
                            (ox + dy + oz) % 3 == 0 -> slate
                            else -> stone
                        }
                        level.setBlock(p, blk, 2)
                    }
                    if (topIsGrass && random.nextFloat().compareTo(0.08f) == -1) {
                        level.setBlock(BlockPos(ix + ox, iy + 1, iz + oz), plantGrass, 2)
                    }
                    val underPos = BlockPos(ix + ox, iy + bot - 1, iz + oz)
                    if (level.isEmptyBlock(underPos) && random.nextFloat().compareTo(0.04f) == -1) {
                        level.setBlock(underPos, ModBlocks.ASTRAL_RIME_CLUSTER.get().defaultBlockState(), 2)
                    }
                }
            }
        }
        return true
    }
}
