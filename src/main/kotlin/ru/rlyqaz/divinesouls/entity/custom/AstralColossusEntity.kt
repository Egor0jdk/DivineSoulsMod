package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.AttributeSupplier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.ai.goal.FloatGoal
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3

/** AstralColossusEntity — Логика и ИИ сущности — Астральный колосс (тяжёлый страж Зала испытаний) */
class AstralColossusEntity(type: EntityType<out Monster>, level: Level) : Monster(type, level) {
    private var slamCooldown = 0

    companion object {
        private val DATA_SLAM_TICKS: EntityDataAccessor<Int> =
            SynchedEntityData.defineId(AstralColossusEntity::class.java, EntityDataSerializers.INT)

        fun createAttributes(): AttributeSupplier.Builder = createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 130.0)
            .add(Attributes.MOVEMENT_SPEED, 0.24)
            .add(Attributes.ATTACK_DAMAGE, 16.0)
            .add(Attributes.ARMOR, 14.0)
            .add(Attributes.FOLLOW_RANGE, 36.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
    }

    var slamAnimTicks: Int
        get() = entityData.get(DATA_SLAM_TICKS)
        set(value) = entityData.set(DATA_SLAM_TICKS, value)

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(DATA_SLAM_TICKS, 0)
    }

    override fun registerGoals() {
        goalSelector.addGoal(0, FloatGoal(this))
        goalSelector.addGoal(1, MeleeAttackGoal(this, 1.05, true))
        goalSelector.addGoal(2, WaterAvoidingRandomStrollGoal(this, 0.75))
        goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 16.0f))
        goalSelector.addGoal(4, RandomLookAroundGoal(this))
        targetSelector.addGoal(1, HurtByTargetGoal(this))
        targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    override fun aiStep() {
        super.aiStep()
        if (level().isClientSide) return
        if (slamCooldown != 0) slamCooldown--

        val anim = slamAnimTicks
        if (anim != 0) {
            slamAnimTicks = anim - 1
            if (anim == 8) {
                executeGroundSlam()
            }
            return
        }

        val prey = target
        if (prey != null && prey.isAlive && slamCooldown == 0 && distanceToSqr(prey) in 0.0..20.0) {
            slamCooldown = 75
            slamAnimTicks = 12
            navigation.stop()
        }
    }

    private fun executeGroundSlam() {
        val serverLevel = level() as? ServerLevel ?: return
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.95f, 0.72f)
        serverLevel.sendParticles(ParticleTypes.EXPLOSION, x, y + 0.5, z, 2, 0.6, 0.2, 0.6, 0.0)
        serverLevel.sendParticles(ParticleTypes.END_ROD, x, y + 0.4, z, 32, 2.2, 0.3, 2.2, 0.12)
        val nearby = serverLevel.getEntitiesOfClass(LivingEntity::class.java, boundingBox.inflate(4.2, 2.0, 4.2)) {
            it != this && it.isAlive && it is Player
        }
        for (victim in nearby) {
            victim.hurt(damageSources().mobAttack(this), 13.0f)
            val push = victim.position().subtract(position()).let {
                if (it.lengthSqr() != 0.0) it.normalize().scale(0.95) else Vec3(0.0, 0.4, 0.0)
            }
            victim.push(push.x, 0.55, push.z)
            victim.hurtMarked = true
        }
    }

    override fun doHurtTarget(target: Entity): Boolean {
        val hit = super.doHurtTarget(target)
        if (hit && target is LivingEntity) {
            target.push(0.0, 0.42, 0.0)
            playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 1.1f, 0.85f)
        }
        return hit
    }

    override fun getAmbientSound(): SoundEvent = SoundEvents.IRON_GOLEM_STEP
    override fun getHurtSound(source: DamageSource): SoundEvent = SoundEvents.IRON_GOLEM_HURT
    override fun getDeathSound(): SoundEvent = SoundEvents.IRON_GOLEM_DEATH
}
