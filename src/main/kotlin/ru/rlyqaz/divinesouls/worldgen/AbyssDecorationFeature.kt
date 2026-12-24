package ru.rlyqaz.divinesouls.worldgen

import com.mojang.serialization.Codec
import net.minecraft.core.BlockPos
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration
import ru.rlyqaz.divinesouls.block.ModBlocks

/** AbyssDecorationFeature — Декорации, жилы туфа, руда абиссалита, сталагмиты и грибные поляны Бездны */
class AbyssDecorationFeature(codec: Codec<NoneFeatureConfiguration>) : Feature<NoneFeatureConfiguration>(codec) {

    override fun place(context: FeaturePlaceContext<NoneFeatureConfiguration>): Boolean {
        val level: WorldGenLevel = context.level()
        val random = context.random()
        val origin = context.origin()

        val chunkStartX = origin.x and -16
        val chunkStartZ = origin.z and -16

        val stoneState = ModBlocks.ABYSSAL_STONE.get().defaultBlockState()
        val tuffState = ModBlocks.ABYSSAL_TUFF.get().defaultBlockState()
        val myceliumState = ModBlocks.ABYSSAL_MYCELIUM.get().defaultBlockState()
        val vineState = ModBlocks.ABYSSAL_VINE.get().defaultBlockState()
        val smallMushroomState = ModBlocks.ABYSSAL_MUSHROOM.get().defaultBlockState()

        // 1. Вкрапления Туфа Бездны (abyssal_tuff) внутри массива камня Бездны (4 жилы на чанк)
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
                            val p = BlockPos(vx + dx, vy + dy, vz + dz)
                            if (level.getBlockState(p).`is`(ModBlocks.ABYSSAL_STONE.get())) {
                                level.setBlock(p, tuffState, 2)
                            }
                        }
                    }
                }
            }
        }

        // 2. Блочные сталактиты (свисают с потолка и нижних граней парящих островов)
        repeat(6) {
            val sx = chunkStartX + 3 + random.nextInt(10)
            val sz = chunkStartZ + 3 + random.nextInt(10)
            val startY = 70 + random.nextInt(175)

            // Ищем нижнюю грань камня Бездны
            for (y in startY downTo 35) {
                val ceilingPos = BlockPos(sx, y, sz)
                if (level.getBlockState(ceilingPos).`is`(ModBlocks.ABYSSAL_STONE.get()) &&
                    level.isEmptyBlock(ceilingPos.below())
                ) {
                    val length = 8 + random.nextInt(15)
                    for (dy in 1..length) {
                        val tipPos = ceilingPos.below(dy)
                        if (!level.isEmptyBlock(tipPos)) break
                        val progress = dy.toDouble() / length.toDouble()
                        val blockToUse = if (random.nextFloat() < 0.25f) tuffState else stoneState
                        level.setBlock(tipPos, blockToUse, 2)

                        // Утолщение у основания сталактита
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

        // 3. Светящиеся лозы Бездны (abyssal_vine) свисают сверху вниз (14 гирлянд на чанк)
        repeat(14) {
            val vx = chunkStartX + random.nextInt(16)
            val vz = chunkStartZ + random.nextInt(16)
            val scanStart = 45 + random.nextInt(205)

            for (y in scanStart downTo 25) {
                val anchor = BlockPos(vx, y, vz)
                val anchorState = level.getBlockState(anchor)
                if ((anchorState.`is`(ModBlocks.ABYSSAL_STONE.get()) || anchorState.`is`(ModBlocks.ABYSSAL_TUFF.get())) &&
                    level.isEmptyBlock(anchor.below())
                ) {
                    val vineLen = 4 + random.nextInt(13)
                    for (dy in 1..vineLen) {
                        val vPos = anchor.below(dy)
                        if (!level.isEmptyBlock(vPos)) break
                        level.setBlock(vPos, vineState, 2)
                    }
                    break
                }
            }
        }

        // 4. Грибные рощи Бездны (широкие поляны Мицелия Бездны + 3..6 гигантских грибов + малые грибы)
        if (random.nextFloat() < 0.38f) {
            val gx = chunkStartX + 4 + random.nextInt(8)
            val gz = chunkStartZ + 4 + random.nextInt(8)
            val scanY = 50 + random.nextInt(160)

            var surfaceGround: BlockPos? = null
            for (y in scanY downTo 25) {
                val p = BlockPos(gx, y, gz)
                if (level.getBlockState(p).`is`(ModBlocks.ABYSSAL_STONE.get()) && level.isEmptyBlock(p.above())) {
                    surfaceGround = p
                    break
                }
            }

            if (surfaceGround != null) {
                val radius = 9 + random.nextInt(6) // Радиус 9..14 блоков (диаметр ~20-28 блоков!)
                val myceliumSpots = mutableListOf<BlockPos>()

                for (dx in -radius..radius) {
                    for (dz in -radius..radius) {
                        val distSq = dx * dx + dz * dz
                        // Рваный природный край поляны
                        val edgeJitter = random.nextInt(14)
                        if (distSq > radius * radius - edgeJitter) continue

                        for (dy in -3..3) {
                            val check = surfaceGround.offset(dx, dy, dz)
                            if (level.getBlockState(check).`is`(ModBlocks.ABYSSAL_STONE.get()) &&
                                level.isEmptyBlock(check.above())
                            ) {
                                level.setBlock(check, myceliumState, 2)
                                myceliumSpots.add(check)

                                if (random.nextFloat() < 0.24f) {
                                    level.setBlock(check.above(), smallMushroomState, 2)
                                }
                                break
                            }
                        }
                    }
                }

                // Выращиваем 3..6 гигантских грибов по всей поляне
                if (myceliumSpots.isNotEmpty()) {
                    val giantCount = 3 + random.nextInt(4)
                    myceliumSpots.shuffle()
                    var grown = 0
                    for (spot in myceliumSpots) {
                        if (grown >= giantCount) break
                        val aboveSpot = spot.above()
                        val stateAbove = level.getBlockState(aboveSpot)
                        if (stateAbove.isAir || stateAbove.`is`(ModBlocks.ABYSSAL_MUSHROOM.get())) {
                            if (AbyssalMushroomFeature.growGiantMushroom(level, aboveSpot, random)) {
                                grown++
                            }
                        }
                    }
                }
            }
        }

        // 5. Стандартные жилы Руды Абиссалита (7 жил по 4–7 блоков на чанк внутри Камня/Туфа Бездны)
        val oreState = ModBlocks.ABYSSAL_ORE.get().defaultBlockState()
        val rawBlockState = ModBlocks.RAW_ABYSSAL_BLOCK.get().defaultBlockState()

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

        // 6. Редкая гигантская рудная жила в стиле ванильных пещер 1.18+ (длинная вена из Туфа и Руды + строго 1-2 целых блока рудного абиссалита!)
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
                            val p = BlockPos(vx + dx, vy + dy, vz + dz)
                            val st = level.getBlockState(p)
                            if (st.`is`(ModBlocks.ABYSSAL_STONE.get()) || st.`is`(ModBlocks.ABYSSAL_TUFF.get())) {
                                val roll = random.nextFloat()
                                val blockToSet = when {
                                    roll < 0.02f && rawBlocksPlaced < maxRawBlocks -> {
                                        rawBlocksPlaced++
                                        rawBlockState // Строго 1 (редко 2) целый блок рудного абиссалита на всю жилу!
                                    }
                                    roll < 0.36f -> oreState // ~34% — руда абиссалита
                                    else -> tuffState        // ~64% — жила из туфа Бездны
                                }
                                level.setBlock(p, blockToSet, 2)
                            }
                        }
                    }
                }
                vx += random.nextInt(3) - 1
                vy += random.nextInt(3) - 1
                vz += random.nextInt(3) - 1
            }
        }

        // 7. Сталагмиты Бездны (abyssal_stalagmite) на полу из Камня Бездны (группами по 1–4 шипа)
        val stalagmiteState = ModBlocks.ABYSSAL_STALAGMITE.get().defaultBlockState()
        repeat(5) {
            val sx = chunkStartX + 2 + random.nextInt(12)
            val sz = chunkStartZ + 2 + random.nextInt(12)
            val scanStart = 35 + random.nextInt(195)

            for (y in scanStart downTo 22) {
                val floorPos = BlockPos(sx, y, sz)
                if (level.getBlockState(floorPos).`is`(ModBlocks.ABYSSAL_STONE.get()) &&
                    level.isEmptyBlock(floorPos.above())
                ) {
                    val clusterCount = 1 + random.nextInt(4)
                    repeat(clusterCount) {
                        val ox = sx + random.nextInt(5) - 2
                        val oz = sz + random.nextInt(5) - 2
                        for (dy in -2..2) {
                            val checkGround = BlockPos(ox, y + dy, oz)
                            if (level.getBlockState(checkGround).`is`(ModBlocks.ABYSSAL_STONE.get()) &&
                                level.isEmptyBlock(checkGround.above())
                            ) {
                                level.setBlock(checkGround.above(), stalagmiteState, 2)
                                break
                            }
                        }
                    }
                    break
                }
            }
        }

        // 8. Редкие кластеры Светящегося лишайника (minecraft:glow_lichen) на полу и стенах Бездны
        val glowLichenBlock = net.minecraft.world.level.block.Blocks.GLOW_LICHEN as net.minecraft.world.level.block.MultifaceBlock
        repeat(3) {
            val lx = chunkStartX + 2 + random.nextInt(12)
            val lz = chunkStartZ + 2 + random.nextInt(12)
            val scanStart = 30 + random.nextInt(200)

            for (y in scanStart downTo 20) {
                val airPos = BlockPos(lx, y, lz)
                if (!level.isEmptyBlock(airPos)) continue

                // Ищем прилегающую стену или пол из Камня/Туфа Бездны
                val attachDirs = listOf(
                    net.minecraft.core.Direction.DOWN,
                    net.minecraft.core.Direction.NORTH,
                    net.minecraft.core.Direction.SOUTH,
                    net.minecraft.core.Direction.EAST,
                    net.minecraft.core.Direction.WEST
                ).filter { dir ->
                    val neighbor = level.getBlockState(airPos.relative(dir))
                    neighbor.`is`(ModBlocks.ABYSSAL_STONE.get()) || neighbor.`is`(ModBlocks.ABYSSAL_TUFF.get())
                }

                if (attachDirs.isNotEmpty()) {
                    val patchCount = 2 + random.nextInt(4)
                    repeat(patchCount) {
                        val p = airPos.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1)
                        if (level.isEmptyBlock(p)) {
                            var lichenState = glowLichenBlock.defaultBlockState()
                            var attachedAny = false
                            for (dir in net.minecraft.core.Direction.entries) {
                                val support = level.getBlockState(p.relative(dir))
                                if (support.`is`(ModBlocks.ABYSSAL_STONE.get()) || support.`is`(ModBlocks.ABYSSAL_TUFF.get())) {
                                    lichenState = lichenState.setValue(
                                        net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(dir),
                                        true
                                    )
                                    attachedAny = true
                                }
                            }
                            if (attachedAny) {
                                level.setBlock(p, lichenState, 2)
                            }
                        }
                    }
                    break
                }
            }
        }

        // 9. Крупные поверхностные скалковые жилы (реже для баланса: 55% на чанк, радиус 5..8 + SCULK_VEIN вокруг)
        val sculkState = net.minecraft.world.level.block.Blocks.SCULK.defaultBlockState()
        val sculkVeinBlock = net.minecraft.world.level.block.Blocks.SCULK_VEIN as net.minecraft.world.level.block.MultifaceBlock

        if (random.nextFloat() < 0.55f) {
            val sx = chunkStartX + 4 + random.nextInt(8)
            val sz = chunkStartZ + 4 + random.nextInt(8)
            val scanStart = 35 + random.nextInt(195)

            var surfaceCenter: BlockPos? = null
            for (y in scanStart downTo 22) {
                val pCheck = BlockPos(sx, y, sz)
                val st = level.getBlockState(pCheck)
                if ((st.`is`(ModBlocks.ABYSSAL_STONE.get()) || st.`is`(ModBlocks.ABYSSAL_TUFF.get())) &&
                    level.isEmptyBlock(pCheck.above())
                ) {
                    surfaceCenter = pCheck
                    break
                }
            }

            if (surfaceCenter != null) {
                val patchRadius = 5 + random.nextInt(4)
                val veinRadius = patchRadius + 3

                for (dx in -veinRadius..veinRadius) {
                    for (dz in -veinRadius..veinRadius) {
                        val distSq = dx * dx + dz * dz
                        val jitter = random.nextInt(10)
                        if (distSq > veinRadius * veinRadius - jitter) continue

                        for (dy in -3..3) {
                            val groundPos = surfaceCenter.offset(dx, dy, dz)
                            val gState = level.getBlockState(groundPos)
                            val abovePos = groundPos.above()
                            if (!level.isEmptyBlock(abovePos)) continue
                            if (!gState.`is`(ModBlocks.ABYSSAL_STONE.get()) && !gState.`is`(ModBlocks.ABYSSAL_TUFF.get())) continue

                            val isCore = distSq <= patchRadius * patchRadius - random.nextInt(8)
                            if (isCore) {
                                level.setBlock(groundPos, sculkState, 2)
                                val belowPos = groundPos.below()
                                val belowSt = level.getBlockState(belowPos)
                                if (random.nextFloat() < 0.40f &&
                                    (belowSt.`is`(ModBlocks.ABYSSAL_STONE.get()) || belowSt.`is`(ModBlocks.ABYSSAL_TUFF.get()))
                                ) {
                                    level.setBlock(belowPos, sculkState, 2)
                                }
                                if (random.nextFloat() < 0.22f) {
                                    level.setBlock(
                                        abovePos,
                                        sculkVeinBlock.defaultBlockState().setValue(
                                            net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(net.minecraft.core.Direction.DOWN),
                                            true
                                        ),
                                        2
                                    )
                                }
                            } else if (random.nextFloat() < 0.75f) {
                                var veinState = sculkVeinBlock.defaultBlockState()
                                var attached = false
                                for (dir in net.minecraft.core.Direction.entries) {
                                    val sup = level.getBlockState(abovePos.relative(dir))
                                    if (sup.`is`(net.minecraft.world.level.block.Blocks.SCULK) ||
                                        sup.`is`(ModBlocks.ABYSSAL_STONE.get()) ||
                                        sup.`is`(ModBlocks.ABYSSAL_TUFF.get())
                                    ) {
                                        veinState = veinState.setValue(
                                            net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(dir),
                                            true
                                        )
                                        attached = true
                                    }
                                }
                                if (attached) {
                                    level.setBlock(abovePos, veinState, 2)
                                }
                            }
                            break
                        }
                    }
                }
            }
        }

        return true
    }
}
