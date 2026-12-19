package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.particles.BlockParticleOption
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.util.RandomSource
import net.minecraft.world.Difficulty
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.ai.attributes.AttributeSupplier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.ai.goal.FloatGoal
import net.minecraft.world.entity.ai.goal.Goal
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.level.biome.Biomes
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import java.util.EnumSet

/** DeepslateArmadilloEntity — Логика и ИИ сущности — Глубинносланцевый броненосец (таранный моб Хардмода) */
class DeepslateArmadilloEntity(
    entityType: EntityType<DeepslateArmadilloEntity>,
    level: Level
) : Monster(entityType, level) {

    private var curlTicks = 0
    private var comboHitCount = 0
    private var comboWindowTicks = 0

    init {
        this.xpReward = 16
    }

    companion object {
        private val DATA_CURLED: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(DeepslateArmadilloEntity::class.java, EntityDataSerializers.BOOLEAN)
        private val DATA_CHARGING: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(DeepslateArmadilloEntity::class.java, EntityDataSerializers.BOOLEAN)

        fun createAttributes(): AttributeSupplier.Builder {
            return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 54.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.75)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 26.0)
        }

        fun checkDeepslateArmadilloSpawnRules(
            type: EntityType<DeepslateArmadilloEntity>,
            level: ServerLevelAccessor,
            spawnType: MobSpawnType,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            if (level.difficulty == Difficulty.PEACEFUL) return false
            val serverLevel = level.level
            if (serverLevel.dimension() != Level.OVERWORLD) return false

            // Строго в Хардмоде (после победы над Эндер-драконом)
            val endLevel = serverLevel.server.getLevel(Level.END)
            if (endLevel?.dragonFight?.hasPreviouslyKilledDragon() != true) return false

            // Нижние пещеры глубинного сланца (Y < 0), кроме Тёмных глубин
            if (pos.y >= 0 || level.canSeeSky(pos)) return false
            if (level.getBiome(pos).`is`(Biomes.DEEP_DARK)) return false

            if (!Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random)) return false

            val nearby = level.getEntitiesOfClass(
                DeepslateArmadilloEntity::class.java,
                AABB(pos).inflate(40.0)
            )
            return nearby.size < 3
        }
    }

    var isCurled: Boolean
        get() = entityData.get(DATA_CURLED)
        set(value) = entityData.set(DATA_CURLED, value)

    var isCharging: Boolean
        get() = entityData.get(DATA_CHARGING)
        set(value) = entityData.set(DATA_CHARGING, value)

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(DATA_CURLED, false)
        builder.define(DATA_CHARGING, false)
    }

    override fun registerGoals() {
        this.goalSelector.addGoal(0, FloatGoal(this))
        this.goalSelector.addGoal(1, ArmadilloChargeGoal(this))
        this.goalSelector.addGoal(2, object : WaterAvoidingRandomStrollGoal(this, 0.85) {
            override fun canUse(): Boolean = !isCurled && super.canUse()
            override fun canContinueToUse(): Boolean = !isCurled && super.canContinueToUse()
        })
        this.goalSelector.addGoal(3, object : LookAtPlayerGoal(this, Player::class.java, 12.0f) {
            override fun canUse(): Boolean = !isCurled && super.canUse()
        })
        this.goalSelector.addGoal(4, object : RandomLookAroundGoal(this) {
            override fun canUse(): Boolean = !isCurled && super.canUse()
        })

        this.targetSelector.addGoal(1, HurtByTargetGoal(this))
        this.targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    override fun customServerAiStep() {
        super.customServerAiStep()
        if (comboWindowTicks != 0) {
            comboWindowTicks--
            if (comboWindowTicks == 0) {
                comboHitCount = 0
            }
        }
        if (curlTicks != 0) {
            curlTicks--
            navigation.stop()
            deltaMovement = deltaMovement.multiply(0.0, 1.0, 0.0)
            if (curlTicks == 0) {
                isCurled = false
                playSound(SoundEvents.ARMADILLO_UNROLL_FINISH, 1.1f, 0.75f)
            }
        }
    }

    override fun hurt(source: DamageSource, amount: Float): Boolean {
        if (isCurled) {
            // В свёрнутом состоянии гасит 75% урона и звенит как сланцевый щит
            if (!level().isClientSide) {
                playSound(SoundEvents.SHIELD_BLOCK, 1.1f, 0.85f)
                (level() as ServerLevel).sendParticles(
                    BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLED_DEEPSLATE.defaultBlockState()),
                    x, y + 0.5, z, 8, 0.3, 0.25, 0.3, 0.05
                )
            }
            return super.hurt(source, amount * 0.25f)
        }

        val hurtSuccess = super.hurt(source, amount)
        if (hurtSuccess && !level().isClientSide && isAlive && source.entity is LivingEntity) {
            comboHitCount++
            comboWindowTicks = 50 // Окно комбо 2.5 секунды
            if (comboHitCount >= 3) {
                comboHitCount = 0
                comboWindowTicks = 0
                isCharging = false
                isCurled = true
                curlTicks = 60 // Сворачивается на 3 секунды!
                navigation.stop()
                playSound(SoundEvents.ARMADILLO_ROLL, 1.2f, 0.7f)
            }
        }
        return hurtSuccess
    }

    override fun getAmbientSound(): SoundEvent = SoundEvents.ARMADILLO_AMBIENT
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = SoundEvents.ARMADILLO_HURT
    override fun getDeathSound(): SoundEvent = SoundEvents.ARMADILLO_DEATH
    override fun getVoicePitch(): Float = 0.68f

    private class ArmadilloChargeGoal(private val mob: DeepslateArmadilloEntity) : Goal() {
        private var chargeCooldown = 25
        private var chargeTicks = 0
        private var chargeDir = Vec3.ZERO
        private var hitInCharge = false
        private var biteCooldown = 0

        init {
            flags = EnumSet.of(Flag.MOVE, Flag.LOOK)
        }

        override fun canUse(): Boolean = !mob.isCurled && mob.target?.isAlive == true
        override fun canContinueToUse(): Boolean = !mob.isCurled && mob.target?.isAlive == true

        override fun stop() {
            mob.isCharging = false
            chargeTicks = 0
        }

        override fun tick() {
            if (mob.isCurled) return
            val target = mob.target ?: return
            val serverLevel = mob.level() as? ServerLevel ?: return

            if (chargeCooldown != 0) chargeCooldown--
            if (biteCooldown != 0) biteCooldown--

            // Активный разгон-таран
            if (chargeTicks != 0) {
                chargeTicks--
                val speed = 0.86
                mob.deltaMovement = Vec3(chargeDir.x * speed, mob.deltaMovement.y, chargeDir.z * speed)
                val yaw = (Mth.atan2(chargeDir.z, chargeDir.x) * (180.0 / Math.PI)).toFloat() - 90.0f
                mob.yRot = yaw
                mob.yBodyRot = yaw
                mob.yHeadRot = yaw

                serverLevel.sendParticles(
                    BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()),
                    mob.x, mob.y + 0.15, mob.z, 3, 0.25, 0.05, 0.25, 0.02
                )

                if (!hitInCharge && mob.boundingBox.inflate(0.45).intersects(target.boundingBox)) {
                    hitInCharge = true
                    mob.doHurtTarget(target)
                    target.push(chargeDir.x * 1.15, 0.38, chargeDir.z * 1.15)
                    target.hurtMarked = true
                    serverLevel.playSound(null, target.x, target.y, target.z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1.1f, 0.75f)
                }

                val hitWall = mob.horizontalCollision && mob.deltaMovement.horizontalDistanceSqr() < 0.03
                if (chargeTicks == 0 || hitInCharge || hitWall) {
                    chargeTicks = 0
                    mob.isCharging = false
                    chargeCooldown = 45
                    mob.deltaMovement = mob.deltaMovement.scale(0.25)
                }
                return
            }
            mob.lookControl.setLookAt(target, 35.0f, 35.0f)
            val distSq = mob.distanceToSqr(target)
// Если вплотную — кусает/бьёт головой
            if (distSq <= 5.5) {
                mob.navigation.stop()
                if (biteCooldown == 0) {
                    biteCooldown = 20
                    mob.doHurtTarget(target)
                }
                return
            }
// На средней дистанции (4..14 блоков) — стремительный разгон!
            if (chargeCooldown == 0 && distSq >= 14.0 && distSq <= 196.0 && mob.sensing.hasLineOfSight(target)) {
                val toTarget = Vec3(target.x - mob.x, 0.0, target.z - mob.z)
                if (toTarget.lengthSqr() > 0.01) {
                    chargeDir = toTarget.normalize()
                    chargeTicks = 18
                    hitInCharge = false
                    mob.isCharging = true
                    mob.navigation.stop()
                    mob.playSound(SoundEvents.RAVAGER_STEP, 1.1f, 1.25f)
                    return
                }
            }
            mob.navigation.moveTo(target, 1.18)
        }
    }
}
