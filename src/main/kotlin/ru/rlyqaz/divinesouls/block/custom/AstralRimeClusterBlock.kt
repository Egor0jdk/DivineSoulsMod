package ru.rlyqaz.divinesouls.block.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape

/** AstralRimeClusterBlock — Висячий кристалл Астрального инея в Финальной Аллее */
class AstralRimeClusterBlock(properties: Properties) : Block(properties) {
    companion object {
        private val HANGING_SHAPE: VoxelShape = box(3.0, 3.0, 3.0, 13.0, 16.0, 13.0)
    }

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = HANGING_SHAPE

    override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos): Boolean {
        val abovePos = pos.above()
        val aboveState = level.getBlockState(abovePos)
        return aboveState.isFaceSturdy(level, abovePos, Direction.DOWN)
    }

    override fun updateShape(
        state: BlockState,
        direction: Direction,
        neighborState: BlockState,
        level: LevelAccessor,
        pos: BlockPos,
        neighborPos: BlockPos
    ): BlockState {
        if (direction == Direction.UP && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState()
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos)
    }
}
