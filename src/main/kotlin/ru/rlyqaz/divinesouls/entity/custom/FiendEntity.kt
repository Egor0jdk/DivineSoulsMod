package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.util.Mth
import net.minecraft.util.RandomSource
import net.minecraft.world.Difficulty
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.MobSpawnType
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
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.block.ModBlocks
import java.util.EnumSet

/** FiendEntity — Логика и ИИ сущности — Изверг (хищник Выветренных пустошей Инсомнии) */
class FiendEntity(
    entityType: EntityType<out Monster>,
    level: Level
) : Monster(entityType, level) {

    init {
        this.xpReward = 14
    }

    companion object {
        fun createAttributes(): AttributeSupplier.Builder {
            return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 48.0)
                .add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.ATTACK_DAMAGE, 18.3)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.FOLLOW_RANGE, 28.0)
                .add(Attributes.STEP_HEIGHT, 1.2)
        }

        fun checkFiendSpawnRules(
            type: EntityType<FiendEntity>,
            level: ServerLevelAccessor,
            spawnType: MobSpawnType,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            if (level.difficulty == Difficulty.PEACEFUL) return false
            if (pos.y < 60 || !level.getBlockState(pos).isAir) return false
            val below = level.getBlockState(pos.below())
            if (!below.`is`(ModBlocks.MIDNIGHT_GRASS_BLOCK.get()) &&
                !below.`is`(ModBlocks.MIDNIGHT_SLATE.get()) &&
                !below.`is`(ModBlocks.MIDNIGHT_STONE.get())
            ) {
                return false
            }
            if (random.nextInt(2) != 0) return false
            val nearby = level.getEntitiesOfClass(
                FiendEntity::class.java,
                AABB(pos).inflate(42.0)
            )
            return nearby.isEmpty()
        }
    }

    override fun registerGoals() {
        this.goalSelector.addGoal(0, FloatGoal(this))
        this.goalSelector.addGoal(1, ShadowLungeGoal(this))
        this.goalSelector.addGoal(2, MeleeAttackGoal(this, 1.22, true))
        this.goalSelector.addGoal(3, WaterAvoidingRandomStrollGoal(this, 0.85))
        this.goalSelector.addGoal(4, LookAtPlayerGoal(this, Player::class.java, 12.0f))
        this.goalSelector.addGoal(5, RandomLookAroundGoal(this))

        this.targetSelector.addGoal(1, HurtByTargetGoal(this))
        this.targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    var lungeTicks = 0

    override fun doHurtTarget(entity: Entity): Boolean {
        val hit = super.doHurtTarget(entity)
        lungeTicks = 0
        if (hit && entity is LivingEntity && !level().isClientSide) {
            entity.addEffect(MobEffectInstance(MobEffects.DARKNESS, 60, 0))
            (level() as ServerLevel).sendParticles(
                ParticleTypes.DAMAGE_INDICATOR,
                entity.x,
                entity.getY(0.6),
                entity.z,
                8,
                0.25,
                0.25,
                0.25,
                0.08
            )
        }
        return hit
    }

    override fun aiStep() {
        super.aiStep()
        if (lungeTicks > 0) lungeTicks--
        if (level().isClientSide && random.nextInt(4) == 0) {
            level().addParticle(
                ParticleTypes.SMOKE,
                x + (random.nextDouble() - 0.5) * 0.6,
                y + 0.4 + random.nextDouble() * 1.2,
                z + (random.nextDouble() - 0.5) * 0.6,
                0.0,
                0.02,
                0.0
            )
        }
    }

    override fun getAmbientSound(): SoundEvent = SoundEvents.RAVAGER_AMBIENT
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = SoundEvents.RAVAGER_HURT
    override fun getDeathSound(): SoundEvent = SoundEvents.RAVAGER_DEATH
    override fun getVoicePitch(): Float = 0.72f

    private class ShadowLungeGoal(private val fiend: FiendEntity) : Goal() {
        private var cooldown = 25
        private var hitDuringLunge = false

        init {
            flags = EnumSet.of(Flag.JUMP, Flag.LOOK)
        }

        override fun canUse(): Boolean {
            if (fiend.lungeTicks > 0) return true
            val t = fiend.target ?: return false
            if (!t.isAlive || !fiend.onGround()) return false
            if (cooldown != 0) {
                cooldown--
                return false
            }
            val distSq = fiend.distanceToSqr(t)
            return distSq >= 12.25 && distSq <= 196.0 && fiend.sensing.hasLineOfSight(t)
        }

        override fun start() {
            if (fiend.lungeTicks > 0) return
            val target: LivingEntity = fiend.target ?: return
            val dx = target.x + target.deltaMovement.x * 3.0 - fiend.x
            val dz = target.z + target.deltaMovement.z * 3.0 - fiend.z
            val horiz = Vec3(dx, 0.0, dz)
            if (horiz.lengthSqr() > 0.01) {
                val dir = horiz.normalize()
                val speed = (kotlin.math.sqrt(horiz.lengthSqr()) * 0.14).coerceIn(0.85, 1.25)
                fiend.lungeTicks = 16
                hitDuringLunge = false
                fiend.deltaMovement = Vec3(dir.x * speed, 0.40, dir.z * speed)
                val yaw = (Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI)).toFloat() - 90.0f
                fiend.yRot = yaw
                fiend.yBodyRot = yaw
                fiend.yHeadRot = yaw
                fiend.hurtMarked = true
                fiend.playSound(SoundEvents.PHANTOM_BITE, 1.15f, 0.65f)
                if (!fiend.level().isClientSide) {
                    (fiend.level() as ServerLevel).sendParticles(
                        ParticleTypes.LARGE_SMOKE,
                        fiend.x,
                        fiend.getY(0.5),
                        fiend.z,
                        14,
                        0.35,
                        0.4,
                        0.35,
                        0.05
                    )
                }
            }
            cooldown = 42
        }

        override fun canContinueToUse(): Boolean = fiend.lungeTicks > 0 && fiend.target?.isAlive == true

        override fun tick() {
            val target = fiend.target ?: return
            if (!hitDuringLunge && fiend.boundingBox.inflate(0.45).intersects(target.boundingBox)) {
                hitDuringLunge = true
                fiend.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true)
                fiend.doHurtTarget(target)
                fiend.deltaMovement = fiend.deltaMovement.scale(0.25)
                fiend.hurtMarked = true
            }
        }
    }
}
