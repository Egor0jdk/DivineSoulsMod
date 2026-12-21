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
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import ru.rlyqaz.divinesouls.entity.ModEntities
import ru.rlyqaz.divinesouls.item.ModItems

/** DreamerAltarBlock — Алтарь Сновидца для призыва босса в Катакомбах */
class DreamerAltarBlock(properties: Properties) : Block(properties) {

    override fun useWithoutItem(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        player: Player,
        hitResult: BlockHitResult
    ): InteractionResult {
        if (!level.isClientSide) {
            player.displayClientMessage(
                Component.translatable("message.divinesouls.dreamer_altar_dormant").withStyle(ChatFormatting.LIGHT_PURPLE),
                true
            )
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 0.75f)
        }
        return InteractionResult.sidedSuccess(level.isClientSide)
    }

    override fun useItemOn(
        stack: ItemStack,
        state: BlockState,
        level: Level,
        pos: BlockPos,
        player: Player,
        hand: InteractionHand,
        hitResult: BlockHitResult
    ): ItemInteractionResult {
        if (!stack.`is`(ModItems.DREAMER_CALL.get())) {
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
            bolt.moveTo(pos.x + 0.5, (pos.y + 1).toDouble(), pos.z + 0.5)
            bolt.setVisualOnly(true)
            serverLevel.addFreshEntity(bolt)

            serverLevel.playSound(null, pos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.4f, 0.85f)
            serverLevel.sendParticles(ParticleTypes.END_ROD, pos.x + 0.5, pos.y + 1.4, pos.z + 0.5, 45, 0.7, 0.9, 0.7, 0.08)
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x + 0.5, pos.y + 1.4, pos.z + 0.5, 45, 0.7, 0.9, 0.7, 0.08)

            player.displayClientMessage(
                Component.translatable("message.divinesouls.dreamer_awakened").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
                false
            )

            val dreamer = ModEntities.DREAMER.get().create(serverLevel)
            if (dreamer != null) {
                dreamer.arenaCenter = pos
                dreamer.moveTo(pos.x + 0.5, pos.y + 2.5, pos.z + 0.5, 0.0f, 0.0f)
                dreamer.setPersistenceRequired()
                dreamer.finalizeSpawn(
                    serverLevel,
                    serverLevel.getCurrentDifficultyAt(pos.above(2)),
                    MobSpawnType.EVENT,
                    null
                )
                serverLevel.addFreshEntity(dreamer)
            }
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide)
    }
}
