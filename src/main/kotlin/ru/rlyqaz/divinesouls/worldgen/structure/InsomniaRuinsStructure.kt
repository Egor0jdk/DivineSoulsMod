package ru.rlyqaz.divinesouls.worldgen.structure

import com.mojang.serialization.MapCodec
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.RandomSource
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.StructureManager
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.ChestBlock
import net.minecraft.world.level.block.LeavesBlock
import net.minecraft.world.level.block.RotatedPillarBlock
import net.minecraft.world.level.block.SlabBlock
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.SlabType
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.levelgen.structure.BoundingBox
import net.minecraft.world.level.levelgen.structure.Structure
import net.minecraft.world.level.levelgen.structure.StructurePiece
import net.minecraft.world.level.levelgen.structure.StructureType
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder
import net.minecraft.world.level.storage.loot.LootTable
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import java.util.Optional
import kotlin.math.abs

/** InsomniaRuinsStructure — Структура древних руин с лутом в Инсомнии */
class InsomniaRuinsStructure(settings: StructureSettings) : Structure(settings) {
    companion object {
        val CODEC: MapCodec<InsomniaRuinsStructure> = simpleCodec(::InsomniaRuinsStructure)
        val RUINS_LOOT: ResourceKey<LootTable> = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "chests/insomnia_ruins")
        )
    }

    override fun findGenerationPoint(context: GenerationContext): Optional<GenerationStub> {
        val bx = context.chunkPos().middleBlockX
        val bz = context.chunkPos().middleBlockZ
        val gen = context.chunkGenerator()
        val heightAccessor = context.heightAccessor()
        val randomState = context.randomState()

        val groundY = gen.getFirstOccupiedHeight(bx, bz, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
        if (groundY < 62 || groundY > 118) return Optional.empty()

        val probes = listOf(
            Pair(6, 0), Pair(-6, 0), Pair(0, 6), Pair(0, -6),
            Pair(4, 4), Pair(-4, 4), Pair(4, -4), Pair(-4, -4)
        )
        for ((ox, oz) in probes) {
            val py = gen.getFirstOccupiedHeight(bx + ox, bz + oz, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
            if (abs(py - groundY) > 4) return Optional.empty()
        }

        val variant = context.random().nextInt(3)
        val rot = context.random().nextInt(4)
        val center = BlockPos(bx, groundY, bz)

        return Optional.of(
            GenerationStub(center) { builder: StructurePiecesBuilder ->
                builder.addPiece(Piece(center, variant, rot))
            }
        )
    }

    override fun type(): StructureType<*> = ModStructures.INSOMNIA_RUINS.get()

    class Piece : StructurePiece {
        private val center: BlockPos
        private val variant: Int
        private val rot: Int

        constructor(center: BlockPos, variant: Int, rot: Int) : super(
            ModStructures.INSOMNIA_RUINS_PIECE.get(),
            0,
            BoundingBox(
                center.x - 14, center.y - 6, center.z - 14,
                center.x + 14, center.y + 18, center.z + 14
            )
        ) {
            this.center = center
            this.variant = variant
            this.rot = rot
        }

        constructor(@Suppress("UNUSED_PARAMETER") context: StructurePieceSerializationContext, tag: CompoundTag) : super(
            ModStructures.INSOMNIA_RUINS_PIECE.get(),
            tag
        ) {
            this.center = BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"))
            this.variant = tag.getInt("Var")
            this.rot = tag.getInt("Rot")
        }

        override fun addAdditionalSaveData(context: StructurePieceSerializationContext, tag: CompoundTag) {
            tag.putInt("CX", center.x)
            tag.putInt("CY", center.y)
            tag.putInt("CZ", center.z)
            tag.putInt("Var", variant)
            tag.putInt("Rot", rot)
        }
        override fun postProcess(
            level: WorldGenLevel,
            structureManager: StructureManager,
            generator: ChunkGenerator,
            random: RandomSource,
            box: BoundingBox,
            chunkPos: ChunkPos,
            pivot: BlockPos
        ) {
            val biome = level.getBiome(center)
            val deadGloomKey = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "dead_gloom"))
            val alleyKey = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "twilight_alley"))
            val isDeadGloom = biome.`is`(deadGloomKey)
            val isAlley = biome.`is`(alleyKey)

            val bricks = ModBlocks.MIDNIGHT_BRICKS.get().defaultBlockState()
            val cracked = ModBlocks.CRACKED_MIDNIGHT_BRICKS.get().defaultBlockState()
            val chiseled = ModBlocks.CHISELED_MIDNIGHT_BRICKS.get().defaultBlockState()
            val polishedSlate = ModBlocks.POLISHED_MIDNIGHT_SLATE.get().defaultBlockState()
            val pillarY = ModBlocks.MIDNIGHT_PILLAR.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y)
            val wall = ModBlocks.MIDNIGHT_BRICK_WALL.get().defaultBlockState()
            val slabBot = ModBlocks.MIDNIGHT_BRICK_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM)
            val slabTop = ModBlocks.MIDNIGHT_BRICK_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP)
            val soulAsh = ModBlocks.SOUL_ASH.get().defaultBlockState()
            val charredLog = ModBlocks.CHARRED_LOG.get().defaultBlockState()
            val leaves = ModBlocks.MIDNIGHT_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)
            val air = Blocks.AIR.defaultBlockState()
            fun isProtectedStructureBlock(st: net.minecraft.world.level.block.state.BlockState): Boolean {
                return st.`is`(ModBlocks.DREAMER_ALTAR.get()) ||
                    st.`is`(ModBlocks.TWIN_ALTAR.get()) ||
                    st.`is`(ModBlocks.DREAM_CHEST.get()) ||
                    st.`is`(ModBlocks.DREAM_SEAL_BARRIER.get()) ||
                    st.`is`(ModBlocks.ALLEY_PORTAL_FRAME.get()) ||
                    st.`is`(ModBlocks.REINFORCED_DREAMSLATE.get()) ||
                    st.`is`(ModBlocks.MIDNIGHT_BRICKS.get()) ||
                    st.`is`(ModBlocks.CRACKED_MIDNIGHT_BRICKS.get()) ||
                    st.`is`(ModBlocks.CHISELED_MIDNIGHT_BRICKS.get()) ||
                    st.`is`(ModBlocks.POLISHED_MIDNIGHT_SLATE.get()) ||
                    st.`is`(ModBlocks.MIDNIGHT_PILLAR.get()) ||
                    st.`is`(ModBlocks.MIDNIGHT_BRICK_STAIRS.get()) ||
                    st.`is`(ModBlocks.MIDNIGHT_BRICK_SLAB.get()) ||
                    st.`is`(ModBlocks.MIDNIGHT_BRICK_WALL.get()) ||
                    st.`is`(Blocks.SOUL_LANTERN) ||
                    st.`is`(Blocks.SHROOMLIGHT)
            }
            for (px in listOf(-6, 0, 6)) {
                for (pz in listOf(-6, 0, 6)) {
                    for (py in -3..4) {
                        val probe = center.offset(px, py, pz)
                        if (box.isInside(probe) && isProtectedStructureBlock(level.getBlockState(probe))) {
                            return
                        }
                    }
                }
            }


            fun toWorld(lx: Int, ly: Int, lz: Int): BlockPos {
                val (rx, rz) = when (rot and 3) {
                    1 -> Pair(-lz, lx)
                    2 -> Pair(-lx, -lz)
                    3 -> Pair(lz, -lx)
                    else -> Pair(lx, lz)
                }
                return center.offset(rx, ly, rz)
            }

            fun pickStone(r: RandomSource): BlockState {
                val roll = r.nextFloat()
                val crackChance = if (isDeadGloom) 0.55f else 0.35f
                return when {
                    roll < crackChance -> cracked
                    roll < crackChance + 0.14f -> polishedSlate
                    else -> bricks
                }
            }

            fun put(lx: Int, ly: Int, lz: Int, state: BlockState) {
                val p = toWorld(lx, ly, lz)
                if (!box.isInside(p)) return
                val existing = level.getBlockState(p)
                if (existing.`is`(ModBlocks.MIDNIGHT_GRASS_BLOCK.get()) ||
                    existing.`is`(ModBlocks.MIDNIGHT_DIRT.get()) ||
                    existing.`is`(ModBlocks.MIDNIGHT_STONE.get()) ||
                    existing.`is`(ModBlocks.MIDNIGHT_SLATE.get())
                ) {
                    return
                }
                if (!isProtectedStructureBlock(level.getBlockState(p))) level.setBlock(p, state, 2)
            }

            fun anchorFoundation(lx: Int, lz: Int, topLocalY: Int) {
                for (dy in topLocalY downTo -9) {
                    val p = toWorld(lx, dy, lz)
                    if (!box.isInside(p)) return
                    if (dy != topLocalY && level.getBlockState(p).isSolidRender(level, p)) break
                    if (!isProtectedStructureBlock(level.getBlockState(p))) level.setBlock(p, pickStone(random), 2)
                }
            }

            fun placeLootChest(lx: Int, ly: Int, lz: Int, facing: Direction) {
                val p = toWorld(lx, ly, lz)
                if (!box.isInside(p)) return
                if (!isProtectedStructureBlock(level.getBlockState(p))) level.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), 2)
                if (!isProtectedStructureBlock(level.getBlockState(p.above()))) level.setBlock(p.above(), air, 2)
                (level.getBlockEntity(p) as? RandomizableContainerBlockEntity)?.setLootTable(RUINS_LOOT, random.nextLong())
            }

            when (variant) {
                0 -> {
                    for (lx in -4..4) {
                        for (lz in -5..5) {
                            if (abs(lx) == 4 && abs(lz) == 5) continue
                            if (random.nextFloat() < 0.84f) anchorFoundation(lx, lz, 0)
                        }
                    }
                    val cols = listOf(Pair(-3, -4), Pair(3, -4), Pair(-3, 0), Pair(3, 0), Pair(-3, 4), Pair(3, 4))
                    for ((cx, cz) in cols) {
                        val h = 2 + random.nextInt(4)
                        put(cx, 1, cz, chiseled)
                        for (y in 2..h) put(cx, y, cz, pillarY)
                        if (h == 5) {
                            put(cx, 6, cz, chiseled)
                            put(cx + (if (cx < 0) 1 else -1), 6, cz, slabTop)
                        } else if (random.nextBoolean()) {
                            put(cx, h + 1, cz, wall)
                        }
                    }
                    put(0, 1, 3, polishedSlate)
                    put(-1, 1, 3, slabBot)
                    put(1, 1, 3, slabBot)
                    put(0, 2, 4, chiseled)
                    placeLootChest(0, 1, 4, Direction.NORTH)
                }
                1 -> {
                    for (lx in -3..3) {
                        for (lz in -3..3) {
                            if (abs(lx) == 3 && abs(lz) == 3) continue
                            anchorFoundation(lx, lz, 0)
                        }
                    }
                    for (y in 1..8) {
                        val maxR = 2
                        for (lx in -maxR..maxR) {
                            for (lz in -maxR..maxR) {
                                if (abs(lx) != maxR && abs(lz) != maxR) continue
                                if (lz == -maxR && lx == 0 && y in 1..3) continue
                                val surviveChance = (1.05f - y * 0.08f).coerceAtLeast(0.28f)
                                if (random.nextFloat() < surviveChance) {
                                    val isCorner = abs(lx) == maxR && abs(lz) == maxR
                                    put(lx, y, lz, if (isCorner) pillarY else pickStone(random))
                                }
                            }
                        }
                    }
                    put(0, 1, 0, chiseled)
                    placeLootChest(1, 1, 1, Direction.WEST)
                }
                else -> {
                    for (lx in -6..6) {
                        for (lz in -2..2) {
                            if (random.nextFloat() < 0.85f) anchorFoundation(lx, lz, 0)
                        }
                    }
                    for (px in listOf(-4, 4)) {
                        for (ox in -1..1) {
                            for (oz in -1..1) {
                                anchorFoundation(px + ox, oz, 0)
                                put(px + ox, 1, oz, polishedSlate)
                                val h = 4 + random.nextInt(2)
                                for (y in 2..h) {
                                    if (abs(ox) == 1 && abs(oz) == 1 && y > 3) continue
                                    put(px + ox, y, oz, if (ox == 0 && oz == 0) pillarY else pickStone(random))
                                }
                            }
                        }
                    }
                    for (lx in -3..3) {
                        if (abs(lx) == 1 && random.nextBoolean()) continue
                        for (lz in -1..1) {
                            put(lx, 5, lz, if (lz == 0) chiseled else slabTop)
                            if (abs(lz) == 1 && random.nextFloat() < 0.45f) put(lx, 6, lz, wall)
                        }
                    }
                    placeLootChest(-4, 2, 0, Direction.EAST)
                }
            }

            for (lx in -6..6) {
                for (lz in -6..6) {
                    if (random.nextFloat() >= 0.22f) continue
                    val colPos = toWorld(lx, 0, lz)
                    if (!box.isInside(colPos)) continue
                    var ground: BlockPos? = null
                    for (sy in (center.y + 4) downTo (center.y - 5)) {
                        val probe = BlockPos(colPos.x, sy, colPos.z)
                        val st = level.getBlockState(probe)
                        if (st.`is`(ModBlocks.MIDNIGHT_GRASS_BLOCK.get()) ||
                            st.`is`(ModBlocks.MIDNIGHT_STONE.get()) ||
                            st.`is`(ModBlocks.MIDNIGHT_SLATE.get()) ||
                            st.`is`(ModBlocks.MIDNIGHT_BRICKS.get())
                        ) {
                            ground = probe
                            break
                        }
                    }
                    if (ground == null) continue
                    val above = ground.above()
                    if (!level.isEmptyBlock(above)) continue
                    if (isDeadGloom) {
                        if (random.nextFloat() < 0.55f) level.setBlock(above, soulAsh, 2)
                        else if (random.nextFloat() < 0.25f) level.setBlock(above, charredLog, 2)
                        else level.setBlock(above, slabBot, 2)
                    } else if (!isAlley) {
                        if (random.nextFloat() < 0.45f) level.setBlock(above, leaves, 2)
                        else level.setBlock(above, slabBot, 2)
                    } else {
                        if (!isProtectedStructureBlock(level.getBlockState(above))) level.setBlock(above, slabBot, 2)
                    }
                }
            }
            // Соединяем все соседние секции ограды (MIDNIGHT_BRICK_WALL) в границах руин
            for (lx in -7..7) {
                for (ly in 1..11) {
                    for (lz in -7..7) {
                        val wPos = toWorld(lx, ly, lz)
                        if (!box.isInside(wPos)) continue
                        val cur = level.getBlockState(wPos)
                        if (cur.`is`(ModBlocks.MIDNIGHT_BRICK_WALL.get())) {
                            var updated = cur
                            for (dir in Direction.Plane.HORIZONTAL) {
                                val neighborPos = wPos.relative(dir)
                                updated = updated.updateShape(dir, level.getBlockState(neighborPos), level, wPos, neighborPos)
                            }
                            if (!isProtectedStructureBlock(level.getBlockState(wPos))) level.setBlock(wPos, updated, 2)
                        }
                    }
                }
            }
        }
    }
}
