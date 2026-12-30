package ru.rlyqaz.divinesouls.worldgen

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.block.RotatedPillarBlock
import net.minecraft.world.level.block.state.BlockState
import ru.rlyqaz.divinesouls.block.ModBlocks
import kotlin.math.abs

/** EndTree — Конструктор кроны и ствола Дерева Края с рандомизацией высоты и разноуровневыми кронами */
object EndTree {

    fun growTree(
        level: LevelAccessor,
        pos: BlockPos,
        random: RandomSource
    ): Boolean {
        level.removeBlock(pos, false)

        val logY = ModBlocks.END_WOOD_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y)
        val leavesState = ModBlocks.END_WOOD_LEAVES.get().defaultBlockState()

        val horizDirs = arrayOf(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)
        val mainDir = horizDirs[random.nextInt(horizDirs.size)]
        val oppDir = mainDir.opposite

        // 1. Узловатые корни у основания (1..2 блока в высоту с рандомом по сторонам)
        val trunkHeight = 4 + random.nextInt(4) // 4..7 блоков основного ствола
        for (h in 0..1) {
            val centerPos = pos.above(h)
            if (isReplaceable(level, centerPos)) level.setBlock(centerPos, logY, 2)
        }
        for (d in horizDirs) {
            val rootHeight = if (random.nextFloat() < 0.45f) 2 else 1
            for (h in 0 until rootHeight) {
                val rootPos = pos.above(h).relative(d)
                if (isReplaceable(level, rootPos)) level.setBlock(rootPos, logY, 2)
            }
        }

        // 2. Основной ствол
        for (h in 2..trunkHeight) {
            val trunkPos = pos.above(h)
            if (isReplaceable(level, trunkPos)) level.setBlock(trunkPos, logY, 2)
        }

        // 3. Нижняя ветка и компактная малая крона (ниже основной на 2-3 блока и заметно меньше по размеру)
        val lowBranchStart = pos.above((trunkHeight - 1).coerceAtLeast(3))
        val lowStep1 = lowBranchStart.relative(mainDir)
        if (isReplaceable(level, lowStep1)) level.setBlock(lowStep1, logY, 2)

        val lowExtend = random.nextBoolean()
        val lowTipBase = if (lowExtend) {
            val step2 = lowStep1.above().relative(mainDir)
            if (isReplaceable(level, step2)) level.setBlock(step2, logY, 2)
            step2
        } else {
            val stepUp = lowStep1.above()
            if (isReplaceable(level, stepUp)) level.setBlock(stepUp, logY, 2)
            stepUp
        }
        buildSmallLeavesCap(level, lowTipBase, leavesState, random)

        // 4. Верхняя главная ветка и пышная большая крона (выше и шире)
        val highStart = pos.above(trunkHeight + 1)
        if (isReplaceable(level, highStart)) level.setBlock(highStart, logY, 2)
        val highStep1 = highStart.relative(oppDir)
        val highStep2 = highStep1.above().relative(oppDir)
        val bigCapSupport = highStep2.above()
        val bigCapCenter = bigCapSupport.above()

        for (p in listOf(highStep1, highStep2, bigCapSupport, bigCapCenter)) {
            if (isReplaceable(level, p)) level.setBlock(p, logY, 2)
        }
        buildBigLeavesCap(level, bigCapCenter, leavesState, random)

        // 5. С шансом 35% на высоких деревьях — небольшой боковой отросток с мини-шапкой
        if (trunkHeight >= 6 && random.nextFloat() < 0.35f) {
            val sideDir = mainDir.clockWise
            val sideAnchor = pos.above(trunkHeight).relative(sideDir)
            val sideTip = sideAnchor.above().relative(sideDir)
            if (isReplaceable(level, sideAnchor)) level.setBlock(sideAnchor, logY, 2)
            if (isReplaceable(level, sideTip)) level.setBlock(sideTip, logY, 2)
            buildSmallLeavesCap(level, sideTip, leavesState, random)
        }

        return true
    }

    /** Компактная малая крона (основание 3x3 со скруглёнными углами + верхняя крестовина) */
    private fun buildSmallLeavesCap(level: LevelAccessor, logPos: BlockPos, leaves: BlockState, random: RandomSource) {
        for (lx in -1..1) {
            for (lz in -1..1) {
                if (lx == 0 && lz == 0) continue
                if (abs(lx) == 1 && abs(lz) == 1 && random.nextFloat() < 0.35f) continue
                val p = logPos.offset(lx, 0, lz)
                if (isReplaceable(level, p)) level.setBlock(p, leaves, 2)
            }
        }
        val topLayer = logPos.above()
        val topOffsets = listOf(0 to 0, 1 to 0, -1 to 0, 0 to 1, 0 to -1)
        for ((ox, oz) in topOffsets) {
            val p = topLayer.offset(ox, 0, oz)
            if (isReplaceable(level, p)) level.setBlock(p, leaves, 2)
        }
    }

    /** Пышная большая крона (нижний ободок + основной ярус 5x5 + верхний купол 3x3) */
    private fun buildBigLeavesCap(level: LevelAccessor, logPos: BlockPos, leaves: BlockState, random: RandomSource) {
        val layer1 = logPos.below()
        for (lx in -2..2) {
            for (lz in -2..2) {
                val absX = abs(lx)
                val absZ = abs(lz)
                if (absX == 2 && absZ == 2) continue
                if ((absX == 2 && absZ == 1) || (absX == 1 && absZ == 2)) continue

                val p = layer1.offset(lx, 0, lz)
                if (level.getBlockState(p).`is`(ModBlocks.END_WOOD_LOG.get())) continue
                if (isReplaceable(level, p)) level.setBlock(p, leaves, 2)
            }
        }

        for (lx in -2..2) {
            for (lz in -2..2) {
                if (lx == 0 && lz == 0) continue
                if (abs(lx) == 2 && abs(lz) == 2) continue

                val p = logPos.offset(lx, 0, lz)
                if (isReplaceable(level, p)) level.setBlock(p, leaves, 2)
            }
        }

        val layer3 = logPos.above()
        for (lx in -1..1) {
            for (lz in -1..1) {
                if (abs(lx) == 1 && abs(lz) == 1 && random.nextBoolean()) continue

                val p = layer3.offset(lx, 0, lz)
                if (isReplaceable(level, p)) level.setBlock(p, leaves, 2)
            }
        }
    }

    private fun isReplaceable(level: LevelAccessor, pos: BlockPos): Boolean {
        return level.isEmptyBlock(pos) ||
                level.getBlockState(pos).`is`(ModBlocks.END_BUSH_GRASS.get()) ||
                level.getBlockState(pos).`is`(ModBlocks.END_GRASS_BLOCK.get())
    }
}
