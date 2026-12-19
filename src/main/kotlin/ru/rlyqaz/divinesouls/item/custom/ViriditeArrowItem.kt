package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.core.Direction
import net.minecraft.core.Position
import net.minecraft.core.registries.Registries
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.entity.projectile.Projectile
import net.minecraft.world.item.ArrowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.Level
import ru.rlyqaz.divinesouls.entity.custom.ViriditeArrowEntity

/** ViriditeArrowItem — Предмет Виридитовой стрелы */
class ViriditeArrowItem(properties: Properties) : ArrowItem(properties) {
    override fun isInfinite(stack: ItemStack, bow: ItemStack, livingEntity: LivingEntity): Boolean {
        val reg = livingEntity.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
        val infinity = reg.getHolder(Enchantments.INFINITY).orElse(null) ?: return false
        return EnchantmentHelper.getItemEnchantmentLevel(infinity, bow) != 0
    }

    override fun createArrow(level: Level, stack: ItemStack, shooter: LivingEntity, weapon: ItemStack?): AbstractArrow {
        return ViriditeArrowEntity(level, shooter, stack.copyWithCount(1), weapon)
    }

    override fun asProjectile(level: Level, pos: Position, stack: ItemStack, direction: Direction): Projectile {
        val arrow = ViriditeArrowEntity(level, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1), null)
        arrow.pickup = AbstractArrow.Pickup.ALLOWED
        return arrow
    }
}
