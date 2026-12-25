package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.util.Mth
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.entity.ModEntities
import ru.rlyqaz.divinesouls.item.ModItems
import kotlin.math.atan2

/** ViriditeArrowEntity — Виридитовая стрела с мягкой самонаводкой */
class ViriditeArrowEntity : AbstractArrow {

    constructor(entityType: EntityType<out ViriditeArrowEntity>, level: Level) : super(entityType, level) {
        this.baseDamage = 3.2
    }

    constructor(level: Level, shooter: LivingEntity, pickupItemStack: ItemStack, firedFromWeapon: ItemStack?) : super(
        ModEntities.VIRIDITE_ARROW.get(),
        shooter,
        level,
        pickupItemStack,
        firedFromWeapon
    ) {
        this.baseDamage = 3.2
    }

    constructor(level: Level, x: Double, y: Double, z: Double, pickupItemStack: ItemStack, firedFromWeapon: ItemStack?) : super(
        ModEntities.VIRIDITE_ARROW.get(),
        x, y, z,
        level,
        pickupItemStack,
        firedFromWeapon
    ) {
        this.baseDamage = 3.2
    }

    override fun getDefaultPickupItem(): ItemStack = ItemStack(ModItems.VIRIDITE_ARROW.get())

    override fun tick() {
        super.tick()

        if (!inGround && deltaMovement.lengthSqr() > 0.08) {
            if (level().isClientSide) {
                level().addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, x, y, z, 0.0, 0.0, 0.0)
            } else {
                applyGentleHoming()
            }
        }
    }

    private fun canSeeTarget(target: LivingEntity): Boolean {
        val hit = level().clip(
            net.minecraft.world.level.ClipContext(
                position(),
                target.getEyePosition(0.5f),
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                this
            )
        )
        return hit.type == net.minecraft.world.phys.HitResult.Type.MISS
    }

    private fun applyGentleHoming() {
        val currentVel = deltaMovement
        val speed = currentVel.length()
        if (speed < 0.25) return
        val forward = currentVel.normalize()
        val searchRadius = 18.0
        val candidates = level().getEntitiesOfClass(
            LivingEntity::class.java,
            boundingBox.inflate(searchRadius)
        ) { target ->
            target != this.owner &&
                    target.isAlive &&
                    !target.isSpectator &&
                    target is Enemy && canSeeTarget(target)
        }
        var bestTarget: LivingEntity? = null
        var bestScore = -1.0
        for (candidate in candidates) {
            val targetCenter = Vec3(candidate.x, candidate.getY(0.5), candidate.z)
            val toTarget = targetCenter.subtract(position())
            val dist = toTarget.length()
            if (dist !in 0.3..searchRadius) continue
            val dirToTarget = toTarget.normalize()
            val alignment = forward.dot(dirToTarget)
            // Широкий конус захвата (~81°): уверенно цепляет даже быстро уклоняющихся боссов
            if (alignment > 0.15) {
                val score = alignment * 2.2 - (dist / searchRadius) * 0.35
                if (score > bestScore) {
                    bestScore = score
                    bestTarget = candidate
                }
            }
        }
        if (bestTarget != null) {
            val targetCenter = Vec3(bestTarget.x, bestTarget.getY(0.55), bestTarget.z)
            val desiredDir = targetCenter.subtract(position()).normalize()
            // Усиленный доворот (46% за тик)
            val steeredDir = forward.lerp(desiredDir, 0.46).normalize()
            val newVel = steeredDir.scale(speed)
            deltaMovement = newVel
            val horizDist = newVel.horizontalDistance()
            yRot = (atan2(newVel.x, newVel.z) * (180.0 / Math.PI)).toFloat()
            xRot = (atan2(newVel.y, horizDist) * (180.0 / Math.PI)).toFloat()
            yRotO = yRot
            xRotO = xRot
            hasImpulse = true
        }
    }
}
