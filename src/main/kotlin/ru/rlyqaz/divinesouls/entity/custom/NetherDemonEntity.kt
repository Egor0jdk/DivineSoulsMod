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
import java.util.EnumSet

/** NetherDemonEntity — Логика и ИИ сущности — Демон Незера (крылатый демон пост-Серафима) */
class NetherDemonEntity(
    entityType: EntityType<NetherDemonEntity>,
    level: Level
) : Monster(entityType, level) {

    init {
        this.moveControl = object : FlyingMoveControl(this, 45, true) {
            override fun tick() {
                super.tick()
                val tgt = this@NetherDemonEntity.target
                if (tgt != null && tgt.isAlive) {
                    val dx = tgt.x - this@NetherDemonEntity.x
                    val dz = tgt.z - this@NetherDemonEntity.z
                    if (dx * dx + dz * dz > 0.0001) {
                        val faceYaw = (Math.atan2(dz, dx) * (180.0 / Math.PI)).toFloat() - 90.0f
                        this@NetherDemonEntity.yRot = faceYaw
                        this@NetherDemonEntity.yBodyRot = faceYaw
                        this@NetherDemonEntity.yHeadRot = faceYaw
                    }
                }
            }
        }
        this.isNoGravity = true
        this.xpReward = 26
    }

    companion object {
        fun createAttributes(): AttributeSupplier.Builder {
            return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 76.0)
                .add(Attributes.FLYING_SPEED, 1.10)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 15.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.55)
                .add(Attributes.FOLLOW_RANGE, 36.0)
        }

        fun checkNetherDemonSpawnRules(
            type: EntityType<NetherDemonEntity>,
            level: ServerLevelAccessor,
            spawnType: MobSpawnType,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            if (level.difficulty == Difficulty.PEACEFUL) return false
            val serverLevel = level.level
            if (serverLevel.dimension() != Level.NETHER) return false
            // Демоны Незера появляются в Незере только после свержения Падшего Серафима!
            if (!ru.rlyqaz.divinesouls.worldgen.SeraphDefeatedSavedData.get(serverLevel).isSeraphDefeated) return false
            if (!level.getBlockState(pos).isAir || !level.getBlockState(pos.above()).isAir) return false

            var hasFloorBelow = false
            for (dy in 1..3) {
                if (level.getBlockState(pos.below(dy)).isSolidRender(level, pos.below(dy))) {
                    hasFloorBelow = true
                    break
                }
            }
            if (!hasFloorBelow) return false
            val nearby = level.getEntitiesOfClass(
                NetherDemonEntity::class.java,
                AABB(pos).inflate(56.0)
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
        this.goalSelector.addGoal(1, DemonCombatGoal(this))
        this.goalSelector.addGoal(2, WaterAvoidingRandomFlyingGoal(this, 1.0))
        this.goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 14.0f))
        this.goalSelector.addGoal(4, RandomLookAroundGoal(this))

        this.targetSelector.addGoal(1, HurtByTargetGoal(this))
        this.targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    override fun fireImmune(): Boolean = true

    override fun isSensitiveToWater(): Boolean = true

    override fun aiStep() {
        super.aiStep()
        if (level().isClientSide && random.nextInt(2) == 0) {
            level().addParticle(
                ParticleTypes.FLAME,
                x + (random.nextDouble() - 0.5) * 0.7,
                y + 0.3 + random.nextDouble() * 1.4,
                z + (random.nextDouble() - 0.5) * 0.7,
                0.0, -0.015, 0.0
            )
        }
    }

    override fun doHurtTarget(entity: Entity): Boolean {
        if (super.doHurtTarget(entity)) {
            entity.igniteForSeconds(4.0f)
            if (entity is LivingEntity) {
                entity.addEffect(MobEffectInstance(MobEffects.WITHER, 60, 0), this)
            }
            return true
        }
        return false
    }

    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false

    override fun checkFallDamage(y: Double, onGround: Boolean, state: BlockState, pos: BlockPos) {}

    override fun getAmbientSound(): SoundEvent =
        if (random.nextBoolean()) ru.rlyqaz.divinesouls.sound.ModSounds.NETHER_DEMON_AMBIENT_1.get()
        else ru.rlyqaz.divinesouls.sound.ModSounds.NETHER_DEMON_AMBIENT_2.get()

    override fun getHurtSound(damageSource: DamageSource): SoundEvent =
        if (random.nextBoolean()) ru.rlyqaz.divinesouls.sound.ModSounds.NETHER_DEMON_HURT_1.get()
        else ru.rlyqaz.divinesouls.sound.ModSounds.NETHER_DEMON_HURT_2.get()

    override fun getDeathSound(): SoundEvent =
        ru.rlyqaz.divinesouls.sound.ModSounds.NETHER_DEMON_DEATH.get()

    override fun getVoicePitch(): Float = 0.95f + random.nextFloat() * 0.1f

    private class DemonCombatGoal(private val demon: NetherDemonEntity) : Goal() {
        private var fireballCooldown = 28
        private var meleeCooldown = 0
        private var strafeDir = 1.0
        private var strafeTimer = 0

        init {
            flags = EnumSet.of(Flag.MOVE, Flag.LOOK)
        }

        override fun canUse(): Boolean {
            val t = demon.target
            return t != null && t.isAlive
        }

        override fun tick() {
            val target = demon.target ?: return
            val serverLevel = demon.level() as? ServerLevel ?: return

            if (meleeCooldown > 0) meleeCooldown--
            if (fireballCooldown > 0) fireballCooldown--

            strafeTimer++
            if (strafeTimer >= 35 && demon.random.nextFloat() < 0.08f) {
                strafeDir = -strafeDir
                strafeTimer = 0
            }

            demon.lookControl.setLookAt(target, 45.0f, 45.0f)
            val distSq = demon.distanceToSqr(target)
            val toTarget = Vec3(target.x - demon.x, (target.y + 1.8) - demon.y, target.z - demon.z)

            if (distSq > 81.0) {
                demon.moveControl.setWantedPosition(target.x, target.y + 2.0, target.z, 1.75)
                if (toTarget.lengthSqr() > 0.01) {
                    val chase = toTarget.normalize().scale(0.42)
                    demon.deltaMovement = demon.deltaMovement.scale(0.68).add(chase.scale(0.32))
                }
            } else if (distSq < 25.0) {
                val away = demon.position().subtract(target.position()).normalize()
                demon.moveControl.setWantedPosition(
                    demon.x + away.x * 5.0,
                    target.y + 2.3,
                    demon.z + away.z * 5.0,
                    1.45
                )
            } else {
                // Боковой стрейф в воздухе как у ванильного скелета
                val flatDir = Vec3(toTarget.x, 0.0, toTarget.z)
                if (flatDir.lengthSqr() > 0.001) {
                    val sideVec = flatDir.normalize().cross(Vec3(0.0, 1.0, 0.0)).scale(strafeDir)
                    val desiredY = target.y + 2.0
                    val vy = ((desiredY - demon.y) * 0.12).coerceIn(-0.18, 0.18)
                    val strafeVel = Vec3(sideVec.x * 0.28, vy, sideVec.z * 0.28)
                    demon.deltaMovement = demon.deltaMovement.scale(0.72).add(strafeVel.scale(0.28))
                    demon.moveControl.setWantedPosition(
                        demon.x + sideVec.x * 4.0,
                        desiredY,
                        demon.z + sideVec.z * 4.0,
                        1.4
                    )
                }
            }

            if (meleeCooldown == 0 && demon.boundingBox.inflate(0.45).intersects(target.boundingBox)) {
                meleeCooldown = 18
                demon.swing(InteractionHand.MAIN_HAND, true)
                demon.doHurtTarget(target)
            }

            if (fireballCooldown == 0 && distSq <= 576.0 && demon.sensing.hasLineOfSight(target)) {
                fireballCooldown = 45
                castDemonVolley(serverLevel, target)
            }
        }

        private fun castDemonVolley(level: ServerLevel, target: LivingEntity) {
            val start = Vec3(demon.x, demon.eyeY - 0.15, demon.z)
            val toTarget = Vec3(target.x - start.x, target.getY(0.5) - start.y, target.z - start.z).normalize()
            val side = toTarget.cross(Vec3(0.0, 1.0, 0.0)).normalize()

            val spreads = listOf(-0.16, 0.0, 0.16)
            for (s in spreads) {
                val dir = toTarget.add(side.scale(s)).normalize()
                val fireball = SmallFireball(level, demon, dir.scale(1.12))
                fireball.setPos(start.x + dir.x * 0.7, start.y, start.z + dir.z * 0.7)
                level.addFreshEntity(fireball)
            }

            level.playSound(null, demon.x, demon.y, demon.z, SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.2f, 0.75f)
        }
    }
}
