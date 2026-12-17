package ru.rlyqaz.divinesouls.worldgen

import com.mojang.serialization.Codec
import net.minecraft.core.BlockPos
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration
import ru.rlyqaz.divinesouls.block.ModBlocks

class TwilightAlleyFeature(codec: Codec<NoneFeatureConfiguration>) : Feature<NoneFeatureConfiguration>(codec) {
    override fun place(context: FeaturePlaceContext<NoneFeatureConfiguration>): Boolean {
        val level: WorldGenLevel = context.level()
        val random = context.random()
        val origin = context.origin()
        val chunkStartX = origin.x and -16
        val chunkStartZ = origin.z and -16

        val grassBlock = ModBlocks.MIDNIGHT_GRASS_BLOCK.get()
        val shortGrass = ModBlocks.MIDNIGHT_GRASS.get().defaultBlockState()
        val flower = ModBlocks.MIDNIGHT_FLOWER.get().defaultBlockState()
        val treeCandidates = mutableListOf<BlockPos>()

        for (dx in 0..15) {
            for (dz in 0..15) {
                val wx = chunkStartX + dx
                val wz = chunkStartZ + dz
                val maxScanY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz).coerceIn(45, 165)
                for (y in maxScanY downTo 45) {
                    val ground = BlockPos(wx, y, wz)
                    if (level.getBlockState(ground).`is`(grassBlock) && level.isEmptyBlock(ground.above())) {
                        // Не сажаем деревья на идеально ровной плоскости круглого острова-арены (Y = 84)
                        if (y != 84 && dx in 3..12 && dz in 3..12) {
                            treeCandidates.add(ground)
                        }
                        val roll = random.nextFloat()
                        if (roll.compareTo(0.16f) == -1) {
                            level.setBlock(ground.above(), shortGrass, 2)
                        } else if (roll.compareTo(0.20f) == -1) {
                            level.setBlock(ground.above(), flower, 2)
                        }
                    }
                }
            }
        }

        // 1. Сначала сажаем редкие деревья Полуночника (~1 дерево на 3-4 чанка)
        val treeSpots = mutableListOf<BlockPos>()
        if (treeCandidates.isNotEmpty() && random.nextFloat().compareTo(0.28f) == -1) {
            val treeBase = treeCandidates[random.nextInt(treeCandidates.size)]
            if (InsomniaFeature.growMidnightTree(level, treeBase.above(), random)) {
                treeSpots.add(treeBase)
            }
        }

        // 2. Затем создаём крупные замкнутые озёра в Сумеречной аллее (шанс 52%, без деревьев и травы в воде)
        if (treeCandidates.isNotEmpty() && random.nextFloat().compareTo(0.52f) == -1) {
            val center = treeCandidates[random.nextInt(treeCandidates.size)]
            val radius = 5 + random.nextInt(4)
            val nearTree = treeSpots.any { it.distSqr(center).compareTo((radius + 4) * (radius + 4)) != 1 }
            var closedBasin = !nearTree
            if (closedBasin) {
                for (dx in -(radius + 1)..(radius + 1)) {
                    for (dz in -(radius + 1)..(radius + 1)) {
                        val check = center.offset(dx, 0, dz)
                        val st = level.getBlockState(check)
                        if (st.isAir || st.`is`(ModBlocks.MIDNIGHT_LOG.get()) || level.getBlockState(check.above()).`is`(ModBlocks.MIDNIGHT_LOG.get()) || !level.getBlockState(check.below()).isSolidRender(level, check.below())) {
                            closedBasin = false
                            break
                        }
                    }
                    if (!closedBasin) break
                }
            }
            if (closedBasin) {
                val waterState = net.minecraft.world.level.block.Blocks.WATER.defaultBlockState()
                val airState = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                val slateState = ModBlocks.MIDNIGHT_SLATE.get().defaultBlockState()
                val dirtState = ModBlocks.MIDNIGHT_DIRT.get().defaultBlockState()
                val grassState = grassBlock.defaultBlockState()
                val phase = random.nextDouble() * 6.28
                for (dx in -(radius + 1)..(radius + 1)) {
                    for (dz in -(radius + 1)..(radius + 1)) {
                        val wobble = kotlin.math.sin(dx * 0.6 + phase) * 0.75 + kotlin.math.cos(dz * 0.6 - phase) * 0.75
                        val effR = (radius + wobble).coerceAtLeast(3.5)
                        val dSq = (dx * dx + dz * dz).toDouble()
                        val topP = center.offset(dx, 0, dz)
                        if (dSq.compareTo(effR * effR) == 1) {
                            // Береговой обод: выравниваем на 1 блок выше воды, чтобы озеро не утопало в яме и не протекало
                            if (dSq.compareTo((effR + 1.3) * (effR + 1.3)) != 1 && level.isEmptyBlock(topP)) {
                                level.setBlock(topP, grassState, 2)
                            }
                            continue
                        }
                        level.setBlock(topP.above(2), airState, 2)
                        level.setBlock(topP.above(), airState, 2)
                        level.setBlock(topP, waterState, 2)
                        level.scheduleTick(topP, net.minecraft.world.level.material.Fluids.WATER, 0)
                        val innerR = (effR - 1.6).coerceAtLeast(1.5)
                        val coreR = (effR - 3.0).coerceAtLeast(0.0)
                        if (dSq.compareTo(coreR * coreR) != 1 && level.getBlockState(topP.below(3)).isSolidRender(level, topP.below(3))) {
                            level.setBlock(topP.below(), waterState, 2)
                            level.setBlock(topP.below(2), waterState, 2)
                            level.scheduleTick(topP.below(), net.minecraft.world.level.material.Fluids.WATER, 0)
                            level.scheduleTick(topP.below(2), net.minecraft.world.level.material.Fluids.WATER, 0)
                            level.setBlock(topP.below(3), slateState, 2)
                        } else if (dSq.compareTo(innerR * innerR) != 1 && level.getBlockState(topP.below(2)).isSolidRender(level, topP.below(2))) {
                            level.setBlock(topP.below(), waterState, 2)
                            level.scheduleTick(topP.below(), net.minecraft.world.level.material.Fluids.WATER, 0)
                            level.setBlock(topP.below(2), slateState, 2)
                        } else {
                            level.setBlock(topP.below(), dirtState, 2)
                        }
                    }
                }
            }
        }

        // Жилы Сомнитовой руды в толще острова
        val somniteOre = ModBlocks.SOMNITE_ORE.get().defaultBlockState()
        repeat(8) {
            var ox = chunkStartX + 2 + random.nextInt(12)
            var oy = 26 + random.nextInt(118)
            var oz = chunkStartZ + 2 + random.nextInt(12)
            val veinSize = 4 + random.nextInt(4)
            repeat(veinSize) {
                val p = BlockPos(ox, oy, oz)
                val cur = level.getBlockState(p)
                if (cur.`is`(ModBlocks.MIDNIGHT_STONE.get()) || cur.`is`(ModBlocks.MIDNIGHT_SLATE.get())) {
                    level.setBlock(p, somniteOre, 2)
                }
                ox += random.nextInt(3) - 1
                oy += random.nextInt(3) - 1
                oz += random.nextInt(3) - 1
            }
        }

        return true
    }
}
