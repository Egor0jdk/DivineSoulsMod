package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.core.Holder
import net.minecraft.core.registries.Registries
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.stats.Stats
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.Projectile
import net.minecraft.world.item.BowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.item.ModItems
import kotlin.math.cos
import kotlin.math.sin

/** TwilightGreatbowItem — Сумеречный великий лук с вертикальным залпом строго по перекрестию прицела */
class TwilightGreatbowItem(properties: Properties) : BowItem(properties) {
    companion object {
        const val DRAW_TICKS = 26.0f

        fun getGreatbowPower(chargeTicks: Int): Float {
            var f = chargeTicks.toFloat() / DRAW_TICKS
            f = (f * f + f * 2.0f) / 3.0f
            if (f >= 1.0f) f = 1.0f
            return f
        }
    }

    private fun hasMultishot(level: Level, stack: ItemStack): Boolean {
        val reg = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
        val holder = reg.getHolder(Enchantments.MULTISHOT).orElse(null) ?: return false
        return EnchantmentHelper.getItemEnchantmentLevel(holder, stack) != 0
    }

    override fun supportsEnchantment(stack: ItemStack, enchantment: Holder<Enchantment>): Boolean {
        if (enchantment.`is`(Enchantments.MULTISHOT)) return true
        return super.supportsEnchantment(stack, enchantment)
    }

    override fun releaseUsing(stack: ItemStack, level: Level, entity: LivingEntity, timeLeft: Int) {
        if (entity !is Player) return
        val projectileStack = entity.getProjectile(stack)
        if (projectileStack.isEmpty) return
        val chargeTicks = getUseDuration(stack, entity) - timeLeft
        val power = getGreatbowPower(chargeTicks)
        if (!(power >= 0.15f)) return

        val ammoList = draw(stack, projectileStack, entity)
        if (level is ServerLevel && ammoList.isNotEmpty()) {
            val baseArrow = ammoList.first()
            val arrowCount = if (hasMultishot(level, stack)) 3 else 2
            val volley = List(arrowCount) { baseArrow.copy() }
            shoot(level, entity, entity.usedItemHand, stack, volley, power * 5.4f, 0.0f, power == 1.0f, null)
        }
        level.playSound(
            null, entity.x, entity.y, entity.z,
            SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS,
            1.15f, 0.72f + level.random.nextFloat() * 0.15f
        )
        entity.awardStat(Stats.ITEM_USED.get(this))
    }

    override fun shootProjectile(shooter: LivingEntity, projectile: Projectile, index: Int, velocity: Float, inaccuracy: Float, angle: Float, target: LivingEntity?) {
        val level = shooter.level()
        val multi = hasMultishot(level, shooter.useItem)
        val pitchOffset = if (multi) {
            when (index % 3) {
                0 -> -3.4f
                1 -> 0.0f
                else -> 3.4f
            }
        } else {
            if (index % 2 == 0) -1.8f else 1.8f
        }

        // Спавним стрелу строго на линии взгляда перед глазами, чтобы визуальная траектория на клиенте совпадала с прицелом под любым углом
        val eye = shooter.eyePosition
        val look = shooter.getViewVector(1.0f).normalize()
        val spawnPos = eye.add(look.scale(0.6))
        projectile.setPos(spawnPos.x, spawnPos.y, spawnPos.z)
        projectile.xo = spawnPos.x
        projectile.yo = spawnPos.y
        projectile.zo = spawnPos.z

        val finalDir = Vec3.directionFromRotation((shooter.xRot + pitchOffset).coerceIn(-89.9f, 89.9f), shooter.yRot).normalize()
        projectile.shoot(finalDir.x, finalDir.y, finalDir.z, velocity, 0.0f)
        val dm = projectile.deltaMovement
        projectile.lerpMotion(dm.x, dm.y, dm.z)
        projectile.yRotO = projectile.yRot
        projectile.xRotO = projectile.xRot
        projectile.hasImpulse = true
    }

    override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean =
        repair.`is`(ModItems.ENRICHED_ABYSSALITE_INGOT.get())
}
