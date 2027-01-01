package ru.rlyqaz.divinesouls.block

import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.RandomSource
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.block.*
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraft.sounds.SoundEvents
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.DivineSoulsMod
import java.util.function.Supplier

/** ModBlocks — Регистратор всех блоков и строительных наборов мода */
object ModBlocks {
    private val REGISTRY: DeferredRegister.Blocks = DivineSoulsMod.BLOCKS

    // Формы для кустов и саженцев (SAPLING_SHAPE — видимая моделька, EMPTY — проходимая коллизия)
    private val SAPLING_SHAPE: VoxelShape = Block.box(2.0, 0.0, 2.0, 14.0, 12.0, 14.0)

    // 1. Кристальная руда Энда
    val END_CRYSTAL_ORE: Supplier<Block> = registerBlock("end_crystal_ore") {
        DropExperienceBlock(
            net.minecraft.util.valueproviders.UniformInt.of(3, 7),
            BlockBehaviour.Properties.of()
                .destroyTime(12.0f)
                .explosionResistance(6.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
        )
    }

    // Блок Самоцвета Энда (9 самоцветов Энда)
    val END_CRYSTAL_BLOCK: Supplier<Block> = registerBlock("end_crystal_block") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(6.0f, 12.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL)
                .lightLevel { 6 }
        )
    }

    // 2. Дёрн Края (Полный аналог Нилия: звуки камня/травы, требует кирку, превращается в эндерняк под сплошным блоком)
    val END_GRASS_BLOCK: Supplier<Block> = registerBlock("end_grass_block") {
        val endGrassSound = SoundType(
            1.0f,
            1.0f,
            SoundEvents.STONE_BREAK,
            SoundEvents.GRASS_STEP,
            SoundEvents.STONE_PLACE,
            SoundEvents.STONE_HIT,
            SoundEvents.GRASS_FALL
        )
        object : Block(
            BlockBehaviour.Properties.of()
                .strength(3.0f, 9.0f)
                .requiresCorrectToolForDrops()
                .randomTicks() // Включаем случайные тики для проверки света сверху
                .sound(endGrassSound)
        ) {
            override fun randomTick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
                val abovePos = pos.above()
                val aboveState = level.getBlockState(abovePos)
                // Если сверху стоит сплошной блок, перекрывающий свет — дёрн умирает и становится обычным эндерняком
                if (aboveState.isSolidRender(level, abovePos)) {
                    level.setBlockAndUpdate(pos, Blocks.END_STONE.defaultBlockState())
                }
            }
        }
    }

    // 3. Кастомная трава Ксена (Края)
    val END_BUSH_GRASS: Supplier<Block> = registerBlock("end_bush_grass") {
        object : FlowerBlock(MobEffects.DIG_SPEED, 0.0f, BlockBehaviour.Properties.of().instabreak().sound(SoundType.GRASS)) {
            override fun mayPlaceOn(state: BlockState, level: BlockGetter, pos: BlockPos): Boolean = state.`is`(END_GRASS_BLOCK.get())
            override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SAPLING_SHAPE
            override fun getCollisionShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = Shapes.empty()
            override fun canBeReplaced(state: BlockState, context: net.minecraft.world.item.context.BlockPlaceContext): Boolean = true

            // ТОЧЕЧНЫЙ ФИКС ТРАВЫ-ПРИЗРАКА: Уничтожает куст, если опора под ним исчезла
            override fun canSurvive(state: BlockState, level: net.minecraft.world.level.LevelReader, pos: BlockPos): Boolean {
                return this.mayPlaceOn(level.getBlockState(pos.below()), level, pos.below())
            }
        }
    }

    // 4. Иссушенный куст Края
    val WITHERED_END_BUSH: Supplier<Block> = registerBlock("wither_end_bush") {
        object : FlowerBlock(MobEffects.WITHER, 5.0f, BlockBehaviour.Properties.of().instabreak().sound(SoundType.GRASS)) {
            override fun mayPlaceOn(state: BlockState, level: BlockGetter, pos: BlockPos): Boolean = state.`is`(Blocks.END_STONE)
            override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SAPLING_SHAPE
            override fun getCollisionShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = Shapes.empty()
            override fun canBeReplaced(state: BlockState, context: net.minecraft.world.item.context.BlockPlaceContext): Boolean = true

            override fun canSurvive(state: BlockState, level: net.minecraft.world.level.LevelReader, pos: BlockPos): Boolean {
                return this.mayPlaceOn(level.getBlockState(pos.below()), level, pos.below())
            }
        }
    }

    // 5. Дерево Края
    val END_WOOD_LOG: Supplier<Block> = registerBlock("end_wood_log") {
        RotatedPillarBlock(BlockBehaviour.Properties.of().destroyTime(2.0f).sound(SoundType.WOOD))
    }

    // 6. Доски дерева Края
    val END_WOOD_PLANKS: Supplier<Block> = registerBlock("end_wood_planks") {
        Block(BlockBehaviour.Properties.of().destroyTime(2.0f).sound(SoundType.WOOD))
    }

    // 7. Листва дерева Края
    val END_WOOD_LEAVES: Supplier<Block> = registerBlock("end_wood_leaves") {
        LeavesBlock(BlockBehaviour.Properties.of().destroyTime(0.2f).randomTicks().sound(SoundType.GRASS).noOcclusion())
    }

    // 8. Саженец дерева Края (Переписан на SaplingBlock — убирает траву-призрак из коробки)
    val END_SAPLING: Supplier<Block> = registerBlock("end_sapling") {
        object : SaplingBlock(null, BlockBehaviour.Properties.of().randomTicks().instabreak().sound(SoundType.GRASS)), BonemealableBlock {
            override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SAPLING_SHAPE
            override fun getCollisionShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = Shapes.empty()

            // Разрешаем саженцу расти строго на твоем дёрне Ксена
            override fun mayPlaceOn(state: BlockState, level: BlockGetter, pos: BlockPos): Boolean {
                return state.`is`(END_GRASS_BLOCK.get())
            }

            override fun randomTick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
                if (level.getBlockState(pos.below()).`is`(END_GRASS_BLOCK.get())) {
                    if (random.nextInt(7) == 0) {
                        // Передаем pos дважды, соответствуя нашей новой сигнатуре оптимизации чанков (level, pos, originPos, random)
                        ru.rlyqaz.divinesouls.worldgen.EndTree.growTree(level, pos, random)
                    }
                }
            }

            override fun isValidBonemealTarget(level: net.minecraft.world.level.LevelReader, pos: BlockPos, state: BlockState): Boolean {
                return level.getBlockState(pos.below()).`is`(END_GRASS_BLOCK.get())
            }

            override fun isBonemealSuccess(level: net.minecraft.world.level.Level, random: RandomSource, pos: BlockPos, state: BlockState): Boolean {
                return random.nextFloat() < 0.45f
            }

            override fun performBonemeal(level: ServerLevel, random: RandomSource, pos: BlockPos, state: BlockState) {
                // Передаем pos дважды под костную муку (убирает ClassCastException и вылеты сервера)
                ru.rlyqaz.divinesouls.worldgen.EndTree.growTree(level, pos, random)

            }
        }
    }

    // 9. Ритуальный блок Печати Иссушения (заменяет центральный череп при призыве Иссушителя)
    val WITHER_SEAL_BLOCK: Supplier<Block> = registerBlock("wither_seal_block") {
        Block(
            BlockBehaviour.Properties.of()
                .strength(5.0f, 12.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                .lightLevel { 7 } // Лёгкое зловещее свечение в темноте
        )
    }

    // 10. Скалковый дёрн (добывается мотыгой, при разрушении даёт опыт)
    val SCULK_GRASS_BLOCK: Supplier<Block> = registerBlock("sculk_grass_block") {
        ru.rlyqaz.divinesouls.block.custom.SculkGrassBlock(
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK)
                .randomTicks()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK)
                .sound(SoundType.SCULK)
        )
    }

    // 11. Скалковое бревно
    val SCULK_LOG: Supplier<Block> = registerBlock("sculk_log") {
        ru.rlyqaz.divinesouls.block.custom.SculkLogBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK)
                .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS)
                .strength(2.0f)
                .sound(SoundType.WOOD)
                .ignitedByLava()
        )
    }

    // 12. Скалковые доски
    val SCULK_PLANKS: Supplier<Block> = registerBlock("sculk_planks") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_CYAN)
                .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS)
                .strength(2.0f, 3.0f)
                .sound(SoundType.WOOD)
                .ignitedByLava()
        )
    }

    // 13. Скалковая листва
    val SCULK_LEAVES: Supplier<Block> = registerBlock("sculk_leaves") {
        ru.rlyqaz.divinesouls.block.custom.SculkLeavesBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_CYAN)
                .strength(0.2f)
                .randomTicks()
                .sound(SoundType.SCULK_VEIN)
                .noOcclusion()
                .isValidSpawn { _, _, _, _ -> false }
                .isSuffocating { _, _, _ -> false }
                .isViewBlocking { _, _, _ -> false }
                .ignitedByLava()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
        )
    }

    // 14. Скалковая трава
    val SCULK_GRASS: Supplier<Block> = registerBlock("sculk_grass") {
        ru.rlyqaz.divinesouls.block.custom.SculkTallGrassBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_CYAN)
                .replaceable()
                .noCollission()
                .instabreak()
                .sound(SoundType.SCULK_VEIN)
                .offsetType(BlockBehaviour.OffsetType.XYZ)
                .ignitedByLava()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
        )
    }

    // 15. Скалковый цветок (мягко светится в темноте)
    val SCULK_FLOWER: Supplier<Block> = registerBlock("sculk_flower") {
        ru.rlyqaz.divinesouls.block.custom.SculkFlowerBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_BLUE)
                .noCollission()
                .instabreak()
                .sound(SoundType.SCULK_VEIN)
                .lightLevel { 7 }
                .offsetType(BlockBehaviour.OffsetType.XZ)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
        )
    }

    // 16. Красный кристалл жизни (генерируется на поверхности дальних островов Энда)
    val LIFE_CRYSTAL_CLUSTER: Supplier<Block> = registerBlock("life_crystal_cluster") {
        object : Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_RED)
                .strength(1.5f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.AMETHYST_CLUSTER)
                .lightLevel { 9 }
                .noOcclusion()
        ) {
            private val SHAPE: VoxelShape = box(3.0, 0.0, 3.0, 13.0, 13.0, 13.0)

            override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

            override fun canSurvive(state: BlockState, level: net.minecraft.world.level.LevelReader, pos: BlockPos): Boolean {
                val below = pos.below()
                return level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)
            }

            override fun updateShape(
                state: BlockState,
                direction: net.minecraft.core.Direction,
                neighborState: BlockState,
                level: net.minecraft.world.level.LevelAccessor,
                pos: BlockPos,
                neighborPos: BlockPos
            ): BlockState {
                if (direction == net.minecraft.core.Direction.DOWN && !state.canSurvive(level, pos)) {
                    return Blocks.AIR.defaultBlockState()
                }
                return super.updateShape(state, direction, neighborState, level, pos, neighborPos)
            }
        }
    }

    // 17. Мембрана портала Бездны (активируется Сердцем Бездны при установленной Голове Дракона на пьедестале)
    val ABYSS_PORTAL: Supplier<Block> = REGISTRY.register("abyss_portal", Supplier {
        ru.rlyqaz.divinesouls.block.custom.AbyssPortalBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_CYAN)
                .noCollission()
                .strength(-1.0f, 3600000.0f)
                .sound(SoundType.GLASS)
                .lightLevel { 12 }
                .noLootTable()
        )
    })

    // 18. Пьедестал Бездны (генерируется перед порталом Древнего города под Голову Эндер-дракона)
    val ABYSS_PEDESTAL: Supplier<Block> = registerBlock("abyss_pedestal") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.DEEPSLATE)
                .strength(15.0f, 1200.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.DEEPSLATE_BRICKS)
                .lightLevel { 5 }
        )
    }

    // ====================================================================
    // БЛОКИ ИЗМЕРЕНИЯ THE ABYSS (БЕЗДНА)
    // ====================================================================

    // 19. Камень Бездны (основа потолка, парящих террас и сталактитов; дропает Булыжник Бездны без Шёлкового касания)
    val ABYSSAL_STONE: Supplier<Block> = registerBlock("abyssal_stone") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLUE)
                .strength(3.5f, 9.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.DEEPSLATE)
        )
    }

    // 20. Булыжник Бездны (дроп с Камня Бездны)
    val ABYSSAL_COBBLESTONE: Supplier<Block> = registerBlock("abyssal_cobblestone") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLUE)
                .strength(4.0f, 9.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.DEEPSLATE)
        )
    }

    // Породное вкрапление Бездны (аналог туфа/андезита внутри массива Камня Бездны)
    val ABYSSAL_TUFF: Supplier<Block> = registerBlock("abyssal_tuff") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK)
                .strength(3.0f, 8.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.TUFF)
        )
    }

    // 21. Мицелий Бездны (фиолетово-индиговый светящийся дёрн на редких грибных островках Бездны)
    val ABYSSAL_MYCELIUM: Supplier<Block> = registerBlock("abyssal_mycelium") {
        object : Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(2.5f, 6.0f)
                .requiresCorrectToolForDrops()
                .randomTicks()
                .lightLevel { 5 }
                .sound(SoundType.NYLIUM)
        ) {
            override fun randomTick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
                val abovePos = pos.above()
                if (level.getBlockState(abovePos).isSolidRender(level, abovePos)) {
                    level.setBlockAndUpdate(pos, ABYSSAL_STONE.get().defaultBlockState())
                }
            }
        }
    }

    // 22. Светящаяся лоза Бездны (свисает с потолка, сталактитов и нижних краёв островов; можно лазать!)
    val ABYSSAL_VINE: Supplier<Block> = registerBlock("abyssal_vine") {
        object : Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .replaceable()
                .instabreak()
                .noCollission()
                .lightLevel { 11 }
                .sound(SoundType.WEEPING_VINES)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
        ) {
            private val SHAPE: VoxelShape = box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0)

            override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

            override fun canSurvive(state: BlockState, level: net.minecraft.world.level.LevelReader, pos: BlockPos): Boolean {
                val above = pos.above()
                val aboveState = level.getBlockState(above)
                return aboveState.`is`(this) || aboveState.isFaceSturdy(level, above, net.minecraft.core.Direction.DOWN)
            }

            override fun updateShape(
                state: BlockState,
                direction: net.minecraft.core.Direction,
                neighborState: BlockState,
                level: net.minecraft.world.level.LevelAccessor,
                pos: BlockPos,
                neighborPos: BlockPos
            ): BlockState {
                if (direction == net.minecraft.core.Direction.UP && !state.canSurvive(level, pos)) {
                    return Blocks.AIR.defaultBlockState()
                }
                return super.updateShape(state, direction, neighborState, level, pos, neighborPos)
            }
        }
    }

    // 23. Ножка гигантского гриба Бездны
    val ABYSSAL_MUSHROOM_STEM: Supplier<Block> = registerBlock("abyssal_mushroom_stem") {
        RotatedPillarBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.TERRACOTTA_PURPLE)
                .strength(1.5f)
                .sound(SoundType.STEM)
        )
    }

    // 24. Светящаяся шляпка гигантского гриба Бездны
    val ABYSSAL_MUSHROOM_CAP: Supplier<Block> = registerBlock("abyssal_mushroom_cap") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA)
                .strength(1.2f)
                .lightLevel { 12 }
                .sound(SoundType.FUNGUS)
        )
    }

    // 25. Малый гриб Бездны (растёт на Мицелии Бездны; удобрение костной мукой вырастит гигантский гриб!)
    val ABYSSAL_MUSHROOM: Supplier<Block> = registerBlock("abyssal_mushroom") {
        object : Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA)
                .instabreak()
                .noCollission()
                .lightLevel { 8 }
                .sound(SoundType.FUNGUS)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
        ), BonemealableBlock {
            private val SHAPE: VoxelShape = box(4.0, 0.0, 4.0, 12.0, 10.0, 12.0)

            override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

            override fun canSurvive(state: BlockState, level: net.minecraft.world.level.LevelReader, pos: BlockPos): Boolean {
                val below = level.getBlockState(pos.below())
                return below.`is`(ABYSSAL_MYCELIUM.get()) || below.`is`(Blocks.MYCELIUM)
            }

            override fun updateShape(
                state: BlockState,
                direction: net.minecraft.core.Direction,
                neighborState: BlockState,
                level: net.minecraft.world.level.LevelAccessor,
                pos: BlockPos,
                neighborPos: BlockPos
            ): BlockState {
                if (direction == net.minecraft.core.Direction.DOWN && !state.canSurvive(level, pos)) {
                    return Blocks.AIR.defaultBlockState()
                }
                return super.updateShape(state, direction, neighborState, level, pos, neighborPos)
            }

            override fun isValidBonemealTarget(level: net.minecraft.world.level.LevelReader, pos: BlockPos, state: BlockState): Boolean {
                return level.getBlockState(pos.below()).`is`(ABYSSAL_MYCELIUM.get())
            }

            override fun isBonemealSuccess(level: net.minecraft.world.level.Level, random: RandomSource, pos: BlockPos, state: BlockState): Boolean {
                return random.nextFloat() < 0.45f
            }

            override fun performBonemeal(level: ServerLevel, random: RandomSource, pos: BlockPos, state: BlockState) {
                ru.rlyqaz.divinesouls.worldgen.AbyssalMushroomFeature.growGiantMushroom(level, pos, random)
            }
        }
    }

    // Руда Абиссалита (генерируется в массивах Камня Бездны, требует кирку из Самоцвета Энда)
    val ABYSSAL_ORE: Supplier<Block> = registerBlock("abyssal_ore") {
        DropExperienceBlock(
            net.minecraft.util.valueproviders.UniformInt.of(3, 6),
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLUE)
                .strength(8.0f, 12.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.DEEPSLATE)
                .lightLevel { 4 }
        )
    }

    // Блок рудного абиссалита (9 единиц рудного абиссалита; также редко спавнится внутри гигантских рудных жил)
    val RAW_ABYSSAL_BLOCK: Supplier<Block> = registerBlock("raw_abyssal_block") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLUE)
                .strength(7.0f, 10.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                .lightLevel { 5 }
        )
    }

    // Блок Абиссалита (9 слитков абиссалита — каркас для призыва Мех-Визера)
    val ABYSSAL_BLOCK: Supplier<Block> = registerBlock("abyssal_block") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLUE)
                .strength(8.0f, 14.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL)
                .lightLevel { 6 }
        )
    }

    // Сталагмит Бездны (твёрдый крестовый каменный шип на полу из Камня Бездны, наносит урон при касании и падении)
    val ABYSSAL_STALAGMITE: Supplier<Block> = registerBlock("abyssal_stalagmite") {
        object : Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLUE)
                .strength(2.0f, 6.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.POINTED_DRIPSTONE)
                .noOcclusion()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
        ) {
            private val SHAPE: VoxelShape = box(4.0, 0.0, 4.0, 12.0, 13.0, 12.0)

            override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

            override fun getCollisionShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

            // Мобы видят сталагмит как опасный шип (как кактус/ягоды) и обходят его стороной!
            override fun getBlockPathType(
                state: BlockState,
                level: BlockGetter,
                pos: BlockPos,
                mob: net.minecraft.world.entity.Mob?
            ): net.minecraft.world.level.pathfinder.PathType =
                net.minecraft.world.level.pathfinder.PathType.DAMAGE_OTHER

            override fun canSurvive(state: BlockState, level: net.minecraft.world.level.LevelReader, pos: BlockPos): Boolean {
                return level.getBlockState(pos.below()).`is`(ABYSSAL_STONE.get())
            }

            override fun updateShape(
                state: BlockState,
                direction: net.minecraft.core.Direction,
                neighborState: BlockState,
                level: net.minecraft.world.level.LevelAccessor,
                pos: BlockPos,
                neighborPos: BlockPos
            ): BlockState {
                if (direction == net.minecraft.core.Direction.DOWN && !state.canSurvive(level, pos)) {
                    return Blocks.AIR.defaultBlockState()
                }
                return super.updateShape(state, direction, neighborState, level, pos, neighborPos)
            }

            override fun fallOn(
                level: net.minecraft.world.level.Level,
                state: BlockState,
                pos: BlockPos,
                entity: net.minecraft.world.entity.Entity,
                fallDistance: Float
            ) {
                if (fallDistance > 0.5f) {
                    entity.causeFallDamage(fallDistance + 1.5f, 2.2f, level.damageSources().stalagmite())
                } else {
                    super.fallOn(level, state, pos, entity, fallDistance)
                }
            }

            override fun stepOn(
                level: net.minecraft.world.level.Level,
                pos: BlockPos,
                state: BlockState,
                entity: net.minecraft.world.entity.Entity
            ) {
                if (!level.isClientSide && entity is net.minecraft.world.entity.LivingEntity &&
                    entity !is ru.rlyqaz.divinesouls.entity.custom.AbyssalSporelingEntity &&
                    entity !is ru.rlyqaz.divinesouls.entity.custom.AbyssalWalkerEntity &&
                    entity.tickCount % 12 == 0
                ) {
                    entity.hurt(level.damageSources().stalagmite(), 2.5f)
                }
                super.stepOn(level, pos, state, entity)
            }

            override fun entityInside(
                state: BlockState,
                level: net.minecraft.world.level.Level,
                pos: BlockPos,
                entity: net.minecraft.world.entity.Entity
            ) {
                if (!level.isClientSide && entity is net.minecraft.world.entity.LivingEntity &&
                    entity !is ru.rlyqaz.divinesouls.entity.custom.AbyssalSporelingEntity &&
                    entity !is ru.rlyqaz.divinesouls.entity.custom.AbyssalWalkerEntity &&
                    entity.tickCount % 12 == 0
                ) {
                    entity.hurt(level.damageSources().stalagmite(), 2.5f)
                }
            }
        }
    }

    // Механическое ядро Иссушения (центральный блок для Т-образного призыва Мех-Визера в Верхнем мире)
    val MECHA_WITHER_CORE_BLOCK: Supplier<Block> = registerBlock("mecha_wither_core_block") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLUE)
                .strength(8.0f, 16.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL)
                .lightLevel { 9 }
        )
    }

    // Виридитовая руда (появляется в недрах джунглей после победы над Мех-Визером)
    val VIRIDITE_ORE: Supplier<Block> = registerBlock("viridite_ore") {
        DropExperienceBlock(
            net.minecraft.util.valueproviders.UniformInt.of(3, 6),
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.EMERALD)
                .strength(8.0f, 12.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                .lightLevel { 4 }
        )
    }

    // Глубинносланцевая виридитовая руда
    val DEEPSLATE_VIRIDITE_ORE: Supplier<Block> = registerBlock("deepslate_viridite_ore") {
        DropExperienceBlock(
            net.minecraft.util.valueproviders.UniformInt.of(4, 7),
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.EMERALD)
                .strength(9.5f, 12.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.DEEPSLATE)
                .lightLevel { 4 }
        )
    }

    // Блок виридита (9 слитков виридита)
    val VIRIDITE_BLOCK: Supplier<Block> = registerBlock("viridite_block") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.EMERALD)
                .strength(8.0f, 14.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL)
                .lightLevel { 6 }
        )
    }

    // Блок сплава Флорабис (9 слитков сплава Флорабис)
    val FLORABYSS_BLOCK: Supplier<Block> = registerBlock("florabyss_block") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_CYAN)
                .strength(10.0f, 18.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.NETHERITE_BLOCK)
                .lightLevel { 8 }
        )
    }

    // Блок рудного виридита (9 единиц рудного виридита)
    val RAW_VIRIDITE_BLOCK: Supplier<Block> = registerBlock("raw_viridite_block") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.EMERALD)
                .strength(7.0f, 10.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                .lightLevel { 5 }
        )
    }

    // ====================================================================
    // БЛОКИ БИОМА «УСОПШИЕ ЗЕМЛИ» (ASHEN LANDS В БЕЗДНЕ)
    // ====================================================================

    // Пепельный дёрн (поверхность Усопших земель в 1 блок поверх Камня Бездны; поддерживает Розы иссушения!)
    val ASHEN_TURF: Supplier<Block> = registerBlock("ashen_turf") {
        object : Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_GRAY)
                .strength(1.6f, 4.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.SAND)
        ) {
            override fun stepOn(
                level: net.minecraft.world.level.Level,
                pos: BlockPos,
                state: BlockState,
                entity: net.minecraft.world.entity.Entity
            ) {
                if (level.isClientSide && level.random.nextInt(3) == 0) {
                    level.addParticle(
                        net.minecraft.core.particles.ParticleTypes.WHITE_ASH,
                        entity.x + (level.random.nextDouble() - 0.5) * 0.5,
                        pos.y + 1.05,
                        entity.z + (level.random.nextDouble() - 0.5) * 0.5,
                        0.0, 0.02, 0.0
                    )
                }
                super.stepOn(level, pos, state, entity)
            }
        }
    }

    // Обугленное бревно (декоративное мёртвое дерево: без Шёлкового касания крошится в пыль)
    val CHARRED_LOG: Supplier<Block> = registerBlock("charred_log") {
        object : RotatedPillarBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK)
                .strength(1.2f, 2.0f)
                .sound(SoundType.WOOD)
        ) {
            override fun animateTick(state: BlockState, level: net.minecraft.world.level.Level, pos: BlockPos, random: RandomSource) {
                if (random.nextInt(14) == 0) {
                    level.addParticle(
                        net.minecraft.core.particles.ParticleTypes.ASH,
                        pos.x + random.nextDouble(),
                        pos.y + random.nextDouble(),
                        pos.z + random.nextDouble(),
                        0.0, -0.01, 0.0
                    )
                }
            }
        }
    }

    // Обугленный сухой куст (растёт на Пепельном дёрне, собирается ножницами как мёртвый куст)
    val CHARRED_BUSH: Supplier<Block> = registerBlock("charred_bush") {
        object : Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK)
                .replaceable()
                .instabreak()
                .noCollission()
                .sound(SoundType.GRASS)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
        ) {
            override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SAPLING_SHAPE

            override fun canSurvive(state: BlockState, level: net.minecraft.world.level.LevelReader, pos: BlockPos): Boolean {
                val below = level.getBlockState(pos.below())
                return below.`is`(ASHEN_TURF.get()) || below.`is`(Blocks.SAND) || below.`is`(Blocks.RED_SAND) || below.`is`(Blocks.DIRT)
            }

            override fun updateShape(
                state: BlockState,
                direction: net.minecraft.core.Direction,
                neighborState: BlockState,
                level: net.minecraft.world.level.LevelAccessor,
                pos: BlockPos,
                neighborPos: BlockPos
            ): BlockState {
                if (direction == net.minecraft.core.Direction.DOWN && !state.canSurvive(level, pos)) {
                    return Blocks.AIR.defaultBlockState()
                }
                return super.updateShape(state, direction, neighborState, level, pos, neighborPos)
            }
        }
    }

    // Призрачный ритуальный барьер арены Падшего Серафима (появляется на время боя и исчезает после победы)
    val SERAPH_BARRIER_BLOCK: Supplier<Block> = registerBlock("seraph_barrier_block") {
        object : TransparentBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_ORANGE)
                .strength(-1.0f, 3600000.0f)
                .sound(SoundType.GLASS)
                .lightLevel { 10 }
                .noOcclusion()
                .isValidSpawn { _, _, _, _ -> false }
                .isRedstoneConductor { _, _, _ -> false }
                .isSuffocating { _, _, _ -> false }
                .isViewBlocking { _, _, _ -> false }
                .noLootTable()
        ) {}
    }

    // Пепел душ (блок рамки портала в измерение Insomnia)
    val SOUL_ASH: Supplier<Block> = registerBlock("soul_ash") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(4.5f, 12.0f)
                .sound(SoundType.SOUL_SOIL)
                .requiresCorrectToolForDrops()
        )
    }

    // Блок портала в измерение Insomnia
    val INSOMNIA_PORTAL: Supplier<Block> = REGISTRY.register("insomnia_portal", Supplier {
        ru.rlyqaz.divinesouls.block.custom.InsomniaPortalBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .noCollission()
                .randomTicks()
                .strength(-1.0f, 3600000.0f)
                .sound(SoundType.GLASS)
                .lightLevel { 12 }
                .noLootTable()
        )
    })

    // ====================================================================
    // БЛОКИ ИЗМЕРЕНИЯ INSOMNIA (БЛОКИ ПОЛУНОЧНИКА)
    // ====================================================================
    val MIDNIGHT_STONE: Supplier<Block> = registerBlock("midnight_stone") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(3.0f, 8.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
        )
    }

    val MIDNIGHT_COBBLESTONE: Supplier<Block> = registerBlock("midnight_cobblestone") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(3.5f, 8.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
        )
    }

    val MIDNIGHT_SLATE: Supplier<Block> = registerBlock("midnight_slate") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK)
                .strength(3.2f, 8.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.TUFF)
        )
    }

    val MIDNIGHT_DIRT: Supplier<Block> = registerBlock("midnight_dirt") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.TERRACOTTA_PURPLE)
                .strength(0.8f)
                .sound(SoundType.GRAVEL)
        )
    }

    val MIDNIGHT_GRASS_BLOCK: Supplier<Block> = registerBlock("midnight_grass_block") {
        ru.rlyqaz.divinesouls.block.custom.MidnightGrassBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA)
                .strength(0.9f)
                .randomTicks()
                .sound(SoundType.GRASS)
        )
    }

    val MIDNIGHT_LOG: Supplier<Block> = registerBlock("midnight_log") {
        RotatedPillarBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(2.2f)
                .sound(SoundType.WOOD)
                .ignitedByLava()
        )
    }

    val MIDNIGHT_PLANKS: Supplier<Block> = registerBlock("midnight_planks") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA)
                .strength(2.0f, 3.0f)
                .sound(SoundType.WOOD)
                .ignitedByLava()
        )
    }

    val MIDNIGHT_LEAVES: Supplier<Block> = registerBlock("midnight_leaves") {
        LeavesBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_BLUE)
                .strength(0.2f)
                .randomTicks()
                .sound(SoundType.GRASS)
                .noOcclusion()
                .isValidSpawn { _, _, _, _ -> false }
                .isSuffocating { _, _, _ -> false }
                .isViewBlocking { _, _, _ -> false }
                .ignitedByLava()
        )
    }

    val MIDNIGHT_SAPLING: Supplier<Block> = registerBlock("midnight_sapling") {
        ru.rlyqaz.divinesouls.block.custom.MidnightSaplingBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA)
                .noCollission()
                .randomTicks()
                .instabreak()
                .sound(SoundType.GRASS)
        )
    }

    val MIDNIGHT_GRASS: Supplier<Block> = registerBlock("midnight_grass") {
        ru.rlyqaz.divinesouls.block.custom.MidnightGrassPlantBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA)
                .replaceable()
                .noCollission()
                .instabreak()
                .sound(SoundType.GRASS)
                .offsetType(BlockBehaviour.OffsetType.XYZ)
        )
    }

    val MIDNIGHT_FLOWER: Supplier<Block> = registerBlock("midnight_flower") {
        ru.rlyqaz.divinesouls.block.custom.MidnightFlowerBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_BLUE)
                .noCollission()
                .instabreak()
                .lightLevel { 8 }
                .sound(SoundType.GRASS)
                .offsetType(BlockBehaviour.OffsetType.XZ)
        )
    }

    // Двухблочный колючий цветок (наносит урон при прохождении сквозь него!)
    val MIDNIGHT_THORN: Supplier<Block> = registerBlock("midnight_thorn") {
        ru.rlyqaz.divinesouls.block.custom.MidnightThornBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_RED)
                .noCollission()
                .instabreak()
                .lightLevel { 5 }
                .sound(SoundType.GRASS)
        )
    }

    // ====================================================================
    // РУДА И БЛОКИ СОМНИТА И ОБОГАЩЁННОГО АБИССАЛИТА
    // ====================================================================
    val SOMNITE_ORE: Supplier<Block> = registerBlock("somnite_ore") {
        DropExperienceBlock(
            net.minecraft.util.valueproviders.UniformInt.of(4, 8),
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA)
                .strength(8.5f, 12.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                .lightLevel { 5 }
        )
    }

    val RAW_SOMNITE_BLOCK: Supplier<Block> = registerBlock("raw_somnite_block") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA)
                .strength(7.5f, 10.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                .lightLevel { 5 }
        )
    }

    val SOMNITE_BLOCK: Supplier<Block> = registerBlock("somnite_block") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA)
                .strength(8.5f, 14.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL)
                .lightLevel { 6 }
        )
    }

    val ENRICHED_ABYSSALITE_BLOCK: Supplier<Block> = registerBlock("enriched_abyssalite_block") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLUE)
                .strength(10.0f, 18.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.NETHERITE_BLOCK)
                .lightLevel { 8 }
        )
    }
    val ONEIRITE_ORE: Supplier<Block> = registerBlock("oneirite_ore") {
        DropExperienceBlock(
            net.minecraft.util.valueproviders.UniformInt.of(6, 12),
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_BLUE)
                .strength(10.5f, 18.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.ANCIENT_DEBRIS)
                .lightLevel { 6 }
        )
    }
    val ONEIRITE_BLOCK: Supplier<Block> = registerBlock("oneirite_block") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.SNOW)
                .strength(11.0f, 20.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.AMETHYST)
                .lightLevel { 8 }
        )
    }
    val ASTRAL_RIME_CLUSTER: Supplier<Block> = registerBlock("astral_rime_cluster") {
        ru.rlyqaz.divinesouls.block.custom.AstralRimeClusterBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.SNOW)
                .strength(2.2f, 4.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.AMETHYST_CLUSTER)
                .noOcclusion()
                .lightLevel { 9 }
        )
    }
    val GREAT_SOIL: Supplier<Block> = registerBlock("great_soil") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_BLUE)
                .strength(1.1f)
                .sound(SoundType.GRAVEL)
        )
    }
    val GREAT_GRASS_BLOCK: Supplier<Block> = registerBlock("great_grass_block") {
        ru.rlyqaz.divinesouls.block.custom.GreatGrassBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.SNOW)
                .strength(1.2f)
                .randomTicks()
                .sound(SoundType.GRASS)
        )
    }
    val ALLEY_PORTAL_FRAME: Supplier<Block> = registerBlock("alley_portal_frame") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(-1.0f, 3600000.0f)
                .sound(SoundType.DEEPSLATE_BRICKS)
                .lightLevel { 9 }
                .noLootTable()
        )
    }
    val REINFORCED_DREAMSLATE: Supplier<Block> = registerBlock("reinforced_dreamslate") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK)
                .strength(-1.0f, 3600000.0f)
                .sound(SoundType.DEEPSLATE_TILES)
                .lightLevel { 4 }
                .noLootTable()
        )
    }
    val DREAM_SEAL_BARRIER: Supplier<Block> = registerBlock("dream_seal_barrier") {
        TransparentBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_BLUE)
                .strength(-1.0f, 3600000.0f)
                .sound(SoundType.GLASS)
                .lightLevel { 12 }
                .noOcclusion()
                .isValidSpawn { _, _, _, _ -> false }
                .isRedstoneConductor { _, _, _ -> false }
                .isSuffocating { _, _, _ -> false }
                .isViewBlocking { _, _, _ -> false }
                .noLootTable()
        )
    }
    val CREATION_ALTAR: Supplier<Block> = registerBlock("creation_altar") {
        Block(BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.GOLD).strength(-1.0f, 3600000.0f).sound(SoundType.AMETHYST).lightLevel { 12 }.noLootTable())
    }
    val ALLEY_TRIAL_ANCHOR: Supplier<Block> = registerBlock("alley_trial_anchor") {
        ru.rlyqaz.divinesouls.block.custom.AlleyTrialAnchorBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(-1.0f, 3600000.0f)
                .sound(SoundType.AMETHYST)
                .lightLevel { state -> state.getValue(ru.rlyqaz.divinesouls.block.custom.AlleyTrialAnchorBlock.CHARGES) * 3 + 3 }
                .noLootTable()
        )
    }
    val ALLEY_PORTAL: Supplier<Block> = REGISTRY.register("alley_portal", Supplier {
        ru.rlyqaz.divinesouls.block.custom.AlleyPortalBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_BLUE)
                .noCollission()
                .randomTicks()
                .strength(-1.0f, 3600000.0f)
                .sound(SoundType.GLASS)
                .lightLevel { 14 }
                .noLootTable()
        )
    })

    // Висящий плод Фрукта жизни под листвой натуральных деревьев Insomnia
    val LIFE_FRUIT_POD: Supplier<Block> = REGISTRY.register("life_fruit_pod", Supplier {
        ru.rlyqaz.divinesouls.block.custom.LifeFruitPodBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PINK)
                .strength(0.3f)
                .sound(SoundType.GRASS)
                .lightLevel { 7 }
                .noOcclusion()
        )
    })

    // ====================================================================
    // АРХИТЕКТУРНЫЕ БЛОКИ INSOMNIA (КИРПИЧИ, СЛАНЕЦ, КОЛОННЫ, ОГРАДЫ)
    // ====================================================================
    val MIDNIGHT_BRICKS: Supplier<Block> = registerBlock("midnight_bricks") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(3.5f, 9.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
        )
    }

    val CRACKED_MIDNIGHT_BRICKS: Supplier<Block> = registerBlock("cracked_midnight_bricks") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(3.2f, 8.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
        )
    }

    val CHISELED_MIDNIGHT_BRICKS: Supplier<Block> = registerBlock("chiseled_midnight_bricks") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(3.5f, 9.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
        )
    }

    val POLISHED_MIDNIGHT_SLATE: Supplier<Block> = registerBlock("polished_midnight_slate") {
        Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK)
                .strength(3.5f, 9.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.POLISHED_DEEPSLATE)
        )
    }

    val MIDNIGHT_PILLAR: Supplier<Block> = registerBlock("midnight_pillar") {
        RotatedPillarBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(3.5f, 9.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
        )
    }

    val MIDNIGHT_BRICK_STAIRS: Supplier<Block> = registerBlock("midnight_brick_stairs") {
        StairBlock(
            MIDNIGHT_BRICKS.get().defaultBlockState(),
            BlockBehaviour.Properties.ofFullCopy(MIDNIGHT_BRICKS.get())
        )
    }

    val MIDNIGHT_BRICK_SLAB: Supplier<Block> = registerBlock("midnight_brick_slab") {
        SlabBlock(BlockBehaviour.Properties.ofFullCopy(MIDNIGHT_BRICKS.get()))
    }

    val MIDNIGHT_BRICK_WALL: Supplier<Block> = registerBlock("midnight_brick_wall") {
        WallBlock(BlockBehaviour.Properties.ofFullCopy(MIDNIGHT_BRICKS.get()))
    }

    val TWIN_ALTAR: Supplier<Block> = registerBlock("twin_altar") {
        ru.rlyqaz.divinesouls.block.custom.TwinAltarBlock(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(-1.0f, 3600000.0f)
                .noLootTable()
                .lightLevel { 11 }
        )
    }

    val DREAMER_ALTAR: Supplier<Block> = registerBlock("dreamer_altar") {
        ru.rlyqaz.divinesouls.block.custom.DreamerAltarBlock(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(-1.0f, 3600000.0f)
                .noLootTable()
                .sound(net.minecraft.world.level.block.SoundType.DEEPSLATE_BRICKS)
                .lightLevel { 11 }
        )
    }
    val DREAM_CHEST: Supplier<Block> = registerBlock("dream_chest") {
        ru.rlyqaz.divinesouls.block.custom.DreamChestBlock(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                .strength(-1.0f, 3600000.0f)
                .noLootTable()
                .sound(net.minecraft.world.level.block.SoundType.DEEPSLATE_BRICKS)
                .lightLevel { 8 }
        )
    }

    // ====================================================================
    // ЭФИРНОЕ ОБЛАКО (Твёрдое полупрозрачное облако с физикой песка душ)
    // ====================================================================
    val AETHER_CLOUD: Supplier<Block> = registerBlock("aether_cloud") {
        object : Block(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.SNOW)
                .strength(0.45f)
                .speedFactor(0.45f)
                .sound(SoundType.WOOL)
                .lightLevel { 5 }
                .noOcclusion()
                .isViewBlocking { _, _, _ -> false }
                .isSuffocating { _, _, _ -> false }
        ) {
            private val COLLISION: VoxelShape = box(0.0, 0.0, 0.0, 16.0, 14.0, 16.0)

            override fun getCollisionShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = COLLISION

            override fun getBlockSupportShape(state: BlockState, level: BlockGetter, pos: BlockPos): VoxelShape = Shapes.block()

            override fun getVisualShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = Shapes.empty()

            override fun skipRendering(state: BlockState, adjacentBlockState: BlockState, side: net.minecraft.core.Direction): Boolean {
                return adjacentBlockState.`is`(this) || super.skipRendering(state, adjacentBlockState, side)
            }

            override fun fallOn(
                level: net.minecraft.world.level.Level,
                state: BlockState,
                pos: BlockPos,
                entity: net.minecraft.world.entity.Entity,
                fallDistance: Float
            ) {
                entity.causeFallDamage(fallDistance, 0.0f, level.damageSources().fall())
            }
        }
    }

    // ====================================================================
    // ПОЛНЫЙ ВАНИЛЬНЫЙ КОМПЛЕКТ ДРЕВЕСИНЫ (END_WOOD, SCULK, MIDNIGHT)
    // ====================================================================
    private fun woodProps(color: net.minecraft.world.level.material.MapColor, fireproof: Boolean): BlockBehaviour.Properties {
        val p = BlockBehaviour.Properties.of().mapColor(color).strength(2.0f, 3.0f).sound(SoundType.WOOD)
        return if (fireproof) p else p.ignitedByLava()
    }

    private fun doorProps(color: net.minecraft.world.level.material.MapColor, fireproof: Boolean): BlockBehaviour.Properties {
        val p = BlockBehaviour.Properties.of().mapColor(color).strength(3.0f).sound(SoundType.WOOD).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
        return if (fireproof) p else p.ignitedByLava()
    }

    private fun plateProps(color: net.minecraft.world.level.material.MapColor, fireproof: Boolean): BlockBehaviour.Properties {
        val p = BlockBehaviour.Properties.of().mapColor(color).forceSolidOn().instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS).noCollission().strength(0.5f).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
        return if (fireproof) p else p.ignitedByLava()
    }

    private fun buttonProps(fireproof: Boolean): BlockBehaviour.Properties {
        val p = BlockBehaviour.Properties.of().noCollission().strength(0.5f).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
        return if (fireproof) p else p.ignitedByLava()
    }

    // --- 1. Дерево Энда (End Wood — огнестойкое) ---
    val STRIPPED_END_WOOD_LOG: Supplier<Block> = registerBlock("stripped_end_wood_log") { RotatedPillarBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_PURPLE, true)) }
    val END_WOOD_WOOD: Supplier<Block> = registerBlock("end_wood_wood") { RotatedPillarBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_PURPLE, true)) }
    val STRIPPED_END_WOOD_WOOD: Supplier<Block> = registerBlock("stripped_end_wood_wood") { RotatedPillarBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_PURPLE, true)) }
    val END_WOOD_STAIRS: Supplier<Block> = registerBlock("end_wood_stairs") { StairBlock(END_WOOD_PLANKS.get().defaultBlockState(), woodProps(net.minecraft.world.level.material.MapColor.COLOR_PURPLE, true)) }
    val END_WOOD_SLAB: Supplier<Block> = registerBlock("end_wood_slab") { SlabBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_PURPLE, true)) }
    val END_WOOD_FENCE: Supplier<Block> = registerBlock("end_wood_fence") { FenceBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_PURPLE, true)) }
    val END_WOOD_FENCE_GATE: Supplier<Block> = registerBlock("end_wood_fence_gate") { FenceGateBlock(net.minecraft.world.level.block.state.properties.WoodType.WARPED, woodProps(net.minecraft.world.level.material.MapColor.COLOR_PURPLE, true)) }
    val END_WOOD_DOOR: Supplier<Block> = registerBlock("end_wood_door") { DoorBlock(net.minecraft.world.level.block.state.properties.BlockSetType.WARPED, doorProps(net.minecraft.world.level.material.MapColor.COLOR_PURPLE, true)) }
    val END_WOOD_TRAPDOOR: Supplier<Block> = registerBlock("end_wood_trapdoor") { TrapDoorBlock(net.minecraft.world.level.block.state.properties.BlockSetType.WARPED, doorProps(net.minecraft.world.level.material.MapColor.COLOR_PURPLE, true)) }
    val END_WOOD_PRESSURE_PLATE: Supplier<Block> = registerBlock("end_wood_pressure_plate") { PressurePlateBlock(net.minecraft.world.level.block.state.properties.BlockSetType.WARPED, plateProps(net.minecraft.world.level.material.MapColor.COLOR_PURPLE, true)) }
    val END_WOOD_BUTTON: Supplier<Block> = registerBlock("end_wood_button") { ButtonBlock(net.minecraft.world.level.block.state.properties.BlockSetType.WARPED, 30, buttonProps(true)) }

    // --- 2. Скалковое дерево (Sculk Wood) ---
    val STRIPPED_SCULK_LOG: Supplier<Block> = registerBlock("stripped_sculk_log") { RotatedPillarBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_CYAN, false)) }
    val SCULK_WOOD: Supplier<Block> = registerBlock("sculk_wood") { RotatedPillarBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_CYAN, false)) }
    val STRIPPED_SCULK_WOOD: Supplier<Block> = registerBlock("stripped_sculk_wood") { RotatedPillarBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_CYAN, false)) }
    val SCULK_STAIRS: Supplier<Block> = registerBlock("sculk_stairs") { StairBlock(SCULK_PLANKS.get().defaultBlockState(), woodProps(net.minecraft.world.level.material.MapColor.COLOR_CYAN, false)) }
    val SCULK_SLAB: Supplier<Block> = registerBlock("sculk_slab") { SlabBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_CYAN, false)) }
    val SCULK_FENCE: Supplier<Block> = registerBlock("sculk_fence") { FenceBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_CYAN, false)) }
    val SCULK_FENCE_GATE: Supplier<Block> = registerBlock("sculk_fence_gate") { FenceGateBlock(net.minecraft.world.level.block.state.properties.WoodType.CRIMSON, woodProps(net.minecraft.world.level.material.MapColor.COLOR_CYAN, false)) }
    val SCULK_DOOR: Supplier<Block> = registerBlock("sculk_door") { DoorBlock(net.minecraft.world.level.block.state.properties.BlockSetType.CRIMSON, doorProps(net.minecraft.world.level.material.MapColor.COLOR_CYAN, false)) }
    val SCULK_TRAPDOOR: Supplier<Block> = registerBlock("sculk_trapdoor") { TrapDoorBlock(net.minecraft.world.level.block.state.properties.BlockSetType.CRIMSON, doorProps(net.minecraft.world.level.material.MapColor.COLOR_CYAN, false)) }
    val SCULK_PRESSURE_PLATE: Supplier<Block> = registerBlock("sculk_pressure_plate") { PressurePlateBlock(net.minecraft.world.level.block.state.properties.BlockSetType.CRIMSON, plateProps(net.minecraft.world.level.material.MapColor.COLOR_CYAN, false)) }
    val SCULK_BUTTON: Supplier<Block> = registerBlock("sculk_button") { ButtonBlock(net.minecraft.world.level.block.state.properties.BlockSetType.CRIMSON, 30, buttonProps(false)) }

    // --- 3. Полуночное дерево (Midnight Wood) ---
    val STRIPPED_MIDNIGHT_LOG: Supplier<Block> = registerBlock("stripped_midnight_log") { RotatedPillarBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA, false)) }
    val MIDNIGHT_WOOD: Supplier<Block> = registerBlock("midnight_wood") { RotatedPillarBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA, false)) }
    val STRIPPED_MIDNIGHT_WOOD: Supplier<Block> = registerBlock("stripped_midnight_wood") { RotatedPillarBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA, false)) }
    val MIDNIGHT_STAIRS: Supplier<Block> = registerBlock("midnight_stairs") { StairBlock(MIDNIGHT_PLANKS.get().defaultBlockState(), woodProps(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA, false)) }
    val MIDNIGHT_SLAB: Supplier<Block> = registerBlock("midnight_slab") { SlabBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA, false)) }
    val MIDNIGHT_FENCE: Supplier<Block> = registerBlock("midnight_fence") { FenceBlock(woodProps(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA, false)) }
    val MIDNIGHT_FENCE_GATE: Supplier<Block> = registerBlock("midnight_fence_gate") { FenceGateBlock(net.minecraft.world.level.block.state.properties.WoodType.CHERRY, woodProps(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA, false)) }
    val MIDNIGHT_DOOR: Supplier<Block> = registerBlock("midnight_door") { DoorBlock(net.minecraft.world.level.block.state.properties.BlockSetType.CHERRY, doorProps(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA, false)) }
    val MIDNIGHT_TRAPDOOR: Supplier<Block> = registerBlock("midnight_trapdoor") { TrapDoorBlock(net.minecraft.world.level.block.state.properties.BlockSetType.CHERRY, doorProps(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA, false)) }
    val MIDNIGHT_PRESSURE_PLATE: Supplier<Block> = registerBlock("midnight_pressure_plate") { PressurePlateBlock(net.minecraft.world.level.block.state.properties.BlockSetType.CHERRY, plateProps(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA, false)) }
    val MIDNIGHT_BUTTON: Supplier<Block> = registerBlock("midnight_button") { ButtonBlock(net.minecraft.world.level.block.state.properties.BlockSetType.CHERRY, 30, buttonProps(false)) }

    // ====================================================================
    // СТРОИТЕЛЬНЫЕ НАБОРЫ КАМНЯ И БУЛЫЖНИКА (БЕЗДНА И ИНСОМНИЯ)
    // ====================================================================
    val ABYSSAL_STONE_STAIRS: Supplier<Block> = registerBlock("abyssal_stone_stairs") {
        StairBlock(ABYSSAL_STONE.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(ABYSSAL_STONE.get()))
    }
    val ABYSSAL_STONE_SLAB: Supplier<Block> = registerBlock("abyssal_stone_slab") {
        SlabBlock(BlockBehaviour.Properties.ofFullCopy(ABYSSAL_STONE.get()))
    }
    val ABYSSAL_STONE_PRESSURE_PLATE: Supplier<Block> = registerBlock("abyssal_stone_pressure_plate") {
        PressurePlateBlock(net.minecraft.world.level.block.state.properties.BlockSetType.STONE, BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLUE).forceSolidOn().instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASEDRUM).noCollission().strength(0.5f).requiresCorrectToolForDrops())
    }
    val ABYSSAL_STONE_BUTTON: Supplier<Block> = registerBlock("abyssal_stone_button") {
        ButtonBlock(net.minecraft.world.level.block.state.properties.BlockSetType.STONE, 20, BlockBehaviour.Properties.of().noCollission().strength(0.5f).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY))
    }

    val ABYSSAL_COBBLESTONE_STAIRS: Supplier<Block> = registerBlock("abyssal_cobblestone_stairs") {
        StairBlock(ABYSSAL_COBBLESTONE.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(ABYSSAL_COBBLESTONE.get()))
    }
    val ABYSSAL_COBBLESTONE_SLAB: Supplier<Block> = registerBlock("abyssal_cobblestone_slab") {
        SlabBlock(BlockBehaviour.Properties.ofFullCopy(ABYSSAL_COBBLESTONE.get()))
    }
    val ABYSSAL_COBBLESTONE_WALL: Supplier<Block> = registerBlock("abyssal_cobblestone_wall") {
        WallBlock(BlockBehaviour.Properties.ofFullCopy(ABYSSAL_COBBLESTONE.get()))
    }

    val MIDNIGHT_STONE_STAIRS: Supplier<Block> = registerBlock("midnight_stone_stairs") {
        StairBlock(MIDNIGHT_STONE.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(MIDNIGHT_STONE.get()))
    }
    val MIDNIGHT_STONE_SLAB: Supplier<Block> = registerBlock("midnight_stone_slab") {
        SlabBlock(BlockBehaviour.Properties.ofFullCopy(MIDNIGHT_STONE.get()))
    }
    val MIDNIGHT_STONE_PRESSURE_PLATE: Supplier<Block> = registerBlock("midnight_stone_pressure_plate") {
        PressurePlateBlock(net.minecraft.world.level.block.state.properties.BlockSetType.STONE, BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE).forceSolidOn().instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASEDRUM).noCollission().strength(0.5f).requiresCorrectToolForDrops())
    }
    val MIDNIGHT_STONE_BUTTON: Supplier<Block> = registerBlock("midnight_stone_button") {
        ButtonBlock(net.minecraft.world.level.block.state.properties.BlockSetType.STONE, 20, BlockBehaviour.Properties.of().noCollission().strength(0.5f).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY))
    }

    val MIDNIGHT_COBBLESTONE_STAIRS: Supplier<Block> = registerBlock("midnight_cobblestone_stairs") {
        StairBlock(MIDNIGHT_COBBLESTONE.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(MIDNIGHT_COBBLESTONE.get()))
    }
    val MIDNIGHT_COBBLESTONE_SLAB: Supplier<Block> = registerBlock("midnight_cobblestone_slab") {
        SlabBlock(BlockBehaviour.Properties.ofFullCopy(MIDNIGHT_COBBLESTONE.get()))
    }
    val MIDNIGHT_COBBLESTONE_WALL: Supplier<Block> = registerBlock("midnight_cobblestone_wall") {
        WallBlock(BlockBehaviour.Properties.ofFullCopy(MIDNIGHT_COBBLESTONE.get()))
    }

    // ====================================================================
    // СТРОИТЕЛЬНЫЕ НАБОРЫ ТУФА БЕЗДНЫ И ПОЛУНОЧНОГО / ПОЛИРОВАННОГО СЛАНЦА
    // ====================================================================
    val ABYSSAL_TUFF_STAIRS: Supplier<Block> = registerBlock("abyssal_tuff_stairs") {
        StairBlock(ABYSSAL_TUFF.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(ABYSSAL_TUFF.get()))
    }
    val ABYSSAL_TUFF_SLAB: Supplier<Block> = registerBlock("abyssal_tuff_slab") {
        SlabBlock(BlockBehaviour.Properties.ofFullCopy(ABYSSAL_TUFF.get()))
    }
    val ABYSSAL_TUFF_WALL: Supplier<Block> = registerBlock("abyssal_tuff_wall") {
        WallBlock(BlockBehaviour.Properties.ofFullCopy(ABYSSAL_TUFF.get()))
    }

    val MIDNIGHT_SLATE_STAIRS: Supplier<Block> = registerBlock("midnight_slate_stairs") {
        StairBlock(MIDNIGHT_SLATE.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(MIDNIGHT_SLATE.get()))
    }
    val MIDNIGHT_SLATE_SLAB: Supplier<Block> = registerBlock("midnight_slate_slab") {
        SlabBlock(BlockBehaviour.Properties.ofFullCopy(MIDNIGHT_SLATE.get()))
    }
    val MIDNIGHT_SLATE_WALL: Supplier<Block> = registerBlock("midnight_slate_wall") {
        WallBlock(BlockBehaviour.Properties.ofFullCopy(MIDNIGHT_SLATE.get()))
    }

    val POLISHED_MIDNIGHT_SLATE_STAIRS: Supplier<Block> = registerBlock("polished_midnight_slate_stairs") {
        StairBlock(POLISHED_MIDNIGHT_SLATE.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(POLISHED_MIDNIGHT_SLATE.get()))
    }
    val POLISHED_MIDNIGHT_SLATE_SLAB: Supplier<Block> = registerBlock("polished_midnight_slate_slab") {
        SlabBlock(BlockBehaviour.Properties.ofFullCopy(POLISHED_MIDNIGHT_SLATE.get()))
    }
    val POLISHED_MIDNIGHT_SLATE_WALL: Supplier<Block> = registerBlock("polished_midnight_slate_wall") {
        WallBlock(BlockBehaviour.Properties.ofFullCopy(POLISHED_MIDNIGHT_SLATE.get()))
    }

    // Вязкая Пепельная смола (жидкость Усопших земель и Dead Gloom)
    val ASHEN_TAR_BLOCK: Supplier<LiquidBlock> = REGISTRY.register("ashen_tar_block", Supplier {
        object : LiquidBlock(
            ru.rlyqaz.divinesouls.fluid.ModFluids.ASHEN_TAR_SOURCE.get(),
            BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK)
                .noLootTable()
        ) {
            override fun entityInside(
                state: BlockState,
                level: net.minecraft.world.level.Level,
                pos: BlockPos,
                entity: net.minecraft.world.entity.Entity
            ) {
                val dm = entity.deltaMovement
                entity.deltaMovement = net.minecraft.world.phys.Vec3(dm.x * 0.56, dm.y, dm.z * 0.56)
                if (!level.isClientSide && entity is net.minecraft.world.entity.LivingEntity && entity.tickCount % 20 == 0) {
                    entity.addEffect(net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, 50, 0, false, true))
                }
                super.entityInside(state, level, pos, entity)
            }
        }
    })

    // ====================================================================
    // ЦВЕТОЧНЫЕ ГОРШКИ ДЛЯ САЖЕНЦЕВ, ЦВЕТОВ И ГРИБОВ МОДА
    // ====================================================================
    private fun registerPottedPlant(name: String, plant: Supplier<out Block>): Supplier<FlowerPotBlock> {
        return REGISTRY.register(name, Supplier {
            FlowerPotBlock(
                { Blocks.FLOWER_POT as FlowerPotBlock },
                plant,
                BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_POPPY).noOcclusion()
            )
        })
    }

    val POTTED_END_SAPLING = registerPottedPlant("potted_end_sapling", END_SAPLING)
    val POTTED_END_BUSH_GRASS = registerPottedPlant("potted_end_bush_grass", END_BUSH_GRASS)
    val POTTED_WITHER_END_BUSH = registerPottedPlant("potted_wither_end_bush", WITHERED_END_BUSH)
    val POTTED_SCULK_FLOWER = registerPottedPlant("potted_sculk_flower", SCULK_FLOWER)
    val POTTED_ABYSSAL_MUSHROOM = registerPottedPlant("potted_abyssal_mushroom", ABYSSAL_MUSHROOM)
    val POTTED_CHARRED_BUSH = registerPottedPlant("potted_charred_bush", CHARRED_BUSH)
    val POTTED_MIDNIGHT_SAPLING = registerPottedPlant("potted_midnight_sapling", MIDNIGHT_SAPLING)
    val POTTED_MIDNIGHT_FLOWER = registerPottedPlant("potted_midnight_flower", MIDNIGHT_FLOWER)

    // ====================================================================
    // АВТОМАТИЧЕСКАЯ РЕГИСТРАЦИЯ БЛОКОВ И ИХ ПРЕДМЕТОВ (BLOCK ITEMS)
    // ====================================================================
    private fun <T : Block> registerBlock(name: String, blockSupplier: () -> T): Supplier<T> {
        val block = REGISTRY.register(name, blockSupplier)

        // Явно передаем Supplier<Item>, чтобы убрать неопределенность перегрузки методов NeoForge
        DivineSoulsMod.ITEMS.register(name, java.util.function.Supplier<Item> {
            BlockItem(block.get(), Item.Properties())
        })

        return block
    }
    // Этот метод связывает модуль блоков с главным классом через шину NeoForge
    fun register(eventBus: net.neoforged.bus.api.IEventBus) {
        // Оставляем пустым, вызов просто триггерит загрузку статических полей класса
    }
}
