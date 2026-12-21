package ru.rlyqaz.divinesouls.block.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.ItemInteractionResult
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LightningBolt
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import ru.rlyqaz.divinesouls.item.ModItems

/** TwinAltarBlock — Алтарь Близнецов для призыва Сумеречных Близнецов */
class TwinAltarBlock(properties: Properties) : Block(properties) {
    override fun useItemOn(
        stack: ItemStack,
        state: BlockState,
        level: Level,
        pos: BlockPos,
        player: Player,
        hand: InteractionHand,
        hitResult: BlockHitResult
    ): ItemInteractionResult {
        if (!stack.`is`(ModItems.TWINS_SIGIL.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
        }
        if (!level.isClientSide) {
            val serverLevel = level as ServerLevel
            if (!player.abilities.instabuild) {
                if (!ru.rlyqaz.divinesouls.item.custom.BossSummonRelicItem.consumeCharge(stack)) {
                    player.displayClientMessage(
                        Component.translatable("message.divinesouls.summon_depleted").withStyle(ChatFormatting.RED),
                        true
                    )
                    serverLevel.playSound(null, pos, SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.9f, 0.8f)
                    return ItemInteractionResult.sidedSuccess(level.isClientSide)
                }
            }
            val bolt = LightningBolt(EntityType.LIGHTNING_BOLT, serverLevel)
            bolt.moveTo(pos.x + 0.5, pos.y + 1.0, pos.z + 0.5)
            bolt.setVisualOnly(true)
            serverLevel.addFreshEntity(bolt)

            serverLevel.playSound(
                null, pos,
                SoundEvents.WITHER_SPAWN,
                SoundSource.HOSTILE, 1.4f, 0.75f
            )
            serverLevel.sendParticles(
                ParticleTypes.SOUL_FIRE_FLAME,
                pos.x + 0.5, pos.y + 1.4, pos.z + 0.5,
                40, 1.2, 0.8, 1.2, 0.08
            )
            serverLevel.sendParticles(
                ParticleTypes.CRIMSON_SPORE,
                pos.x + 0.5, pos.y + 1.4, pos.z + 0.5,
                40, 1.2, 0.8, 1.2, 0.08
            )
            player.displayClientMessage(
                Component.translatable("message.divinesouls.twins_awakened")
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
                true
            )
            ru.rlyqaz.divinesouls.entity.custom.TwilightTwinsCoordinator.spawnDuoAtAltar(serverLevel, pos)
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide)
    }

    override fun useWithoutItem(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        player: Player,
        hitResult: BlockHitResult
    ): InteractionResult {
        if (!level.isClientSide) {
            val serverLevel = level as ServerLevel
            serverLevel.playSound(
                null, pos,
                SoundEvents.RESPAWN_ANCHOR_AMBIENT,
                SoundSource.BLOCKS, 1.0f, 0.85f
            )
            serverLevel.sendParticles(
                ParticleTypes.CRIMSON_SPORE,
                pos.x + 0.5, pos.y + 1.15, pos.z + 0.5,
                16, 0.35, 0.25, 0.35, 0.02
            )
            player.displayClientMessage(
                Component.translatable("message.divinesouls.twin_altar_dormant"),
                true
            )
        }
        return InteractionResult.sidedSuccess(level.isClientSide)
    }
}
