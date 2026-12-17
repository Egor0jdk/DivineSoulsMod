package ru.rlyqaz.divinesouls.worldgen

import com.mojang.serialization.Codec
import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.LeavesBlock
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration
import ru.rlyqaz.divinesouls.block.ModBlocks
import kotlin.math.cos
import kotlin.math.sin

class DeadGloomFeature(codec: Codec<NoneFeatureConfiguration>) : Feature<NoneFeatureConfiguration>(codec) {
    override fun place(context: FeaturePlaceContext<NoneFeatureConfiguration>): Boolean {
        val level: WorldGenLevel = context.level()
        val random = context.random()
        val origin = context.origin()
        val chunkStartX = origin.x and -16
        val chunkStartZ = origin.z and -16

        val grassBlock = ModBlocks.MIDNIGHT_GRASS_BLOCK.get()
        val grassState = grassBlock.defaultBlockState()
        val slateState = ModBlocks.MIDNIGHT_SLATE.get().defaultBlockState()
        val cobbleState = ModBlocks.MIDNIGHT_COBBLESTONE.get().defaultBlockState()
        val stoneState = ModBlocks.MIDNIGHT_STONE.get().defaultBlockState()
        val dirtState = ModBlocks.MIDNIGHT_DIRT.get().defaultBlockState()
        val dryGrass = ModBlocks.MIDNIGHT_GRASS.get().defaultBlockState()
        val charredBush = ModBlocks.CHARRED_BUSH.get().defaultBlockState()
        val thornBush = ModBlocks.MIDNIGHT_THORN.get().defaultBlockState()

        val surfaceSpots = mutableListOf<BlockPos>()

        // 1. Сухая выветренная поверхность: сланцево-булыжные плеши, минимум обычной травы и сухие кусты
        for (dx in 0..15) {
            for (dz in 0..15) {
                val wx = chunkStartX + dx
                val wz = chunkStartZ + dz
                val maxScanY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz).coerceIn(45, 165)
                for (y in maxScanY downTo 45) {
                    val ground = BlockPos(wx, y, wz)
                    if (level.getBlockState(ground).`is`(grassBlock) && level.isEmptyBlock(ground.above())) {
                        surfaceSpots.add(ground)
                        val patchRoll = random.nextFloat()
                        if (patchRoll.compareTo(0.14f) == -1) {
                            level.setBlock(ground, slateState, 2)
                        } else if (patchRoll.compareTo(0.22f) == -1) {
                            level.setBlock(ground, cobbleState, 2)
                        } else {
                            val plantRoll = random.nextFloat()
                            if (plantRoll.compareTo(0.035f) == -1) {
                                level.setBlock(ground.above(), dryGrass, 2)
                            } else if (plantRoll.compareTo(0.075f) == -1) {
                                level.setBlock(ground.above(), charredBush, 2)
                            }
                        }
                    }
                }
            }
        }

        // 1.5. Густые заросли колючего терновника (MIDNIGHT_THORN) и обугленных кустов (CHARRED_BUSH)
        if (surfaceSpots.isNotEmpty()) {
            surfaceSpots.shuffle()
            // Заросли колючего терновника (1-2 кластера на чанк)
            val thornClusters = if (random.nextFloat().compareTo(0.65f) == -1) 1 + random.nextInt(2) else 0
            for (c in 0 until thornClusters) {
                val center = surfaceSpots[(c * 7) % surfaceSpots.size]
                val lx = center.x and 15
                val lz = center.z and 15
                if (lx !in 3..12 || lz !in 3..12) continue
                repeat(5 + random.nextInt(5)) {
                    val tx = center.x + random.nextInt(5) - 2
                    val tz = center.z + random.nextInt(5) - 2
                    val gPos = BlockPos(tx, center.y, tz)
                    if (level.getBlockState(gPos).`is`(grassBlock) && level.isEmptyBlock(gPos.above()) && level.isEmptyBlock(gPos.above(2))) {
                        net.minecraft.world.level.block.DoublePlantBlock.placeAt(level, thornBush, gPos.above(), 2)
                    }
                }
            }
            // Заросли обугленных сухих кустов (1-2 кластера на чанк)
            val charredClusters = if (random.nextFloat().compareTo(0.75f) == -1) 1 + random.nextInt(2) else 0
            for (c in 0 until charredClusters) {
                val center = surfaceSpots[(c * 11 + 3) % surfaceSpots.size]
                val lx = center.x and 15
                val lz = center.z and 15
                if (lx !in 3..12 || lz !in 3..12) continue
                repeat(6 + random.nextInt(6)) {
                    val bx = center.x + random.nextInt(5) - 2
                    val bz = center.z + random.nextInt(5) - 2
                    val gPos = BlockPos(bx, center.y, bz)
                    if (level.getBlockState(gPos).`is`(grassBlock) && level.isEmptyBlock(gPos.above())) {
                        level.setBlock(gPos.above(), charredBush, 2)
                    }
                }
            }
        }

        // 2. Редкие низкие кусты (одно бревно Полуночника, покрытое листвой, как в джунглях)
        if (surfaceSpots.isNotEmpty() && random.nextFloat().compareTo(0.22f) == -1) {
            val spot = surfaceSpots[random.nextInt(surfaceSpots.size)]
            val lx = spot.x and 15
            val lz = spot.z and 15
            if (lx in 3..12 && lz in 3..12) {
                val logState = ModBlocks.MIDNIGHT_LOG.get().defaultBlockState()
                val leafState = ModBlocks.MIDNIGHT_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)
                val basePos = spot.above()
                if (level.isEmptyBlock(basePos)) {
                    level.setBlock(basePos, logState, 2)
                    for (dy in 0..2) {
                        val r = if (dy == 2) 1 else 2
                        for (ox in -r..r) {
                            for (oz in -r..r) {
                                if (ox == 0 && oz == 0 && dy == 0) continue
                                val distSq = ox * ox + oz * oz
                                if (distSq.compareTo(r * r) == 1) continue
                                if (distSq == r * r && random.nextBoolean()) continue
                                val lp = basePos.offset(ox, dy, oz)
                                if (level.isEmptyBlock(lp)) {
                                    level.setBlock(lp, leafState, 2)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Жилы Сомнитовой руды в толще острова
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
