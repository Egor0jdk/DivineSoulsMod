package ru.rlyqaz.divinesouls.worldgen

import com.mojang.serialization.Codec
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.StairBlock
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration
import net.minecraft.world.level.material.Fluids
import ru.rlyqaz.divinesouls.block.ModBlocks
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class FinalAlleyFeature(codec: Codec<NoneFeatureConfiguration>) : Feature<NoneFeatureConfiguration>(codec) {
    companion object {
        val CRYSTAL_PYLON_OFFSETS = listOf(
            BlockPos(0, 14, -23),
            BlockPos(-20, 14, 12),
            BlockPos(20, 14, 12)
        )
    }

    override fun place(context: FeaturePlaceContext<NoneFeatureConfiguration>): Boolean {
        val level: WorldGenLevel = context.level()
        val random = context.random()
        val origin = context.origin()
        val chunkStartX = origin.x and -16
        val chunkStartZ = origin.z and -16

        val stone = ModBlocks.MIDNIGHT_STONE.get().defaultBlockState()
        val slate = ModBlocks.MIDNIGHT_SLATE.get().defaultBlockState()
        val polSlate = ModBlocks.POLISHED_MIDNIGHT_SLATE.get().defaultBlockState()
        val bricks = ModBlocks.MIDNIGHT_BRICKS.get().defaultBlockState()
        val chiseled = ModBlocks.CHISELED_MIDNIGHT_BRICKS.get().defaultBlockState()
        val pillar = ModBlocks.MIDNIGHT_PILLAR.get().defaultBlockState()
        val wallBase = ModBlocks.MIDNIGHT_BRICK_WALL.get().defaultBlockState()
        val wallNS = wallBase
            .setValue(net.minecraft.world.level.block.WallBlock.NORTH_WALL, net.minecraft.world.level.block.state.properties.WallSide.LOW)
            .setValue(net.minecraft.world.level.block.WallBlock.SOUTH_WALL, net.minecraft.world.level.block.state.properties.WallSide.LOW)
        val wallEW = wallBase
            .setValue(net.minecraft.world.level.block.WallBlock.EAST_WALL, net.minecraft.world.level.block.state.properties.WallSide.LOW)
            .setValue(net.minecraft.world.level.block.WallBlock.WEST_WALL, net.minecraft.world.level.block.state.properties.WallSide.LOW)
        val stairs = ModBlocks.MIDNIGHT_BRICK_STAIRS.get().defaultBlockState()
        val reinforced = ModBlocks.REINFORCED_DREAMSLATE.get().defaultBlockState()
        val soulAsh = ModBlocks.SOUL_ASH.get().defaultBlockState()
        val soil = ModBlocks.GREAT_SOIL.get().defaultBlockState()
        val grass = ModBlocks.GREAT_GRASS_BLOCK.get().defaultBlockState()
        val ore = ModBlocks.ONEIRITE_ORE.get().defaultBlockState()
        val plantGrass = ModBlocks.MIDNIGHT_GRASS.get().defaultBlockState()
        val plantFlower = ModBlocks.MIDNIGHT_FLOWER.get().defaultBlockState()
        val thornBush = ModBlocks.MIDNIGHT_THORN.get().defaultBlockState()
        val air = Blocks.AIR.defaultBlockState()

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
                val flatZone = (wx in -7..7 && wz in -94..108) || (dist.compareTo(32.0) != 1)
                val hill = if (!flatZone && norm.compareTo(0.42) == 1) (sin(wx * 0.07) * cos(wz * 0.07) * 2.0).toInt() else 0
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

                if (!flatZone) {
                    val plantRoll = random.nextFloat()
                    if (plantRoll.compareTo(0.14f) == -1) level.setBlock(BlockPos(wx, topY + 1, wz), plantGrass, 2)
                    else if (plantRoll.compareTo(0.17f) == -1) level.setBlock(BlockPos(wx, topY + 1, wz), plantFlower, 2)
                }
            }
        }

        for (dx in 0..15) {
            for (dz in 0..15) {
                val wx = chunkStartX + dx
                val wz = chunkStartZ + dz
                val dSq = wx * wx + wz * wz

                if (dSq.compareTo(784) != 1) {
                    val isOuterRim = dSq.compareTo(700) != -1
                    val isMidRing = dSq in 361..400
                    val isInnerRing = dSq in 64..81
                    val isCross = (wx == 0 || wz == 0) && dSq.compareTo(64) == 1
                    val floorState = when {
                        isOuterRim || isMidRing || isInnerRing || isCross -> chiseled
                        (abs(wx) == abs(wz) && dSq in 100..650) -> chiseled
                        else -> polSlate
                    }
                    level.setBlock(BlockPos(wx, 96, wz), floorState, 2)
                    for (dy in 1..20) level.setBlock(BlockPos(wx, 96 + dy, wz), air, 2)

                    if (isOuterRim && (abs(wx) == 19 && abs(wz) == 19)) {
                        level.setBlock(BlockPos(wx, 97, wz), chiseled, 2)
                        level.setBlock(BlockPos(wx, 98, wz), pillar, 2)
                        level.setBlock(BlockPos(wx, 99, wz), Blocks.SEA_LANTERN.defaultBlockState(), 2)
                    }

                    if (wx in -1..1 && wz in -1..1) {
                        level.setBlock(BlockPos(wx, 97, wz), reinforced, 2)
                    }
                    if (wx == 0 && wz == 0) {
                        level.setBlock(BlockPos(0, 98, 0), ModBlocks.CREATION_ALTAR.get().defaultBlockState(), 2)
                    }

                    for (pylon in CRYSTAL_PYLON_OFFSETS) {
                        val pdx = abs(wx - pylon.x)
                        val pdz = abs(wz - pylon.z)
                        if (pdx <= 1 && pdz <= 1) {
                            val isCore = pdx == 0 && pdz == 0
                            level.setBlock(BlockPos(wx, 97, wz), chiseled, 2)
                            if (isCore || pdx + pdz == 1) {
                                level.setBlock(BlockPos(wx, 98, wz), if (isCore) pillar else bricks, 2)
                            }
                            if (isCore) {
                                for (py in 99..108) {
                                    level.setBlock(BlockPos(wx, py, wz), if (py % 4 == 0) chiseled else pillar, 2)
                                }
                            }
                            level.setBlock(BlockPos(wx, 109, wz), if (isCore) reinforced else chiseled, 2)
                        }
                    }
                }

                if (wx in -3..3 && wz in -87..-28) {
                    val ax = abs(wx)
                    for (dy in 1..6) level.setBlock(BlockPos(wx, 96 + dy, wz), air, 2)
                    when {
                        ax <= 1 -> level.setBlock(BlockPos(wx, 96, wz), if (wx == 0 && wz % 4 == 0) chiseled else polSlate, 2)
                        ax == 2 -> level.setBlock(BlockPos(wx, 96, wz), chiseled, 2)
                        ax == 3 -> {
                            level.setBlock(BlockPos(wx, 96, wz), grass, 2)
                            if (abs(wz) % 10 == 0) {
                                level.setBlock(BlockPos(wx, 97, wz), pillar, 2)
                                level.setBlock(BlockPos(wx, 98, wz), chiseled, 2)
                                level.setBlock(BlockPos(wx, 99, wz), Blocks.SOUL_LANTERN.defaultBlockState(), 2)
                            } else if (abs(wz) % 5 == 0 && level.isEmptyBlock(BlockPos(wx, 98, wz))) {
                                net.minecraft.world.level.block.DoublePlantBlock.placeAt(level, thornBush, BlockPos(wx, 97, wz), 2)
                            }
                        }
                    }
                }

                if (wx in -3..3 && wz in 28..98) {
                    val ax = abs(wx)
                    for (dy in 1..6) level.setBlock(BlockPos(wx, 96 + dy, wz), air, 2)
                    when {
                        ax <= 1 -> level.setBlock(BlockPos(wx, 96, wz), if (wx == 0 && wz % 4 == 0) chiseled else polSlate, 2)
                        ax == 2 -> level.setBlock(BlockPos(wx, 96, wz), chiseled, 2)
                        ax == 3 -> {
                            level.setBlock(BlockPos(wx, 96, wz), grass, 2)
                            if (wz % 10 == 0) {
                                level.setBlock(BlockPos(wx, 97, wz), pillar, 2)
                                level.setBlock(BlockPos(wx, 98, wz), chiseled, 2)
                                level.setBlock(BlockPos(wx, 99, wz), Blocks.SOUL_LANTERN.defaultBlockState(), 2)
                            } else if (wz % 5 == 0 && level.isEmptyBlock(BlockPos(wx, 98, wz))) {
                                net.minecraft.world.level.block.DoublePlantBlock.placeAt(level, thornBush, BlockPos(wx, 97, wz), 2)
                            }
                        }
                    }
                }

                if (wx in -6..6 && wz in 99..104) {
                    val isRim = abs(wx) == 6 || (wz == 99 && abs(wx) >= 3)
                    level.setBlock(BlockPos(wx, 96, wz), if (isRim) chiseled else polSlate, 2)
                    for (dy in 1..8) level.setBlock(BlockPos(wx, 96 + dy, wz), air, 2)
                    if (abs(wx) == 4 && wz == 102) {
                        for (py in 1..6) level.setBlock(BlockPos(wx, 96 + py, wz), if (py == 1 || py == 6) chiseled else pillar, 2)
                        level.setBlock(BlockPos(wx, 103, wz), Blocks.SEA_LANTERN.defaultBlockState(), 2)
                    }
                }
            }
        }

        // 3. АРОЧНЫЙ МОСТ НАД ПУСТОТОЙ (z = 105..122) И ВОСЬМИУГОЛЬНЫЙ ЗАЛ ИСПЫТАНИЙ (центр 0, 96, 142)
        for (dx in 0..15) {
            for (dz in 0..15) {
                val wx = chunkStartX + dx
                val wz = chunkStartZ + dz

                if (wx in -3..3 && wz in 105..122) {
                    val ax = abs(wx)
                    val archLift = when (wz) {
                        in 108..119 -> 1
                        else -> 0
                    }
                    val deckY = 96 + archLift
                    val underDepth = if (wz in 112..115) 4 - ax else if (wz in 109..118) 2 else 1
                    for (d in 1..underDepth) {
                        level.setBlock(BlockPos(wx, deckY - d, wz), if (d == underDepth) chiseled else bricks, 2)
                    }
                    level.setBlock(BlockPos(wx, deckY, wz), if (ax == 3) chiseled else polSlate, 2)
                    for (dy in 1..6) level.setBlock(BlockPos(wx, deckY + dy, wz), air, 2)
                    if (wz == 107 && ax <= 2) {
                        level.setBlock(BlockPos(wx, 97, wz), stairs.setValue(StairBlock.FACING, Direction.SOUTH), 2)
                    }
                    if (wz == 120 && ax <= 2) {
                        level.setBlock(BlockPos(wx, 97, wz), stairs.setValue(StairBlock.FACING, Direction.NORTH), 2)
                    }
                    if (ax == 3) {
                        if (wz % 5 == 0) {
                            level.setBlock(BlockPos(wx, deckY + 1, wz), pillar, 3)
                            level.setBlock(BlockPos(wx, deckY + 2, wz), pillar, 3)
                            level.setBlock(BlockPos(wx, deckY + 3, wz), Blocks.SOUL_LANTERN.defaultBlockState(), 3)
                        } else {
                            level.setBlock(BlockPos(wx, deckY + 1, wz), wallNS, 2)
                        }
                    }
                }

                val rz = wz - 142
                val ax = abs(wx)
                val az = abs(rz)
                val manhattan = ax + az
                if (ax <= 19 && az <= 19 && manhattan <= 27) {
                    val isOuterWall = (ax == 19 || az == 19 || manhattan == 27)
                    val isDoorway = (rz == -19 && ax <= 2)
                    val isCenterPedestal = (ax <= 1 && az <= 1)

                    level.setBlock(BlockPos(wx, 94, wz), bricks, 2)
                    level.setBlock(BlockPos(wx, 95, wz), if (ax <= 18 && az <= 18 && manhattan <= 26) reinforced else bricks, 2)

                    val isRing = (ax in 11..12 && az <= 12) || (az in 11..12 && ax <= 12)
                    val floorBlk = when {
                        isOuterWall || isCenterPedestal || isRing || wx == 0 || rz == 0 -> chiseled
                        else -> polSlate
                    }
                    level.setBlock(BlockPos(wx, 96, wz), floorBlk, 2)

                    for (dy in 1..11) {
                        val pos = BlockPos(wx, 96 + dy, wz)
                        when {
                            isDoorway && dy in 1..4 -> level.setBlock(pos, air, 2)
                            isOuterWall -> {
                                val isPillarRib = (ax % 5 == 0 || az % 5 == 0)
                                val isWindow = !isPillarRib && !isDoorway && dy in 3..7
                                when {
                                    dy == 1 || dy == 9 -> level.setBlock(pos, chiseled, 2)
                                    dy in 10..11 -> level.setBlock(pos, if (isPillarRib) pillar else air, 2)
                                    isPillarRib -> level.setBlock(pos, pillar, 2)
                                    isWindow -> level.setBlock(pos, if (ax == 19) wallNS else if (az == 19) wallEW else wallBase, 2)
                                    else -> level.setBlock(pos, bricks, 2)
                                }
                            }
                            dy == 10 && (ax == 0 || az == 0 || ax == az) && manhattan >= 12 -> level.setBlock(pos, chiseled, 2)
                            dy == 11 && (ax == 0 || az == 0) && manhattan in 8..18 -> level.setBlock(pos, pillar, 2)
                            else -> level.setBlock(pos, air, 2)
                        }
                    }

                    if (ax == 10 && az == 10) {
                        for (py in 1..9) level.setBlock(BlockPos(wx, 96 + py, wz), if (py == 1 || py == 9) chiseled else pillar, 2)
                        level.setBlock(BlockPos(wx, 106, wz), Blocks.SEA_LANTERN.defaultBlockState(), 2)
                    }
                    if ((ax == 14 && az == 6) || (ax == 6 && az == 14)) {
                        level.setBlock(BlockPos(wx, 97, wz), soulAsh, 2)
                        level.setBlock(BlockPos(wx, 98, wz), Blocks.SOUL_FIRE.defaultBlockState(), 2)
                    }
                    if (wx == 0 && wz == 142) {
                        level.setBlock(BlockPos(0, 97, 142), ModBlocks.ALLEY_TRIAL_ANCHOR.get().defaultBlockState(), 2)
                    }
                }
            }
        }

        if (centerTops.isNotEmpty()) {
            val edgeSpots = centerTops.filter {
                val d = sqrt((it.x * it.x + it.z * it.z).toDouble())
                val notRoad = !(it.x in -13..13)
                notRoad && d.compareTo(68.0) == 1 && d.compareTo(95.0) == -1 && (it.x and 15) in 3..12 && (it.z and 15) in 3..12
            }.shuffled()

            var giantPlaced = false
            if (random.nextFloat().compareTo(0.18f) == -1) {
                for (spot in edgeSpots) {
                    val d = sqrt((spot.x * spot.x + spot.z * spot.z).toDouble())
                    val lx = spot.x and 15
                    val lz = spot.z and 15
                    if (d.compareTo(74.0) != 1 || d.compareTo(91.0) != -1 || lx !in 4..10 || lz !in 4..10) continue
                    val baseAir = spot.above()
                    if (level.isEmptyBlock(baseAir) && level.isEmptyBlock(baseAir.east()) &&
                        level.isEmptyBlock(baseAir.south()) && level.isEmptyBlock(baseAir.east().south()) &&
                        InsomniaFeature.growGiantMidnightTree(level, baseAir, random, natural = false)
                    ) {
                        giantPlaced = true
                        break
                    }
                }
            }

            var treesPlaced = if (giantPlaced) 1 else 0
            for (spot in edgeSpots) {
                if (treesPlaced >= 2) break
                val baseAir = spot.above()
                if (level.isEmptyBlock(baseAir) && InsomniaFeature.growMidnightTree(level, baseAir, random, natural = false)) {
                    treesPlaced++
                }
            }
            if (random.nextFloat().compareTo(0.42f) == -1) {
                for (spot in centerTops.shuffled()) {
                    if (abs(spot.x) <= 14) continue
                    val distFromCenter = sqrt((spot.x * spot.x + spot.z * spot.z).toDouble())
                    if (distFromCenter.compareTo(88.0) != 1) continue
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

        // 4. ДАЛЬНИЕ МЕЛКИЕ ПАРЯЩИЕ ОСТРОВКИ (дальше 175 блоков от центра)
        val distFromCenter = sqrt((chunkStartX * chunkStartX + chunkStartZ * chunkStartZ).toDouble())
        if (distFromCenter.compareTo(175.0) == 1 && random.nextInt(7) == 0) {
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
