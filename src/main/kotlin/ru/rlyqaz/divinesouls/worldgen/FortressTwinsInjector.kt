package ru.rlyqaz.divinesouls.worldgen

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.Mirror
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.levelgen.structure.BuiltinStructures
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.event.level.ChunkEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.ModEntities
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.jvm.optionals.getOrNull

/** FortressTwinsInjector — Встраивание арены Близнецов Иссушителя в крепости Незера */
object FortressTwinsInjector {
    private val ARENA_TEMPLATE_ID = ResourceLocation.fromNamespaceAndPath(
        DivineSoulsMod.MOD_ID,
        "twins_arena"
    )

    private data class PendingArena(
        val level: ServerLevel,
        val fortressOrigin: BlockPos,
        val searchX: Int,
        val searchZ: Int,
        val minY: Int,
        val maxY: Int,
        var retries: Int = 0
    )

    private data class BridgeSpot(
        val attachPos: BlockPos,
        val outwardDir: Direction
    )

    private val pendingArenas = ConcurrentLinkedQueue<PendingArena>()

    fun clearQueue() {
        pendingArenas.clear()
    }

    @Suppress("unused")
    @SubscribeEvent
    fun onChunkLoad(event: ChunkEvent.Load) {
        if (!event.isNewChunk) return
        val level = event.level as? ServerLevel ?: return
        if (level.dimension() != Level.NETHER) return
        val chunkPos = event.chunk.pos
        val checkPos = chunkPos.getMiddleBlockPosition(64)
        val structureRegistry = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
        val fortressStructure = structureRegistry.get(BuiltinStructures.FORTRESS) ?: return
        val structureStart = level.structureManager().getStructureWithPieceAt(checkPos, fortressStructure)
        if (!structureStart.isValid) return

        val fortressOrigin = structureStart.boundingBox.center
        val savedData = TwinsArenaSavedData.get(level)
        if (savedData.isFortressProcessed(fortressOrigin)) return

        pendingArenas.add(
            PendingArena(
                level = level,
                fortressOrigin = fortressOrigin,
                searchX = chunkPos.middleBlockX,
                searchZ = chunkPos.middleBlockZ,
                minY = structureStart.boundingBox.minY(),
                maxY = structureStart.boundingBox.maxY()
            )
        )
    }

    @Suppress("unused")
    @SubscribeEvent
    fun onServerTick(@Suppress("UNUSED_PARAMETER") event: ServerTickEvent.Post) {
        while (pendingArenas.isNotEmpty()) {
            val task = pendingArenas.poll() ?: break
            val level = task.level
            val savedData = TwinsArenaSavedData.get(level)
            if (savedData.isFortressProcessed(task.fortressOrigin)) continue

            val centerChunkX = task.searchX shr 4
            val centerChunkZ = task.searchZ shr 4
            var allLoaded = true
            for (dx in -2..2) {
                for (dz in -2..2) {
                    if (!level.hasChunk(centerChunkX + dx, centerChunkZ + dz)) {
                        allLoaded = false
                        break
                    }
                }
                if (!allLoaded) break
            }
            if (!allLoaded) {
                task.retries++
                if (task.retries != 100) {
                    pendingArenas.add(task)
                }
                break
            }

            val spot = findRealFortressBridge(level, task.searchX, task.searchZ, task.minY, task.maxY) ?: continue
            val template = level.structureManager.get(ARENA_TEMPLATE_ID).getOrNull() ?: continue

            val rotation = when (spot.outwardDir) {
                Direction.SOUTH -> Rotation.NONE
                Direction.WEST -> Rotation.CLOCKWISE_90
                Direction.NORTH -> Rotation.CLOCKWISE_180
                Direction.EAST -> Rotation.COUNTERCLOCKWISE_90
                else -> Rotation.NONE
            }

            val floorY = spot.attachPos.y - 1
            val bridgeStart = spot.attachPos.relative(spot.outwardDir, 1)
            val settings = StructurePlaceSettings()
                .setRotation(rotation)
                .setMirror(Mirror.NONE)
                .setIgnoreEntities(true)
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_AND_AIR)

            val pivotRotated = StructureTemplate.calculateRelativePosition(settings, BlockPos(7, 1, 0))
            val placeOrigin = BlockPos(
                bridgeStart.x - pivotRotated.x,
                floorY,
                bridgeStart.z - pivotRotated.z
            )

            val boxCenter = bridgeStart.relative(spot.outwardDir, 13)
            val boxMinX = boxCenter.x - 7
            val boxMinZ = boxCenter.z - 7

            for (ix in -1..15) {
                for (iy in 1..9) {
                    for (iz in -1..15) {
                        val p = BlockPos(boxMinX + ix, floorY + iy, boxMinZ + iz)
                        val st = level.getBlockState(p)
                        if (!st.`is`(Blocks.NETHER_BRICKS) && !st.`is`(Blocks.NETHER_BRICK_FENCE)) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2)
                        }
                    }
                }
            }

            template.placeInWorld(level, placeOrigin, placeOrigin, settings, level.random, 2)
            clearRotatedEntrance(level, spot.attachPos, spot.outwardDir, floorY)

            val pillarCorners = listOf(
                Pair(boxMinX, boxMinZ),
                Pair(boxMinX + 12, boxMinZ),
                Pair(boxMinX, boxMinZ + 12),
                Pair(boxMinX + 12, boxMinZ + 12)
            )
            for ((cornerX, cornerZ) in pillarCorners) {
                buildSupportPillar3x3(level, cornerX, floorY - 1, cornerZ)
            }

            val bossSpawnX = boxCenter.x + 0.5
            val bossSpawnY = floorY + 2.0
            val bossSpawnZ = boxCenter.z + 0.5
            val boss = ModEntities.TWIN_WITHER_SKELETON.get().create(level)
            if (boss != null) {
                boss.moveTo(bossSpawnX, bossSpawnY, bossSpawnZ, 0.0f, 0.0f)
                boss.finalizeSpawn(
                    level,
                    level.getCurrentDifficultyAt(BlockPos.containing(bossSpawnX, bossSpawnY, bossSpawnZ)),
                    MobSpawnType.STRUCTURE,
                    null
                )
                boss.setPersistenceRequired()
                boss.restrictTo(BlockPos.containing(bossSpawnX, bossSpawnY, bossSpawnZ), 5)
                level.addFreshEntity(boss)
            }

            savedData.markFortressProcessed(task.fortressOrigin)
            DivineSoulsMod.LOGGER.debug("Divine Souls: Generated centered 15x15 Twins Arena attached to fortress bridge at ${spot.attachPos}")
        }
    }

    private fun findRealFortressBridge(level: ServerLevel, centerX: Int, centerZ: Int, minY: Int, maxY: Int): BridgeSpot? {
        val startY = maxY.coerceAtMost(95)
        val endY = minY.coerceAtLeast(48)
        val horizontalDirs = listOf(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)

        for (pass in 1..2) {
            for (dx in -36..36 step 4) {
                for (dz in -36..36 step 4) {
                    for (y in startY downTo endY step 2) {
                        val pos = BlockPos(centerX + dx, y, centerZ + dz)
                        if (!level.getBlockState(pos).`is`(Blocks.NETHER_BRICKS)) continue

                        for (dir in horizontalDirs) {
                            val edgeCenter = pos.relative(dir, 1)
                            if (!level.getBlockState(edgeCenter).`is`(Blocks.NETHER_BRICKS)) continue

                            // Проверяем целый 5x3 настил со стороны крепости (никаких разрушенных мостов с обрывами!)
                            val right = dir.clockWise
                            var solidDeck = true
                            for (back in 0..2) {
                                for (w in -2..2) {
                                    val checkDeck = edgeCenter.relative(dir.opposite, back).relative(right, w)
                                    if (!level.getBlockState(checkDeck).`is`(Blocks.NETHER_BRICKS)) {
                                        solidDeck = false
                                        break
                                    }
                                }
                                if (!solidDeck) break
                            }
                            if (!solidDeck) continue

                            if (pass == 1) {
                                if (!level.getBlockState(edgeCenter.above()).isAir ||
                                    !level.getBlockState(edgeCenter.above(2)).isAir
                                ) continue
                            } else {
                                val insideKorridor = pos.relative(dir.opposite, 1)
                                if (!level.getBlockState(insideKorridor.above()).isAir ||
                                    !level.getBlockState(insideKorridor.above(2)).isAir
                                ) continue
                            }

                            val step1 = edgeCenter.relative(dir, 1)
                            if (level.getBlockState(step1).`is`(Blocks.NETHER_BRICKS) ||
                                level.getBlockState(step1).`is`(Blocks.NETHER_BRICK_FENCE)
                            ) continue

                            var clearOutside = true
                            for (dist in 2..21 step 2) {
                                for (w in -4..4 step 2) {
                                    val checkPos = edgeCenter.relative(dir, dist).relative(right, w)
                                    val state = level.getBlockState(checkPos)
                                    if (state.`is`(Blocks.NETHER_BRICKS) || state.`is`(Blocks.NETHER_BRICK_FENCE)) {
                                        clearOutside = false
                                        break
                                    }
                                }
                                if (!clearOutside) break
                            }
                            if (clearOutside) {
                                var nearSpawner = false
                                for (sx in -6..6 step 2) {
                                    for (sy in -1..3) {
                                        for (sz in -6..6 step 2) {
                                            if (level.getBlockState(edgeCenter.offset(sx, sy, sz)).`is`(Blocks.SPAWNER)) {
                                                nearSpawner = true
                                                break
                                            }
                                        }
                                        if (nearSpawner) break
                                    }
                                    if (nearSpawner) break
                                }
                                if (!nearSpawner) {
                                    return BridgeSpot(edgeCenter, dir)
                                }
                            }
                        }
                    }
                }
            }
        }
        return null
    }

    private fun clearRotatedEntrance(level: ServerLevel, edgeCenter: BlockPos, outwardDir: Direction, floorY: Int) {
        val sideDir = outwardDir.clockWise
        for (step in -1..6) {
            val centerStepPos = edgeCenter.relative(outwardDir, step)
            for (sideOffset in -1..1) {
                val col = centerStepPos.relative(sideDir, sideOffset)
                val floorCheckPos = col.atY(floorY + 1)
                if (level.getBlockState(floorCheckPos).`is`(Blocks.NETHER_BRICK_FENCE)) {
                    level.setBlock(floorCheckPos, Blocks.NETHER_BRICKS.defaultBlockState(), 2)
                }
                for (dy in 2..5) {
                    val airPos = col.atY(floorY + dy)
                    if (!level.getBlockState(airPos).isAir) {
                        level.setBlock(airPos, Blocks.AIR.defaultBlockState(), 2)
                    }
                }
            }
        }
    }

    private fun buildSupportPillar3x3(level: ServerLevel, startX: Int, startY: Int, startZ: Int) {
        for (dx in 0..2) {
            for (dz in 0..2) {
                var currentY = startY
                while (currentY > level.minBuildHeight + 5) {
                    val pos = BlockPos(startX + dx, currentY, startZ + dz)
                    val state = level.getBlockState(pos)
                    if (state.isAir || !state.fluidState.isEmpty || state.canBeReplaced()) {
                        level.setBlock(pos, Blocks.NETHER_BRICKS.defaultBlockState(), 2)
                        currentY--
                    } else {
                        break
                    }
                }
            }
        }
    }
}
