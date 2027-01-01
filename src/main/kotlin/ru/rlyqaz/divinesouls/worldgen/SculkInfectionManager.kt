package ru.rlyqaz.divinesouls.worldgen

import net.minecraft.ChatFormatting
import net.minecraft.commands.Commands
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.BlockTags
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.boss.enderdragon.EnderDragon
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.LeavesBlock
import net.minecraft.world.level.block.RotatedPillarBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.chunk.LevelChunk
import net.minecraft.world.level.levelgen.Heightmap
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.event.RegisterCommandsEvent
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent
import net.neoforged.neoforge.event.level.ChunkEvent
import net.neoforged.neoforge.event.tick.LevelTickEvent
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.mana.ModAttachments
import kotlin.math.cos
import kotlin.math.sin

/** SculkInfectionManager — Заражение поверхности Верхнего мира скалком после перехода в Хардмод */
object SculkInfectionManager {

    private const val SPAWN_SAFE_RADIUS_SQ = 220.0 * 220.0
    private val pendingChunks = ArrayDeque<ChunkPos>()

    private fun isWorldHardmode(level: ServerLevel): Boolean {
        val endLevel = level.server.getLevel(Level.END)
        return endLevel?.dragonFight?.hasPreviouslyKilledDragon() ?: false
    }

    fun isSculkInfectedSurface(level: ServerLevel, pos: BlockPos): Boolean {
        val below = level.getBlockState(pos.below())
        if (below.`is`(ModBlocks.SCULK_GRASS_BLOCK.get()) || below.`is`(Blocks.SCULK)) return true
        return isSculkBiomeAt(level, pos.x, pos.z)
    }

    private fun isProtectedBiome(holder: net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>): Boolean {
        return holder.`is`(net.minecraft.tags.BiomeTags.IS_JUNGLE) ||
            holder.`is`(net.minecraft.world.level.biome.Biomes.PLAINS) ||
            holder.`is`(net.minecraft.world.level.biome.Biomes.SUNFLOWER_PLAINS) ||
            holder.`is`(net.minecraft.world.level.biome.Biomes.MEADOW) ||
            holder.`is`(net.minecraft.world.level.biome.Biomes.SWAMP) ||
            holder.`is`(net.minecraft.world.level.biome.Biomes.MANGROVE_SWAMP) ||
            holder.`is`(net.minecraft.world.level.biome.Biomes.DARK_FOREST)
    }

    fun isSculkBiomeAt(level: ServerLevel, blockX: Int, blockZ: Int): Boolean {
        // 1. Сначала быстрая математика (0 обращений к миру и биомам!)
        if (!isSculkBiomeAt(level.seed, blockX, blockZ)) return false

        val spawn = level.sharedSpawnPos
        val dx = (blockX - spawn.x).toDouble()
        val dz = (blockZ - spawn.z).toDouble()
        if (dx * dx + dz * dz < SPAWN_SAFE_RADIUS_SQ) return false

        // 2. Быстрая проверка по 4x4 сетке биомов на уровне поверхности (без getHeight, чтобы не блокировать генерацию чанков!)
        val qx = (blockX shr 2) shl 2
        val qz = (blockZ shr 2) shl 2
        return !isProtectedBiome(level.getBiome(BlockPos(qx, level.seaLevel + 24, qz)))
    }

    /**
     * Детерминированный 2D-шум: определяет, попадает ли колонка (blockX, blockZ) в скалк-биом.
     */
    fun getSculkNoise(seed: Long, blockX: Int, blockZ: Int): Double {
        val seedOffset = ((seed xor 0x5DEECE66DL) % 100000L).toDouble() * 0.05
        val x = blockX.toDouble() * 0.0075 + seedOffset
        val z = blockZ.toDouble() * 0.0075 - seedOffset

        val wave1 = sin(x) * cos(z)
        val wave2 = sin(x * 2.15 + 1.3) * sin(z * 1.95 - 0.8) * 0.45
        val wave3 = cos(x * 4.3 - z * 3.7) * 0.2
        return wave1 + wave2 + wave3
    }

    fun isSculkBiomeAt(seed: Long, blockX: Int, blockZ: Int): Boolean {
        return getSculkNoise(seed, blockX, blockZ) in 0.68..10.0
    }

    private fun getBorderHash(seed: Long, x: Int, y: Int, z: Int): Double {
        var h = (seed xor (x.toLong() * 341873128712L) xor (z.toLong() * 132897987541L) xor (y.toLong() * 42317861L)) and 0x7FFFFFFFL
        h = ((h xor (h ushr 16)) * 73244475L) and 0x7FFFFFFFL
        h = ((h xor (h ushr 15)) * 668265263L) and 0x7FFFFFFFL
        return ((h xor (h ushr 16)) and 0xFFFFL).toDouble() / 65535.0
    }

    private fun distanceToSculkCore(level: ServerLevel, x: Int, z: Int): Int {
        for (r in 1..4) {
            val rSq = r * r
            for (dx in -r..r) {
                for (dz in -r..r) {
                    val dSq = dx * dx + dz * dz
                    if (dSq in 1..rSq && isSculkBiomeAt(level, x + dx, z + dz)) {
                        return r
                    }
                }
            }
        }
        return 0
    }

    private fun getLoadedBlockState(level: ServerLevel, chunk: LevelChunk, pos: BlockPos): BlockState? {
        val cx = pos.x shr 4
        val cz = pos.z shr 4
        val targetChunk = if (cx == chunk.pos.x && cz == chunk.pos.z) chunk else level.chunkSource.getChunkNow(cx, cz)
        return targetChunk?.getBlockState(pos)
    }

    private fun tryAttachMultifaceVein(
        level: ServerLevel,
        chunk: LevelChunk,
        pos: BlockPos
    ): Boolean {
        val state = chunk.getBlockState(pos)
        val isDoubleUpper = state.hasProperty(net.minecraft.world.level.block.DoublePlantBlock.HALF) &&
            state.getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER
        if (isDoubleUpper) return false

        val canReplace = state.isAir || isReplaceableFoliage(state) || state.`is`(BlockTags.FLOWERS)
        if (!canReplace) return false

        var veinState = Blocks.SCULK_VEIN.defaultBlockState()
        var attached = false

        for (dir in net.minecraft.core.Direction.entries) {
            val adjPos = pos.relative(dir)
            val adjState = getLoadedBlockState(level, chunk, adjPos) ?: continue
            if (adjState.`is`(ModBlocks.SCULK_GRASS_BLOCK.get()) ||
                adjState.`is`(Blocks.SCULK) ||
                adjState.`is`(Blocks.SCULK_VEIN) ||
                adjState.`is`(Blocks.CACTUS)
            ) continue

            val sturdy = adjState.isFaceSturdy(level, adjPos, dir.opposite) || adjState.`is`(BlockTags.LEAVES)
            if (sturdy) {
                veinState = veinState.setValue(net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(dir), true)
                attached = true
            }
        }

        if (!attached) return false

        if (state.hasProperty(net.minecraft.world.level.block.DoublePlantBlock.HALF)) {
            val topPos = pos.above()
            val topState = chunk.getBlockState(topPos)
            if (topState.hasProperty(net.minecraft.world.level.block.DoublePlantBlock.HALF)) {
                chunk.setBlockState(topPos, Blocks.AIR.defaultBlockState(), false)
                level.chunkSource.blockChanged(topPos.immutable())
            }
        }

        chunk.setBlockState(pos, veinState, false)
        level.chunkSource.blockChanged(pos.immutable())
        return true
    }

    @SubscribeEvent
    fun onChunkLoad(event: ChunkEvent.Load) {
        val level = event.level as? ServerLevel ?: return
        if (level.dimension() != Level.OVERWORLD) return
        if (!isWorldHardmode(level)) return

        val chunk = event.chunk as? LevelChunk ?: return
        val attachment = ModAttachments.SCULK_CHECKED.get()
        if (chunk.getData(attachment)) return
        if (!pendingChunks.contains(chunk.pos)) {
            pendingChunks.addLast(chunk.pos)
        }
    }

    @SubscribeEvent
    fun onLevelTick(event: LevelTickEvent.Post) {
        val level = event.level as? ServerLevel ?: return
        if (level.dimension() != Level.OVERWORLD) return

        if (isWorldHardmode(level)) {
            if (level.gameTime % 40L == 0L) {
                infectLoadedChunksAroundPlayers(level)
            }
            if (level.gameTime % 140L == 0L) {
                trySpawnSurfaceSculkHunters(level)
            }
        }

        if (pendingChunks.isEmpty()) return

        var processed = 0
        var deferred = 0
        val maxCheck = pendingChunks.size
        val attachment = ModAttachments.SCULK_CHECKED.get()
        while (pendingChunks.isNotEmpty() && processed in 0..2 && deferred in 0..maxCheck) {
            val pos = pendingChunks.removeFirst()
            val chunk = level.chunkSource.getChunkNow(pos.x, pos.z)
            if (chunk != null) {
                if (!chunk.getData(attachment)) {
                    infectChunkSurface(level, chunk)
                    chunk.setData(attachment, true)
                    chunk.isUnsaved = true
                }
                processed++
            } else {
                pendingChunks.addLast(pos)
                deferred++
            }
        }
    }

    @SubscribeEvent
    fun onDragonDeath(event: LivingDeathEvent) {
        if (event.entity !is EnderDragon) return
        val serverLevel = event.entity.level() as? ServerLevel ?: return
        val overworld = serverLevel.server.overworld()

        serverLevel.server.execute {
            infectLoadedChunksAroundPlayers(overworld)
        }
    }

    fun infectLoadedChunksAroundPlayers(level: ServerLevel) {
        if (level.dimension() != Level.OVERWORLD) return
        val attachment = ModAttachments.SCULK_CHECKED.get()

        for (player in level.players()) {
            val centerChunk = player.chunkPosition()
            for (dx in -12..12) {
                for (dz in -12..12) {
                    val cx = centerChunk.x + dx
                    val cz = centerChunk.z + dz
                    val chunk = level.chunkSource.getChunkNow(cx, cz) ?: continue
                    if (!chunk.getData(attachment) && !pendingChunks.contains(chunk.pos)) {
                        pendingChunks.addLast(chunk.pos)
                    }
                }
            }
        }
    }

    private fun infectChunkSurface(level: ServerLevel, chunk: LevelChunk) {
        val seed = level.seed
        val chunkPos: ChunkPos = chunk.pos
        val startX = chunkPos.minBlockX
        val startZ = chunkPos.minBlockZ
        val mutablePos = BlockPos.MutableBlockPos()
        var changedAny = false

        val spawnPos = level.sharedSpawnPos
        for (localX in 0..15) {
            val worldX = startX + localX
            for (localZ in 0..15) {
                val worldZ = startZ + localZ
                val sdx = (worldX - spawnPos.x).toDouble()
                val sdz = (worldZ - spawnPos.z).toDouble()
                if (sdx * sdx + sdz * sdz in 0.0..SPAWN_SAFE_RADIUS_SQ) continue

                val noise = getSculkNoise(seed, worldX, worldZ)

                val isCore = isSculkBiomeAt(level, worldX, worldZ)

                // Равномерная кайма в 1-4 блока по реальной дистанции от края скалка (в том числе по опушке защищённых джунглей)
                if (!isCore) {
                    val dist = distanceToSculkCore(level, worldX, worldZ)
                    if (dist in 1..4) {
                        val chance = when (dist) {
                            1 -> 0.78
                            2 -> 0.54
                            3 -> 0.30
                            else -> 0.14
                        }
                        val groundY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, localX, localZ) + 1
                        val topWithLeaves = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, localX, localZ) + 1
                        val minY = (groundY - 2).coerceAtLeast(level.minBuildHeight + 2)
                        val maxY = (topWithLeaves + 1).coerceAtMost(level.maxBuildHeight - 2)
                        for (vy in minY..maxY) {
                            val h = getBorderHash(seed, worldX, vy, worldZ)
                            if (h in 0.0..chance) {
                                mutablePos.set(worldX, vy, worldZ)
                                if (tryAttachMultifaceVein(level, chunk, mutablePos)) {
                                    changedAny = true
                                }
                            }
                        }
                    }
                    continue
                }

                if (!isCore) continue

                val topY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, localX, localZ)
                val minScanY = (topY - 32).coerceAtLeast(level.minBuildHeight + 1)
                val maxScanY = (topY + 32).coerceAtMost(level.maxBuildHeight - 1)

                var dirtConvertedCount = 0
                var barrenConvertedCount = 0

                for (y in maxScanY downTo minScanY) {
                    mutablePos.set(worldX, y, worldZ)
                    val state = chunk.getBlockState(mutablePos)
                    if (state.isAir) continue

                    // 1. Листва деревьев -> Скалковая листва
                    if (state.`is`(BlockTags.LEAVES)) {
                        var newLeaves = ModBlocks.SCULK_LEAVES.get().defaultBlockState()
                        if (state.hasProperty(LeavesBlock.DISTANCE) && newLeaves.hasProperty(LeavesBlock.DISTANCE)) {
                            newLeaves = newLeaves.setValue(LeavesBlock.DISTANCE, state.getValue(LeavesBlock.DISTANCE))
                        }
                        if (state.hasProperty(LeavesBlock.PERSISTENT) && newLeaves.hasProperty(LeavesBlock.PERSISTENT)) {
                            newLeaves = newLeaves.setValue(LeavesBlock.PERSISTENT, state.getValue(LeavesBlock.PERSISTENT))
                        }
                        level.setBlock(mutablePos, newLeaves, 3)
                        changedAny = true
                        continue
                    }

                    // 1.5. Лианы -> Ванильные скалковые жилы (minecraft:sculk_vein)
                    if (state.`is`(Blocks.VINE)) {
                        var veinState = Blocks.SCULK_VEIN.defaultBlockState()
                        var hasSupport = false
                        val dirs = listOf(
                            net.minecraft.core.Direction.UP,
                            net.minecraft.core.Direction.NORTH,
                            net.minecraft.core.Direction.EAST,
                            net.minecraft.core.Direction.SOUTH,
                            net.minecraft.core.Direction.WEST
                        )
                        for (dir in dirs) {
                            val vineProp = net.minecraft.world.level.block.VineBlock.getPropertyForFace(dir)
                            val veinProp = net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(dir)
                            if (state.getValue(vineProp)) {
                                veinState = veinState.setValue(veinProp, true)
                                hasSupport = true
                            }
                        }
                        chunk.setBlockState(
                            mutablePos,
                            if (hasSupport) veinState else Blocks.AIR.defaultBlockState(),
                            false
                        )
                        level.chunkSource.blockChanged(mutablePos.immutable())
                        changedAny = true
                        continue
                    }

                    // 2. Брёвна деревьев и кактусы -> Скалковые брёвна / столбы скалка
                    if (state.`is`(BlockTags.LOGS)) {
                        var newLog = ModBlocks.SCULK_LOG.get().defaultBlockState()
                        if (state.hasProperty(RotatedPillarBlock.AXIS) && newLog.hasProperty(RotatedPillarBlock.AXIS)) {
                            newLog = newLog.setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS))
                        }
                        level.setBlock(mutablePos, newLog, 3)
                        changedAny = true
                        continue
                    }

                    // 3. Цветы -> Скалковый цветок
                    if (state.`is`(BlockTags.FLOWERS)) {
                        val isUpperHalf = state.hasProperty(net.minecraft.world.level.block.DoublePlantBlock.HALF) &&
                                state.getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER
                        val replacement = if (isUpperHalf) Blocks.AIR.defaultBlockState() else ModBlocks.SCULK_FLOWER.get().defaultBlockState()
                        level.setBlock(mutablePos, replacement, 3)
                        changedAny = true
                        continue
                    }

                    // 4. Трава, папоротники, кусты и подводная растительность -> Скалковая трава
                    if (state.`is`(Blocks.SEAGRASS)) {
                        val waterGrass = ModBlocks.SCULK_GRASS.get().defaultBlockState()
                            .setValue(ru.rlyqaz.divinesouls.block.custom.SculkTallGrassBlock.WATERLOGGED, true)
                        chunk.setBlockState(mutablePos, waterGrass, false)
                        level.chunkSource.blockChanged(mutablePos.immutable())
                        changedAny = true
                        continue
                    }
                    if (state.`is`(Blocks.TALL_SEAGRASS)) {
                        val isUpperHalf = state.hasProperty(net.minecraft.world.level.block.DoublePlantBlock.HALF) &&
                                state.getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER
                        val replacement = if (isUpperHalf) Blocks.WATER.defaultBlockState() else ModBlocks.SCULK_GRASS.get().defaultBlockState()
                            .setValue(ru.rlyqaz.divinesouls.block.custom.SculkTallGrassBlock.WATERLOGGED, true)
                        chunk.setBlockState(mutablePos, replacement, false)
                        level.chunkSource.blockChanged(mutablePos.immutable())
                        changedAny = true
                        continue
                    }
                    if (state.`is`(Blocks.KELP) || state.`is`(Blocks.KELP_PLANT)) {
                        val belowState = chunk.getBlockState(mutablePos.below())
                        val isBottom = !belowState.`is`(Blocks.KELP) && !belowState.`is`(Blocks.KELP_PLANT)
                        val replacement = if (isBottom) ModBlocks.SCULK_GRASS.get().defaultBlockState()
                            .setValue(ru.rlyqaz.divinesouls.block.custom.SculkTallGrassBlock.WATERLOGGED, true) else Blocks.WATER.defaultBlockState()
                        chunk.setBlockState(mutablePos, replacement, false)
                        level.chunkSource.blockChanged(mutablePos.immutable())
                        changedAny = true
                        continue
                    }
                    if (isReplaceableFoliage(state)) {
                        val isUpperHalf = state.hasProperty(net.minecraft.world.level.block.DoublePlantBlock.HALF) &&
                                state.getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER
                        val replacement = if (isUpperHalf) Blocks.AIR.defaultBlockState() else ModBlocks.SCULK_GRASS.get().defaultBlockState()
                        chunk.setBlockState(mutablePos, replacement, false)
                        level.chunkSource.blockChanged(mutablePos.immutable())
                        changedAny = true
                        continue
                    }

                    // 5. Верхний дёрн -> Скалковый дёрн
                    if (state.`is`(Blocks.GRASS_BLOCK) || state.`is`(Blocks.PODZOL) || state.`is`(Blocks.MYCELIUM)) {
                        level.setBlock(mutablePos, ModBlocks.SCULK_GRASS_BLOCK.get().defaultBlockState(), 3)
                        dirtConvertedCount = 0
                        changedAny = true
                        continue
                    }

                    // 6. До 3 блоков земли под дёрном -> Ванильный блок скалка (minecraft:sculk)
                    if (state.`is`(Blocks.DIRT) || state.`is`(Blocks.COARSE_DIRT) || state.`is`(Blocks.ROOTED_DIRT)) {
                        if (dirtConvertedCount in 0..2) {
                            level.setBlock(mutablePos, Blocks.SCULK.defaultBlockState(), 3)
                            dirtConvertedCount++
                            changedAny = true
                        } else {
                            break
                        }
                        continue
                    }

                    // 7. Пустыни, пустоши и голые скалы (песок, песчаник, терракота, камень, гравий) -> Ванильный блок скалка до 3 блоков вглубь
                    if (isBarrenSurfaceBlock(state)) {
                        if (barrenConvertedCount in 0..2) {
                            level.setBlock(mutablePos, Blocks.SCULK.defaultBlockState(), 3)
                            barrenConvertedCount++
                            changedAny = true
                        } else {
                            break
                        }
                        continue
                    }
                    if (state.isSolidRender(chunk, mutablePos)) {
                        break
                    }
                }
            }
        }
        if (changedAny) {
            chunk.isUnsaved = true
        }
    }

    private fun isBarrenSurfaceBlock(state: BlockState): Boolean {
        return state.`is`(BlockTags.SAND) ||
                state.`is`(BlockTags.TERRACOTTA) ||
                state.`is`(BlockTags.BASE_STONE_OVERWORLD) ||
                state.`is`(Blocks.SANDSTONE) ||
                state.`is`(Blocks.RED_SANDSTONE) ||
                state.`is`(Blocks.GRAVEL) ||
                state.`is`(Blocks.CLAY)
    }

    private fun isReplaceableFoliage(state: BlockState): Boolean {
        return state.`is`(Blocks.SHORT_GRASS) ||
                state.`is`(Blocks.TALL_GRASS) ||
                state.`is`(Blocks.FERN) ||
                state.`is`(Blocks.LARGE_FERN) ||
                state.`is`(Blocks.DEAD_BUSH) ||
                state.`is`(Blocks.SWEET_BERRY_BUSH)
    }

    @SubscribeEvent
    fun onRegisterCommands(event: RegisterCommandsEvent) {
        event.dispatcher.register(
            Commands.literal("findsculk")
                .requires { it.hasPermission(2) }
                .executes { ctx ->
                    val source = ctx.source
                    val level = source.level

                    if (!isWorldHardmode(level)) {
                        source.sendFailure(Component.literal("Hardmode is not active yet (defeat the Ender Dragon first)"))
                        return@executes 0
                    }

                    val startPos = BlockPos.containing(source.position)
                    val seed = level.seed
                    val generator = level.chunkSource.generator
                    val randomState = level.chunkSource.randomState()
                    var foundPos: BlockPos? = null

                    search@ for (radius in 64..4000 step 64) {
                        for (dx in -radius..radius step 64) {
                            for (dz in listOf(-radius, radius)) {
                                val checkX = startPos.x + dx
                                val checkZ = startPos.z + dz
                                if (isSculkBiomeAt(level, checkX, checkZ)) {
                                    val surfaceY = generator.getBaseHeight(
                                        checkX, checkZ, Heightmap.Types.WORLD_SURFACE_WG, level, randomState
                                    )
                                    if (surfaceY > level.seaLevel + 1) {
                                        foundPos = BlockPos(checkX, surfaceY + 2, checkZ)
                                        break@search
                                    }
                                }
                            }
                        }
                        for (dz in -radius..radius step 64) {
                            for (dx in listOf(-radius, radius)) {
                                val checkX = startPos.x + dx
                                val checkZ = startPos.z + dz
                                if (isSculkBiomeAt(level, checkX, checkZ)) {
                                    val surfaceY = generator.getBaseHeight(
                                        checkX, checkZ, Heightmap.Types.WORLD_SURFACE_WG, level, randomState
                                    )
                                    if (surfaceY > level.seaLevel + 1) {
                                        foundPos = BlockPos(checkX, surfaceY + 2, checkZ)
                                        break@search
                                    }
                                }
                            }
                        }
                    }

                    if (foundPos != null) {
                        val tpCmd = "/tp @s ${foundPos.x} ${foundPos.y} ${foundPos.z}"
                        val msg = Component.literal(
                            "Nearest Sculk Biome: [${foundPos.x}, ${foundPos.y}, ${foundPos.z}] (click to teleport)"
                        ).withStyle { style ->
                            style.withColor(ChatFormatting.AQUA)
                                .withClickEvent(ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, tpCmd))
                        }
                        source.sendSuccess({ msg }, false)
                    } else {
                        source.sendFailure(Component.literal("No dry-land Sculk biome found within 4000 blocks"))
                    }
                    1
                }
        )

    }

    @SubscribeEvent
    fun onNaturalSpawnCheck(event: MobSpawnEvent.PositionCheck) {
        if (event.spawnType != MobSpawnType.NATURAL &&
            event.spawnType != MobSpawnType.CHUNK_GENERATION
        ) return

        val serverLevel = event.level.level
        if (serverLevel.dimension() != Level.OVERWORLD) return
        if (!isWorldHardmode(serverLevel)) return

        val x = net.minecraft.util.Mth.floor(event.x)
        val z = net.minecraft.util.Mth.floor(event.z)
        if (!isSculkBiomeAt(serverLevel, x, z)) return

        val namespace = BuiltInRegistries.ENTITY_TYPE.getKey(event.entity.type).namespace
        if (namespace == "minecraft") {
            event.result = MobSpawnEvent.PositionCheck.Result.FAIL
        }
    }

    @SubscribeEvent
    fun onBlockBreakSmartSculkVein(event: net.neoforged.neoforge.event.level.BlockEvent.BreakEvent) {
        val level = event.level as? ServerLevel ?: return
        val brokenPos = event.pos

        val horizDirs = listOf(
            net.minecraft.core.Direction.NORTH,
            net.minecraft.core.Direction.SOUTH,
            net.minecraft.core.Direction.EAST,
            net.minecraft.core.Direction.WEST
        )

        // 1. Если игрок сломал ствол/стену СБОКУ от sculk_vein — проверяем все 4 соседние жилы:
        // если над соседней жилой висит другая sculk_vein, сохраняем нижнюю жилу висеть в воздухе!
        for (dir in horizDirs) {
            val veinPos = brokenPos.relative(dir)
            val veinState = level.getBlockState(veinPos)
            if (!veinState.`is`(Blocks.SCULK_VEIN)) continue

            val aboveState = level.getBlockState(veinPos.above())
            if (aboveState.`is`(Blocks.SCULK_VEIN)) {
                // На следующем тике (после того как ваниль попробует её снести) возвращаем висящий сегмент на место
                val savedState = veinState
                level.server.execute {
                    if (level.getBlockState(veinPos).isAir && level.getBlockState(veinPos.above()).`is`(Blocks.SCULK_VEIN)) {
                        level.setBlock(veinPos, savedState, 3)
                    }
                }
            }
        }

        // 2. Если сломали саму верхнюю sculk_vein (или опору над гирляндой) — каскадно осыпаем висящий хвост вниз
        var cursor = brokenPos.below()
        while (level.getBlockState(cursor).`is`(Blocks.SCULK_VEIN)) {
            var hasSideAnchor = false
            for (dir in horizDirs) {
                val neighborPos = cursor.relative(dir)
                if (neighborPos == brokenPos) continue
                val neighborState = level.getBlockState(neighborPos)
                if (!neighborState.isAir &&
                    !neighborState.`is`(Blocks.SCULK_VEIN) &&
                    neighborState.fluidState.isEmpty
                ) {
                    hasSideAnchor = true
                    break
                }
            }

            if (hasSideAnchor) break

            val belowState = level.getBlockState(cursor.below())
            val hasFloor = !belowState.isAir &&
                    !belowState.`is`(Blocks.SCULK_VEIN) &&
                    belowState.fluidState.isEmpty

            if (hasFloor) {
                val floorVein = Blocks.SCULK_VEIN.defaultBlockState()
                    .setValue(
                        net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(net.minecraft.core.Direction.DOWN),
                        true
                    )
                level.setBlock(cursor, floorVein, 3)
                break
            }

            level.destroyBlock(cursor, false)
            cursor = cursor.below()
        }
    }

    private fun trySpawnSurfaceSculkHunters(level: ServerLevel) {
        if (level.difficulty == net.minecraft.world.Difficulty.PEACEFUL) return
        for (player in level.players()) {
            if (player.isSpectator) continue
            val rnd = level.random
            val ang = rnd.nextDouble() * Math.PI * 2.0
            val dist = 18.0 + rnd.nextDouble() * 16.0
            val tx = net.minecraft.util.Mth.floor(player.x + cos(ang) * dist)
            val tz = net.minecraft.util.Mth.floor(player.z + sin(ang) * dist)
            if (!level.hasChunk(tx shr 4, tz shr 4)) continue

            val topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz)
            val spawnPos = BlockPos(tx, topY, tz)
            if (!level.canSeeSky(spawnPos) || !level.getBlockState(spawnPos).isAir) continue
            if (!isSculkInfectedSurface(level, spawnPos)) continue

            val area = net.minecraft.world.phys.AABB(spawnPos).inflate(42.0)
            // 58% шанс на Охотника (до 2 на зону), 42% шанс на Ползуна (до 2 на зону)
            if (rnd.nextFloat() < 0.58f) {
                val stalkers = level.getEntitiesOfClass(ru.rlyqaz.divinesouls.entity.custom.SculkStalkerEntity::class.java, area)
                if (stalkers.size < 2) {
                    val mob = ru.rlyqaz.divinesouls.entity.ModEntities.SCULK_STALKER.get().create(level) ?: continue
                    mob.moveTo(tx + 0.5, topY.toDouble(), tz + 0.5, rnd.nextFloat() * 360.0f, 0.0f)
                    net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(
                        mob, level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.NATURAL, null
                    )
                    level.addFreshEntity(mob)
                }
            } else {
                val crawlers = level.getEntitiesOfClass(ru.rlyqaz.divinesouls.entity.custom.SculkCrawlerEntity::class.java, area)
                if (crawlers.size < 2) {
                    val mob = ru.rlyqaz.divinesouls.entity.ModEntities.SCULK_CRAWLER.get().create(level) ?: continue
                    mob.moveTo(tx + 0.5, topY.toDouble(), tz + 0.5, rnd.nextFloat() * 360.0f, 0.0f)
                    net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(
                        mob, level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.NATURAL, null
                    )
                    level.addFreshEntity(mob)
                }
            }
        }
    }
}
