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

        // Редкие деревья Полуночника на окружающих островах Сумеречной аллеи (~1 дерево на 3-4 чанка)
        if (treeCandidates.isNotEmpty() && random.nextFloat().compareTo(0.28f) == -1) {
            val treeBase = treeCandidates[random.nextInt(treeCandidates.size)]
            InsomniaFeature.growMidnightTree(level, treeBase.above(), random)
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
