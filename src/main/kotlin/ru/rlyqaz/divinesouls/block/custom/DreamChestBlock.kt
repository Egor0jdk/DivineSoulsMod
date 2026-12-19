package ru.rlyqaz.divinesouls.block.custom

import com.mojang.serialization.MapCodec
import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.BaseEntityBlock
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.HorizontalDirectionalBlock
import net.minecraft.world.level.block.Mirror
import net.minecraft.world.level.block.RenderShape
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.block.state.properties.DirectionProperty
import net.minecraft.world.phys.BlockHitResult
import ru.rlyqaz.divinesouls.worldgen.DreamerDefeatedSavedData

/** DreamChestBlock — Запечатанный Сундук снов в Катакомбах Сновидца */
class DreamChestBlock(properties: Properties) : BaseEntityBlock(properties) {
    companion object {
        val CODEC: MapCodec<DreamChestBlock> = simpleCodec(::DreamChestBlock)
        val FACING: DirectionProperty = HorizontalDirectionalBlock.FACING
        val UNLOCKED: BooleanProperty = BooleanProperty.create("unlocked")
    }

    init {
        registerDefaultState(
            stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(UNLOCKED, false)
        )
    }

    override fun codec(): MapCodec<out BaseEntityBlock> = CODEC

    override fun getRenderShape(state: BlockState): RenderShape = RenderShape.MODEL

    override fun getShape(
        state: BlockState,
        level: net.minecraft.world.level.BlockGetter,
        pos: BlockPos,
        context: net.minecraft.world.phys.shapes.CollisionContext
    ): net.minecraft.world.phys.shapes.VoxelShape = box(1.0, 0.0, 1.0, 15.0, 14.0, 15.0)

    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity =
        DreamChestBlockEntity(pos, state)

    override fun getStateForPlacement(context: BlockPlaceContext): BlockState =
        defaultBlockState().setValue(FACING, context.horizontalDirection.opposite)

    override fun rotate(state: BlockState, rotation: Rotation): BlockState =
        state.setValue(FACING, rotation.rotate(state.getValue(FACING)))

    override fun mirror(state: BlockState, mirror: Mirror): BlockState =
        state.rotate(mirror.getRotation(state.getValue(FACING)))

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(FACING, UNLOCKED)
    }

    override fun useWithoutItem(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        player: Player,
        hitResult: BlockHitResult
    ): InteractionResult {
        if (level.isClientSide) return InteractionResult.SUCCESS

        val serverLevel = level as ServerLevel
        val unlocked = state.getValue(UNLOCKED)

        if (!unlocked) {
            player.displayClientMessage(
                Component.translatable("message.divinesouls.dream_chest_locked").withStyle(ChatFormatting.RED),
                true
            )
            serverLevel.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1.0f, 0.85f)
            serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE, pos.x + 0.5, pos.y + 1.0, pos.z + 0.5, 14, 0.35, 0.25, 0.35, 0.03)
            return InteractionResult.CONSUME
        }

        if (!state.getValue(UNLOCKED)) {
            serverLevel.setBlock(pos, state.setValue(UNLOCKED, true), 3)
        }

        val be = serverLevel.getBlockEntity(pos)
        if (be is DreamChestBlockEntity) {
            player.openMenu(be)
            serverLevel.playSound(null, pos, SoundEvents.ENDER_CHEST_OPEN, SoundSource.BLOCKS, 0.85f, 1.15f)
        }
        return InteractionResult.CONSUME
    }
}
