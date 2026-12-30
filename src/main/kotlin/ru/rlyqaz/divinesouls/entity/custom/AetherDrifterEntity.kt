package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.particles.ParticleTypes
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

/** AetherDrifterEntity — Логика и ИИ сущности — Эфирный скиталец (крылатый мечник Финальной Аллеи) */
class AetherDrifterEntity(type: EntityType<out Monster>, level: Level) : Monster(type, level) {
    private var dashCooldown = 0

    companion object {
        fun createAttributes(): AttributeSupplier.Builder = createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 52.0)
            .add(Attributes.MOVEMENT_SPEED, 0.36)
            .add(Attributes.ATTACK_DAMAGE, 11.0)
            .add(Attributes.ARMOR, 6.0)
            .add(Attributes.FOLLOW_RANGE, 36.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
    }

    override fun registerGoals() {
        goalSelector.addGoal(0, FloatGoal(this))
        goalSelector.addGoal(1, MeleeAttackGoal(this, 1.25, true))
        goalSelector.addGoal(2, WaterAvoidingRandomStrollGoal(this, 0.85))
        goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 16.0f))
        goalSelector.addGoal(4, RandomLookAroundGoal(this))
        targetSelector.addGoal(1, HurtByTargetGoal(this))
        targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    override fun aiStep() {
        super.aiStep()
        if (level().isClientSide) {
            if (random.nextInt(3) == 0) level().addParticle(ParticleTypes.END_ROD, getRandomX(0.6), randomY, getRandomZ(0.6), 0.0, 0.02, 0.0)
            return
        }
        fallDistance = 0.0f
        if (dashCooldown > 0) dashCooldown--
        val prey = target
        if (prey != null && prey.isAlive && dashCooldown == 0 && hasLineOfSight(prey)) {
            val distSq = distanceToSqr(prey)
            if (distSq > 16.0 && distSq < 144.0) {
                dashCooldown = 55
                navigation.stop()
                val dir = prey.position().subtract(position())
                val yaw = (kotlin.math.atan2(dir.z, dir.x) * (180.0 / Math.PI)).toFloat() - 90.0f
                yRot = yaw
                yBodyRot = yaw
                yHeadRot = yaw
                yRotO = yaw
                lookControl.setLookAt(prey, 360.0f, 360.0f)
                deltaMovement = dir.normalize().scale(1.15).add(0.0, 0.25, 0.0)
                playSound(SoundEvents.ENDERMAN_TELEPORT, 0.75f, 1.55f)
                (level() as ServerLevel).sendParticles(ParticleTypes.END_ROD, x, getY(0.5), z, 14, 0.35, 0.5, 0.35, 0.06)
            }
        }
    }

    override fun doHurtTarget(target: Entity): Boolean {
        val blocked = target is LivingEntity && target.isDamageSourceBlocked(damageSources().mobAttack(this))
        val hit = super.doHurtTarget(target)
        if (hit && !blocked && target is LivingEntity && !level().isClientSide) {
            target.hurt(damageSources().indirectMagic(this, this), 3.5f)
            (level() as ServerLevel).sendParticles(ParticleTypes.END_ROD, target.x, target.getY(0.5), target.z, 10, 0.3, 0.3, 0.3, 0.05)
        }
        return hit
    }

    override fun getAmbientSound(): SoundEvent = SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM
    override fun getHurtSound(source: DamageSource): SoundEvent = SoundEvents.VEX_HURT
    override fun getDeathSound(): SoundEvent = SoundEvents.ALLAY_DEATH
    override fun getVoicePitch(): Float = 0.68f
}
