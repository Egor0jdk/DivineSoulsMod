package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.projectile.ThrowableProjectile
import net.minecraft.world.level.Level
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.entity.ModEntities

class OneiriteBoltEntity : ThrowableProjectile {
    var boltDamage: Float = 13.5f
    var explosive: Boolean = false
    private var lifeTicks = 0
    val trailHistory = ArrayDeque<Vec3>()

    companion object {
        private val EXPLOSIVE: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(OneiriteBoltEntity::class.java, EntityDataSerializers.BOOLEAN)
    }

    constructor(type: EntityType<out OneiriteBoltEntity>, level: Level) : super(type, level) {
        this.isNoGravity = true
    }

    constructor(level: Level, shooter: LivingEntity, damage: Float, explosive: Boolean) : super(
        ModEntities.ONEIRITE_BOLT.get(), shooter, level
    ) {
        this.boltDamage = damage
        this.explosive = explosive
        this.isNoGravity = true
        this.entityData.set(EXPLOSIVE, explosive)
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        builder.define(EXPLOSIVE, false)
    }

    fun isExplosiveBolt(): Boolean = entityData.get(EXPLOSIVE)
    override fun getDefaultGravity(): Double = 0.0

    override fun tick() {
        if (level().isClientSide) {
            trailHistory.addFirst(position())
            while (trailHistory.size > 11) trailHistory.removeLast()
        }
        super.tick()
        lifeTicks++
        val vel = deltaMovement
        val speed = vel.length()
        if (!level().isClientSide && speed.compareTo(0.1) == 1) {
            val shooterIsEnemy = owner is Enemy
            val forward = vel.normalize()
            val prey = findTarget(forward, if (shooterIsEnemy) 16.0 else 18.0, if (shooterIsEnemy) 0.45 else -0.1)
            if (prey != null) {
                val desired = prey.getEyePosition(1.0f).subtract(position()).normalize()
                val turnRate = if (shooterIsEnemy) 0.135 else 0.28
                val steered = forward.lerp(desired, turnRate).normalize()
                deltaMovement = steered.scale(speed)
            }
        }
        val maxLife = if (owner is Enemy) 48 else 24
        if (!level().isClientSide && lifeTicks.compareTo(maxLife) != -1) {
            discard()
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

    private fun findTarget(forward: Vec3, radius: Double, minDot: Double): LivingEntity? {
        val shooterIsEnemy = owner is Enemy
        val candidates = level().getEntitiesOfClass(LivingEntity::class.java, boundingBox.inflate(radius)) {
            if (it == owner || !it.isAlive || it.isSpectator || !canSeeTarget(it)) false
            else if (shooterIsEnemy) (it is net.minecraft.world.entity.player.Player && !it.isCreative)
            else (it is Enemy)
        }
        var best: LivingEntity? = null
        var bestScore = -999.0
        for (c in candidates) {
            val to = c.getEyePosition(1.0f).subtract(position())
            val dist = to.length()
            if (dist.compareTo(0.2) == -1) continue
            val dot = forward.dot(to.normalize())
            if (dot.compareTo(minDot) == 1) {
                val score = dot * 2.4 - (dist / (radius + 2.0))
                if (score.compareTo(bestScore) == 1) { bestScore = score; best = c }
            }
        }
        return best
    }

    override fun onHitEntity(result: EntityHitResult) {
        super.onHitEntity(result)
        val hit = result.entity
        if (hit == owner || (owner is Enemy && hit is Enemy)) return
        if (!level().isClientSide) {
            triggerImpact(level() as ServerLevel, hit.getEyePosition(0.5f), hit as? LivingEntity)
        }
    }

    override fun onHit(result: HitResult) {
        super.onHit(result)
        if (!level().isClientSide) {
            if (result.type == HitResult.Type.BLOCK) {
                triggerImpact(level() as ServerLevel, result.location, null)
            }
            discard()
        }
    }

    private fun triggerImpact(serverLevel: ServerLevel, hitPos: Vec3, directTarget: LivingEntity?) {
        if (directTarget != null && directTarget.isAlive) {
            directTarget.invulnerableTime = 0
            directTarget.hurt(damageSources().indirectMagic(this, owner), boltDamage)
        }
        if (isExplosiveBolt() && owner !is Enemy) {
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, hitPos.x, hitPos.y, hitPos.z, 2, 0.25, 0.25, 0.25, 0.0)
            serverLevel.sendParticles(ParticleTypes.DRAGON_BREATH, hitPos.x, hitPos.y, hitPos.z, 24, 0.5, 0.5, 0.5, 0.1)
            serverLevel.sendParticles(ParticleTypes.END_ROD, hitPos.x, hitPos.y, hitPos.z, 16, 0.45, 0.45, 0.45, 0.08)
            serverLevel.playSound(null, hitPos.x, hitPos.y, hitPos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.55f, 1.3f)
            val nearby = serverLevel.getEntitiesOfClass(LivingEntity::class.java, AABB.ofSize(hitPos, 5.6, 5.6, 5.6)) {
                it != owner && it.isAlive && it.position().distanceToSqr(hitPos).compareTo(2.8 * 2.8) != 1
            }
            for (victim in nearby) {
                victim.invulnerableTime = 0
                victim.hurt(damageSources().indirectMagic(this, owner), if (victim == directTarget) 5.5f else 8.5f)
                val push = victim.position().subtract(hitPos).let { if (it.lengthSqr().compareTo(0.001) == 1) it.normalize().scale(0.5) else Vec3(0.0, 0.2, 0.0) }
                victim.push(push.x, 0.25, push.z)
            }
        } else {
            serverLevel.sendParticles(ParticleTypes.END_ROD, hitPos.x, hitPos.y, hitPos.z, 8, 0.2, 0.2, 0.2, 0.05)
            serverLevel.playSound(null, hitPos.x, hitPos.y, hitPos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85f, 1.45f)
        }
    }

    override fun addAdditionalSaveData(tag: CompoundTag) {
        super.addAdditionalSaveData(tag)
        tag.putFloat("BoltDamage", boltDamage)
        tag.putBoolean("Explosive", isExplosiveBolt())
    }

    override fun readAdditionalSaveData(tag: CompoundTag) {
        super.readAdditionalSaveData(tag)
        boltDamage = tag.getFloat("BoltDamage")
        entityData.set(EXPLOSIVE, tag.getBoolean("Explosive"))
    }
}
