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
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** FinalAlleyFeature — Генератор центрального острова, Зала испытаний, Эфирных облаков и островов Аллеи */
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
                if (dist > edgeR) continue

                val norm = (dist / edgeR).coerceIn(0.0, 1.0)
                val flatZone = (wx in -7..7 && wz in -94..108) || (dist <= 32.0)
                val hill = if (!flatZone && norm > 0.42) (sin(wx * 0.07) * cos(wz * 0.07) * 2.0).toInt() else 0
                val topY = 96 + hill
                val bottomJagged = (sin(wx * 0.14) * cos(wz * 0.14) * 2.5 + cos((wx + wz) * 0.09) * 1.8).toInt()
                val rawDepth = (1.0 - norm).pow(1.35) * 28.0 + bottomJagged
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
                    if (plantRoll < 0.14f) level.setBlock(BlockPos(wx, topY + 1, wz), plantGrass, 2)
                    else if (plantRoll < 0.17f) level.setBlock(BlockPos(wx, topY + 1, wz), plantFlower, 2)
                }
            }
        }

        for (dx in 0..15) {
            for (dz in 0..15) {
                val wx = chunkStartX + dx
                val wz = chunkStartZ + dz
                val dSq = wx * wx + wz * wz

                if (dSq <= 784) {
                    val isOuterRim = dSq >= 700
                    val isMidRing = dSq in 361..400
                    val isInnerRing = dSq in 64..81
                    val isCross = (wx == 0 || wz == 0) && dSq > 64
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
                val distSqHall = wx * wx + rz * rz

                // 3.1. Скально-ступенчатый конус-фундамент под Залом Испытаний (Y = 74..95)
                if (ax <= 19 && az <= 19 && manhattan <= 27) {
                    val normHall = (sqrt(distSqHall.toDouble()) / 20.5).coerceIn(0.0, 1.0)
                    val crag = (sin(wx * 0.35 + rz * 0.25) * 2.5 + cos(wx * 0.22 - rz * 0.38) * 2.0).toInt()
                    val underDepth = ((1.0 - normHall * normHall) * 20.0 + crag * (1.0 - normHall * 0.7)).toInt().coerceAtLeast(2)
                    for (d in 1..underDepth) {
                        val uPos = BlockPos(wx, 96 - d, wz)
                        val uBlk = when {
                            d == 1 && ax <= 18 && az <= 18 && manhattan <= 26 -> reinforced
                            d <= 3 -> bricks
                            (wx * 3 + d * 5 + rz * 7) % 4 == 0 -> slate
                            else -> stone
                        }
                        level.setBlock(uPos, uBlk, 2)
                    }
                }

                // 3.2. Основной восьмиугольный корпус Зала Испытаний (Y = 96..108)
                if (ax <= 19 && az <= 19 && manhattan <= 27) {
                    val isOuterWall = (ax == 19 || az == 19 || manhattan == 27)
                    val isDoorway = (rz == -19 && ax <= 2)
                    val isCenterPedestal = (ax <= 2 && az <= 2)
                    val isRing = (ax in 11..12 && az <= 12) || (az in 11..12 && ax <= 12)
                    val floorBlk = when {
                        isOuterWall || isCenterPedestal || isRing || wx == 0 || rz == 0 -> chiseled
                        else -> polSlate
                    }
                    level.setBlock(BlockPos(wx, 96, wz), floorBlk, 2)

                    for (dy in 1..12) {
                        val pos = BlockPos(wx, 96 + dy, wz)
                        when {
                            isDoorway && dy in 1..4 -> level.setBlock(pos, air, 2)
                            isOuterWall -> {
                                val isPillarRib = (ax % 5 == 0 || az % 5 == 0)
                                val isWindow = !isPillarRib && !isDoorway && dy in 3..7
                                when {
                                    dy == 1 || dy == 9 || dy == 12 -> level.setBlock(pos, chiseled, 2)
                                    isPillarRib -> level.setBlock(pos, pillar, 2)
                                    isWindow -> level.setBlock(pos, if (ax == 19) wallNS else if (az == 19) wallEW else wallBase, 2)
                                    else -> level.setBlock(pos, bricks, 2)
                                }
                            }
                            else -> level.setBlock(pos, air, 2)
                        }
                    }

                    // Внутренние колонны с морскими фонарями
                    if (ax == 10 && az == 10) {
                        for (py in 1..9) level.setBlock(BlockPos(wx, 96 + py, wz), if (py == 1 || py == 9) chiseled else pillar, 2)
                        level.setBlock(BlockPos(wx, 106, wz), Blocks.SEA_LANTERN.defaultBlockState(), 2)
                    }
                    // Чаши с синим пламенем душ по краям
                    if ((ax == 14 && az == 6) || (ax == 6 && az == 14)) {
                        level.setBlock(BlockPos(wx, 97, wz), soulAsh, 2)
                        level.setBlock(BlockPos(wx, 98, wz), Blocks.SOUL_FIRE.defaultBlockState(), 2)
                    }

                    // 3.25. Крестообразные тактические мостки на высоте Y = 102 (+6 над полом) с подъёмами у стен
                    val onBridgeX = (az <= 1 && ax in 4..16)
                    val onBridgeZ = (ax <= 1 && az in 4..16)
                    if (onBridgeX || onBridgeZ) {
                        val isCenterLine = (onBridgeX && rz == 0) || (onBridgeZ && wx == 0)
                        level.setBlock(BlockPos(wx, 102, wz), if (isCenterLine) chiseled else polSlate, 2)
                        val isEdgeRail = (onBridgeX && az == 1 && ax in 5..13 && ax % 2 == 0) ||
                            (onBridgeZ && ax == 1 && az in 5..13 && az % 2 == 0)
                        if (isEdgeRail) {
                            level.setBlock(BlockPos(wx, 103, wz), if (onBridgeX) wallNS else wallEW, 2)
                        }
                    }
                    // Подъёмы на мостки у торцов (дистанция 14..17 от центра)
                    if ((az <= 1 && ax in 14..17) || (ax <= 1 && az in 14..17)) {
                        val dEdge = maxOf(ax, az)
                        val rampTop = 97 + (dEdge - 14)
                        for (ry in 97..rampTop) {
                            level.setBlock(BlockPos(wx, ry, wz), if (ry == rampTop) chiseled else polSlate, 2)
                        }
                    }
                }
            }
        }

        // 3.3. Внешние контрфорсы, парадный портик, купол-окулус и держалка для спавнера (центр 0, 96, 142)
        for (dx in 0..15) {
            for (dz in 0..15) {
                val wx = chunkStartX + dx
                val wz = chunkStartZ + dz
                val rz = wz - 142
                val ax = abs(wx)
                val az = abs(rz)
                val manhattan = ax + az

                // Внешние угловые контрфорсы и башенки (выступают на 1 блок наружу)
                val isButtress = (ax == 20 && az in listOf(0, 8)) || (az == 20 && ax in listOf(0, 8)) ||
                    (ax == 14 && az == 14)
                if (isButtress && !(rz == -20 && ax == 0)) {
                    for (py in 0..13) {
                        val bPos = BlockPos(wx, 96 + py, wz)
                        val st = when (py) {
                            0, 1, 9, 12 -> chiseled
                            13 -> Blocks.SEA_LANTERN.defaultBlockState()
                            else -> pillar
                        }
                        level.setBlock(bPos, st, 2)
                    }
                }

                // Парадный входной портик со стороны моста (rz = -20..-19, ax = 3)
                if (rz in -20..-19 && ax == 3) {
                    for (py in 0..7) {
                        val pPos = BlockPos(wx, 96 + py, wz)
                        level.setBlock(pPos, if (py in listOf(0, 1, 6)) chiseled else if (py == 7) Blocks.SOUL_LANTERN.defaultBlockState() else pillar, 2)
                    }
                }
                if (rz == -20 && ax in -2..2) {
                    level.setBlock(BlockPos(wx, 101, wz), chiseled, 2)
                    if (ax == 0) {
                        level.setBlock(BlockPos(wx, 102, wz), chiseled, 2)
                        level.setBlock(BlockPos(wx, 103, wz), Blocks.SEA_LANTERN.defaultBlockState(), 2)
                    }
                }

                // Ажурный сводчатый купол с небесным окулусом (Y = 109..115)
                if (ax <= 19 && az <= 19 && manhattan <= 27) {
                    val rad = sqrt((wx * wx + rz * rz).toDouble())
                    val isRib = (wx == 0 || rz == 0 || ax == az)
                    if (rad in 5.0..19.5) {
                        val domeLift = ((1.0 - (rad - 5.0) / 14.5) * 6.0).toInt().coerceIn(0, 6)
                        val domeY = 109 + domeLift
                        val isOculusRing = rad in 5.0..<6.3
                        if (isOculusRing) {
                            level.setBlock(BlockPos(wx, domeY, wz), chiseled, 2)
                            if (isRib) level.setBlock(BlockPos(wx, domeY + 1, wz), Blocks.SEA_LANTERN.defaultBlockState(), 2)
                        } else if (isRib) {
                            level.setBlock(BlockPos(wx, domeY, wz), chiseled, 2)
                            level.setBlock(BlockPos(wx, domeY + 1, wz), wallBase, 2)
                        }
                    }
                }

                // Резная держалка-клетка для центрального спавнера (ALLEY_TRIAL_ANCHOR на 0, 98, 142)
                if (ax <= 2 && az <= 2) {
                    if (ax == 2 && az == 2) {
                        level.setBlock(BlockPos(wx, 97, wz), chiseled, 2)
                        level.setBlock(BlockPos(wx, 98, wz), pillar, 2)
                        level.setBlock(BlockPos(wx, 99, wz), pillar, 2)
                        level.setBlock(BlockPos(wx, 100, wz), chiseled, 2)
                        level.setBlock(BlockPos(wx, 101, wz), wallBase, 2)
                    } else if (ax <= 1 && az <= 1) {
                        val isCenter = ax == 0 && az == 0
                        level.setBlock(BlockPos(wx, 97, wz), if (isCenter) reinforced else chiseled, 2)
                        level.setBlock(BlockPos(wx, 100, wz), if (isCenter) chiseled else wallBase, 2)
                        if (isCenter) {
                            level.setBlock(BlockPos(0, 98, 142), ModBlocks.ALLEY_TRIAL_ANCHOR.get().defaultBlockState(), 2)
                            level.setBlock(BlockPos(0, 101, 142), chiseled, 2)
                            level.setBlock(BlockPos(0, 102, 142), Blocks.SEA_LANTERN.defaultBlockState(), 2)
                        }
                    }
                    for (wy in listOf(100, 101)) {
                        val wPos = BlockPos(wx, wy, wz)
                        val cur = level.getBlockState(wPos)
                        if (cur.`is`(ModBlocks.MIDNIGHT_BRICK_WALL.get())) {
                            var upd = cur
                            for (dir in Direction.Plane.HORIZONTAL) {
                                val np = wPos.relative(dir)
                                upd = upd.updateShape(dir, level.getBlockState(np), level, wPos, np)
                            }
                            level.setBlock(wPos, upd, 2)
                        }
                    }
                }
            }
        }

        // 3.35. Перерасчёт соединений всех оград (MIDNIGHT_BRICK_WALL) в окнах и на куполе Зала Испытаний
        for (dx in 0..15) {
            for (dz in 0..15) {
                val wx = chunkStartX + dx
                val wz = chunkStartZ + dz
                if (wx !in -21..21 || wz !in 120..164) continue
                for (wy in 97..117) {
                    val wPos = BlockPos(wx, wy, wz)
                    val cur = level.getBlockState(wPos)
                    if (cur.`is`(ModBlocks.MIDNIGHT_BRICK_WALL.get())) {
                        var upd = cur
                        for (dir in Direction.Plane.HORIZONTAL) {
                            val np = wPos.relative(dir)
                            val nState = level.getBlockState(np)
                            upd = upd.updateShape(dir, nState, level, wPos, np)
                            if (nState.`is`(ModBlocks.MIDNIGHT_BRICK_WALL.get())) {
                                val nUpd = nState.updateShape(dir.opposite, upd, level, np, wPos)
                                if (nUpd != nState) {
                                    level.setBlock(np, nUpd, 2)
                                }
                            }
                        }
                        if (upd != cur) {
                            level.setBlock(wPos, upd, 2)
                        }
                    }
                }
            }
        }

        if (centerTops.isNotEmpty()) {
            val edgeSpots = centerTops.filter {
                val d = sqrt((it.x * it.x + it.z * it.z).toDouble())
                val notRoad = it.x !in -13..13
                notRoad && d > 68.0 && d < 95.0 && (it.x and 15) in 3..12 && (it.z and 15) in 3..12
            }.shuffled()

            var giantPlaced = false
            if (random.nextFloat() < 0.18f) {
                for (spot in edgeSpots) {
                    val d = sqrt((spot.x * spot.x + spot.z * spot.z).toDouble())
                    val lx = spot.x and 15
                    val lz = spot.z and 15
                    if (d <= 74.0 || d >= 91.0 || lx !in 4..10 || lz !in 4..10) continue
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
            if (random.nextFloat() < 0.42f) {
                for (spot in centerTops.shuffled()) {
                    if (abs(spot.x) <= 14) continue
                    val distFromCenter = sqrt((spot.x * spot.x + spot.z * spot.z).toDouble())
                    if (distFromCenter <= 88.0) continue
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
            // 3.4. Парящие Эфирные облака над центральным островом Финальной Аллеи (Y = 128..146)
            val distFromOrigin = sqrt((chunkStartX * chunkStartX + chunkStartZ * chunkStartZ).toDouble())
            if (distFromOrigin in 30.0..115.0 && random.nextInt(3) == 0) {
                val cloudState = ModBlocks.AETHER_CLOUD.get().defaultBlockState()
                val cx = chunkStartX + 4 + random.nextInt(8)
                val cz = chunkStartZ + 4 + random.nextInt(8)
                val cy = 128 + random.nextInt(18)
                val rx = 4.5 + random.nextDouble() * 3.5
                val rz = 4.5 + random.nextDouble() * 3.5
                val angOffset = random.nextDouble() * Math.PI * 2.0
                val ceilRx = kotlin.math.ceil(rx).toInt()
                val ceilRz = kotlin.math.ceil(rz).toInt()

                for (ox in -ceilRx..ceilRx) {
                    for (oz in -ceilRz..ceilRz) {
                        val wx = cx + ox
                        val wz = cz + oz
                        if (sqrt((wx * wx + wz * wz).toDouble()) < 28.0) continue
                        val normX = ox / rx
                        val normZ = oz / rz
                        val ang = atan2(oz.toDouble(), ox.toDouble())
                        val wobble = 0.16 * sin(ang * 3.0 + angOffset) + 0.12 * cos(ang * 2.0 - angOffset)
                        val rNorm = sqrt(normX * normX + normZ * normZ)
                        if (rNorm <= 1.0 + wobble) {
                            val basePos = BlockPos(wx, cy, wz)
                            if (level.isEmptyBlock(basePos)) {
                                level.setBlock(basePos, cloudState, 2)
                            }
                            if (rNorm <= 0.62 + wobble * 0.5 && level.isEmptyBlock(basePos.above())) {
                                level.setBlock(basePos.above(), cloudState, 2)
                            }
                        }
                    }
                }
            }
            return true
        }

        // 4. ДАЛЬНИЕ ОСТРОВА ТРЁХ ТИПОВ: 1) Каменные астероиды (без почвы), 2) Большие травяные острова, 3) Острова-оазисы с озером
        val distFromCenter = sqrt((chunkStartX * chunkStartX + chunkStartZ * chunkStartZ).toDouble())
        if (distFromCenter > 175.0 && random.nextInt(6) == 0) {
            val ix = chunkStartX + 8
            val iz = chunkStartZ + 8
            val iy = 78 + random.nextInt(34)
            val rollType = random.nextFloat()
            val islandType = when {
                rollType < 0.50f -> 0 // Каменный астероид (без почвы и травы)
                rollType < 0.82f -> 1 // Большой травяной остров с деревьями
                else -> 2                            // Большой остров-оазис с озером и терновником
            }
            val rad = when (islandType) {
                0 -> 4 + random.nextInt(3)
                1 -> 8 + random.nextInt(4)
                else -> 12 + random.nextInt(5)
            }
            val cone = when (islandType) {
                0 -> 5 + random.nextInt(5)
                1 -> 9 + random.nextInt(5)
                else -> 12 + random.nextInt(5)
            }
            val lakeRad = if (islandType == 2) (5 + random.nextInt(3)) else 0
            val waterState = Blocks.WATER.defaultBlockState()
            val islandTops = mutableListOf<BlockPos>()

            for (ox in -rad..rad) {
                for (oz in -rad..rad) {
                    val d = sqrt((ox * ox + oz * oz).toDouble())
                    val ang = atan2(oz.toDouble(), ox.toDouble())
                    val localR = rad + sin(ang * 3.0 + ix) * 1.1 + cos(ang * 4.0 - iz) * 0.9
                    if (d > localR) continue
                    val n = (d / localR).coerceIn(0.0, 1.0)
                    val crag = (sin((ix + ox) * 0.35) * cos((iz + oz) * 0.35) * 2.2).toInt()
                    val bot = -((1.0 - n * n) * cone + crag * (1.0 - n * 0.6)).toInt().coerceAtLeast(1)

                    val astTop = if (islandType == 0 && n < 0.75) {
                        (1.0 + sin((ix + ox) * 0.65) * cos((iz + oz) * 0.65) * 1.4).toInt().coerceIn(0, 2)
                    } else 0
                    for (dy in bot..astTop) {
                        val pos = BlockPos(ix + ox, iy + dy, iz + oz)
                        val blk = when {
                            islandType == 0 -> when {
                                dy == astTop && random.nextFloat() < 0.28f -> soil
                                random.nextFloat() < 0.055f -> ore
                                (ox + dy + oz) % 3 == 0 -> slate
                                else -> stone
                            }
                            dy == 0 -> grass
                            dy in -2..-1 -> soil
                            random.nextFloat() < 0.04f -> ore
                            (ox + dy + oz) % 3 == 0 -> slate
                            else -> stone
                        }
                        level.setBlock(pos, blk, 2)
                    }

                    val topPos = BlockPos(ix + ox, iy, iz + oz)
                    val localLakeR = if (islandType == 2) {
                        (lakeRad + sin(ang * 3.0 + ix * 0.4) * 1.45 + cos(ang * 5.0 - iz * 0.4) * 1.15).coerceAtLeast(2.5)
                    } else 0.0
                    if (islandType == 2 && d <= localLakeR && d < localR - 2.2) {
                        level.setBlock(topPos, waterState, 2)
                        level.scheduleTick(topPos, Fluids.WATER, 0)
                        if (d <= (localLakeR - 1.5).coerceAtLeast(0.8) && bot <= -3) {
                            level.setBlock(topPos.below(), waterState, 2)
                            level.scheduleTick(topPos.below(), Fluids.WATER, 0)
                            level.setBlock(topPos.below(2), slate, 2)
                        } else {
                            level.setBlock(topPos.below(), soil, 2)
                        }
                    } else if (islandType != 0) {
                        islandTops.add(topPos)
                        val flRoll = random.nextFloat()
                        if (flRoll < 0.16f) {
                            level.setBlock(topPos.above(), plantGrass, 2)
                        } else if (flRoll < 0.20f) {
                            level.setBlock(topPos.above(), plantFlower, 2)
                        } else if (islandType == 2 && flRoll < 0.23f && level.isEmptyBlock(topPos.above(2))) {
                            net.minecraft.world.level.block.DoublePlantBlock.placeAt(level, thornBush, topPos.above(), 2)
                        }
                    }

                    val underPos = BlockPos(ix + ox, iy + bot - 1, iz + oz)
                    if (level.isEmptyBlock(underPos) && random.nextFloat() < 0.045f) {
                        level.setBlock(underPos, ModBlocks.ASTRAL_RIME_CLUSTER.get().defaultBlockState(), 2)
                    }
                }
            }

            if (islandType != 0 && islandTops.isNotEmpty()) {
                islandTops.shuffle()
                val maxTrees = if (islandType == 2) 2 else 1
                var grown = 0
                for (spot in islandTops) {
                    if (grown >= maxTrees) break
                    val distFromIslandCenter = sqrt(((spot.x - ix) * (spot.x - ix) + (spot.z - iz) * (spot.z - iz)).toDouble())
                    if (islandType == 2 && distFromIslandCenter < (lakeRad + 2.8)) continue
                    if (distFromIslandCenter > (rad - 2.5).coerceAtLeast(2.0)) continue
                    val baseAir = spot.above()
                    if (level.isEmptyBlock(baseAir) && InsomniaFeature.growMidnightTree(level, baseAir, random, natural = false)) {
                        grown++
                    }
                }
            }
        }
        return true
    }
}
