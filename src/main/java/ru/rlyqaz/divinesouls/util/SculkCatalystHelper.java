package ru.rlyqaz.divinesouls.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import ru.rlyqaz.divinesouls.block.ModBlocks;

public final class SculkCatalystHelper {
    private SculkCatalystHelper() {}

    public static boolean isSculkOrSculkGrass(BlockState state, Block target) {
        if (state.is(target)) return true;
        return target == Blocks.SCULK && state.is(ModBlocks.INSTANCE.getSCULK_GRASS_BLOCK().get());
    }

    public static boolean isCustomSculkReplaceable(BlockState state, TagKey<Block> tag) {
        if (state.is(tag)) return true;
        if (tag == BlockTags.SCULK_REPLACEABLE) {
            return state.is(BlockTags.LOGS) ||
                state.is(BlockTags.LEAVES) ||
                state.is(BlockTags.FLOWERS) ||
                state.is(Blocks.VINE) ||
                isFoliage(state);
        }
        return false;
    }

    private static boolean isFoliage(BlockState state) {
        return state.is(Blocks.SHORT_GRASS) ||
            state.is(Blocks.TALL_GRASS) ||
            state.is(Blocks.FERN) ||
            state.is(Blocks.LARGE_FERN) ||
            state.is(Blocks.DEAD_BUSH) ||
            state.is(Blocks.SWEET_BERRY_BUSH);
    }

    public static boolean handleSculkSetBlock(LevelAccessor level, BlockPos pos, BlockState newState, int flags) {
        BlockState oldState = level.getBlockState(pos);

        if (newState.is(Blocks.SCULK_VEIN)) {
            if (oldState.is(Blocks.VINE)) {
                convertVineColumn(level, pos, flags);
                return true;
            }
            if (oldState.is(BlockTags.FLOWERS) || isFoliage(oldState)) {
                infectDirtBelow(level, pos.below(), flags);
                BlockState rep = oldState.is(BlockTags.FLOWERS)
                    ? ModBlocks.INSTANCE.getSCULK_FLOWER().get().defaultBlockState()
                    : ModBlocks.INSTANCE.getSCULK_GRASS().get().defaultBlockState();
                return replacePlantWithSingle(level, pos, oldState, rep, flags);
            }
            boolean converted = false;
            boolean touchesTreeOrSculkGrass = false;
            for (Direction dir : Direction.values()) {
                BlockPos adj = pos.relative(dir);
                BlockState adjState = level.getBlockState(adj);
                if (adjState.is(BlockTags.LOGS)) {
                    convertSingleLog(level, adj, adjState, flags);
                    converted = true;
                    touchesTreeOrSculkGrass = true;
                } else if (adjState.is(BlockTags.LEAVES)) {
                    convertSingleLeaves(level, adj, adjState, flags);
                    converted = true;
                    touchesTreeOrSculkGrass = true;
                } else if (adjState.is(Blocks.VINE)) {
                    convertVineColumn(level, adj, flags);
                    converted = true;
                } else if (adjState.is(ModBlocks.INSTANCE.getSCULK_LOG().get()) ||
                    adjState.is(ModBlocks.INSTANCE.getSCULK_LEAVES().get()) ||
                    adjState.is(ModBlocks.INSTANCE.getSCULK_GRASS_BLOCK().get())
                ) {
                    touchesTreeOrSculkGrass = true;
                }
            }
            if (converted) return true;

            if (touchesTreeOrSculkGrass) {
                if (level.getBlockState(pos.below()).is(ModBlocks.INSTANCE.getSCULK_GRASS_BLOCK().get())) {
                    if (oldState.isAir() && level.getRandom().nextFloat() < 0.32f) {
                        BlockState plant = level.getRandom().nextInt(6) == 0
                            ? ModBlocks.INSTANCE.getSCULK_FLOWER().get().defaultBlockState()
                            : ModBlocks.INSTANCE.getSCULK_GRASS().get().defaultBlockState();
                        return level.setBlock(pos, plant, flags);
                    }
                }
                return true;
            }
        }
        if (newState.is(Blocks.SCULK)) {
            if (oldState.is(Blocks.VINE)) {
                convertVineColumn(level, pos, flags);
                return true;
            }
            if (oldState.is(Blocks.GRASS_BLOCK) || oldState.is(Blocks.PODZOL) || oldState.is(Blocks.MYCELIUM)) {
                boolean placed = level.setBlock(pos, ModBlocks.INSTANCE.getSCULK_GRASS_BLOCK().get().defaultBlockState(), flags);
                if (placed) {
                    BlockPos abovePos = pos.above();
                    BlockState aboveState = level.getBlockState(abovePos);
                    if (aboveState.is(Blocks.SCULK_VEIN)) {
                        level.setBlock(abovePos, Blocks.AIR.defaultBlockState(), flags);
                    } else if (aboveState.is(BlockTags.FLOWERS)) {
                        replacePlantWithSingle(level, abovePos, aboveState, ModBlocks.INSTANCE.getSCULK_FLOWER().get().defaultBlockState(), flags);
                    } else if (isFoliage(aboveState)) {
                        replacePlantWithSingle(level, abovePos, aboveState, ModBlocks.INSTANCE.getSCULK_GRASS().get().defaultBlockState(), flags);
                    } else if (aboveState.isAir() && level.getRandom().nextFloat() < 0.22f) {
                        BlockState plant = level.getRandom().nextInt(6) == 0
                            ? ModBlocks.INSTANCE.getSCULK_FLOWER().get().defaultBlockState()
                            : ModBlocks.INSTANCE.getSCULK_GRASS().get().defaultBlockState();
                        level.setBlock(abovePos, plant, flags);
                    }
                }
                return placed;
            }
            if (oldState.is(BlockTags.LOGS)) return convertSingleLog(level, pos, oldState, flags);
            if (oldState.is(BlockTags.LEAVES)) return convertSingleLeaves(level, pos, oldState, flags);
            if (oldState.is(BlockTags.FLOWERS)) {
                infectDirtBelow(level, pos.below(), flags);
                return replacePlantWithSingle(level, pos, oldState, ModBlocks.INSTANCE.getSCULK_FLOWER().get().defaultBlockState(), flags);
            }
            if (isFoliage(oldState)) {
                infectDirtBelow(level, pos.below(), flags);
                return replacePlantWithSingle(level, pos, oldState, ModBlocks.INSTANCE.getSCULK_GRASS().get().defaultBlockState(), flags);
            }
        }
        return level.setBlock(pos, newState, flags);
    }

    private static void infectDirtBelow(LevelAccessor level, BlockPos belowPos, int flags) {
        BlockState st = level.getBlockState(belowPos);
        if (st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.PODZOL) || st.is(Blocks.MYCELIUM) || st.is(BlockTags.DIRT)) {
            level.setBlock(belowPos, ModBlocks.INSTANCE.getSCULK_GRASS_BLOCK().get().defaultBlockState(), flags);
        }
    }

    private static void convertVineColumn(LevelAccessor level, BlockPos startPos, int flags) {
        BlockPos top = startPos;
        int up = 0;
        while (up < 16 && level.getBlockState(top.above()).is(Blocks.VINE)) {
            top = top.above();
            up++;
        }

        // 1. Сначала собираем все сегменты столбика лиан в память, пока физика соседей их не сломала
        java.util.ArrayList<BlockPos> positions = new java.util.ArrayList<>();
        java.util.ArrayList<BlockState> states = new java.util.ArrayList<>();
        BlockPos cur = top;
        int down = 0;
        while (down < 24) {
            BlockState st = level.getBlockState(cur);
            if (!st.is(Blocks.VINE)) break;
            positions.add(cur);
            states.add(st);
            cur = cur.below();
            down++;
        }

        if (positions.isEmpty()) return;

        // 2. Проверяем, есть ли у столбика настоящая твёрдая опора (потолок/листва над верхним сегментом или стена/ствол сбоку)
        boolean columnAnchored = false;
        BlockState aboveTop = level.getBlockState(top.above());
        if (!aboveTop.isAir() && !aboveTop.is(Blocks.VINE)) {
            columnAnchored = true;
        }

        Direction[] dirs = {Direction.UP, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        java.util.ArrayList<BlockState> replacements = new java.util.ArrayList<>(positions.size());

        for (int i = 0; i < positions.size(); i++) {
            BlockPos p = positions.get(i);
            BlockState st = states.get(i);
            BlockState vein = Blocks.SCULK_VEIN.defaultBlockState();
            boolean segmentHasSupport = false;

            for (Direction dir : dirs) {
                if (st.getValue(VineBlock.getPropertyForFace(dir))) {
                    BlockState sup = level.getBlockState(p.relative(dir));
                    if (!sup.isAir() && !sup.is(Blocks.VINE)) {
                        vein = vein.setValue(MultifaceBlock.getFaceProperty(dir), true);
                        segmentHasSupport = true;
                        columnAnchored = true;
                    }
                }
            }

            // Если нижний сегмент гирлянды висит в воздухе под верхней жилой (как в SculkInfectionManager), сохраняем его грань
            if (!segmentHasSupport && columnAnchored) {
                for (Direction dir : dirs) {
                    if (st.getValue(VineBlock.getPropertyForFace(dir))) {
                        vein = vein.setValue(MultifaceBlock.getFaceProperty(dir), true);
                        segmentHasSupport = true;
                    }
                }
                if (!segmentHasSupport) {
                    vein = vein.setValue(MultifaceBlock.getFaceProperty(Direction.UP), true);
                }
            }

            replacements.add(vein);
        }

        // 3. Применяем замену разом без промежуточных сносов
        for (int i = 0; i < positions.size(); i++) {
            BlockPos p = positions.get(i);
            BlockState target = columnAnchored ? replacements.get(i) : Blocks.AIR.defaultBlockState();
            level.setBlock(p, target, 2);
        }
    }

    private static boolean convertSingleLog(LevelAccessor level, BlockPos pos, BlockState oldState, int flags) {
        BlockState newLog = ModBlocks.INSTANCE.getSCULK_LOG().get().defaultBlockState();
        if (oldState.hasProperty(RotatedPillarBlock.AXIS) && newLog.hasProperty(RotatedPillarBlock.AXIS)) {
            newLog = newLog.setValue(RotatedPillarBlock.AXIS, oldState.getValue(RotatedPillarBlock.AXIS));
        }
        return level.setBlock(pos, newLog, flags);
    }

    private static boolean convertSingleLeaves(LevelAccessor level, BlockPos pos, BlockState oldState, int flags) {
        BlockState newLeaves = ModBlocks.INSTANCE.getSCULK_LEAVES().get().defaultBlockState();
        if (oldState.hasProperty(LeavesBlock.DISTANCE) && newLeaves.hasProperty(LeavesBlock.DISTANCE)) {
            newLeaves = newLeaves.setValue(LeavesBlock.DISTANCE, oldState.getValue(LeavesBlock.DISTANCE));
        }
        if (oldState.hasProperty(LeavesBlock.PERSISTENT) && newLeaves.hasProperty(LeavesBlock.PERSISTENT)) {
            newLeaves = newLeaves.setValue(LeavesBlock.PERSISTENT, oldState.getValue(LeavesBlock.PERSISTENT));
        }
        return level.setBlock(pos, newLeaves, flags);
    }

    private static boolean replacePlantWithSingle(LevelAccessor level, BlockPos pos, BlockState oldState, BlockState rep, int flags) {
        if (oldState.hasProperty(DoublePlantBlock.HALF)) {
            if (oldState.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
                BlockPos basePos = pos.below();
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags);
                if (level.getBlockState(basePos).hasProperty(DoublePlantBlock.HALF)) {
                    return level.setBlock(basePos, rep, flags);
                }
                return true;
            } else if (level.getBlockState(pos.above()).hasProperty(DoublePlantBlock.HALF)) {
                level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), flags);
            }
        }
        return level.setBlock(pos, rep, flags);
    }

    public static void processCursorArea(LevelAccessor level, BlockPos center) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockState st = level.getBlockState(pos);
                    if (st.isAir()) continue;

                    if (st.is(Blocks.VINE)) {
                        convertVineColumn(level, pos, 3);
                    } else if (st.is(BlockTags.LOGS)) {
                    } else if (st.is(BlockTags.FLOWERS)) {
                        infectDirtBelow(level, pos.below(), 3);
                        replacePlantWithSingle(level, pos, st, ModBlocks.INSTANCE.getSCULK_FLOWER().get().defaultBlockState(), 3);
                    } else if (isFoliage(st)) {
                        infectDirtBelow(level, pos.below(), 3);
                        replacePlantWithSingle(level, pos, st, ModBlocks.INSTANCE.getSCULK_GRASS().get().defaultBlockState(), 3);
                    } else if (st.is(Blocks.SCULK_VEIN)) {
                        BlockState below = level.getBlockState(pos.below());
                        if (below.is(ModBlocks.INSTANCE.getSCULK_GRASS_BLOCK().get())) {
                            if (level.getRandom().nextFloat() < 0.25f) {
                                BlockState plant = level.getRandom().nextInt(6) == 0
                                    ? ModBlocks.INSTANCE.getSCULK_FLOWER().get().defaultBlockState()
                                    : ModBlocks.INSTANCE.getSCULK_GRASS().get().defaultBlockState();
                                level.setBlock(pos, plant, 3);
                            } else {
                                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                            }
                        } else {
                            boolean onSculkTree = false;
                            for (Direction dir : Direction.values()) {
                                BlockState adj = level.getBlockState(pos.relative(dir));
                                if (adj.is(ModBlocks.INSTANCE.getSCULK_LEAVES().get()) || adj.is(ModBlocks.INSTANCE.getSCULK_LOG().get())) {
                                    onSculkTree = true;
                                    break;
                                }
                            }
                            if (onSculkTree) {
                                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                            }
                        }
                    }
                }
            }
        }
    }
}
