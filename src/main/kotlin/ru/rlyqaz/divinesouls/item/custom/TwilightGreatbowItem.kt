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
            shoot(level, entity, entity.usedItemHand, stack, volley, power * 5.4f, 0.25f, power == 1.0f, null)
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

        // Центрируем точку вылета по оси глаз игрока, чтобы убрать боковой параллакс от ведущей руки
        val eye = shooter.eyePosition
        val look = shooter.getViewVector(1.0f).normalize()
        val spawnPos = eye.add(look.scale(0.35)).subtract(0.0, 0.05, 0.0)
        projectile.setPos(spawnPos.x, spawnPos.y, spawnPos.z)
        projectile.xo = spawnPos.x
        projectile.yo = spawnPos.y
        projectile.zo = spawnPos.z

        val endReach = eye.add(look.scale(64.0))
        val hit = level.clip(ClipContext(eye, endReach, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter))
        val aimPoint = if (hit.type != HitResult.Type.MISS) hit.location else endReach

        val toAim = aimPoint.subtract(spawnPos).normalize()
        val pitchRad = Math.toRadians(pitchOffset.toDouble())
        val worldUp = Vec3(0.0, 1.0, 0.0)
        val right = toAim.cross(worldUp).let { if (it.lengthSqr() > 1e-6) it.normalize() else Vec3(1.0, 0.0, 0.0) }
        val localUp = right.cross(toAim).normalize()
        val finalDir = toAim.scale(cos(pitchRad)).add(localUp.scale(sin(pitchRad))).normalize()

        projectile.shoot(finalDir.x, finalDir.y, finalDir.z, velocity, inaccuracy)
        projectile.yRotO = projectile.yRot
        projectile.xRotO = projectile.xRot
        projectile.hasImpulse = true
    }

    override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean =
        repair.`is`(ModItems.ENRICHED_ABYSSALITE_INGOT.get())
}
