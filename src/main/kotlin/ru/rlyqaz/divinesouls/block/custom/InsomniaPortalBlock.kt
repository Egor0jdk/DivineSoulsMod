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
import net.minecraft.world.entity.Entity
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
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.portal.DimensionTransition
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks

/** InsomniaPortalBlock — Блок портала в измерение Инсомния (Insomnia) */
class InsomniaPortalBlock(properties: Properties) : Block(properties), Portal {

    companion object {
        val AXIS: EnumProperty<Direction.Axis> = BlockStateProperties.HORIZONTAL_AXIS
        private val X_AXIS_AABB: VoxelShape = box(0.0, 0.0, 6.0, 16.0, 16.0, 10.0)
        private val Z_AXIS_AABB: VoxelShape = box(6.0, 0.0, 0.0, 10.0, 16.0, 16.0)

        val INSOMNIA_KEY: ResourceKey<Level> = ResourceKey.create(
            Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "insomnia")
        )

        fun trySpawnPortal(level: LevelAccessor, pos: BlockPos): Boolean {
            val shapeX = PortalShape(level, pos, Direction.Axis.X)
            if (shapeX.isValid() && shapeX.numPortalBlocks == 0) {
                shapeX.createPortalBlocks()
                return true
            }
            val shapeZ = PortalShape(level, pos, Direction.Axis.Z)
            if (shapeZ.isValid() && shapeZ.numPortalBlocks == 0) {
                shapeZ.createPortalBlocks()
                return true
            }
            return false
        }
    }

    init {
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X))
    }

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
        return when (state.getValue(AXIS)) {
            Direction.Axis.Z -> Z_AXIS_AABB
            else -> X_AXIS_AABB
        }
    }

    override fun updateShape(
        state: BlockState,
        direction: Direction,
        neighborState: BlockState,
        level: LevelAccessor,
        pos: BlockPos,
        neighborPos: BlockPos
    ): BlockState {
        val dirAxis = direction.axis
        val portalAxis = state.getValue(AXIS)
        val isSide = portalAxis != dirAxis && dirAxis.isHorizontal
        return if (!isSide && !neighborState.`is`(this) && !PortalShape(level, pos, portalAxis).isComplete()) {
            Blocks.AIR.defaultBlockState()
        } else {
            super.updateShape(state, direction, neighborState, level, pos, neighborPos)
        }
    }

    override fun entityInside(state: BlockState, level: Level, pos: BlockPos, entity: Entity) {
        if (entity.canUsePortal(false)) {
            entity.setAsInsidePortal(this, pos)
        }
    }

    override fun getPortalTransitionTime(level: ServerLevel, entity: Entity): Int =
        if (entity is net.minecraft.world.entity.player.Player && entity.abilities.instabuild) 1 else 80

    override fun getPortalDestination(serverLevel: ServerLevel, entity: Entity, pos: BlockPos): DimensionTransition? {
        val enteringInsomnia = serverLevel.dimension() != INSOMNIA_KEY
        val targetKey = if (enteringInsomnia) INSOMNIA_KEY else Level.OVERWORLD
        val destLevel = serverLevel.server.getLevel(targetKey) ?: return null

        val tag = entity.persistentData
        val searchOrigin = if (enteringInsomnia) {
            tag.putDouble("InsomniaReturnX", entity.x)
            tag.putDouble("InsomniaReturnY", entity.y)
            tag.putDouble("InsomniaReturnZ", entity.z)
            pos
        } else if (tag.contains("InsomniaReturnX")) {
            BlockPos.containing(
                tag.getDouble("InsomniaReturnX"),
                tag.getDouble("InsomniaReturnY"),
                tag.getDouble("InsomniaReturnZ")
            )
        } else {
            pos
        }

        val destPos = findOrCreateReturnPortal(destLevel, searchOrigin)
        val destState = destLevel.getBlockState(destPos)
        val exitYaw = if (destState.`is`(ModBlocks.INSOMNIA_PORTAL.get())) computePortalExitYaw(destState.getValue(AXIS), entity.yRot) else entity.yRot
        return DimensionTransition(
            destLevel,
            Vec3(destPos.x + 0.5, destPos.y.toDouble(), destPos.z + 0.5),
            Vec3.ZERO,
            exitYaw,
            entity.xRot,
            DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET)
        )
    }

    private fun computePortalExitYaw(destAxis: Direction.Axis, currentYaw: Float): Float {
        val norm = net.minecraft.util.Mth.wrapDegrees(currentYaw)
        return if (destAxis == Direction.Axis.X) {
            if (kotlin.math.abs(norm) > 90.0f) 180.0f else 0.0f
        } else {
            if (norm > 0.0f) 90.0f else -90.0f
        }
    }

    private fun findOrCreateReturnPortal(destLevel: ServerLevel, sourcePos: BlockPos): BlockPos {
        val portalBlock = ModBlocks.INSOMNIA_PORTAL.get()
        val searchRadius = 128
        val baseX = sourcePos.x.coerceIn(-29999000, 29999000)
        val baseZ = sourcePos.z.coerceIn(-29999000, 29999000)

        var closestPortal: BlockPos? = null
        var closestDistSq = Double.MAX_VALUE

        val mutable = BlockPos.MutableBlockPos()
        for (dx in -searchRadius..searchRadius step 2) {
            for (dz in -searchRadius..searchRadius step 2) {
                val cx = baseX + dx
                val cz = baseZ + dz
                val topY = destLevel.getHeight(Heightmap.Types.MOTION_BLOCKING, cx, cz)
                val minY = (topY - 24).coerceAtLeast(destLevel.minBuildHeight)
                val maxY = (topY + 16).coerceAtMost(destLevel.maxBuildHeight - 1)
                for (y in minY..maxY) {
                    mutable.set(cx, y, cz)
                    if (destLevel.getBlockState(mutable).`is`(portalBlock)) {
                        val dSq = (dx * dx + dz * dz).toDouble()
                        if (dSq < closestDistSq) {
                            closestDistSq = dSq
                            closestPortal = mutable.immutable()
                        }
                    }
                }
            }
        }
        val foundPortal = closestPortal
        if (foundPortal != null) {
            var floor: BlockPos = foundPortal
            while (destLevel.getBlockState(floor.below()).`is`(portalBlock)) {
                floor = floor.below()
            }
            return floor
        }

        val frameBase = findSolidIslandSpot(destLevel, baseX, baseZ)
        val frameState = ModBlocks.SOUL_ASH.get().defaultBlockState()
        val portalState = portalBlock.defaultBlockState().setValue(AXIS, Direction.Axis.X)
        // 1. Расчищаем только проход перед/за проёмом (X: 0..1, Z: -1..1), не ломая соседний рельеф по бокам рамки
        for (px in 0..1) {
            for (pz in -1..1) {
                for (py in 1..3) {
                    val clearPos = frameBase.offset(px, py, pz)
                    if (!destLevel.getBlockState(clearPos).isAir) {
                        destLevel.setBlockAndUpdate(clearPos, Blocks.AIR.defaultBlockState())
                    }
                }
            }
        }

        // 2. Мини-ступеньки из Пепла душ (как обсидиановые края у портала в Незер) — ТОЛЬКО если под ногами пустота/жидкость!
        for (px in 0..1) {
            for (pz in listOf(-1, 1)) {
                val stepPos = frameBase.offset(px, 0, pz)
                if (!destLevel.getBlockState(stepPos).isSolidRender(destLevel, stepPos)) {
                    destLevel.setBlockAndUpdate(stepPos, frameState)
                }
            }
        }

        // 3. Сама рамка 4x5 из Пепла душ (X: -1..2, Y: 0..4)
        for (fx in -1..2) {
            destLevel.setBlockAndUpdate(frameBase.offset(fx, 0, 0), frameState)
            destLevel.setBlockAndUpdate(frameBase.offset(fx, 4, 0), frameState)
        }
        for (fy in 1..3) {
            destLevel.setBlockAndUpdate(frameBase.offset(-1, fy, 0), frameState)
            destLevel.setBlockAndUpdate(frameBase.offset(2, fy, 0), frameState)
            destLevel.setBlockAndUpdate(frameBase.offset(0, fy, 0), portalState)
            destLevel.setBlockAndUpdate(frameBase.offset(1, fy, 0), portalState)
        }

        return frameBase.offset(0, 1, 0)
    }

    private fun findSolidIslandSpot(level: ServerLevel, originX: Int, originZ: Int): BlockPos {
        val isInsomnia = level.dimension() == INSOMNIA_KEY
        val grassBlock = ModBlocks.MIDNIGHT_GRASS_BLOCK.get()

        for (radius in 0..128 step 16) {
            for (dx in -radius..radius step 16) {
                for (dz in -radius..radius step 16) {
                    if (radius != 0 && kotlin.math.abs(dx) != radius && kotlin.math.abs(dz) != radius) continue
                    val sx = originX + dx
                    val sz = originZ + dz
                    level.getChunk(sx shr 4, sz shr 4)
                    val topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz)
                    if (topY < level.minBuildHeight + 12) continue

                    val groundPos = BlockPos(sx, topY - 1, sz)
                    val groundState = level.getBlockState(groundPos)
                    if (!groundState.fluidState.isEmpty) continue

                    val isGoodGround = if (isInsomnia) {
                        groundState.`is`(grassBlock)
                    } else {
                        groundState.isSolidRender(level, groundPos)
                    }

                    if (isGoodGround) {
                        // Проверяем, что соседние углы площадки 5x5 тоже стоят на суше, а не на самом краю обрыва
                        val c1 = level.getBlockState(groundPos.offset(2, 0, 2)).isSolidRender(level, groundPos.offset(2, 0, 2))
                        val c2 = level.getBlockState(groundPos.offset(-2, 0, -2)).isSolidRender(level, groundPos.offset(-2, 0, -2))
                        if (c1 && c2) {
                            return BlockPos(sx, topY, sz)
                        }
                    }
                }
            }
        }
        val fallbackY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, originX, originZ)
            .coerceAtLeast(80)
        return BlockPos(originX, fallbackY, originZ)
    }

    override fun animateTick(state: BlockState, level: Level, pos: BlockPos, random: RandomSource) {
        if (random.nextInt(100) == 0) {
            level.playLocalSound(
                pos.x + 0.5, pos.y + 0.5, pos.z + 0.5,
                SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS,
                0.5f, random.nextFloat() * 0.4f + 0.6f, false
            )
        }
        repeat(4) {
            val px = pos.x + random.nextDouble()
            val py = pos.y + random.nextDouble()
            val pz = pos.z + random.nextDouble()
            val vx = (random.nextFloat() - 0.5) * 0.45
            val vy = (random.nextFloat() - 0.5) * 0.45
            val vz = (random.nextFloat() - 0.5) * 0.45
            level.addParticle(ParticleTypes.WITCH, px, py, pz, vx, vy, vz)
        }
    }

    override fun rotate(state: BlockState, rot: Rotation): BlockState {
        return when (rot) {
            Rotation.COUNTERCLOCKWISE_90, Rotation.CLOCKWISE_90 -> when (state.getValue(AXIS)) {
                Direction.Axis.Z -> state.setValue(AXIS, Direction.Axis.X)
                Direction.Axis.X -> state.setValue(AXIS, Direction.Axis.Z)
                else -> state
            }
            else -> state
        }
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(AXIS)
    }

    class PortalShape(
        private val level: LevelAccessor,
        pos: BlockPos,
        private val axis: Direction.Axis
    ) {
        private val rightDir: Direction = if (axis == Direction.Axis.X) Direction.WEST else Direction.SOUTH
        private var bottomLeft: BlockPos? = null
        private var height: Int = 0
        private var width: Int = 0
        var numPortalBlocks: Int = 0
            private set

        init {
            var cur = pos
            while (cur.y > level.minBuildHeight && isEmpty(level.getBlockState(cur.below()))) {
                cur = cur.below()
            }
            val distToLeft = getDistanceUntilEdgeAboveFrame(cur, rightDir.opposite) - 1
            if (distToLeft >= 0) {
                val bl = cur.relative(rightDir.opposite, distToLeft)
                val w = getDistanceUntilEdgeAboveFrame(bl, rightDir)
                if (w in 2..21) {
                    bottomLeft = bl
                    width = w
                    height = calculatePortalHeight()
                }
            }
        }

        private fun isEmpty(state: BlockState): Boolean =
            state.isAir || state.`is`(ModBlocks.INSOMNIA_PORTAL.get())

        private fun isFrame(state: BlockState): Boolean =
            state.`is`(ModBlocks.SOUL_ASH.get())

        private fun getDistanceUntilEdgeAboveFrame(pos: BlockPos, dir: Direction): Int {
            for (i in 0..21) {
                val check = pos.relative(dir, i)
                if (!isEmpty(level.getBlockState(check)) || !isFrame(level.getBlockState(check.below()))) {
                    return i
                }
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
                    if (!isEmpty(state)) {
                        return if (isFrame(state) && h >= 3 && hasTopFrame(h)) h else 0
                    }
                    if (state.`is`(ModBlocks.INSOMNIA_PORTAL.get())) {
                        numPortalBlocks++
                    }
                }
                if (!isFrame(level.getBlockState(bl.relative(rightDir.opposite).above(h))) ||
                    !isFrame(level.getBlockState(bl.relative(rightDir, width).above(h)))
                ) {
                    return 0
                }
                h++
            }
            return if (hasTopFrame(h)) h else 0
        }

        private fun hasTopFrame(h: Int): Boolean {
            val bl = bottomLeft ?: return false
            for (w in 0 until width) {
                if (!isFrame(level.getBlockState(bl.relative(rightDir, w).above(h)))) return false
            }
            return true
        }

        fun isValid(): Boolean = bottomLeft != null && width in 2..21 && height in 3..21
        fun isComplete(): Boolean = isValid() && numPortalBlocks == width * height

        fun createPortalBlocks() {
            val bl = bottomLeft ?: return
            val portalState = ModBlocks.INSOMNIA_PORTAL.get().defaultBlockState().setValue(AXIS, axis)
            for (w in 0 until width) {
                for (h in 0 until height) {
                    level.setBlock(bl.relative(rightDir, w).above(h), portalState, 18)
                }
            }
        }
    }
}
