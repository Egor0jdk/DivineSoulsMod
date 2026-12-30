package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.RandomSource
import net.minecraft.world.Difficulty
import net.minecraft.world.InteractionHand
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.ai.attributes.AttributeSupplier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.ai.control.FlyingMoveControl
import net.minecraft.world.entity.ai.goal.FloatGoal
import net.minecraft.world.entity.ai.goal.Goal
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation
import net.minecraft.world.entity.ai.navigation.PathNavigation
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.SmallFireball
import net.minecraft.world.level.Level
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.block.custom.AbyssPortalBlock
import ru.rlyqaz.divinesouls.worldgen.SeraphDefeatedSavedData
import java.util.EnumSet

/** FallenApostleEntity — Логика и ИИ сущности — Падший апостол (огненный серафим Бездны пост-Серафима) */
class FallenApostleEntity(
    entityType: EntityType<FallenApostleEntity>,
    level: Level
) : Monster(entityType, level) {

    init {
        this.moveControl = FlyingMoveControl(this, 50, true)
        this.isNoGravity = true
        this.xpReward = 35
    }

    companion object {
        fun createAttributes(): AttributeSupplier.Builder {
            return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 88.0)
                .add(Attributes.FLYING_SPEED, 1.15)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 16.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.65)
                .add(Attributes.FOLLOW_RANGE, 38.0)
        }

        fun checkFallenApostleSpawnRules(
            type: EntityType<FallenApostleEntity>,
            level: ServerLevelAccessor,
            spawnType: MobSpawnType,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            if (level.difficulty == Difficulty.PEACEFUL) return false
            val serverLevel = level.level
            if (serverLevel.dimension() != AbyssPortalBlock.THE_ABYSS_KEY) return false

            // Появляется только после свержения Падшего Серафима!
            if (!SeraphDefeatedSavedData.get(serverLevel).isSeraphDefeated) return false

            // Делаем моба нечастым: дополнительный отсев + строго максимум 1 в радиусе 80 блоков
            if (!level.getBlockState(pos).isAir || !level.getBlockState(pos.above()).isAir) return false

            val nearby = level.getEntitiesOfClass(
                FallenApostleEntity::class.java,
                AABB(pos).inflate(48.0)
            )
            return nearby.isEmpty()
        }
    }

    override fun createNavigation(level: Level): PathNavigation {
        val nav = FlyingPathNavigation(this, level)
        nav.setCanOpenDoors(false)
        nav.setCanFloat(true)
        nav.setCanPassDoors(true)
        return nav
    }

    override fun registerGoals() {
        this.goalSelector.addGoal(0, FloatGoal(this))
        this.goalSelector.addGoal(1, ApostleCombatGoal(this))
        this.goalSelector.addGoal(2, WaterAvoidingRandomFlyingGoal(this, 1.0))
        this.goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 16.0f))
        this.goalSelector.addGoal(4, RandomLookAroundGoal(this))

        this.targetSelector.addGoal(1, HurtByTargetGoal(this))
        this.targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    override fun canBeAffected(effectInstance: net.minecraft.world.effect.MobEffectInstance): Boolean {
        if (effectInstance.`is`(net.minecraft.world.effect.MobEffects.WITHER)) return false
        return super.canBeAffected(effectInstance)
    }

    override fun aiStep() {
        super.aiStep()
        if (level().isClientSide && random.nextInt(2) == 0) {
            level().addParticle(
                ParticleTypes.SOUL_FIRE_FLAME,
                x + (random.nextDouble() - 0.5) * 0.7,
                y + 0.3 + random.nextDouble() * 1.6,
                z + (random.nextDouble() - 0.5) * 0.7,
                0.0, -0.015, 0.0
            )
        }
    }

    override fun doHurtTarget(entity: Entity): Boolean {
        if (super.doHurtTarget(entity)) {
            entity.igniteForSeconds(4.0f)
            if (entity is LivingEntity) {
                entity.addEffect(MobEffectInstance(MobEffects.WITHER, 80, 1), this)
            }
            return true
        }
        return false
    }

    override fun fireImmune(): Boolean = true
    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false
    override fun checkFallDamage(y: Double, onGround: Boolean, state: BlockState, pos: BlockPos) {}

    override fun getAmbientSound(): SoundEvent = SoundEvents.WITHER_SKELETON_AMBIENT
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = SoundEvents.WITHER_SKELETON_HURT
    override fun getDeathSound(): SoundEvent = SoundEvents.WITHER_SKELETON_DEATH
    override fun getVoicePitch(): Float = 0.72f

    private class ApostleCombatGoal(private val apostle: FallenApostleEntity) : Goal() {
        private var volleyCooldown = 25
        private var dashCooldown = 95
        private var dashTicks = 0
        private var dashDir = Vec3.ZERO
        private var hitInDash = false
        private var meleeCooldown = 0

        init {
            flags = EnumSet.of(Flag.MOVE, Flag.LOOK)
        }

        override fun canUse(): Boolean = apostle.target?.isAlive == true

        override fun tick() {
            val target = apostle.target ?: return
            val serverLevel = apostle.level() as? ServerLevel ?: return

            if (volleyCooldown != 0) volleyCooldown--
            if (dashCooldown != 0) dashCooldown--
            if (meleeCooldown != 0) meleeCooldown--

            if (dashTicks != 0) {
                dashTicks--
                apostle.deltaMovement = dashDir.scale(1.18)
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, apostle.x, apostle.y + 1.1, apostle.z, 5, 0.35, 0.45, 0.35, 0.02)

                if (!hitInDash && apostle.boundingBox.inflate(0.6).intersects(target.boundingBox)) {
                    hitInDash = true
                    apostle.swing(InteractionHand.MAIN_HAND, true)
                    apostle.doHurtTarget(target)
                    target.push(dashDir.x * 1.1, 0.35, dashDir.z * 1.1)
                    target.hurtMarked = true
                }
                if (apostle.horizontalCollision || dashTicks == 0) {
                    dashTicks = 0
                    apostle.deltaMovement = apostle.deltaMovement.scale(0.18)
                }
                return
            }

            apostle.lookControl.setLookAt(target, 35.0f, 35.0f)
            val distSq = apostle.distanceToSqr(target)

            if (distSq > 64.0) {
                apostle.moveControl.setWantedPosition(target.x, target.y + 1.8, target.z, 1.85)
                val chaseVec = Vec3(target.x - apostle.x, (target.y + 1.6) - apostle.y, target.z - apostle.z)
                if (chaseVec.lengthSqr() > 0.01) {
                    val desired = chaseVec.normalize().scale(0.46)
                    apostle.deltaMovement = apostle.deltaMovement.scale(0.65).add(desired.scale(0.35))
                }
            } else if (distSq < 20.0) {
                val away = apostle.position().subtract(target.position()).normalize()
                apostle.moveControl.setWantedPosition(apostle.x + away.x * 5.0, target.y + 2.0, apostle.z + away.z * 5.0, 1.25)
            }

            if (meleeCooldown == 0 && apostle.boundingBox.inflate(0.5).intersects(target.boundingBox)) {
                meleeCooldown = 18
                apostle.swing(InteractionHand.MAIN_HAND, true)
                apostle.doHurtTarget(target)
            }

            if (dashCooldown == 0 && distSq >= 25.0 && distSq <= 256.0) {
                dashCooldown = 105
                dashTicks = 9
                hitInDash = false
                val toTarget = Vec3(target.x - apostle.x, (target.y + 0.3) - apostle.y, target.z - apostle.z)
                dashDir = if (toTarget.lengthSqr() > 0.01) toTarget.normalize() else apostle.lookAngle
                apostle.playSound(SoundEvents.BLAZE_SHOOT, 1.1f, 0.7f)
            }

            if (volleyCooldown == 0 && distSq <= 576.0 && apostle.sensing.hasLineOfSight(target)) {
                volleyCooldown = 50
                castSoulTwinVolley(serverLevel, target)
            }
        }

        private fun castSoulTwinVolley(level: ServerLevel, target: LivingEntity) {
            val start = Vec3(apostle.x, apostle.eyeY - 0.2, apostle.z)
            val toTarget = Vec3(target.x - start.x, target.getY(0.5) - start.y, target.z - start.z).normalize()
            val side = toTarget.cross(Vec3(0.0, 1.0, 0.0)).normalize()
            val upAxis = if (side.lengthSqr() > 0.001) side.cross(toTarget).normalize() else Vec3(0.0, 1.0, 0.0)

            for (vSpread in listOf(0.0, 0.13)) {
                val dir = toTarget.add(upAxis.scale(vSpread)).normalize()
                val fireball = object : SmallFireball(level, apostle, dir.scale(1.05)) {
                    override fun onHitEntity(result: net.minecraft.world.phys.EntityHitResult) {
                        super.onHitEntity(result)
                        val hit = result.entity
                        if (hit != apostle && hit is LivingEntity) {
                            hit.hurt(apostle.damageSources().indirectMagic(apostle, apostle), 5.0f)
                        }
                    }
                }
                fireball.setPos(start.x + dir.x * 0.8, start.y, start.z + dir.z * 0.8)
                level.addFreshEntity(fireball)
            }
            level.playSound(null, apostle.x, apostle.y, apostle.z, SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.2f, 0.65f)
        }
    }
}
