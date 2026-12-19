package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import ru.rlyqaz.divinesouls.DivineSoulsMod

/** LivingBarkItem — Живая кора (пассивный бонус к скорости и высоте безопасного падения) */
class LivingBarkItem(properties: Properties) : Item(properties) {

    companion object {
        val SPEED_MODIFIER_ID: ResourceLocation = ResourceLocation.fromNamespaceAndPath(
            DivineSoulsMod.MOD_ID,
            "living_bark_speed"
        )
        val SAFE_FALL_MODIFIER_ID: ResourceLocation = ResourceLocation.fromNamespaceAndPath(
            DivineSoulsMod.MOD_ID,
            "living_bark_safe_fall"
        )
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        tooltipComponents: MutableList<Component>,
        tooltipFlag: TooltipFlag
    ) {
        tooltipComponents.add(Component.empty())
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.when_in_inventory")
                .withStyle(ChatFormatting.GRAY)
        )
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.living_bark_1")
                .withStyle(ChatFormatting.GREEN)
        )
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.living_bark_2")
                .withStyle(ChatFormatting.DARK_GREEN)
        )
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }
}
