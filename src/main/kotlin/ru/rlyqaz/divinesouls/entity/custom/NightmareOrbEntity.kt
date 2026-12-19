package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.projectile.ThrowableProjectile
import net.minecraft.world.level.Level
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.entity.ModEntities
import kotlin.math.sin

/** NightmareOrbEntity — Логика и ИИ сущности — Самонаводящаяся сфера кошмара */
class NightmareOrbEntity : ThrowableProjectile {
    var orbDamage: Float = 8.5f
    private var lifeTicks = 0

    companion object {
        private val DATA_HOVER_TICKS: EntityDataAccessor<Int> =
            SynchedEntityData.defineId(NightmareOrbEntity::class.java, EntityDataSerializers.INT)
    }

    constructor(type: EntityType<out NightmareOrbEntity>, level: Level) : super(type, level) {
        this.isNoGravity = true
    }

    constructor(level: Level, shooter: LivingEntity, damage: Float = 8.5f, hoverTicks: Int = 15) : super(
        ModEntities.NIGHTMARE_ORB.get(),
        shooter,
        level
    ) {
        this.orbDamage = damage
        this.isNoGravity = true
        this.entityData.set(DATA_HOVER_TICKS, hoverTicks)
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        builder.define(DATA_HOVER_TICKS, 0)
    }

    override fun getDefaultGravity(): Double = 0.0

    override fun tick() {
        val hoverLeft = entityData.get(DATA_HOVER_TICKS)
        if (hoverLeft != 0) {
            val bob = sin((tickCount + id * 3) * 0.25) * 0.015
            deltaMovement = Vec3(0.0, bob, 0.0)
            setPos(x, y + bob, z)

            if (!level().isClientSide) {
                val nextHover = hoverLeft - 1
                entityData.set(DATA_HOVER_TICKS, nextHover)
                if (nextHover == 0) {
                    launchAtTarget()
                }
            } else if (random.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.WITCH, x, y, z, 0.0, 0.02, 0.0)
            }
            return
        }

        super.tick()
        lifeTicks++

        val vel = deltaMovement
        val speed = vel.length()
        if (speed > 0.15) {
            val forward = vel.normalize()
            val best = findBestTarget(forward, 15.0, 0.25)
            if (best != null) {
                val targetDir = best.getEyePosition(1.0f).subtract(position()).normalize()
                val newDir = forward.lerp(targetDir, 0.24).normalize()
                deltaMovement = Vec3(newDir.x * speed, newDir.y * speed, newDir.z * speed)
            }
        }

        if (level().isClientSide) {
            level().addParticle(ParticleTypes.WITCH, x, y, z, 0.0, 0.0, 0.0)
            level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 0.0, 0.0, 0.0)
        } else if (lifeTicks >= 65) {
            discard()
        }
    }

    private fun launchAtTarget() {
        val shooter = owner as? LivingEntity
        val lookDir = shooter?.lookAngle ?: Vec3(0.0, 0.0, 1.0)
        val target = findBestTarget(lookDir, 22.0, -0.2)
        val launchDir = if (target != null) {
            target.getEyePosition(1.0f).subtract(position()).normalize()
        } else if (shooter != null) {
            val aimPoint = shooter.eyePosition.add(lookDir.scale(24.0))
            aimPoint.subtract(position()).normalize()
        } else {
            lookDir.normalize()
        }
        deltaMovement = launchDir.scale(1.55)
        level().playSound(
            null, x, y, z,
            SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS,
            0.85f, 1.45f
        )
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

    private fun findBestTarget(referenceDir: Vec3, radius: Double, minDot: Double): LivingEntity? {
        val shooterIsEnemy = owner is Enemy
        val candidates = level().getEntitiesOfClass(LivingEntity::class.java, boundingBox.inflate(radius)) { e ->
            if (e == owner || !e.isAlive || e.isSpectator || !canSeeTarget(e)) false
            else if (shooterIsEnemy) (e is net.minecraft.world.entity.player.Player && !e.isCreative)
            else (e is Enemy)
        }
        var best: LivingEntity? = null
        var bestScore = -999.0
        for (c in candidates) {
            val to = c.getEyePosition(1.0f).subtract(position())
            val dist = to.length()
            if (dist < 0.25) continue
            val dot = referenceDir.dot(to.normalize())
            if (dot > minDot) {
                val score = dot * 2.2 - (dist / (radius + 2.0))
                if (score > bestScore) {
                    bestScore = score
                    best = c
                }
            }
        }
        return best
    }

    override fun onHitEntity(result: EntityHitResult) {
        if (entityData.get(DATA_HOVER_TICKS) != 0) return
        super.onHitEntity(result)
        val target = result.entity
        if (target == owner) return
        if (target.hurt(damageSources().indirectMagic(this, owner), orbDamage)) {
            if (target is LivingEntity) {
                target.addEffect(MobEffectInstance(MobEffects.DARKNESS, 60, 0))
            }
            if (!level().isClientSide) {
                (level() as ServerLevel).sendParticles(
                    ParticleTypes.WITCH,
                    target.x, target.getY(0.5), target.z,
                    14, 0.35, 0.35, 0.35, 0.08
                )
            }
        }
    }

    override fun onHit(result: HitResult) {
        if (entityData.get(DATA_HOVER_TICKS) != 0) return
        super.onHit(result)
        if (!level().isClientSide) {
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 0.7f)
            discard()
        }
    }
}
