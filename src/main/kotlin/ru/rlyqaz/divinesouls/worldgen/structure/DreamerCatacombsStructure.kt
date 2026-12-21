package ru.rlyqaz.divinesouls.worldgen.structure

import com.mojang.serialization.MapCodec
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.RandomSource
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.StructureManager
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.StairBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.levelgen.structure.BoundingBox
import net.minecraft.world.level.levelgen.structure.Structure
import net.minecraft.world.level.levelgen.structure.StructurePiece
import net.minecraft.world.level.levelgen.structure.StructureType
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.block.custom.AlleyPortalBlock
import ru.rlyqaz.divinesouls.block.custom.DreamChestBlock
import ru.rlyqaz.divinesouls.block.custom.DreamChestBlockEntity
import java.util.Optional

/** DreamerCatacombsStructure — Структура Катакомб Сновидца с ареной, лабиринтом, сундуками и вратами Аллеи */
class DreamerCatacombsStructure(settings: StructureSettings) : Structure(settings) {
    companion object {
        val CODEC: MapCodec<DreamerCatacombsStructure> = simpleCodec(::DreamerCatacombsStructure)
        val LOOT_ID: net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "chests/dream_catacombs"))
    }

    override fun findGenerationPoint(context: GenerationContext): Optional<GenerationStub> {
        val chunkPos: ChunkPos = context.chunkPos()
        val baseX = chunkPos.middleBlockX
        val baseZ = chunkPos.middleBlockZ
        val gen = context.chunkGenerator()
        val ha = context.heightAccessor()
        val rs = context.randomState()

        val probes = listOf(
            -20 to 0, 20 to 0, 0 to -20, 0 to 26,
            -18 to -18, 18 to -18, -18 to 22, 18 to 22
        )

        var bestCenter: BlockPos? = null
        var bestSpread = Int.MAX_VALUE

        for (ox in -64..64 step 16) {
            for (oz in -64..64 step 16) {
                val x = baseX + ox
                val z = baseZ + oz
                val topY = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ha, rs)
                if (topY !in 68..108) continue

                var minH = topY
                var maxH = topY
                var ok = true
                for ((px, pz) in probes) {
                    val py = gen.getBaseHeight(x + px, z + pz, Heightmap.Types.WORLD_SURFACE_WG, ha, rs)
                    if (py < 60) {
                        ok = false
                        break
                    }
                    if (py < minH) minH = py
                    if (py > maxH) maxH = py
                }
                if (!ok) continue

                val spread = maxH - minH
                if (spread <= 12 && spread < bestSpread) {
                    bestSpread = spread
                    bestCenter = BlockPos(x, topY, z)
                }
            }
        }

        val center = bestCenter ?: return Optional.empty()
        return Optional.of(GenerationStub(center) { builder -> builder.addPiece(DreamerCatacombsPiece(center)) })
    }

    override fun type(): StructureType<*> = ModStructures.DREAMER_CATACOMBS.get()

    class DreamerCatacombsPiece : StructurePiece {
        private val center: BlockPos

        constructor(center: BlockPos) : super(
            ModStructures.DREAMER_CATACOMBS_PIECE.get(), 0,
            BoundingBox(center.x - 36, center.y - 24, center.z - 36, center.x + 36, center.y + 18, center.z + 36)
        ) {
            this.center = center
        }

        constructor(@Suppress("UNUSED_PARAMETER") ctx: StructurePieceSerializationContext, tag: net.minecraft.nbt.CompoundTag) : super(
            ModStructures.DREAMER_CATACOMBS_PIECE.get(), tag
        ) {
            this.center = BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"))
        }

        override fun addAdditionalSaveData(ctx: StructurePieceSerializationContext, tag: net.minecraft.nbt.CompoundTag) {
            tag.putInt("CX", center.x); tag.putInt("CY", center.y); tag.putInt("CZ", center.z)
        }

        override fun postProcess(
            level: WorldGenLevel, structureManager: StructureManager, generator: ChunkGenerator,
            random: RandomSource, box: BoundingBox, chunkPos: ChunkPos, pos: BlockPos
        ) {
            val bricks = ModBlocks.MIDNIGHT_BRICKS.get().defaultBlockState()
            val cracked = ModBlocks.CRACKED_MIDNIGHT_BRICKS.get().defaultBlockState()
            val chiseled = ModBlocks.CHISELED_MIDNIGHT_BRICKS.get().defaultBlockState()
            val slate = ModBlocks.POLISHED_MIDNIGHT_SLATE.get().defaultBlockState()
            val pillar = ModBlocks.MIDNIGHT_PILLAR.get().defaultBlockState()
            val stairs = ModBlocks.MIDNIGHT_BRICK_STAIRS.get().defaultBlockState()
            val soulAsh = ModBlocks.SOUL_ASH.get().defaultBlockState()
            val air = Blocks.AIR.defaultBlockState()
            val reinforced = ModBlocks.REINFORCED_DREAMSLATE.get().defaultBlockState()
            val seal = ModBlocks.DREAM_SEAL_BARRIER.get().defaultBlockState()
            val frame = ModBlocks.ALLEY_PORTAL_FRAME.get().defaultBlockState()

            fun put(p: BlockPos, state: BlockState) {
                if (box.isInside(p)) level.setBlock(p, state, 2)
            }
            fun brickVar(r: RandomSource): BlockState = when (r.nextInt(7)) {
                0 -> cracked; 1 -> chiseled; else -> bricks
            }

            // 1. НАЗЕМНАЯ КРУГЛАЯ АРЕНА СНОВИДЦА (R = 18) С КОЛЬЦЕВЫМ КАРНИЗОМ И ОТКРЫТЫМ НЕБОМ
            val radius = 18
            for (dx in -radius..radius) {
                for (dz in -radius..radius) {
                    val distSq = dx * dx + dz * dz
                    if (distSq > radius * radius) continue
                    for (depth in 1..4) put(center.offset(dx, -depth, dz), if (depth == 1) slate else bricks)
                    val isRim = distSq >= (radius - 2) * (radius - 2)
                    val isCross = dx == 0 || dz == 0
                    put(center.offset(dx, 0, dz), if (isRim || isCross) chiseled else slate)
                    for (y in 1..15) put(center.offset(dx, y, dz), air)
                }
            }
            val stairDown = stairs.setValue(StairBlock.FACING, Direction.NORTH)
            // Верхний кольцевой карниз по периметру колонн (R = 15..16, y = 11) вместо висящего блина в центре
            for (dx in -17..17) {
                for (dz in -17..17) {
                    val dSq = dx * dx + dz * dz
                    if (dSq in 225..265) {
                        put(center.offset(dx, 11, dz), slate)
                    }
                }
            }
            for (i in 0 until 12) {
                val angle = (i / 12.0) * Math.PI * 2.0
                val px = kotlin.math.round(kotlin.math.cos(angle) * 16.0).toInt()
                val pz = kotlin.math.round(kotlin.math.sin(angle) * 16.0).toInt()
                for (y in 1..11) put(center.offset(px, y, pz), if (y == 1 || y == 11) chiseled else pillar)
                put(center.offset(px, 12, pz), Blocks.SOUL_LANTERN.defaultBlockState())
            }
            for (dx in -1..1) for (dz in -1..1) put(center.offset(dx, 1, dz), chiseled)
            put(center.offset(0, 2, 0), ModBlocks.DREAMER_ALTAR.get().defaultBlockState())

            // 2. ЧИСТАЯ ЛЕСТНИЦА ВНИЗ НА ЮЖНОМ КРАЮ АРЕНЫ (полностью зашитые стены и аккуратный вход)
            for (dx in -2..2) {
                for (dz in 15..18) {
                    put(center.offset(dx, 0, dz), if (kotlin.math.abs(dx) == 2) chiseled else slate)
                    for (dy in 1..4) {
                        val isSidePillar = kotlin.math.abs(dx) == 2 && (dz == 15 || dz == 18)
                        val isSideWall = kotlin.math.abs(dx) == 2
                        val isRoof = dy == 4
                        val block = when {
                            isSidePillar -> if (dy == 4) chiseled else pillar
                            isRoof -> slate
                            isSideWall -> brickVar(random)
                            else -> air
                        }
                        put(center.offset(dx, dy, dz), block)
                    }
                }
            }
            for (step in 0..10) {
                val sz = 14 + step
                val sy = -step
                val maxWallY = if (sz <= 18) 3 else 0
                for (dx in -2..2) {
                    put(center.offset(dx, sy - 1, sz), slate)
                    for (y in sy..maxWallY) {
                        val pos = center.offset(dx, y, sz)
                        when {
                            kotlin.math.abs(dx) == 2 -> put(pos, brickVar(random))
                            y == maxWallY && sz > 18 -> put(pos, slate)
                            y == sy -> put(pos, stairDown)
                            y <= sy + 4 -> put(pos, air)
                            else -> put(pos, brickVar(random))
                        }
                    }
                }
            }
            // Закрываем торцевую стену лестничного колодца на z = 25 (от floorY до поверхности)
            for (dx in -2..2) {
                for (y in -11..0) {
                    put(center.offset(dx, y, 25), brickVar(random))
                }
            }

            // 3. РАНДОМИЗИРОВАННЫЙ ПОДЗЕМНЫЙ ЛАБИРИНТ (сетка 5x5 ячеек, каждая ячейка 5x5 блоков, floorY = -11)
            val floorY = -11
            val cellSize = 5
            val gridHalf = 2
            val baseOrigin = center.offset(0, floorY, 6)

            val detRng = java.util.Random(center.asLong() xor 0x5DEECE66DL)
            val visited = Array(5) { BooleanArray(5) }
            val openN = Array(5) { BooleanArray(5) }
            val openS = Array(5) { BooleanArray(5) }
            val openW = Array(5) { BooleanArray(5) }
            val openE = Array(5) { BooleanArray(5) }

            visited[2][0] = true
            visited[2][1] = true

            fun carveMaze(cx: Int, cz: Int) {
                visited[cx][cz] = true
                val dirs = mutableListOf(0, 1, 2, 3)
                dirs.shuffle(detRng)
                for (d in dirs) {
                    val nx = cx + if (d == 2) -1 else if (d == 3) 1 else 0
                    val nz = cz + if (d == 0) -1 else if (d == 1) 1 else 0
                    if (nx in 0..4 && nz in 0..4 && !visited[nx][nz]) {
                        when (d) {
                            0 -> { openN[cx][cz] = true; openS[nx][nz] = true }
                            1 -> { openS[cx][cz] = true; openN[nx][nz] = true }
                            2 -> { openW[cx][cz] = true; openE[nx][nz] = true }
                            3 -> { openE[cx][cz] = true; openW[nx][nz] = true }
                        }
                        carveMaze(nx, nz)
                    }
                }
            }
            carveMaze(2, 4)
            repeat(4) {
                val rx = detRng.nextInt(4)
                val rz = detRng.nextInt(4)
                if ((rx == 2 && rz <= 1) || (rx == 1 && rz <= 1)) {
                    // не пробиваем оболочку святилища врат
                } else if (detRng.nextBoolean()) {
                    openE[rx][rz] = true; openW[rx + 1][rz] = true
                } else {
                    openS[rx][rz] = true; openN[rx][rz + 1] = true
                }
            }
            openN[2][0] = true
            openS[2][1] = true; openN[2][2] = true

            for (gx in 0..4) {
                for (gz in 0..4) {
                    val cellCenter = baseOrigin.offset((gx - gridHalf) * cellSize, 0, (gz - gridHalf) * cellSize)
                    for (ox in -2..2) {
                        for (oz in -2..2) {
                            put(cellCenter.offset(ox, 0, oz), if (ox == 0 && oz == 0) chiseled else slate)
                            put(cellCenter.offset(ox, 5, oz), brickVar(random))
                            val isEdgeN = oz == -2; val isEdgeS = oz == 2
                            val isEdgeW = ox == -2; val isEdgeE = ox == 2
                            var isWall = isEdgeN || isEdgeS || isEdgeW || isEdgeE
                            if (isEdgeN && openN[gx][gz] && ox in -1..1) isWall = false
                            if (isEdgeS && openS[gx][gz] && ox in -1..1) isWall = false
                            if (isEdgeW && openW[gx][gz] && oz in -1..1) isWall = false
                            if (isEdgeE && openE[gx][gz] && oz in -1..1) isWall = false
                            for (y in 1..4) {
                                put(cellCenter.offset(ox, y, oz), if (isWall) brickVar(random) else air)
                            }
                        }
                    }
                    if ((gx + gz) % 2 == 0) {
                        put(cellCenter.offset(0, 4, 0), Blocks.SOUL_LANTERN.defaultBlockState())
                    }
                }
            }

            // Чистый переход от лестницы (z = 18..24) в южный вход лабиринта
            for (x in -1..1) {
                for (z in 18..24) {
                    put(center.offset(x, floorY, z), slate)
                    for (y in 1..4) put(center.offset(x, floorY + y, z), air)
                }
            }

            // 4. ЧЕТЫРЕ ОТДЕЛЬНЫЕ КОМНАТЫ-ТАЙНИКА С 4 ЗАПЕЧАТАННЫМИ СУНДУКАМИ СНОВ
            val treasureNodes = listOf(0 to 0, 4 to 0, 0 to 3, 4 to 3)
            val chestDirs = listOf(Direction.SOUTH, Direction.SOUTH, Direction.EAST, Direction.WEST)
            val keyChestIdx = java.util.Random(center.asLong() xor 0x1F83D9ABFB41BD6BL).nextInt(treasureNodes.size)
            for (idx in treasureNodes.indices) {
                val (tx, tz) = treasureNodes[idx]
                val roomPos = baseOrigin.offset((tx - gridHalf) * cellSize, 0, (tz - gridHalf) * cellSize)
                put(roomPos.offset(0, 1, 0), chiseled)
                val chestPos = roomPos.offset(0, 2, 0)
                if (box.isInside(chestPos)) {
                    level.setBlock(chestPos, ModBlocks.DREAM_CHEST.get().defaultBlockState().setValue(DreamChestBlock.FACING, chestDirs[idx]).setValue(DreamChestBlock.UNLOCKED, false), 2)
                    val be = level.getBlockEntity(chestPos)
                    if (be is DreamChestBlockEntity) {
                        be.setLootTable(LOOT_ID, random.nextLong())
                        if (idx == keyChestIdx) {
                            be.setItem(13, net.minecraft.world.item.ItemStack(ru.rlyqaz.divinesouls.item.ModItems.ASTRAL_KEY.get(), 1))
                        }
                    }
                }
                put(roomPos.offset(-1, 1, -1), soulAsh); put(roomPos.offset(-1, 2, -1), Blocks.SOUL_FIRE.defaultBlockState())
                put(roomPos.offset(1, 1, 1), soulAsh); put(roomPos.offset(1, 2, 1), Blocks.SOUL_FIRE.defaultBlockState())
            }

            // 5. ЗАПЕЧАТАННОЕ СВЯТИЛИЩЕ ВРАТ ФИНАЛЬНОЙ АЛЛЕИ В ОБОЛОЧКЕ ИЗ REINFORCED DREAMSLATE
            val sanctumCenter = center.offset(0, floorY, -11)
            for (dx in -4..4) {
                for (dz in -4..4) {
                    for (dy in 0..6) {
                        val p = sanctumCenter.offset(dx, dy, dz)
                        val isOuterShell = kotlin.math.abs(dx) == 4 || kotlin.math.abs(dz) == 4 || dy == 0 || dy == 6
                        val isEntrance = dz == 4 && dx in -1..1 && dy in 1..3
                        when {
                            isEntrance -> put(p, seal)
                            isOuterShell -> put(p, reinforced)
                            else -> put(p, air)
                        }
                    }
                }
            }
            for (fx in -2..2) {
                put(sanctumCenter.offset(fx, 1, -2), frame)
                put(sanctumCenter.offset(fx, 5, -2), frame)
            }
            for (fy in 2..4) {
                put(sanctumCenter.offset(-2, fy, -2), frame)
                put(sanctumCenter.offset(2, fy, -2), frame)
                for (fx in -1..1) put(sanctumCenter.offset(fx, fy, -2), air)
            }
            put(sanctumCenter.offset(-3, 1, 1), soulAsh); put(sanctumCenter.offset(-3, 2, 1), Blocks.SOUL_FIRE.defaultBlockState())
            put(sanctumCenter.offset(3, 1, 1), soulAsh); put(sanctumCenter.offset(3, 2, 1), Blocks.SOUL_FIRE.defaultBlockState())
        }
    }
}
