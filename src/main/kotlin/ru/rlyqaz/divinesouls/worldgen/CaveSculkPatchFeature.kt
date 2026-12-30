package ru.rlyqaz.divinesouls.worldgen

import com.mojang.serialization.Codec
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.tags.BiomeTags
import net.minecraft.tags.BlockTags
import net.minecraft.util.RandomSource
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.MultifaceBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration
import kotlin.math.sqrt

/** CaveSculkPatchFeature — Равномерные до-хардмодные очаги скалка в пещерах (ровно 1 на квадрат 4x4 чанка, вне джунглей) */
class CaveSculkPatchFeature(codec: Codec<NoneFeatureConfiguration>) : Feature<NoneFeatureConfiguration>(codec) {

    override fun place(context: FeaturePlaceContext<NoneFeatureConfiguration>): Boolean {
        val level: WorldGenLevel = context.level()
        val origin: BlockPos = context.origin()
        val random: RandomSource = context.random()

        val chunkPos = ChunkPos(origin)
        // Делим мир на клетки 4x4 чанка (64x64 блока): в каждой клетке выбираем строго 1 чанк
        val cellX = Math.floorDiv(chunkPos.x, 4)
        val cellZ = Math.floorDiv(chunkPos.z, 4)
        var h = (level.seed xor (cellX.toLong() * 341873128712L) xor (cellZ.toLong() * 132897987541L))
        h = (h xor (h ushr 30)) * -4658895280553007687L
        h = (h xor (h ushr 27)) * -7723592293110705685L
        h = h xor (h ushr 31)

        val chosenCx = cellX * 4 + ((h and 3L).toInt())
        val chosenCz = cellZ * 4 + (((h ushr 2) and 3L).toInt())
        if (chunkPos.x != chosenCx || chunkPos.z != chosenCz) return false

        if (level.getBiome(origin).`is`(BiomeTags.IS_JUNGLE)) return false

        val startX = chunkPos.minBlockX
        val startZ = chunkPos.minBlockZ

        // Делаем до 6 попыток найти открытую пещеру в пределах выбранного чанка
        for (attempt in 0 until 6) {
            val testPos = if (attempt == 0) origin else BlockPos(
                startX + 2 + random.nextInt(12),
                -50 + random.nextInt(84),
                startZ + 2 + random.nextInt(12)
            )
            if (level.getBiome(testPos).`is`(BiomeTags.IS_JUNGLE)) continue

            if (tryPlaceSinglePatch(level, testPos, random)) {
                return true
            }
        }
        return false
    }

    private fun tryPlaceSinglePatch(level: WorldGenLevel, origin: BlockPos, random: RandomSource): Boolean {
        if (level.canSeeSky(origin)) return false

        var airOrigin: BlockPos? = null
        if (level.getBlockState(origin).isAir) {
            airOrigin = origin
        } else {
            for (step in 1..20) {
                val up = origin.above(step)
                if (up.y < level.maxBuildHeight - 4 && level.getBlockState(up).isAir && !level.canSeeSky(up)) {
                    airOrigin = up
                    break
                }
                val down = origin.below(step)
                if (down.y > level.minBuildHeight + 4 && level.getBlockState(down).isAir && !level.canSeeSky(down)) {
                    airOrigin = down
                    break
                }
            }
        }
        val caveAir = airOrigin ?: return false

        var surfaceAnchor: BlockPos? = null
        search@ for (r in 1..5) {
            for (dir in Direction.entries) {
                val check = caveAir.relative(dir, r)
                val st = level.getBlockState(check)
                if (isReplaceableCaveSurface(st) && hasAdjacentAir(level, check)) {
                    surfaceAnchor = check
                    break@search
                }
            }
        }
        val center = surfaceAnchor ?: return false

        val radius = 2.6 + random.nextDouble() * 1.4
        val bound = 5
        var placedSculk = 0
        val sculkPositions = HashSet<BlockPos>()

        for (dx in -bound..bound) {
            for (dy in -bound..bound) {
                for (dz in -bound..bound) {
                    val dist = sqrt((dx * dx + dy * dy + dz * dz).toDouble())
                    val noisyDist = dist + (random.nextDouble() - 0.5) * 1.15
                    if (noisyDist > radius) continue

                    val pos = center.offset(dx, dy, dz)
                    val state = level.getBlockState(pos)
                    if (!isReplaceableCaveSurface(state)) continue
                    if (!hasAdjacentAir(level, pos)) continue

                    level.setBlock(pos, Blocks.SCULK.defaultBlockState(), 2)
                    sculkPositions.add(pos.immutable())
                    placedSculk++
                }
            }
        }

        if (placedSculk == 0) return false

        val veinBound = bound + 2
        for (dx in -veinBound..veinBound) {
            for (dy in -veinBound..veinBound) {
                for (dz in -veinBound..veinBound) {
                    val pos = center.offset(dx, dy, dz)
                    if (!level.getBlockState(pos).isAir) continue

                    var nearPatch = false
                    for (dir in Direction.entries) {
                        val adj = pos.relative(dir)
                        if (adj in sculkPositions || level.getBlockState(adj).`is`(Blocks.SCULK)) {
                            nearPatch = true
                            break
                        }
                        for (dir2 in Direction.Plane.HORIZONTAL) {
                            if (adj.relative(dir2) in sculkPositions) {
                                nearPatch = true
                                break
                            }
                        }
                        if (nearPatch) break
                    }
                    if (!nearPatch || random.nextFloat() > 0.65f) continue

                    var veinState = Blocks.SCULK_VEIN.defaultBlockState()
                    var attached = false
                    for (dir in Direction.entries) {
                        val supportPos = pos.relative(dir)
                        val supportState = level.getBlockState(supportPos)
                        if (!supportState.`is`(Blocks.SCULK) &&
                            !supportState.`is`(Blocks.SCULK_VEIN) &&
                            supportState.isFaceSturdy(level, supportPos, dir.opposite)
                        ) {
                            veinState = veinState.setValue(MultifaceBlock.getFaceProperty(dir), true)
                            attached = true
                        }
                    }
                    if (attached) {
                        level.setBlock(pos, veinState, 2)
                    }
                }
            }
        }

        return true
    }

    private fun isReplaceableCaveSurface(state: BlockState): Boolean {
        if (state.isAir || state.`is`(Blocks.BEDROCK) || state.hasBlockEntity() || !state.fluidState.isEmpty) return false
        return state.`is`(BlockTags.BASE_STONE_OVERWORLD) ||
            state.`is`(Blocks.DIRT) ||
            state.`is`(Blocks.GRAVEL) ||
            state.`is`(Blocks.TUFF) ||
            state.`is`(Blocks.CALCITE) ||
            state.`is`(Blocks.DRIPSTONE_BLOCK)
    }

    private fun hasAdjacentAir(level: WorldGenLevel, pos: BlockPos): Boolean {
        for (dir in Direction.entries) {
            val adj = level.getBlockState(pos.relative(dir))
            if (adj.isAir || adj.`is`(Blocks.SCULK_VEIN)) return true
        }
        return false
    }
}
