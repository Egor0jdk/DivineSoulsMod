package ru.rlyqaz.divinesouls.block.custom

import com.mojang.serialization.MapCodec
import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.ItemInteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.BaseEntityBlock
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.RenderShape
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.IntegerProperty
import net.minecraft.world.phys.BlockHitResult
import ru.rlyqaz.divinesouls.block.ModBlockEntities
import ru.rlyqaz.divinesouls.item.ModItems

/** AlleyTrialAnchorBlock — Блок Якоря испытаний в Зале испытаний Финальной Аллеи */
class AlleyTrialAnchorBlock(properties: Properties) : BaseEntityBlock(properties) {
    companion object {
        val CODEC: MapCodec<AlleyTrialAnchorBlock> = simpleCodec(::AlleyTrialAnchorBlock)
        val CHARGES: IntegerProperty = IntegerProperty.create("charges", 0, 4)
    }

    init { registerDefaultState(stateDefinition.any().setValue(CHARGES, 0)) }
    override fun codec(): MapCodec<out BaseEntityBlock> = CODEC
    override fun getRenderShape(state: BlockState): RenderShape = RenderShape.MODEL
    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) { builder.add(CHARGES) }
    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = AlleyTrialAnchorBlockEntity(pos, state)

    override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? {
        return if (level.isClientSide) null
        else createTickerHelper(type, ModBlockEntities.ALLEY_TRIAL_ANCHOR_BE.get()) { lvl, p, st, be ->
            AlleyTrialAnchorBlockEntity.serverTick(lvl as ServerLevel, p, st, be)
        }
    }

    override fun useWithoutItem(state: BlockState, level: Level, pos: BlockPos, player: Player, hitResult: BlockHitResult): InteractionResult {
        if (!level.isClientSide) {
            val be = level.getBlockEntity(pos) as? AlleyTrialAnchorBlockEntity
            val msgKey = if (be != null && be.isWaveRunning()) "message.divinesouls.anchor_wave_active" else "message.divinesouls.anchor_need_plasma"
            player.displayClientMessage(Component.translatable(msgKey).withStyle(ChatFormatting.AQUA), true)
        }
        return InteractionResult.sidedSuccess(level.isClientSide)
    }

    override fun useItemOn(stack: ItemStack, state: BlockState, level: Level, pos: BlockPos, player: Player, hand: InteractionHand, hitResult: BlockHitResult): ItemInteractionResult {
        if (!stack.`is`(ModItems.PHANTOM_PLASMA.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
        if (!level.isClientSide) {
            val serverLevel = level as ServerLevel
            val be = serverLevel.getBlockEntity(pos) as? AlleyTrialAnchorBlockEntity ?: return ItemInteractionResult.FAIL
            if (be.isWaveRunning()) {
                player.displayClientMessage(Component.translatable("message.divinesouls.anchor_wave_active").withStyle(ChatFormatting.RED), true)
                return ItemInteractionResult.CONSUME
            }
            if (!player.isCreative) stack.shrink(1)
            be.startNextWave(serverLevel, pos, state)
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide)
    }
}
