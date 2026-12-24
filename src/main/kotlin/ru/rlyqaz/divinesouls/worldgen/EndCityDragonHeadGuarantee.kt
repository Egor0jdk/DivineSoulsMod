package ru.rlyqaz.divinesouls.worldgen

import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.LongTag
import net.minecraft.nbt.Tag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.ChestBlockEntity
import net.minecraft.world.level.levelgen.structure.BuiltinStructures
import net.minecraft.world.level.saveddata.SavedData
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.level.ChunkEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import java.util.concurrent.ConcurrentLinkedQueue

/** EndCityDragonHeadGuarantee — Гарантированный спавн Головы Дракона в Городах Энда без корабля */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object EndCityDragonHeadGuarantee {

    private data class PendingCity(
        val level: ServerLevel,
        val origin: BlockPos,
        val minX: Int,
        val minY: Int,
        val minZ: Int,
        val maxX: Int,
        val maxY: Int,
        val maxZ: Int,
        var retries: Int = 0
    )

    private val queue = ConcurrentLinkedQueue<PendingCity>()

    @SubscribeEvent
    fun onChunkLoad(event: ChunkEvent.Load) {
        if (!event.isNewChunk) return
        val level = event.level as? ServerLevel ?: return
        if (level.dimension() != Level.END) return

        val chunkPos = event.chunk.pos
        val checkPos = chunkPos.getMiddleBlockPosition(80)
        val structureRegistry = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
        val endCity = structureRegistry.get(BuiltinStructures.END_CITY) ?: return
        val start = level.structureManager().getStructureWithPieceAt(checkPos, endCity)
        if (!start.isValid) return

        val bb = start.boundingBox
        val origin = bb.center
        if (CityHeadSavedData.get(level).isProcessed(origin)) return

        queue.add(
            PendingCity(
                level = level,
                origin = origin,
                minX = bb.minX(),
                minY = bb.minY(),
                minZ = bb.minZ(),
                maxX = bb.maxX(),
                maxY = bb.maxY(),
                maxZ = bb.maxZ()
            )
        )
    }

    @SubscribeEvent
    fun onServerTick(@Suppress("UNUSED_PARAMETER") event: ServerTickEvent.Post) {
        while (queue.isNotEmpty()) {
            val task = queue.poll() ?: break
            val level = task.level
            val saved = CityHeadSavedData.get(level)
            if (saved.isProcessed(task.origin)) continue

            val minCx = (task.minX - 16) shr 4
            val maxCx = (task.maxX + 16) shr 4
            val minCz = (task.minZ - 16) shr 4
            val maxCz = (task.maxZ + 16) shr 4

            var allLoaded = true
            for (cx in minCx..maxCx) {
                for (cz in minCz..maxCz) {
                    if (!level.hasChunk(cx, cz)) {
                        allLoaded = false
                        break
                    }
                }
                if (!allLoaded) break
            }
            if (!allLoaded) {
                task.retries++
                if (task.retries != 100) queue.add(task)
                continue
            }

            // Проверяем, есть ли Голова Дракона на корабле в пределах этого Города Энда
            var foundHead = false
            val chests = ArrayList<ChestBlockEntity>()

            for (x in (task.minX - 16)..(task.maxX + 16)) {
                for (y in task.minY..(task.maxY + 16)) {
                    for (z in (task.minZ - 16)..(task.maxZ + 16)) {
                        val pos = BlockPos(x, y, z)
                        val st = level.getBlockState(pos)
                        if (st.`is`(Blocks.DRAGON_WALL_HEAD) || st.`is`(Blocks.DRAGON_HEAD)) {
                            foundHead = true
                            break
                        }
                        if (x in task.minX..task.maxX && y in task.minY..task.maxY && z in task.minZ..task.maxZ) {
                            val be = level.getBlockEntity(pos)
                            if (be is ChestBlockEntity) {
                                chests.add(be)
                            }
                        }
                    }
                    if (foundHead) break
                }
                if (foundHead) break
            }

            if (!foundHead) {
                if (chests.isNotEmpty()) {
                    val chosenChest = chests[level.random.nextInt(chests.size)]
                    chosenChest.unpackLootTable(null)
                    var targetSlot = 0
                    for (slot in 0 until chosenChest.containerSize) {
                        if (chosenChest.getItem(slot).isEmpty) {
                            targetSlot = slot
                            break
                        }
                    }
                    chosenChest.setItem(targetSlot, ItemStack(Items.DRAGON_HEAD, 1))
                    chosenChest.setChanged()
                    DivineSoulsMod.LOGGER.debug("Divine Souls: Added guaranteed Dragon Head to random chest at ${chosenChest.blockPos}")
                } else {
                    var placedPos: BlockPos? = null
                    var outdoorFallback: BlockPos? = null
                    val cx = (task.minX + task.maxX) / 2
                    val cz = (task.minZ + task.maxZ) / 2
                    for (r in 0..14) {
                        for (dx in -r..r) {
                            for (dz in -r..r) {
                                val tx = cx + dx
                                val tz = cz + dz
                                if (tx !in task.minX..task.maxX || tz !in task.minZ..task.maxZ) continue
                                for (ty in task.maxY downTo task.minY) {
                                    val floorPos = BlockPos(tx, ty - 1, tz)
                                    val spot = BlockPos(tx, ty, tz)
                                    val floorState = level.getBlockState(floorPos)
                                    if (!floorState.isAir && floorState.fluidState.isEmpty &&
                                        floorState.isFaceSturdy(level, floorPos, net.minecraft.core.Direction.UP) &&
                                        level.getBlockState(spot).isAir && level.getBlockState(spot.above()).isAir
                                    ) {
                                        val hasRoof = (2..10).any { dy -> !level.getBlockState(spot.above(dy)).isAir }
                                        if (hasRoof) {
                                            placedPos = spot
                                            break
                                        } else if (outdoorFallback == null) {
                                            outdoorFallback = spot
                                        }
                                    }
                                }
                                if (placedPos != null) break
                            }
                            if (placedPos != null) break
                        }
                        if (placedPos != null) break
                    }
                    if (placedPos != null) {
                        level.setBlock(placedPos, Blocks.CHEST.defaultBlockState(), 3)
                        val be = level.getBlockEntity(placedPos)
                        if (be is ChestBlockEntity) {
                            be.setItem(13, ItemStack(Items.DRAGON_HEAD, 1))
                            if (level.random.nextFloat() < 0.65f) {
                                be.setItem(11, ItemStack(ru.rlyqaz.divinesouls.item.ModItems.END_CRYSTAL_GEM.get(), 1 + level.random.nextInt(3)))
                            }
                            if (level.random.nextFloat() < 0.50f) {
                                be.setItem(15, ItemStack(Items.END_ROD, 1 + level.random.nextInt(3)))
                            }
                            be.setChanged()
                            DivineSoulsMod.LOGGER.debug("Divine Souls: Spawned indoor fallback chest with Dragon Head at $placedPos")
                        }
                    } else if (outdoorFallback != null) {
                        val rot = level.random.nextInt(16)
                        val headState = Blocks.DRAGON_HEAD.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.SkullBlock.ROTATION, rot)
                        level.setBlock(outdoorFallback, headState, 3)
                        DivineSoulsMod.LOGGER.debug("Divine Souls: Placed fallback Dragon Head block at $outdoorFallback")
                    }
                }
            }

            saved.markProcessed(task.origin)
        }
    }

    private class CityHeadSavedData : SavedData() {
        private val processed = HashSet<Long>()

        fun isProcessed(pos: BlockPos): Boolean = processed.contains(pos.asLong())

        fun markProcessed(pos: BlockPos) {
            if (processed.add(pos.asLong())) setDirty()
        }

        override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
            val list = ListTag()
            for (v in processed) list.add(LongTag.valueOf(v))
            tag.put("ProcessedEndCities", list)
            return tag
        }

        companion object {
            private const val DATA_NAME = "divinesouls_end_city_heads"
            fun get(level: ServerLevel): CityHeadSavedData {
                return level.dataStorage.computeIfAbsent(Factory(::CityHeadSavedData, ::load), DATA_NAME)
            }
            private fun load(tag: CompoundTag, @Suppress("UNUSED_PARAMETER") registries: HolderLookup.Provider): CityHeadSavedData {
                val data = CityHeadSavedData()
                val list = tag.getList("ProcessedEndCities", Tag.TAG_LONG.toInt())
                for (item in list) {
                    if (item is LongTag) data.processed.add(item.asLong)
                }
                return data
            }
        }
    }
}
