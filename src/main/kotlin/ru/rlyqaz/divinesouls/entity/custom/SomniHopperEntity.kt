package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.util.Mth
import net.minecraft.util.RandomSource
import net.minecraft.util.TimeUtil
import net.minecraft.util.valueproviders.UniformInt
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.NeutralMob
import net.minecraft.world.entity.PathfinderMob
import net.minecraft.world.entity.ai.attributes.AttributeSupplier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.ai.goal.FloatGoal
import net.minecraft.world.entity.ai.goal.Goal
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal
import net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.block.ModBlocks
import java.util.EnumSet
import java.util.UUID

/** SomniHopperEntity — Сомни-прыгун (планирующий тушканчик Инсомнии) */
class SomniHopperEntity(
    entityType: EntityType<out PathfinderMob>,
    level: Level
) : PathfinderMob(entityType, level), NeutralMob {

    private var remainingPersistentAngerTime: Int = 0
    private var persistentAngerTarget: UUID? = null
    private var hopTimer: Int = 0

    init {
        this.xpReward = 8
    }

    companion object {
        private val DATA_GLIDING: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(SomniHopperEntity::class.java, EntityDataSerializers.BOOLEAN)
        private val PERSISTENT_ANGER_TIME: UniformInt = TimeUtil.rangeOfSeconds(20, 39)

        fun createAttributes(): AttributeSupplier.Builder {
            return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 34.0)
                .add(Attributes.MOVEMENT_SPEED, 0.38)
                .add(Attributes.ATTACK_DAMAGE, 12.5)
                .add(Attributes.STEP_HEIGHT, 1.2)
                .add(Attributes.FOLLOW_RANGE, 26.0)
        }

        fun checkSomniHopperSpawnRules(
            type: EntityType<SomniHopperEntity>,
            level: ServerLevelAccessor,
            spawnType: MobSpawnType,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            if (pos.y < 60 || !level.getBlockState(pos).isAir) return false
            if (!level.getBlockState(pos.below()).`is`(ModBlocks.MIDNIGHT_GRASS_BLOCK.get())) return false
            val nearby = level.getEntitiesOfClass(
                SomniHopperEntity::class.java,
                AABB(pos).inflate(48.0)
            )
            return nearby.size < 6
        }
    }

    var isGliding: Boolean
        get() = entityData.get(DATA_GLIDING)
        set(value) = entityData.set(DATA_GLIDING, value)

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(DATA_GLIDING, false)
    }

    override fun registerGoals() {
        this.goalSelector.addGoal(0, FloatGoal(this))
        this.goalSelector.addGoal(1, PredictivePounceGoal(this))
        this.goalSelector.addGoal(2, MeleeAttackGoal(this, 1.48, true))
        this.goalSelector.addGoal(3, WaterAvoidingRandomStrollGoal(this, 1.0))
        this.goalSelector.addGoal(4, LookAtPlayerGoal(this, Player::class.java, 10.0f))
        this.goalSelector.addGoal(5, RandomLookAroundGoal(this))

        this.targetSelector.addGoal(1, HurtByTargetGoal(this).setAlertOthers())
        this.targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, 10, true, false, this::isAngryAt))
        this.targetSelector.addGoal(3, ResetUniversalAngerTargetGoal(this, true))
    }

    override fun doHurtTarget(entity: Entity): Boolean {
        val hit = super.doHurtTarget(entity)
        if (hit && !level().isClientSide) {
            // После удара тушканчик делает ловкий боковой отскок, чтобы не стоять на месте!
            val away = position().subtract(entity.position())
            val horiz = Vec3(away.x, 0.0, away.z)
            val norm = if (horiz.lengthSqr() > 0.01) horiz.normalize() else lookAngle.scale(-1.0)
            val sideSign = if (random.nextBoolean()) 1.0 else -1.0
            val side = Vec3(-norm.z * sideSign, 0.0, norm.x * sideSign)
            deltaMovement = Vec3(
                (norm.x * 0.42 + side.x * 0.48),
                0.34,
                (norm.z * 0.42 + side.z * 0.48)
            )
            hurtMarked = true
        }
        return hit
    }

    override fun aiStep() {
        super.aiStep()
        val motion = deltaMovement
        if (!onGround() && !isInWater && motion.y < -0.14) {
            deltaMovement = motion.multiply(1.03, 0.62, 1.03)
            fallDistance = 0.0f
            if (!level().isClientSide) isGliding = true
        } else if (!level().isClientSide && isGliding) {
            isGliding = false
        }

        if (!level().isClientSide) {
            updatePersistentAnger(level() as ServerLevel, true)
            if (onGround() && deltaMovement.horizontalDistanceSqr() > 0.004) {
                if (hopTimer != 0) {
                    hopTimer--
                } else {
                    hopTimer = if (isAngry) 4 else 11
                    jumpControl.jump()
                }
            }
        } else if (random.nextInt(5) == 0) {
            level().addParticle(
                ParticleTypes.PORTAL,
                x + (random.nextDouble() - 0.5) * 0.4,
                y + 0.25,
                z + (random.nextDouble() - 0.5) * 0.4,
                0.0, 0.02, 0.0
            )
        }
    }

    override fun hurt(source: DamageSource, amount: Float): Boolean {
        val damaged = super.hurt(source, amount)
        if (damaged && !level().isClientSide && isAlive) {
            val attacker = source.entity as? LivingEntity
            if (attacker != null && attacker !is SomniHopperEntity) {
                val isCreativeOrSpec = (attacker is Player) && (attacker.isCreative || attacker.isSpectator)
                if (!isCreativeOrSpec) {
                    val allies = level().getEntitiesOfClass(
                        SomniHopperEntity::class.java,
                        boundingBox.inflate(22.0)
                    ) { ally ->
                        ally != this && ally.isAlive &&
                            (ally.hasLineOfSight(this) || ally.hasLineOfSight(attacker))
                    }
                    for (ally in allies) {
                        ally.persistentAngerTarget = attacker.uuid
                        ally.startPersistentAngerTimer()
                        ally.target = attacker
                    }
                }
            }
        }
        return damaged
    }

    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false

    override fun addAdditionalSaveData(compound: CompoundTag) {
        super.addAdditionalSaveData(compound)
        addPersistentAngerSaveData(compound)
    }

    override fun readAdditionalSaveData(compound: CompoundTag) {
        super.readAdditionalSaveData(compound)
        readPersistentAngerSaveData(level(), compound)
    }

    override fun getRemainingPersistentAngerTime(): Int = remainingPersistentAngerTime
    override fun setRemainingPersistentAngerTime(time: Int) {
        remainingPersistentAngerTime = time
    }

    override fun getPersistentAngerTarget(): UUID? = persistentAngerTarget
    override fun setPersistentAngerTarget(target: UUID?) {
        persistentAngerTarget = target
    }

    override fun startPersistentAngerTimer() {
        setRemainingPersistentAngerTime(PERSISTENT_ANGER_TIME.sample(random))
    }

    override fun getWalkTargetValue(pos: BlockPos, level: LevelReader): Float {
        return if (level.getBlockState(pos.below()).`is`(ModBlocks.MIDNIGHT_GRASS_BLOCK.get())) 10.0f else 1.0f
    }

    override fun getAmbientSound(): SoundEvent = SoundEvents.RABBIT_AMBIENT
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = SoundEvents.RABBIT_HURT
    override fun getDeathSound(): SoundEvent = SoundEvents.RABBIT_DEATH
    override fun getVoicePitch(): Float = 1.15f

    private class PredictivePounceGoal(private val hopper: SomniHopperEntity) : Goal() {
        private var pounceCooldown = 15

        init {
            flags = EnumSet.of(Flag.JUMP, Flag.LOOK)
        }

        override fun canUse(): Boolean {
            val t = hopper.target ?: return false
            if (!t.isAlive || !hopper.onGround()) return false
            if (pounceCooldown != 0) {
                pounceCooldown--
                return false
            }
            val distSq = hopper.distanceToSqr(t)
            return distSq >= 5.0 && distSq <= 110.0 && hopper.sensing.hasLineOfSight(t)
        }

        override fun start() {
            val target: LivingEntity = hopper.target ?: return
            // Прыжок с упреждением по движению игрока — бегом по кругу уже не увернёшься!
            val leadX = target.x + target.deltaMovement.x * 5.5 - hopper.x
            val leadZ = target.z + target.deltaMovement.z * 5.5 - hopper.z
            val horiz = Vec3(leadX, 0.0, leadZ)
            if (horiz.lengthSqr() > 0.01) {
                val dir = horiz.normalize()
                val speed = 0.72
                val jumpY = if (target.y > hopper.y + 0.6) 0.56 else 0.44
                hopper.deltaMovement = Vec3(dir.x * speed, jumpY, dir.z * speed)
                val yaw = (Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI)).toFloat() - 90.0f
                hopper.yRot = yaw
                hopper.yBodyRot = yaw
                hopper.yHeadRot = yaw
                hopper.hurtMarked = true
                hopper.playSound(SoundEvents.RABBIT_JUMP, 1.0f, 1.1f)
            }
            pounceCooldown = 26
        }

        override fun canContinueToUse(): Boolean = false
    }
}