package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import java.util.function.Supplier

/** BossSummonRelicItem — Многоразовая призывалка босса с индикатором прочности и перезарядкой на наковальне */
open class BossSummonRelicItem(
    properties: Properties,
    val repairMaterial: Supplier<Item>
) : Item(properties) {

    override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean {
        return repair.`is`(repairMaterial.get()) || super.isValidRepairItem(toRepair, repair)
    }

    override fun isEnchantable(stack: ItemStack): Boolean = false

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        tooltipComponents: MutableList<Component>,
        tooltipFlag: TooltipFlag
    ) {
        val chargesLeft = (stack.maxDamage - stack.damageValue).coerceAtLeast(0)
        val color = if (chargesLeft == 0) ChatFormatting.RED else ChatFormatting.AQUA
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.summon_charges", chargesLeft, stack.maxDamage)
                .withStyle(color)
        )
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }

    companion object {
        fun isDepleted(stack: ItemStack): Boolean {
            return stack.isDamageableItem && stack.damageValue >= stack.maxDamage
        }

        fun consumeCharge(stack: ItemStack): Boolean {
            if (!stack.isDamageableItem) return true
            if (isDepleted(stack)) return false
            stack.damageValue = (stack.damageValue + 1).coerceAtMost(stack.maxDamage)
            return true
        }
    }
}
