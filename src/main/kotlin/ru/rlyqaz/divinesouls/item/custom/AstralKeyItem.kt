package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.context.UseOnContext
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.block.custom.AlleyPortalBlock

class AstralKeyItem(properties: Properties) : Item(properties) {
    override fun useOn(context: UseOnContext): InteractionResult {
        val level = context.level
        val pos = context.clickedPos
        if (!level.getBlockState(pos).`is`(ModBlocks.ALLEY_PORTAL_FRAME.get())) {
            return InteractionResult.PASS
        }
        val targetAir = pos.relative(context.clickedFace)
        if (AlleyPortalBlock.trySpawnPortal(level, targetAir) || AlleyPortalBlock.trySpawnPortal(level, pos.above())) {
            if (!level.isClientSide) {
                level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.25f, 1.2f)
                (level as ServerLevel).sendParticles(ParticleTypes.END_ROD, pos.x + 0.5, pos.y + 1.5, pos.z + 0.5, 45, 1.2, 1.5, 1.2, 0.08)
            }
            return InteractionResult.sidedSuccess(level.isClientSide)
        }
        return InteractionResult.PASS
    }

    override fun appendHoverText(stack: ItemStack, context: TooltipContext, tooltipComponents: MutableList<Component>, tooltipFlag: TooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.astral_key").withStyle(ChatFormatting.AQUA))
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }
}
