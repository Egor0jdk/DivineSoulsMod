package ru.rlyqaz.divinesouls.block.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.RandomSource
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.Portal
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.level.portal.DimensionTransition
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.item.ModItems

/** AlleyPortalBlock — Блок портала в измерение Финальная Аллея (The Final Alley) */
class AlleyPortalBlock(properties: Properties) : Block(properties), Portal {
    companion object {
        val AXIS: EnumProperty<Direction.Axis> = BlockStateProperties.HORIZONTAL_AXIS
        private val X_AXIS_AABB: VoxelShape = box(0.0, 0.0, 6.0, 16.0, 16.0, 10.0)
        private val Z_AXIS_AABB: VoxelShape = box(6.0, 0.0, 0.0, 10.0, 16.0, 16.0)
        val THE_ALLEY_KEY: ResourceKey<Level> = ResourceKey.create(
            Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "the_alley")
        )


        fun trySpawnPortal(level: LevelAccessor, pos: BlockPos): Boolean {
            val shapeX = PortalShape(level, pos, Direction.Axis.X)
            if (shapeX.isValid() && shapeX.numPortalBlocks == 0) { shapeX.createPortalBlocks(); return true }
            val shapeZ = PortalShape(level, pos, Direction.Axis.Z)
            if (shapeZ.isValid() && shapeZ.numPortalBlocks == 0) { shapeZ.createPortalBlocks(); return true }
            return false
        }
    }

    init { registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X)) }
    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape =
        if (state.getValue(AXIS) == Direction.Axis.Z) Z_AXIS_AABB else X_AXIS_AABB

    override fun updateShape(state: BlockState, direction: Direction, neighborState: BlockState, level: LevelAccessor, pos: BlockPos, neighborPos: BlockPos): BlockState {
        val dirAxis = direction.axis
        val portalAxis = state.getValue(AXIS)
        val isSide = portalAxis != dirAxis && dirAxis.isHorizontal
        return if (!isSide && !neighborState.`is`(this) && !PortalShape(level, pos, portalAxis).isComplete()) Blocks.AIR.defaultBlockState()
        else super.updateShape(state, direction, neighborState, level, pos, neighborPos)
    }

    override fun entityInside(state: BlockState, level: Level, pos: BlockPos, entity: Entity) {
        if (entity.canUsePortal(false)) entity.setAsInsidePortal(this, pos)
    }

    override fun getPortalTransitionTime(level: ServerLevel, entity: Entity): Int =
        if (entity is Player && entity.abilities.instabuild) 1 else 60

    override fun getPortalDestination(serverLevel: ServerLevel, entity: Entity, pos: BlockPos): DimensionTransition? {
        val enteringAlley = serverLevel.dimension() != THE_ALLEY_KEY
        if (enteringAlley) {
            val destLevel = serverLevel.server.getLevel(THE_ALLEY_KEY) ?: return null
            val tag = entity.persistentData
            tag.putString("AlleyReturnDim", serverLevel.dimension().location().toString())
            tag.putDouble("AlleyReturnX", entity.x)
            tag.putDouble("AlleyReturnY", entity.y)
            tag.putDouble("AlleyReturnZ", entity.z)
            val destPos = ensureAlleyArrivalPortal(destLevel)
            return DimensionTransition(destLevel, Vec3(destPos.x + 0.5, destPos.y.toDouble(), destPos.z + 0.5), Vec3.ZERO, 0.0f, entity.xRot, DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET))
        } else {
            val tag = entity.persistentData
            val dimStr = tag.getString("AlleyReturnDim")
            val targetKey = if (dimStr.isNotEmpty()) {
                ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dimStr))
            } else {
                InsomniaPortalBlock.INSOMNIA_KEY
            }
            val destLevel = serverLevel.server.getLevel(targetKey) ?: serverLevel.server.getLevel(InsomniaPortalBlock.INSOMNIA_KEY) ?: return null
            val targetBlockPos = if (tag.contains("AlleyReturnX")) {
                val savedPos = BlockPos.containing(tag.getDouble("AlleyReturnX"), tag.getDouble("AlleyReturnY"), tag.getDouble("AlleyReturnZ"))
                findPortalInteriorSpot(destLevel, savedPos)
            } else {
                findReturnCatacombsPortal(destLevel, pos)
            }
            val destState = destLevel.getBlockState(targetBlockPos)
            val exitYaw = if (destState.`is`(ModBlocks.ALLEY_PORTAL.get())) computePortalExitYaw(destState.getValue(AXIS), entity.yRot) else entity.yRot
            val destVec = Vec3(targetBlockPos.x + 0.5, targetBlockPos.y.toDouble(), targetBlockPos.z + 0.5)
            return DimensionTransition(destLevel, destVec, Vec3.ZERO, exitYaw, entity.xRot, DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET))
        }
    }

    private fun computePortalExitYaw(destAxis: Direction.Axis, currentYaw: Float): Float {
        val norm = net.minecraft.util.Mth.wrapDegrees(currentYaw)
        return if (destAxis == Direction.Axis.X) {
            if (kotlin.math.abs(norm) > 90.0f) 180.0f else 0.0f
        } else {
            if (norm > 0.0f) 90.0f else -90.0f
        }
    }

    private fun findPortalInteriorSpot(level: ServerLevel, origin: BlockPos): BlockPos {
        val portalBlock = ModBlocks.ALLEY_PORTAL.get()
        for (dx in -3..3) {
            for (dz in -3..3) {
                for (dy in -2..2) {
                    val p = origin.offset(dx, dy, dz)
                    if (level.getBlockState(p).`is`(portalBlock)) {
                        var floor = p
                        while (level.getBlockState(floor.below()).`is`(portalBlock)) floor = floor.below()
                        return floor
                    }
                }
            }
        }
        return origin
    }

    private fun ensureAlleyArrivalPortal(alleyLevel: ServerLevel): BlockPos {
        val base = BlockPos(0, 96, -88)
        val portalBlock = ModBlocks.ALLEY_PORTAL.get()
        if (alleyLevel.getBlockState(base.above(1)).`is`(portalBlock)) return base.above(1)
        val frame = ModBlocks.ALLEY_PORTAL_FRAME.get().defaultBlockState()
        val portal = portalBlock.defaultBlockState().setValue(AXIS, Direction.Axis.X)
        for (dx in -2..2) {
            for (dz in -1..2) {
                for (dy in 1..5) alleyLevel.setBlockAndUpdate(base.offset(dx, dy, dz), Blocks.AIR.defaultBlockState())
            }
        }
        for (fx in -2..2) {
            alleyLevel.setBlockAndUpdate(base.offset(fx, 0, 0), frame)
            alleyLevel.setBlockAndUpdate(base.offset(fx, 5, 0), frame)
        }
        for (fy in 1..4) {
            alleyLevel.setBlockAndUpdate(base.offset(-2, fy, 0), frame)
            alleyLevel.setBlockAndUpdate(base.offset(2, fy, 0), frame)
            for (fx in -1..1) alleyLevel.setBlockAndUpdate(base.offset(fx, fy, 0), portal)
        }
        return base.above(1)
    }

    private fun findReturnCatacombsPortal(insomniaLevel: ServerLevel, hint: BlockPos): BlockPos {
        val portalBlock = ModBlocks.ALLEY_PORTAL.get()
        val centerCx = hint.x shr 4
        val centerCz = hint.z shr 4
        for (dx in -6..6) {
            for (dz in -6..6) {
                val cx = centerCx + dx
                val cz = centerCz + dz
                if (!insomniaLevel.hasChunk(cx, cz)) continue
                val chunk = insomniaLevel.getChunk(cx, cz)
                for (be in chunk.blockEntities.values) {
                    if (be !is DreamChestBlockEntity) continue
                    val chestPos = be.blockPos
                    for (ox in -24..24) {
                        for (oz in -24..24) {
                            for (oy in -12..12) {
                                val p = chestPos.offset(ox, oy, oz)
                                if (insomniaLevel.getBlockState(p).`is`(portalBlock)) {
                                    var floor = p
                                    while (insomniaLevel.getBlockState(floor.below()).`is`(portalBlock)) floor = floor.below()
                                    return floor
                                }
                            }
                        }
                    }
                }
            }
        }
        return BlockPos(hint.x, 90, hint.z)
    }

    override fun animateTick(state: BlockState, level: Level, pos: BlockPos, random: RandomSource) {
        if (random.nextInt(90) == 0) level.playLocalSound(pos.x + 0.5, pos.y + 0.5, pos.z + 0.5, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.45f, 1.15f, false)
        repeat(3) { level.addParticle(ParticleTypes.END_ROD, pos.x + random.nextDouble(), pos.y + random.nextDouble(), pos.z + random.nextDouble(), (random.nextFloat() - 0.5) * 0.08, (random.nextFloat() - 0.5) * 0.08, (random.nextFloat() - 0.5) * 0.08) }
    }

    override fun rotate(state: BlockState, rot: Rotation): BlockState = when (rot) {
        Rotation.COUNTERCLOCKWISE_90, Rotation.CLOCKWISE_90 -> when (state.getValue(AXIS)) {
            Direction.Axis.Z -> state.setValue(AXIS, Direction.Axis.X)
            Direction.Axis.X -> state.setValue(AXIS, Direction.Axis.Z)
            else -> state
        }
        else -> state
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) { builder.add(AXIS) }

    class PortalShape(private val level: LevelAccessor, pos: BlockPos, private val axis: Direction.Axis) {
        private val rightDir: Direction = if (axis == Direction.Axis.X) Direction.WEST else Direction.SOUTH
        private var bottomLeft: BlockPos? = null
        private var height: Int = 0
        private var width: Int = 0
        var numPortalBlocks: Int = 0
            private set

        init {
            var cur = pos
            while (cur.y > level.minBuildHeight && isEmpty(level.getBlockState(cur.below()))) cur = cur.below()
            val distToLeft = getDistanceUntilEdgeAboveFrame(cur, rightDir.opposite) - 1
            if (distToLeft >= 0) {
                val bl = cur.relative(rightDir.opposite, distToLeft)
                val w = getDistanceUntilEdgeAboveFrame(bl, rightDir)
                if (w in 2..21) { bottomLeft = bl; width = w; height = calculatePortalHeight() }
            }
        }

        private fun isEmpty(state: BlockState): Boolean = state.isAir || state.`is`(ModBlocks.ALLEY_PORTAL.get())
        private fun isFrame(state: BlockState): Boolean = state.`is`(ModBlocks.ALLEY_PORTAL_FRAME.get())
        private fun getDistanceUntilEdgeAboveFrame(pos: BlockPos, dir: Direction): Int {
            for (i in 0..21) {
                val check = pos.relative(dir, i)
                if (!isEmpty(level.getBlockState(check)) || !isFrame(level.getBlockState(check.below()))) return i
            }
            return 0
        }
        private fun calculatePortalHeight(): Int {
            val bl = bottomLeft ?: return 0
            var h = 0
            while (h != 21) {
                for (w in 0 until width) {
                    val check = bl.relative(rightDir, w).above(h)
                    val state = level.getBlockState(check)
                    if (!isEmpty(state)) return if (isFrame(state) && h >= 3 && hasTopFrame(h)) h else 0
                    if (state.`is`(ModBlocks.ALLEY_PORTAL.get())) numPortalBlocks++
                }
                if (!isFrame(level.getBlockState(bl.relative(rightDir.opposite).above(h))) || !isFrame(level.getBlockState(bl.relative(rightDir, width).above(h)))) return 0
                h++
            }
            return if (hasTopFrame(h)) h else 0
        }
        private fun hasTopFrame(h: Int): Boolean {
            val bl = bottomLeft ?: return false
            for (w in 0 until width) if (!isFrame(level.getBlockState(bl.relative(rightDir, w).above(h)))) return false
            return true
        }
        fun isValid(): Boolean = bottomLeft != null && width in 2..21 && height in 3..21
        fun isComplete(): Boolean = isValid() && numPortalBlocks == width * height
        fun createPortalBlocks() {
            val bl = bottomLeft ?: return
            val portalState = ModBlocks.ALLEY_PORTAL.get().defaultBlockState().setValue(AXIS, axis)
            for (w in 0 until width) for (h in 0 until height) level.setBlock(bl.relative(rightDir, w).above(h), portalState, 18)
        }
    }
}
