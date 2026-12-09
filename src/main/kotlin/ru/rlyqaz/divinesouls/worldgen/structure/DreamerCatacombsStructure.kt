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
import net.minecraft.world.level.block.SlabBlock
import net.minecraft.world.level.block.StairBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.Half
import net.minecraft.world.level.block.state.properties.SlabType
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.levelgen.structure.BoundingBox
import net.minecraft.world.level.levelgen.structure.Structure
import net.minecraft.world.level.levelgen.structure.StructurePiece
import net.minecraft.world.level.levelgen.structure.StructureType
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.block.custom.DreamChestBlock
import ru.rlyqaz.divinesouls.block.custom.DreamChestBlockEntity
import java.util.Optional

class DreamerCatacombsStructure(settings: StructureSettings) : Structure(settings) {
    companion object {
        val CODEC: MapCodec<DreamerCatacombsStructure> = simpleCodec(::DreamerCatacombsStructure)
    }

    override fun findGenerationPoint(context: GenerationContext): Optional<GenerationStub> {
        val chunkPos = context.chunkPos()
        val cx = chunkPos.middleBlockX
        val cz = chunkPos.middleBlockZ

        if (cx * cx + cz * cz < 180 * 180) return Optional.empty()

        val gen = context.chunkGenerator()
        val ha = context.heightAccessor()
        val rs = context.randomState()
        val surfaceY = gen.getFirstOccupiedHeight(cx, cz, Heightmap.Types.WORLD_SURFACE_WG, ha, rs)
        if (surfaceY < 74 || surfaceY > 108) return Optional.empty()

        // Быстрая проверка 4 сторон по Heightmap (0 затрат на getBaseColumn -> /locate работает мгновенно!)
        val yN = gen.getFirstOccupiedHeight(cx, cz - 18, Heightmap.Types.WORLD_SURFACE_WG, ha, rs)
        val yS = gen.getFirstOccupiedHeight(cx, cz + 18, Heightmap.Types.WORLD_SURFACE_WG, ha, rs)
        val yW = gen.getFirstOccupiedHeight(cx - 18, cz, Heightmap.Types.WORLD_SURFACE_WG, ha, rs)
        val yE = gen.getFirstOccupiedHeight(cx + 18, cz, Heightmap.Types.WORLD_SURFACE_WG, ha, rs)
        if (kotlin.math.abs(yN - surfaceY) > 2 ||
            kotlin.math.abs(yS - surfaceY) > 2 ||
            kotlin.math.abs(yW - surfaceY) > 2 ||
            kotlin.math.abs(yE - surfaceY) > 2
        ) {
            return Optional.empty()
        }

        val center = BlockPos(cx, surfaceY, cz)
        return Optional.of(GenerationStub(center) { builder: StructurePiecesBuilder ->
            builder.addPiece(DreamerCatacombsPiece(center))
        })
    }

    override fun type(): StructureType<*> = ModStructures.DREAMER_CATACOMBS.get()

    class DreamerCatacombsPiece : StructurePiece {
        private val center: BlockPos

        constructor(center: BlockPos) : super(
            ModStructures.DREAMER_CATACOMBS_PIECE.get(),
            0,
            BoundingBox(
                center.x - 28, center.y - 24, center.z - 28,
                center.x + 28, center.y + 18, center.z + 28
            )
        ) {
            this.center = center
            setOrientation(Direction.NORTH)
        }

        constructor(@Suppress("UNUSED_PARAMETER") ctx: StructurePieceSerializationContext, tag: CompoundTag) : super(
            ModStructures.DREAMER_CATACOMBS_PIECE.get(),
            tag
        ) {
            this.center = BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"))
        }

        override fun addAdditionalSaveData(ctx: StructurePieceSerializationContext, tag: CompoundTag) {
            tag.putInt("CX", center.x)
            tag.putInt("CY", center.y)
            tag.putInt("CZ", center.z)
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
            val slate = ModBlocks.POLISHED_MIDNIGHT_SLATE.get().defaultBlockState()
            val bricks = ModBlocks.MIDNIGHT_BRICKS.get().defaultBlockState()
            val cracked = ModBlocks.CRACKED_MIDNIGHT_BRICKS.get().defaultBlockState()
            val chiseled = ModBlocks.CHISELED_MIDNIGHT_BRICKS.get().defaultBlockState()
            val pillar = ModBlocks.MIDNIGHT_PILLAR.get().defaultBlockState()
            val stone = ModBlocks.MIDNIGHT_STONE.get().defaultBlockState()
            val soulAsh = ModBlocks.SOUL_ASH.get().defaultBlockState()
            val air = Blocks.AIR.defaultBlockState()

            fun put(pos: BlockPos, state: BlockState) {
                if (box.isInside(pos)) {
                    level.setBlock(pos, state, 2)
                }
            }

            fun brickVariant(r: RandomSource): BlockState = when (r.nextInt(5)) {
                0 -> cracked
                1 -> chiseled
                else -> bricks
            }

            fun placeDreamChest(pos: BlockPos, facing: Direction) {
                if (!box.isInside(pos)) return
                val chestState = ModBlocks.DREAM_CHEST.get().defaultBlockState()
                    .setValue(DreamChestBlock.FACING, facing)
                    .setValue(DreamChestBlock.UNLOCKED, false)
                level.setBlock(pos, chestState, 2)
                val be = level.getBlockEntity(pos)
                if (be is DreamChestBlockEntity) {
                    val lootKey = ResourceKey.create(
                        Registries.LOOT_TABLE,
                        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "chests/dream_catacombs")
                    )
                    be.setLootTable(lootKey, random.nextLong())
                }
            }

            // =========================================================================
            // 1. ВЕРХНИЙ ЯРУС: Открытая круглая арена Сновидца (R = 18) + Алтарь в центре
            // =========================================================================
            val arenaR = 18
            for (dx in -arenaR..arenaR) {
                for (dz in -arenaR..arenaR) {
                    val d2 = dx * dx + dz * dz
                    if (d2 > arenaR * arenaR) continue

                    // Очищаем купол воздуха над ареной (высотой 14 блоков)
                    for (dy in 1..14) {
                        put(center.offset(dx, dy, dz), air)
                    }

                    // Платформа арены и массивный фундамент вниз
                    val ring = d2 >= (arenaR - 2) * (arenaR - 2)
                    val topBlock = when {
                        dx == 0 && dz == 0 -> chiseled
                        ring -> slate
                        (dx + dz) % 4 == 0 -> slate
                        else -> brickVariant(random)
                    }
                    put(center.offset(dx, 0, dz), topBlock)
                    for (depth in 1..5) {
                        put(center.offset(dx, -depth, dz), if (depth == 1) slate else stone)
                    }
                }
            }

            // Низкие руинированные колонны строго по самому краю арены (не мешают бою!)
            val pillarAngles = doubleArrayOf(0.35, 1.22, 1.92, 2.79, 3.49, 4.36, 5.06, 5.93)
            for (ang in pillarAngles) {
                val px = kotlin.math.round(kotlin.math.cos(ang) * (arenaR - 1)).toInt()
                val pz = kotlin.math.round(kotlin.math.sin(ang) * (arenaR - 1)).toInt()
                val h = 3 + random.nextInt(4)
                for (y in 1..h) {
                    put(center.offset(px, y, pz), if (y == h) chiseled else pillar)
                }
                if (h >= 5) {
                    put(center.offset(px, h + 1, pz), soulAsh)
                    put(center.offset(px, h + 2, pz), Blocks.SOUL_FIRE.defaultBlockState())
                }
            }

            // Алтарь Сновидца строго в центре верхней арены
            put(center.offset(0, 1, 0), ModBlocks.DREAMER_ALTAR.get().defaultBlockState())

            // =========================================================================
            // 2. СПУСК В КАТАКОМБЫ (южная сторона арены: dz = +10 .. +21, dy = 0 .. -11)
            // =========================================================================
            val stairDown = ModBlocks.MIDNIGHT_BRICK_STAIRS.get().defaultBlockState()
                .setValue(StairBlock.FACING, Direction.NORTH)
                .setValue(StairBlock.HALF, Half.BOTTOM)

            // Входной портик спуска на южном краю арены (dz = +13..+15)
            for (dx in -2..2) {
                for (dz in 13..15) {
                    for (dy in 1..4) {
                        val isWall = kotlin.math.abs(dx) == 2 || dy == 4
                        put(center.offset(dx, dy, dz), if (isWall) (if (dy == 4) slate else pillar) else air)
                    }
                }
            }

            // Наклонный лестничный тоннель (sz = 14..24, sy = 0..-10) ровно до входа в Зал А
            for (step in 0..10) {
                val sz = 14 + step
                val sy = -step
                for (dx in -2..2) {
                    put(center.offset(dx, sy - 1, sz), slate)
                    for (h in 0..4) {
                        val pos = center.offset(dx, sy + h, sz)
                        when {
                            kotlin.math.abs(dx) == 2 -> put(pos, brickVariant(random))
                            h == 4 -> put(pos, slate)
                            h == 0 -> put(pos, stairDown)
                            else -> put(pos, air)
                        }
                    }
                }
            }
// =========================================================================
// 3. НИЖНИЙ ЯРУС (Y = -11 от поверхности): 3 больших подземных зала
// =========================================================================
            val floorY = -11
            fun carveRoom(minX: Int, maxX: Int, minZ: Int, maxZ: Int, height: Int) {
                for (x in minX..maxX) {
                    for (z in minZ..maxZ) {
                        val isEdgeX = x == minX || x == maxX
                        val isEdgeZ = z == minZ || z == maxZ
                        put(center.offset(x, floorY, z), if ((x + z) % 3 == 0) slate else brickVariant(random))
                        put(center.offset(x, floorY - 1, z), slate)
                        put(center.offset(x, floorY - 2, z), stone)
                        put(center.offset(x, floorY + height, z), slate)
                        put(center.offset(x, floorY + height + 1, z), stone)
                        for (y in 1 until height) {
                            val pos = center.offset(x, floorY + y, z)
                            if (isEdgeX || isEdgeZ) {
                                put(pos, if (isEdgeX && isEdgeZ) pillar else brickVariant(random))
                            } else {
                                put(pos, air)
                            }
                        }
                    }
                }
            }
// --- ЗАЛ А: Центральный Зал Печати (x = -7..7, z = 4..18, высота 6) ---
            carveRoom(-7, 7, 4, 18, 6)
// Пробиваем чистый высокий выход из лестничного марша в зал (x = -1..1, z = 18..24)
            for (x in -1..1) {
                for (z in 18..24) {
                    put(center.offset(x, floorY, z), slate)
                    for (y in 1..4) {
                        put(center.offset(x, floorY + y, z), air)
                    }
                }
            }
// Внутренние колонны и жаровни душ в Центральном Зале
            for (px in intArrayOf(-4, 4)) {
                for (pz in intArrayOf(7, 15)) {
                    for (y in 1..5) put(center.offset(px, floorY + y, pz), pillar)
                }
            }
            put(center.offset(-5, floorY + 1, 11), soulAsh)
            put(center.offset(-5, floorY + 2, 11), Blocks.SOUL_FIRE.defaultBlockState())
            put(center.offset(5, floorY + 1, 11), soulAsh)
            put(center.offset(5, floorY + 2, 11), Blocks.SOUL_FIRE.defaultBlockState())
            for (dx in -6..6) {
                put(center.offset(dx, floorY, 11), chiseled)
            }
            put(center.offset(-6, floorY + 4, 11), Blocks.SOUL_LANTERN.defaultBlockState())
            put(center.offset(6, floorY + 4, 11), Blocks.SOUL_LANTERN.defaultBlockState())
// 2 Запечатанных сундука снов в северных нишах Центрального Зала
            put(center.offset(-3, floorY + 1, 6), chiseled)
            placeDreamChest(center.offset(-3, floorY + 2, 6), Direction.SOUTH)
            put(center.offset(3, floorY + 1, 6), chiseled)
            placeDreamChest(center.offset(3, floorY + 2, 6), Direction.SOUTH)
// --- КОРИДОР НА ЗАПАД (x = -12..-7, z = 9..13) -> Сокровищница Забвения ---
            carveRoom(-12, -7, 9, 13, 5)
            for (z in 10..12) {
                for (y in 1..3) {
                    put(center.offset(-7, floorY + y, z), air)
                    put(center.offset(-12, floorY + y, z), air)
                }
            }
// --- ЗАЛ Б (Запад): Сокровищница Забвения (x = -22..-12, z = 6..16, высота 6) ---
            carveRoom(-22, -12, 6, 16, 6)
// Терновник по бокам зала как атмосфера древних катакомб
            put(center.offset(-14, floorY + 1, 7), ModBlocks.MIDNIGHT_THORN.get().defaultBlockState())
            put(center.offset(-14, floorY + 1, 15), ModBlocks.MIDNIGHT_THORN.get().defaultBlockState())
// 2 Запечатанных сундука снов на ступенчатом подиуме в глубине Сокровищницы
            for (z in 9..13) {
                put(center.offset(-20, floorY + 1, z), slate)
                put(center.offset(-21, floorY + 1, z), chiseled)
            }
            placeDreamChest(center.offset(-20, floorY + 2, 10), Direction.EAST)
            placeDreamChest(center.offset(-20, floorY + 2, 12), Direction.EAST)
// --- КОРИДОР НА ВОСТОК (x = 7..12, z = 9..13) -> Зал Врат Финальной Аллеи ---
            carveRoom(7, 12, 9, 13, 5)
            for (z in 10..12) {
                for (y in 1..3) {
                    put(center.offset(7, floorY + y, z), air)
                    put(center.offset(12, floorY + y, z), air)
                }
            }
// --- ЗАЛ В (Восток): Зал Врат Финальной Аллеи (x = 12..24, z = 5..17, высота 8) ---
            carveRoom(12, 24, 5, 17, 8)
// Колоннада вдоль пути к Вратам
            for (px in intArrayOf(15, 19)) {
                for (pz in intArrayOf(8, 14)) {
                    for (y in 1..7) put(center.offset(px, floorY + y, pz), pillar)
                }
            }
            put(center.offset(17, floorY + 1, 7), soulAsh)
            put(center.offset(17, floorY + 2, 7), Blocks.SOUL_FIRE.defaultBlockState())
            put(center.offset(17, floorY + 1, 15), soulAsh)
            put(center.offset(17, floorY + 2, 15), Blocks.SOUL_FIRE.defaultBlockState())
// Подиум и монументальная Арка Врат в Финальную Аллею (x = 22, z = 9..13, высота 1..6)
            val topSlab = ModBlocks.MIDNIGHT_BRICK_SLAB.get().defaultBlockState()
                .setValue(SlabBlock.TYPE, SlabType.BOTTOM)
            for (z in 8..14) {
                put(center.offset(21, floorY + 1, z), topSlab)
                put(center.offset(22, floorY + 1, z), slate)
            }
            val alleyFrame = ModBlocks.ALLEY_PORTAL_FRAME.get().defaultBlockState()
            for (y in 2..6) {
                put(center.offset(22, floorY + y, 9), alleyFrame)
                put(center.offset(22, floorY + y, 13), alleyFrame)
            }
            for (z in 9..13) {
                put(center.offset(22, floorY + 6, z), alleyFrame)
                if (z in 10..12) {
                    put(center.offset(22, floorY + 1, z), alleyFrame)
                }
            }
            put(center.offset(22, floorY + 7, 11), chiseled)
        }
    }
}
