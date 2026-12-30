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
import net.minecraft.world.level.block.SlabBlock
import net.minecraft.world.level.block.StairBlock
import net.minecraft.world.level.block.entity.ChestBlockEntity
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
import net.minecraft.world.level.storage.loot.LootTable
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import java.util.Optional
import kotlin.math.abs

/** RuinedInsomniaPortalStructure — Структура разрушенного портала Инсомнии */
class RuinedInsomniaPortalStructure(settings: StructureSettings) : Structure(settings) {
    companion object {
        val CODEC: MapCodec<RuinedInsomniaPortalStructure> = simpleCodec(::RuinedInsomniaPortalStructure)
        val LOOT_TABLE_KEY: ResourceKey<LootTable> = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "chests/ruined_insomnia_portal")
        )
    }

    override fun findGenerationPoint(context: GenerationContext): Optional<GenerationStub> {
        val bx = context.chunkPos().middleBlockX
        val bz = context.chunkPos().middleBlockZ
        val gen = context.chunkGenerator()
        val heightAccessor = context.heightAccessor()
        val randomState = context.randomState()

        val groundY = gen.getFirstOccupiedHeight(bx, bz, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
        if (groundY < 63 || groundY > 115) return Optional.empty()

        val y1 = gen.getFirstOccupiedHeight(bx + 4, bz, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
        val y2 = gen.getFirstOccupiedHeight(bx - 4, bz, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
        val y3 = gen.getFirstOccupiedHeight(bx, bz + 4, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
        val y4 = gen.getFirstOccupiedHeight(bx, bz - 4, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)
        if (abs(y1 - groundY) > 2 || abs(y2 - groundY) > 2 ||
            abs(y3 - groundY) > 2 || abs(y4 - groundY) > 2
        ) {
            return Optional.empty()
        }

        val center = BlockPos(bx, groundY, bz)
        val facing = Direction.Plane.HORIZONTAL.getRandomDirection(context.random())
        val giant = context.random().nextFloat() < 0.22f

        return Optional.of(
            GenerationStub(center) { builder: StructurePiecesBuilder ->
                builder.addPiece(Piece(center, facing, giant))
            }
        )
    }

    override fun type(): StructureType<*> = ModStructures.RUINED_INSOMNIA_PORTAL.get()
    class Piece : StructurePiece {
        private val center: BlockPos
        private val facing: Direction
        private val giant: Boolean

        constructor(center: BlockPos, facing: Direction, giant: Boolean) : super(
            ModStructures.RUINED_INSOMNIA_PORTAL_PIECE.get(),
            0,
            BoundingBox(
                center.x - 10, center.y - 6, center.z - 10,
                center.x + 10, center.y + 14, center.z + 10
            )
        ) {
            this.center = center
            this.facing = facing
            this.giant = giant
        }

        constructor(@Suppress("UNUSED_PARAMETER") context: StructurePieceSerializationContext, tag: CompoundTag) : super(
            ModStructures.RUINED_INSOMNIA_PORTAL_PIECE.get(),
            tag
        ) {
            this.center = BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"))
            this.facing = Direction.from2DDataValue(tag.getInt("Dir"))
            this.giant = tag.getBoolean("Giant")
        }

        override fun addAdditionalSaveData(context: StructurePieceSerializationContext, tag: CompoundTag) {
            tag.putInt("CX", center.x)
            tag.putInt("CY", center.y)
            tag.putInt("CZ", center.z)
            tag.putInt("Dir", facing.get2DDataValue())
            tag.putBoolean("Giant", giant)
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
            val ashState = ModBlocks.ASHEN_TURF.get().defaultBlockState()
            val soulAshState = ModBlocks.SOUL_ASH.get().defaultBlockState()
            val midnightBricks = ModBlocks.MIDNIGHT_BRICKS.get().defaultBlockState()
            val crackedBricks = ModBlocks.CRACKED_MIDNIGHT_BRICKS.get().defaultBlockState()
            val chiseledBricks = ModBlocks.CHISELED_MIDNIGHT_BRICKS.get().defaultBlockState()
            val midnightStone = ModBlocks.MIDNIGHT_STONE.get().defaultBlockState()
            val midnightGrass = ModBlocks.MIDNIGHT_GRASS_BLOCK.get().defaultBlockState()
            val slabState = ModBlocks.MIDNIGHT_BRICK_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM)
            val magmaState = ModBlocks.MIDNIGHT_COBBLESTONE.get().defaultBlockState()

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
            val side = facing.clockWise
            val radius = if (giant) 7 else 5

            for (dx in -radius..radius) {
                for (dz in -radius..radius) {
                    val distSq = dx * dx + dz * dz
                    if (distSq > radius * radius + random.nextInt(4)) continue

                    val wx = center.x + dx
                    val wz = center.z + dz
                    if (!box.isInside(wx, center.y, wz)) continue

                    var surfY = center.y
                    for (sy in (center.y + 4) downTo (center.y - 4)) {
                        val checkPos = BlockPos(wx, sy, wz)
                        if (level.getBlockState(checkPos).isSolidRender(level, checkPos)) {
                            surfY = sy
                            break
                        }
                    }

                    val floorPos = BlockPos(wx, surfY, wz)
                    val roll = random.nextFloat()
                    val floorBlock = when {
                        abs(dx) <= 2 && abs(dz) <= 2 -> if (random.nextFloat() < 0.35f) crackedBricks else midnightBricks
                        roll < 0.28f -> midnightGrass
                        roll < 0.56f -> midnightStone
                        roll < 0.72f -> crackedBricks
                        roll < 0.84f -> ashState
                        roll < 0.92f -> magmaState
                        else -> midnightBricks
                    }
                    if (!isProtectedStructureBlock(level.getBlockState(floorPos))) level.setBlock(floorPos, floorBlock, 2)

                    if (abs(dx) <= 2 && abs(dz) <= 2 && surfY < center.y) {
                        for (fy in (surfY + 1)..center.y) {
                            val fillPos = BlockPos(wx, fy, wz)
                            if (!isProtectedStructureBlock(level.getBlockState(fillPos))) level.setBlock(fillPos, midnightBricks, 2)
                        }
                    }
                    for (ay in 1..6) {
                        val airPos = BlockPos(wx, surfY + ay, wz)
                        if (!level.getBlockState(airPos).isAir) {
                            if (!isProtectedStructureBlock(level.getBlockState(airPos))) level.setBlock(airPos, Blocks.AIR.defaultBlockState(), 2)
                        }
                    }

                    if ((abs(dx) > 2 || abs(dz) > 2) && random.nextFloat() < 0.14f) {
                        val decorPos = BlockPos(wx, surfY + 1, wz)
                        if (level.isEmptyBlock(decorPos)) {
                            val decor = when (random.nextInt(4)) {
                                0 -> slabState
                                1 -> chiseledBricks
                                2 -> ModBlocks.MIDNIGHT_BRICK_STAIRS.get().defaultBlockState()
                                    .setValue(StairBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random))
                                    .setValue(StairBlock.HALF, Half.BOTTOM)
                                else -> ashState
                            }
                            if (!isProtectedStructureBlock(level.getBlockState(decorPos))) level.setBlock(decorPos, decor, 2)
                        }
                    }
                }
            }

            val halfW = if (giant) 2 else 1
            val frameH = if (giant) 7 else 5
            val leftColBreak = frameH - 1 - random.nextInt(if (giant) 3 else 2)
            val rightColBreak = frameH - 1 - random.nextInt(if (giant) 3 else 2)
            val hasTopLintels = random.nextFloat() < if (giant) 0.55f else 0.35f

            fun pickPortalFrameBlock() =
                if (random.nextFloat() < 0.18f) soulAshState else ashState

            for (w in -halfW..(halfW + 1)) {
                val isLeftPillar = (w == -halfW)
                val isRightPillar = (w == halfW + 1)
                for (h in 0 until frameH) {
                    val isBottom = (h == 0)
                    val isTop = (h == frameH - 1)
                    if (!isLeftPillar && !isRightPillar && !isBottom && !isTop) continue

                    if ((isLeftPillar || isRightPillar) && (isBottom || isTop) && random.nextFloat() < 0.45f) continue
                    if (isTop && (!hasTopLintels || random.nextFloat() < 0.45f)) continue
                    if (isLeftPillar && h > leftColBreak) continue
                    if (isRightPillar && h > rightColBreak) continue

                    val pPos = center.relative(side, w).above(h)
                    if (box.isInside(pPos)) {
                        if (!isProtectedStructureBlock(level.getBlockState(pPos))) level.setBlock(pPos, pickPortalFrameBlock(), 2)
                    }
                }
            }

            repeat(if (giant) 4 else 2) {
                val fw = random.nextInt(halfW * 2 + 3) - halfW - 1
                val fd = if (random.nextBoolean()) 1 else -1
                val fallPos = center.relative(side, fw).relative(facing, fd).above(1)
                if (box.isInside(fallPos) && level.isEmptyBlock(fallPos)) {
                    if (!isProtectedStructureBlock(level.getBlockState(fallPos))) level.setBlock(fallPos, pickPortalFrameBlock(), 2)
                }
            }

            val chestPos = center.relative(side, halfW + 3).relative(facing, 1).above(1)
            if (box.isInside(chestPos)) {
                val underChest = chestPos.below()
                if (!level.getBlockState(underChest).isSolidRender(level, underChest)) {
                    if (!isProtectedStructureBlock(level.getBlockState(underChest))) level.setBlock(underChest, midnightBricks, 2)
                }
                level.setBlock(
                    chestPos,
                    Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing),
                    2
                )
                (level.getBlockEntity(chestPos) as? ChestBlockEntity)?.setLootTable(LOOT_TABLE_KEY, random.nextLong())
            }
        }
    }
}
