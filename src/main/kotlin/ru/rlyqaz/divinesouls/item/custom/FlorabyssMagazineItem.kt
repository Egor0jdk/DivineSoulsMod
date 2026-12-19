package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ArrowItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.CustomData

/** FlorabyssMagazineItem — Обойма Флорабис на 8 стрел любого типа */
class FlorabyssMagazineItem(properties: Properties) : Item(properties) {

    companion object {
        const val MAX_AMMO = 8

        fun getAmmo(stack: ItemStack): Int {
            val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return 0
            return tag.getInt("Ammo").coerceIn(0, MAX_AMMO)
        }

        fun getStoredArrowStack(stack: ItemStack): ItemStack {
            val ammo = getAmmo(stack)
            if (ammo <= 0) return ItemStack.EMPTY
            val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return ItemStack.EMPTY
            val idStr = tag.getString("ArrowId")
            val rl = ResourceLocation.tryParse(idStr) ?: return ItemStack(Items.ARROW)
            val item = BuiltInRegistries.ITEM.get(rl)
            if (item == Items.AIR || item !is ArrowItem) return ItemStack(Items.ARROW)

            val result = ItemStack(item, 1)
            val storedPotion = tag.get(DataComponents.POTION_CONTENTS.toString())
            if (storedPotion != null) {
                // Поддержка стрел с эффектами через сохранение сериализованного стека
            }
            if (tag.contains("ArrowStack")) {
                val parsed = ItemStack.parseOptional(
                    net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY),
                    tag.getCompound("ArrowStack")
                )
                if (!parsed.isEmpty) return parsed.copyWithCount(1)
            }
            return result
        }

        fun setContents(magStack: ItemStack, arrowTemplate: ItemStack, count: Int, registries: net.minecraft.core.HolderLookup.Provider? = null) {
            val clamped = count.coerceIn(0, MAX_AMMO)
            val tag = magStack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: CompoundTag()
            if (clamped <= 0 || arrowTemplate.isEmpty) {
                magStack.remove(DataComponents.CUSTOM_DATA)
                magStack.set(DataComponents.MAX_STACK_SIZE, 16)
            } else {
                tag.putInt("Ammo", clamped)
                val id = BuiltInRegistries.ITEM.getKey(arrowTemplate.item).toString()
                tag.putString("ArrowId", id)
                if (registries != null) {
                    val saved = arrowTemplate.copyWithCount(1).save(registries)
                    if (saved is CompoundTag) {
                        tag.put("ArrowStack", saved)
                    }
                }
                magStack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
                magStack.set(DataComponents.MAX_STACK_SIZE, 1)
            }
        }

        fun consumeOne(magStack: ItemStack): ItemStack {
            val ammo = getAmmo(magStack)
            if (ammo <= 0) return ItemStack.EMPTY
            val shot = getStoredArrowStack(magStack)
            val tag = magStack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: CompoundTag()
            val nextAmmo = ammo - 1
            if (nextAmmo <= 0) {
                magStack.remove(DataComponents.CUSTOM_DATA)
                magStack.set(DataComponents.MAX_STACK_SIZE, 16)
            } else {
                tag.putInt("Ammo", nextAmmo)
                magStack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
            }
            return shot
        }
    }

    override fun getMaxStackSize(stack: ItemStack): Int = if (getAmmo(stack) > 0) 1 else 16

    override fun isBarVisible(stack: ItemStack): Boolean = getAmmo(stack) > 0

    override fun getBarWidth(stack: ItemStack): Int {
        val ammo = getAmmo(stack)
        return Math.round(ammo.toFloat() * 13.0f / MAX_AMMO.toFloat()).coerceIn(0, 13)
    }

    override fun getBarColor(stack: ItemStack): Int = 0x2DD4BF

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        tooltipComponents: MutableList<Component>,
        tooltipFlag: TooltipFlag
    ) {
        val ammo = getAmmo(stack)
        if (ammo <= 0) {
            tooltipComponents.add(
                Component.translatable("tooltip.divinesouls.magazine_empty").withStyle(ChatFormatting.GRAY)
            )
        } else {
            val arrow = getStoredArrowStack(stack)
            tooltipComponents.add(
                Component.translatable(
                    "tooltip.divinesouls.magazine_loaded",
                    arrow.hoverName,
                    ammo,
                    MAX_AMMO
                ).withStyle(ChatFormatting.AQUA)
            )
        }
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }
}
