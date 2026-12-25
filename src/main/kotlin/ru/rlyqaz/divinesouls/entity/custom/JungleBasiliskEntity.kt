package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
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
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.worldgen.MechaWitherProgress

/** JungleBasiliskEntity — Логика и ИИ сущности — Древний василиск (окаменяющий ящер джунглей) */
class JungleBasiliskEntity(
    entityType: EntityType<JungleBasiliskEntity>,
    level: Level
) : Monster(entityType, level) {

    private var petrifyGazeCooldown = 45

    init {
        this.xpReward = 22
    }

    companion object {
        fun createAttributes(): AttributeSupplier.Builder {
            return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 68.0)
                .add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.ATTACK_DAMAGE, 13.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 28.0)
        }

        fun checkJungleBasiliskSpawnRules(
            type: EntityType<JungleBasiliskEntity>,
            level: ServerLevelAccessor,
            spawnType: MobSpawnType,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            if (level.difficulty == Difficulty.PEACEFUL) return false
            val serverLevel = level.level
            if (serverLevel.dimension() != Level.OVERWORLD) return false

            // Спавнится строго после победы над Мех-Визером!
            if (!MechaWitherProgress.isMechaWitherDefeated(serverLevel)) return false

            // Только на поверхности джунглей (выше уровня моря, без требования прямого неба из-за крон деревьев!)
            if (pos.y < 60) return false
            val below = level.getBlockState(pos.below())
            if (!below.`is`(Blocks.GRASS_BLOCK) && !below.`is`(Blocks.PODZOL) && !below.`is`(Blocks.MOSS_BLOCK)) return false
            if (level.getBlockState(pos).blocksMotion()) return false

            val nearby = level.getEntitiesOfClass(
                JungleBasiliskEntity::class.java,
                AABB(pos).inflate(44.0)
            )
            return nearby.size < 2
        }
    }

    override fun registerGoals() {
        this.goalSelector.addGoal(0, FloatGoal(this))
        this.goalSelector.addGoal(1, MeleeAttackGoal(this, 1.2, true))
        this.goalSelector.addGoal(2, WaterAvoidingRandomStrollGoal(this, 0.85))
        this.goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 12.0f))
        this.goalSelector.addGoal(4, RandomLookAroundGoal(this))

        this.targetSelector.addGoal(1, HurtByTargetGoal(this))
        this.targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    override fun customServerAiStep() {
        super.customServerAiStep()
        val serverLevel = level() as? ServerLevel ?: return

        if (petrifyGazeCooldown > 0) {
            petrifyGazeCooldown--
            return
        }

        val currentTarget = target
        if (currentTarget != null && currentTarget.isAlive) {
            val distSq = distanceToSqr(currentTarget)
            if (distSq in 16.0..196.0 && hasLineOfSight(currentTarget)) {
                petrifyGazeCooldown = 90
                castPetrifyingGaze(serverLevel, currentTarget)
            }
        }
    }

    private fun castPetrifyingGaze(level: ServerLevel, prey: LivingEntity) {
        val start = eyePosition
        val end = Vec3(prey.x, prey.getY(0.5), prey.z)
        val steps = (start.distanceTo(end) * 3.0).toInt().coerceAtLeast(5)

        for (i in 1..steps) {
            val p = start.lerp(end, i.toDouble() / steps.toDouble())
            level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0)
            if (i % 2 == 0) {
                level.sendParticles(ParticleTypes.ITEM_SLIME, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.0)
            }
        }

        prey.hurt(level.damageSources().indirectMagic(this, this), 5.0f)
        // Окаменяющий взгляд: Замедление III (2.5 сек) + Отравление II (4 сек)
        prey.addEffect(MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2), this)
        prey.addEffect(MobEffectInstance(MobEffects.POISON, 80, 1), this)

        level.playSound(null, x, y, z, SoundEvents.GUARDIAN_ATTACK, SoundSource.HOSTILE, 1.1f, 0.7f)
    }

    override fun doHurtTarget(entity: Entity): Boolean {
        if (super.doHurtTarget(entity)) {
            if (entity is LivingEntity) {
                entity.addEffect(MobEffectInstance(MobEffects.POISON, 80, 1), this)
            }
            return true
        }
        return false
    }

    override fun getWalkTargetValue(pos: BlockPos, level: LevelReader): Float = 1.0f

    override fun getAmbientSound(): SoundEvent = SoundEvents.SNIFFER_IDLE

    override fun getHurtSound(damageSource: DamageSource): SoundEvent = SoundEvents.RAVAGER_HURT

    override fun getDeathSound(): SoundEvent = SoundEvents.RAVAGER_DEATH

    override fun getVoicePitch(): Float = 1.35f
}
