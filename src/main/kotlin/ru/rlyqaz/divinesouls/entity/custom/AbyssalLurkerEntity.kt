package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.BlockPos
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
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
import net.minecraft.world.level.ServerLevelAccessor
import ru.rlyqaz.divinesouls.worldgen.SeraphDefeatedSavedData

/** AbyssalLurkerEntity — Логика и ИИ сущности — Глубинный соглядатай (пещерный охотник пост-Серафима) */
class AbyssalLurkerEntity(
    entityType: EntityType<AbyssalLurkerEntity>,
    level: Level
) : Monster(entityType, level) {

    init {
        this.xpReward = 22
    }

    companion object {
        fun createAttributes(): AttributeSupplier.Builder {
            return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 76.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 15.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.55)
                .add(Attributes.FOLLOW_RANGE, 32.0)
        }

        fun checkAbyssalLurkerSpawnRules(
            type: EntityType<AbyssalLurkerEntity>,
            level: ServerLevelAccessor,
            spawnType: MobSpawnType,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            if (level.difficulty == Difficulty.PEACEFUL) return false
            val serverLevel = level.level
            if (serverLevel.dimension() != Level.OVERWORLD) return false

            // Спавнится только после свержения Падшего Серафима!
            if (!SeraphDefeatedSavedData.get(serverLevel).isSeraphDefeated) return false

            // Строго нижние слои пещер (глубинный сланец, Y < 0)
            if (pos.y >= 0) return false
            if (level.canSeeSky(pos)) return false

            if (!Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random)) return false
            val nearby = level.getEntitiesOfClass(
                AbyssalLurkerEntity::class.java,
                net.minecraft.world.phys.AABB(pos).inflate(48.0)
            )
            return nearby.size < 3
        }
    }

    override fun registerGoals() {
        this.goalSelector.addGoal(0, FloatGoal(this))
        this.goalSelector.addGoal(1, MeleeAttackGoal(this, 1.22, true))
        this.goalSelector.addGoal(2, WaterAvoidingRandomStrollGoal(this, 0.9))
        this.goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 16.0f))
        this.goalSelector.addGoal(4, RandomLookAroundGoal(this))

        this.targetSelector.addGoal(1, HurtByTargetGoal(this))
        this.targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    override fun doHurtTarget(entity: Entity): Boolean {
        if (super.doHurtTarget(entity)) {
            if (entity is LivingEntity) {
                entity.addEffect(MobEffectInstance(MobEffects.DARKNESS, 60, 0), this)
            }
            return true
        }
        return false
    }

    private var alertCooldown: Int = 0

    override fun aiStep() {
        super.aiStep()
        if (alertCooldown != 0) alertCooldown--
    }

    override fun setTarget(target: LivingEntity?) {
        val prevTarget = this.target
        super.setTarget(target)
        if (!level().isClientSide && target != null && prevTarget == null && alertCooldown == 0 && isAlive) {
            alertCooldown = 80
            val alertSound = if (random.nextBoolean()) {
                ru.rlyqaz.divinesouls.sound.ModSounds.ABYSSAL_LURKER_ALERT_1.get()
            } else {
                ru.rlyqaz.divinesouls.sound.ModSounds.ABYSSAL_LURKER_ALERT_2.get()
            }
            playSound(alertSound, 0.85f, 1.0f)
        }
    }

    override fun getAmbientSound(): SoundEvent = if (random.nextBoolean()) {
        ru.rlyqaz.divinesouls.sound.ModSounds.ABYSSAL_LURKER_AMBIENT_1.get()
    } else {
        ru.rlyqaz.divinesouls.sound.ModSounds.ABYSSAL_LURKER_AMBIENT_2.get()
    }

    override fun getHurtSound(damageSource: DamageSource): SoundEvent = if (random.nextBoolean()) {
        ru.rlyqaz.divinesouls.sound.ModSounds.ABYSSAL_LURKER_HURT_1.get()
    } else {
        ru.rlyqaz.divinesouls.sound.ModSounds.ABYSSAL_LURKER_HURT_2.get()
    }

    override fun getDeathSound(): SoundEvent = ru.rlyqaz.divinesouls.sound.ModSounds.ABYSSAL_LURKER_DEATH.get()

    override fun playStepSound(pos: BlockPos, state: net.minecraft.world.level.block.state.BlockState) {
        playSound(ru.rlyqaz.divinesouls.sound.ModSounds.ABYSSAL_LURKER_STEP.get(), 0.45f, 0.92f + random.nextFloat() * 0.16f)
    }
    override fun getVoicePitch(): Float = 1.0f
}
