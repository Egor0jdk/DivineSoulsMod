package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.Direction
import net.minecraft.core.Position
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.entity.projectile.Projectile
import net.minecraft.world.item.ArrowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import ru.rlyqaz.divinesouls.entity.custom.ViriditeArrowEntity

class ViriditeArrowItem(properties: Properties) : ArrowItem(properties) {

    override fun createArrow(level: Level, stack: ItemStack, shooter: LivingEntity, weapon: ItemStack?): AbstractArrow {
        return ViriditeArrowEntity(level, shooter, stack.copyWithCount(1), weapon)
    }

    override fun asProjectile(level: Level, pos: Position, stack: ItemStack, direction: Direction): Projectile {
        val arrow = ViriditeArrowEntity(level, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1), null)
        arrow.pickup = AbstractArrow.Pickup.ALLOWED
        return arrow
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        tooltipComponents: MutableList<Component>,
        tooltipFlag: TooltipFlag
    ) {
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.viridite_arrow").withStyle(ChatFormatting.GREEN)
        )
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }
}
