package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.ThrowableProjectile
import net.minecraft.world.level.Level
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.entity.ModEntities

/** NightmareSpitEntity — Снаряд сгустка кошмара (выстрел Кошмарного плевуна) */
class NightmareSpitEntity : ThrowableProjectile {
    var spitDamage: Float = 8.5f
    private var lifeTicks = 0

    constructor(entityType: EntityType<out NightmareSpitEntity>, level: Level) : super(entityType, level) {
        this.isNoGravity = true
    }

    constructor(level: Level, shooter: LivingEntity, damage: Float = 8.5f) : super(
        ModEntities.NIGHTMARE_SPIT.get(),
        shooter,
        level
    ) {
        this.spitDamage = damage
        this.isNoGravity = true
    }

    override fun defineSynchedData(builder: net.minecraft.network.syncher.SynchedEntityData.Builder) {}
    override fun getDefaultGravity(): Double = 0.0

    override fun tick() {
        super.tick()
        lifeTicks++

        if (!level().isClientSide) {
            val vel = deltaMovement
            val speed = vel.length()
            if (speed > 0.1 && lifeTicks in 2..46) {
                val forward = vel.normalize()
                val target = findHomingPlayer(forward)
                if (target != null) {
                    val desired = target.getEyePosition(1.0f).subtract(position()).normalize()
                    val steered = forward.lerp(desired, 0.155).normalize()
                    deltaMovement = Vec3(steered.x * speed, steered.y * speed, steered.z * speed)
                }
            }
            if (lifeTicks >= 75) {
                discard()
            }
        } else {
            level().addParticle(ParticleTypes.WITCH, x, y, z, 0.0, 0.0, 0.0)
            level().addParticle(ParticleTypes.ASH, x, y, z, 0.0, 0.01, 0.0)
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

    private fun findHomingPlayer(forward: Vec3): Player? {
        val players = level().getEntitiesOfClass(Player::class.java, boundingBox.inflate(24.0)) { p ->
            p != owner && p.isAlive && !p.isCreative && !p.isSpectator && canSeeTarget(p)
        }
        var best: Player? = null
        var bestScore = -1.0
        for (p in players) {
            val to = p.getEyePosition(1.0f).subtract(position())
            val dist = to.length()
            if (dist < 0.4) continue
            val dot = forward.dot(to.normalize())
            if (dot > 0.05) {
                val score = dot * 2.0 - (dist / 26.0)
                if (score > bestScore) {
                    bestScore = score
                    best = p
                }
            }
        }
        return best
    }

    override fun onHitEntity(result: EntityHitResult) {
        super.onHitEntity(result)
        val target = result.entity
        val owner = this.owner
        if (target == owner || target is NightmareSpitterEntity) return
        if (target.hurt(damageSources().indirectMagic(this, owner), spitDamage)) {
            val push = deltaMovement
            if (push.lengthSqr() > 0.001) {
                val n = push.normalize()
                target.push(n.x * 0.75, 0.28, n.z * 0.75)
                target.hurtMarked = true
            }
            if (target is LivingEntity) {
                target.addEffect(MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0), owner)
            }
        }
    }

    override fun onHit(result: HitResult) {
        super.onHit(result)
        if (!level().isClientSide) {
            playSound(SoundEvents.SLIME_SQUISH, 0.85f, 0.7f)
            level().broadcastEntityEvent(this, 3)
            discard()
        }
    }

    override fun handleEntityEvent(id: Byte) {
        if (id.toInt() == 3) {
            repeat(10) {
                level().addParticle(
                    ParticleTypes.WITCH,
                    x, y, z,
                    (random.nextDouble() - 0.5) * 0.3,
                    (random.nextDouble() - 0.5) * 0.3,
                    (random.nextDouble() - 0.5) * 0.3
                )
            }
        }
    }
}
