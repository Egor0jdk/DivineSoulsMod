package ru.rlyqaz.divinesouls.block.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.FluidTags
import net.minecraft.util.RandomSource
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.BonemealableBlock
import net.minecraft.world.level.block.DoublePlantBlock
import net.minecraft.world.level.block.SnowLayerBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.lighting.LightEngine
import ru.rlyqaz.divinesouls.block.ModBlocks

/** GreatGrassBlock — Величественный дёрн островов Финальной Аллеи */
class GreatGrassBlock(properties: Properties) : Block(properties), BonemealableBlock {
    companion object {
        private fun canBeGrass(state: BlockState, level: LevelReader, pos: BlockPos): Boolean {
            val abovePos = pos.above()
            val aboveState = level.getBlockState(abovePos)
            if (aboveState.`is`(Blocks.SNOW) && aboveState.getValue(SnowLayerBlock.LAYERS) == 1) return true
            if (aboveState.fluidState.amount == 8) return false
            val lightBlocked = LightEngine.getLightBlockInto(level, state, pos, aboveState, abovePos, Direction.UP, aboveState.getLightBlock(level, abovePos))
            return lightBlocked < level.maxLightLevel
        }
        private fun canPropagate(state: BlockState, level: LevelReader, pos: BlockPos): Boolean =
            canBeGrass(state, level, pos) && !level.getFluidState(pos.above()).`is`(FluidTags.WATER)
    }

    override fun isRandomlyTicking(state: BlockState): Boolean = true

    override fun randomTick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
        if (!canBeGrass(state, level, pos)) {
            if (!level.isAreaLoaded(pos, 1)) return
            level.setBlockAndUpdate(pos, ModBlocks.GREAT_SOIL.get().defaultBlockState())
            return
        }
        if (!level.isAreaLoaded(pos, 3)) return
        if (level.getMaxLocalRawBrightness(pos.above()) >= 4) {
            val defaultGrass = this.defaultBlockState()
            repeat(4) {
                val targetPos = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1)
                if (level.getBlockState(targetPos).`is`(ModBlocks.GREAT_SOIL.get()) && canPropagate(defaultGrass, level, targetPos)) {
                    level.setBlockAndUpdate(targetPos, defaultGrass)
                }
            }
        }
    }

    override fun isValidBonemealTarget(level: LevelReader, pos: BlockPos, state: BlockState): Boolean = level.getBlockState(pos.above()).isAir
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
                targetPos = targetPos.offset(random.nextInt(3) - 1, (random.nextInt(3) - 1) * random.nextInt(3) / 2, random.nextInt(3) - 1)
                if (!level.getBlockState(targetPos.below()).`is`(this) || level.getBlockState(targetPos).isCollisionShapeFullBlock(level, targetPos)) continue@outer
                step++
            }
            if (level.getBlockState(targetPos).isAir && level.getBlockState(targetPos.below()).`is`(this)) {
                val roll = random.nextInt(18)
                if (roll == 0 && level.getBlockState(targetPos.above()).isAir) DoublePlantBlock.placeAt(level, thornState, targetPos, 3)
                else {
                    val plant = if (roll <= 2) flowerState else grassState
                    if (plant.canSurvive(level, targetPos)) level.setBlock(targetPos, plant, 3)
                }
            }
        }
    }
}
