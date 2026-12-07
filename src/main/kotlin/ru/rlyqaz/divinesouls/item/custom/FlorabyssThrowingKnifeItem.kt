package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.stats.Stats
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import ru.rlyqaz.divinesouls.entity.custom.FlorabyssKnifeEntity

class FlorabyssThrowingKnifeItem(properties: Properties) : Item(properties) {
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)
        level.playSound(
            null, player.x, player.y, player.z,
            SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS,
            0.85f, 1.35f + (level.random.nextFloat() * 0.25f)
        )
        if (!level.isClientSide) {
            val knife = FlorabyssKnifeEntity(level, player)
            knife.item = stack.copyWithCount(1)
            knife.shootFromRotation(player, player.xRot, player.yRot, 0.0f, 1.55f, 1.0f)
            level.addFreshEntity(knife)
        }
        player.awardStat(Stats.ITEM_USED.get(this))
        if (!player.abilities.instabuild) {
            stack.shrink(1)
        }
        player.cooldowns.addCooldown(this, 7)
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide)
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        tooltipComponents: MutableList<Component>,
        tooltipFlag: TooltipFlag
    ) {
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.florabyss_knife").withStyle(ChatFormatting.DARK_AQUA)
        )
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }
}
