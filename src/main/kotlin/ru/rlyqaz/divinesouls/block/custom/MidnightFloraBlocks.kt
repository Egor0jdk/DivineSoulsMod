package ru.rlyqaz.divinesouls.block.custom


/** MidnightFloraBlocks — Полуночный дёрн, флора, саженцы и плоды жизни Инсомнии */
import com.mojang.serialization.MapCodec
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.FluidTags
import net.minecraft.util.RandomSource
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.BonemealableBlock
import net.minecraft.world.level.block.BushBlock
import net.minecraft.world.level.block.DoublePlantBlock
import net.minecraft.world.level.block.SnowLayerBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.lighting.LightEngine
import net.minecraft.world.level.pathfinder.PathType
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.worldgen.InsomniaFeature

class MidnightGrassBlock(properties: Properties) : Block(properties), BonemealableBlock {
    companion object {
        private fun canBeGrass(state: BlockState, level: LevelReader, pos: BlockPos): Boolean {
            val abovePos = pos.above()
            val aboveState = level.getBlockState(abovePos)
            if (aboveState.`is`(net.minecraft.world.level.block.Blocks.SNOW) &&
                aboveState.getValue(SnowLayerBlock.LAYERS) == 1
            ) return true
            if (aboveState.fluidState.amount == 8) return false
            val lightBlocked = LightEngine.getLightBlockInto(
                level, state, pos, aboveState, abovePos,
                Direction.UP, aboveState.getLightBlock(level, abovePos)
            )
            return lightBlocked < level.maxLightLevel
        }

        private fun canPropagate(state: BlockState, level: LevelReader, pos: BlockPos): Boolean =
            canBeGrass(state, level, pos) && !level.getFluidState(pos.above()).`is`(FluidTags.WATER)
    }

    override fun isRandomlyTicking(state: BlockState): Boolean = true

    override fun randomTick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
        if (!canBeGrass(state, level, pos)) {
            if (!level.isAreaLoaded(pos, 1)) return
            level.setBlockAndUpdate(pos, ModBlocks.MIDNIGHT_DIRT.get().defaultBlockState())
            return
        }
        if (!level.isAreaLoaded(pos, 3)) return
        if (level.getMaxLocalRawBrightness(pos.above()) >= 4) {
            val defaultGrass = this.defaultBlockState()
            repeat(4) {
                val targetPos = pos.offset(
                    random.nextInt(3) - 1,
                    random.nextInt(5) - 3,
                    random.nextInt(3) - 1
                )
                if (level.getBlockState(targetPos).`is`(ModBlocks.MIDNIGHT_DIRT.get()) &&
                    canPropagate(defaultGrass, level, targetPos)
                ) {
                    level.setBlockAndUpdate(targetPos, defaultGrass)
                }
            }
        }
    }

    override fun isValidBonemealTarget(level: LevelReader, pos: BlockPos, state: BlockState): Boolean =
        level.getBlockState(pos.above()).isAir

    override fun isBonemealSuccess(level: Level, random: RandomSource, pos: BlockPos, state: BlockState): Boolean = true

    override fun performBonemeal(level: ServerLevel, random: RandomSource, pos: BlockPos, state: BlockState) {
        val aboveStart = pos.above()
        val grassState = ModBlocks.MIDNIGHT_GRASS.get().defaultBlockState()
        val flowerState = ModBlocks.MIDNIGHT_FLOWER.get().defaultBlockState()
        val thornState = ModBlocks.MIDNIGHT_THORN.get().defaultBlockState()

        outer@ for (attempt in 0 until 48) {
            var targetPos = aboveStart
            val steps = attempt / 16
            var step = 0
            while (step < steps) {
                targetPos = targetPos.offset(
                    random.nextInt(3) - 1,
                    (random.nextInt(3) - 1) * random.nextInt(3) / 2,
                    random.nextInt(3) - 1
                )
                if (!level.getBlockState(targetPos.below()).`is`(this) ||
                    level.getBlockState(targetPos).isCollisionShapeFullBlock(level, targetPos)
                ) {
                    continue@outer
                }
                step++
            }
            if (level.getBlockState(targetPos).isAir && level.getBlockState(targetPos.below()).`is`(this)) {
                val roll = random.nextInt(18)
                if (roll == 0 && level.getBlockState(targetPos.above()).isAir) {
                    DoublePlantBlock.placeAt(level, thornState, targetPos, 3)
                } else {
                    val plant = if (roll <= 2) flowerState else grassState
                    if (plant.canSurvive(level, targetPos)) {
                        level.setBlock(targetPos, plant, 3)
                    }
                }
            }
        }
    }
}

class MidnightGrassPlantBlock(properties: Properties) : BushBlock(properties) {
    companion object {
        val CODEC: MapCodec<MidnightGrassPlantBlock> = simpleCodec(::MidnightGrassPlantBlock)
        private val SHAPE: VoxelShape = box(2.0, 0.0, 2.0, 14.0, 13.0, 14.0)
    }

    override fun codec(): MapCodec<out BushBlock> = CODEC
    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE
    override fun mayPlaceOn(state: BlockState, level: BlockGetter, pos: BlockPos): Boolean =
        state.`is`(ModBlocks.MIDNIGHT_GRASS_BLOCK.get()) || state.`is`(ModBlocks.MIDNIGHT_DIRT.get()) || state.`is`(ModBlocks.GREAT_GRASS_BLOCK.get()) || state.`is`(ModBlocks.GREAT_SOIL.get())
}

class MidnightFlowerBlock(properties: Properties) : BushBlock(properties) {
    companion object {
        val CODEC: MapCodec<MidnightFlowerBlock> = simpleCodec(::MidnightFlowerBlock)
        private val SHAPE: VoxelShape = box(5.0, 0.0, 5.0, 11.0, 11.0, 11.0)
    }

    override fun codec(): MapCodec<out BushBlock> = CODEC
    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE
    override fun mayPlaceOn(state: BlockState, level: BlockGetter, pos: BlockPos): Boolean =
        state.`is`(ModBlocks.MIDNIGHT_GRASS_BLOCK.get()) || state.`is`(ModBlocks.MIDNIGHT_DIRT.get()) || state.`is`(ModBlocks.GREAT_GRASS_BLOCK.get()) || state.`is`(ModBlocks.GREAT_SOIL.get())
}

class MidnightThornBlock(properties: Properties) : DoublePlantBlock(properties) {
    override fun mayPlaceOn(state: BlockState, level: BlockGetter, pos: BlockPos): Boolean =
        state.`is`(ModBlocks.MIDNIGHT_GRASS_BLOCK.get()) || state.`is`(ModBlocks.MIDNIGHT_DIRT.get()) || state.`is`(ModBlocks.GREAT_GRASS_BLOCK.get()) || state.`is`(ModBlocks.GREAT_SOIL.get())

    override fun getBlockPathType(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        mob: net.minecraft.world.entity.Mob?
    ): PathType = PathType.DAMAGE_OTHER

    override fun entityInside(state: BlockState, level: Level, pos: BlockPos, entity: Entity) {
        if (entity is LivingEntity) {
            entity.makeStuckInBlock(state, net.minecraft.world.phys.Vec3(0.75, 0.9, 0.75))
            if (!level.isClientSide && entity.tickCount % 10 == 0) {
                entity.hurt(level.damageSources().sweetBerryBush(), 2.5f)
            }
        }
    }
}

class MidnightSaplingBlock(properties: Properties) : BushBlock(properties), BonemealableBlock {
    companion object {
        val CODEC: MapCodec<MidnightSaplingBlock> = simpleCodec(::MidnightSaplingBlock)
        private val SHAPE: VoxelShape = box(2.0, 0.0, 2.0, 14.0, 12.0, 14.0)
    }

    override fun codec(): MapCodec<out BushBlock> = CODEC
    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE
    override fun mayPlaceOn(state: BlockState, level: BlockGetter, pos: BlockPos): Boolean =
        state.`is`(ModBlocks.MIDNIGHT_GRASS_BLOCK.get()) || state.`is`(ModBlocks.MIDNIGHT_DIRT.get()) || state.`is`(ModBlocks.GREAT_GRASS_BLOCK.get()) || state.`is`(ModBlocks.GREAT_SOIL.get())

    private fun findGiantSaplingOrigin(level: LevelReader, pos: BlockPos): BlockPos? {
        for (ox in -1..0) {
            for (oz in -1..0) {
                val origin = pos.offset(ox, 0, oz)
                var allFour = true
                for (dx in 0..1) {
                    for (dz in 0..1) {
                        if (!level.getBlockState(origin.offset(dx, 0, dz)).`is`(this)) {
                            allFour = false
                            break
                        }
                    }
                    if (!allFour) break
                }
                if (allFour) return origin
            }
        }
        return null
    }

    private fun tryGrowTree(level: ServerLevel, pos: BlockPos, random: RandomSource) {
        val giantOrigin = findGiantSaplingOrigin(level, pos)
        if (giantOrigin != null) {
            if (InsomniaFeature.growGiantMidnightTree(level, giantOrigin, random, natural = false)) return
        }
        InsomniaFeature.growMidnightTree(level, pos, random, natural = false)
    }

    override fun randomTick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
        if (random.nextInt(7) == 0) {
            tryGrowTree(level, pos, random)
        }
    }

    override fun isValidBonemealTarget(level: LevelReader, pos: BlockPos, state: BlockState): Boolean = true
    override fun isBonemealSuccess(level: Level, random: RandomSource, pos: BlockPos, state: BlockState): Boolean =
        random.nextFloat() < 0.45f

    override fun performBonemeal(level: ServerLevel, random: RandomSource, pos: BlockPos, state: BlockState) {
        tryGrowTree(level, pos, random)
    }
}

class LifeFruitPodBlock(properties: Properties) : Block(properties) {
    companion object {
        private val SHAPE: VoxelShape = box(4.0, 8.0, 4.0, 12.0, 16.0, 12.0)
    }

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

    override fun getCloneItemStack(
        state: BlockState,
        target: net.minecraft.world.phys.HitResult,
        level: LevelReader,
        pos: BlockPos,
        player: net.minecraft.world.entity.player.Player
    ): net.minecraft.world.item.ItemStack = net.minecraft.world.item.ItemStack(ru.rlyqaz.divinesouls.item.ModItems.LIFE_FRUIT.get())

    override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos): Boolean =
        level.getBlockState(pos.above()).`is`(ModBlocks.MIDNIGHT_LEAVES.get())

    override fun updateShape(
        state: BlockState,
        direction: Direction,
        neighborState: BlockState,
        level: net.minecraft.world.level.LevelAccessor,
        pos: BlockPos,
        neighborPos: BlockPos
    ): BlockState {
        return if (direction == Direction.UP && !canSurvive(state, level, pos)) {
            net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
        } else {
            super.updateShape(state, direction, neighborState, level, pos, neighborPos)
        }
    }
}
