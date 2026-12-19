package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.projectile.ThrowableItemProjectile
import net.minecraft.world.item.Item
import net.minecraft.world.level.Level
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.entity.ModEntities
import ru.rlyqaz.divinesouls.item.ModWeapons

/** FlorabyssKnifeEntity — Логика и ИИ сущности — Самонаводящийся клинок Флорабис */
class FlorabyssKnifeEntity : ThrowableItemProjectile {
    private var ticksInAir = 0

    constructor(type: EntityType<out FlorabyssKnifeEntity>, level: Level) : super(type, level)
    constructor(level: Level, shooter: LivingEntity) : super(ModEntities.FLORABYSS_KNIFE.get(), shooter, level)

    override fun getDefaultItem(): Item = ModWeapons.FLORABYSS_THROWING_KNIFE.get()
    override fun getDefaultGravity(): Double = 0.045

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

    override fun tick() {
        super.tick()
        ticksInAir++

        val currentVel = deltaMovement
        val speed = currentVel.length()
        if (speed > 0.25) {
            val forward = currentVel.normalize()
            val searchBox = boundingBox.inflate(11.0)
            val candidates = level().getEntitiesOfClass(LivingEntity::class.java, searchBox) { entity ->
                entity != owner && entity.isAlive && entity is Enemy && !entity.isSpectator && canSeeTarget(entity)
            }
            var bestTarget: LivingEntity? = null
            var bestScore = -1.0
            for (candidate in candidates) {
                val toTarget = candidate.getEyePosition(1.0f).subtract(position())
                val dist = toTarget.length()
                if (dist < 0.3) continue
                val dot = forward.dot(toTarget.normalize())
                if (dot > 0.55) {
                    val score = dot * 2.2 - (dist / 13.0)
                    if (score > bestScore) {
                        bestScore = score
                        bestTarget = candidate
                    }
                }
            }
            if (bestTarget != null) {
                val targetDir = bestTarget.getEyePosition(1.0f).subtract(position()).normalize()
                val newDir = forward.lerp(targetDir, 0.22).normalize()
                deltaMovement = Vec3(newDir.x * speed, newDir.y * speed, newDir.z * speed)
            }
        }

        if (level().isClientSide) {
            level().addParticle(ParticleTypes.WITCH, x, y, z, 0.0, 0.0, 0.0)
        } else if (ticksInAir >= 55) {
            discard()
        }
    }

    override fun onHitEntity(result: EntityHitResult) {
        super.onHitEntity(result)
        val target = result.entity
        if (target == owner) return
        val damageSource = damageSources().thrown(this, owner)
        if (target.hurt(damageSource, 10.5f)) {
            if (target is LivingEntity) {
                target.addEffect(MobEffectInstance(MobEffects.DARKNESS, 60, 0))
                target.addEffect(MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0))
            }
            if (!level().isClientSide) {
                (level() as ServerLevel).sendParticles(
                    ParticleTypes.SOUL_FIRE_FLAME,
                    target.x, target.getY(0.5), target.z,
                    10, 0.25, 0.25, 0.25, 0.05
                )
            }
        }
    }

    override fun onHit(result: HitResult) {
        super.onHit(result)
        if (!level().isClientSide) {
            playSound(SoundEvents.TRIDENT_HIT, 0.85f, 1.35f)
            discard()
        }
    }
}
