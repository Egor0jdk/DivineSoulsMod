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
import net.minecraft.world.level.Level
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.block.ModBlocks
import java.util.EnumSet

/** NightmareSpitterEntity — Кошмарный плевун (летающий стрелок Инсомнии) */
class NightmareSpitterEntity(
    entityType: EntityType<out Monster>,
    level: Level
) : Monster(entityType, level) {

    init {
        this.moveControl = FlyingMoveControl(this, 45, true)
        this.isNoGravity = true
        this.xpReward = 15
    }

    companion object {
        fun createAttributes(): AttributeSupplier.Builder {
            return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 58.0)
                .add(Attributes.FLYING_SPEED, 0.92)
                .add(Attributes.MOVEMENT_SPEED, 0.31)
                .add(Attributes.ATTACK_DAMAGE, 15.4)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.35)
                .add(Attributes.FOLLOW_RANGE, 32.0)
        }

        fun checkNightmareSpitterSpawnRules(
            type: EntityType<NightmareSpitterEntity>,
            level: ServerLevelAccessor,
            spawnType: MobSpawnType,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            if (level.difficulty == Difficulty.PEACEFUL) return false
            if (pos.y < 60 || !level.getBlockState(pos).isAir) return false
            var hasGroundBelow = false
            for (dy in 1..4) {
                val below = level.getBlockState(pos.below(dy))
                if (below.`is`(ModBlocks.MIDNIGHT_GRASS_BLOCK.get()) ||
                    below.`is`(ModBlocks.MIDNIGHT_SLATE.get()) ||
                    below.`is`(ModBlocks.MIDNIGHT_STONE.get())
                ) {
                    hasGroundBelow = true
                    break
                }
            }
            if (!hasGroundBelow) return false
            if (random.nextInt(3) != 0) return false
            val nearby = level.getEntitiesOfClass(
                NightmareSpitterEntity::class.java,
                AABB(pos).inflate(56.0)
            )
            return nearby.size < 2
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
        this.goalSelector.addGoal(1, SpitterRangedGoal(this))
        this.goalSelector.addGoal(2, WaterAvoidingRandomFlyingGoal(this, 0.9))
        this.goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 14.0f))
        this.goalSelector.addGoal(4, RandomLookAroundGoal(this))

        this.targetSelector.addGoal(1, HurtByTargetGoal(this))
        this.targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    override fun aiStep() {
        super.aiStep()
        if (level().isClientSide && random.nextInt(3) == 0) {
            level().addParticle(
                ParticleTypes.ASH,
                x + (random.nextDouble() - 0.5) * 0.7,
                y + 0.3 + random.nextDouble() * 1.4,
                z + (random.nextDouble() - 0.5) * 0.7,
                0.0, -0.02, 0.0
            )
        }
    }

    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false
    override fun checkFallDamage(y: Double, onGround: Boolean, state: BlockState, pos: BlockPos) {}

    override fun getAmbientSound(): SoundEvent = SoundEvents.SHULKER_AMBIENT
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = SoundEvents.SHULKER_HURT
    override fun getDeathSound(): SoundEvent = SoundEvents.SHULKER_DEATH
    override fun getVoicePitch(): Float = 0.68f

    private class SpitterRangedGoal(private val spitter: NightmareSpitterEntity) : Goal() {
        private var spitCooldown = 24
        private var burstRemaining = 0
        private var burstDelay = 0
        private var strafeDir = 1.0
        private var strafeTimer = 0

        init {
            flags = EnumSet.of(Flag.MOVE, Flag.LOOK)
        }

        override fun canUse(): Boolean {
            val t = spitter.target
            return t != null && t.isAlive
        }

        override fun tick() {
            val target: LivingEntity = spitter.target ?: return
            val serverLevel = spitter.level() as? ServerLevel ?: return
            spitter.lookControl.setLookAt(target, 42.0f, 42.0f)

            strafeTimer++
            if (strafeTimer >= 36 && spitter.random.nextFloat() < 0.08f) {
                strafeDir = -strafeDir
                strafeTimer = 0
            }

            val distSq = spitter.distanceToSqr(target)
            val toTarget = Vec3(target.x - spitter.x, (target.y + 2.0) - spitter.y, target.z - spitter.z)

            if (distSq > 225.0) {
                spitter.moveControl.setWantedPosition(target.x, target.y + 2.0, target.z, 1.45)
                if (toTarget.lengthSqr() > 0.01) {
                    val chase = toTarget.normalize().scale(0.30)
                    spitter.deltaMovement = spitter.deltaMovement.scale(0.74).add(chase.scale(0.26))
                }
            } else if (distSq < 56.0) {
                val away = spitter.position().subtract(target.position())
                val horiz = Vec3(away.x, 0.0, away.z)
                val norm = if (horiz.lengthSqr() > 0.01) horiz.normalize() else spitter.lookAngle.scale(-1.0)
                val retreatVel = Vec3(norm.x * 0.28, 0.06, norm.z * 0.28)
                spitter.deltaMovement = spitter.deltaMovement.scale(0.74).add(retreatVel.scale(0.26))
                spitter.moveControl.setWantedPosition(
                    spitter.x + norm.x * 7.5,
                    target.y + 2.3,
                    spitter.z + norm.z * 7.5,
                    1.45
                )
            } else {
                // Плавный воздушный стрейф из стороны в сторону
                val flatDir = Vec3(toTarget.x, 0.0, toTarget.z)
                if (flatDir.lengthSqr() > 0.001) {
                    val sideVec = flatDir.normalize().cross(Vec3(0.0, 1.0, 0.0)).scale(strafeDir)
                    val desiredY = target.y + 2.0
                    val vy = ((desiredY - spitter.y) * 0.12).coerceIn(-0.16, 0.16)
                    val strafeVel = Vec3(sideVec.x * 0.22, vy, sideVec.z * 0.22)
                    spitter.deltaMovement = spitter.deltaMovement.scale(0.75).add(strafeVel.scale(0.25))
                    spitter.moveControl.setWantedPosition(
                        spitter.x + sideVec.x * 4.2,
                        desiredY,
                        spitter.z + sideVec.z * 4.2,
                        1.3
                    )
                }
            }

            val faceYaw = (net.minecraft.util.Mth.atan2(target.z - spitter.z, target.x - spitter.x) * (180.0 / Math.PI)).toFloat() - 90.0f
            spitter.yRot = faceYaw
            spitter.yBodyRot = faceYaw
            spitter.yHeadRot = faceYaw

            // Очередь из 2 сфер с задержкой 6 тиков (0.3 сек) между ними
            if (burstRemaining > 0) {
                if (burstDelay > 0) {
                    burstDelay--
                } else {
                    fireSingleSpit(serverLevel, target)
                    burstRemaining--
                    burstDelay = 6
                }
                return
            }

            if (spitCooldown > 0) {
                spitCooldown--
                return
            }

            if (distSq <= 625.0 && spitter.sensing.hasLineOfSight(target)) {
                spitCooldown = 44
                burstRemaining = 1
                burstDelay = 6
                fireSingleSpit(serverLevel, target)
            }
        }

        private fun fireSingleSpit(serverLevel: ServerLevel, target: LivingEntity) {
            val sx = spitter.x
            val sy = spitter.eyeY - 0.15
            val sz = spitter.z
            val glob = NightmareSpitEntity(serverLevel, spitter, 16.0f)
            glob.setPos(sx, sy, sz)
            val dx = target.x + target.deltaMovement.x * 2.5 - sx
            val dy = target.getY(0.5) - sy
            val dz = target.z + target.deltaMovement.z * 2.5 - sz
            glob.shoot(dx, dy, dz, 1.32f, 1.1f)
            serverLevel.addFreshEntity(glob)
            serverLevel.sendParticles(ParticleTypes.ASH, sx, sy, sz, 6, 0.2, 0.2, 0.2, 0.03)
            serverLevel.playSound(
                null, sx, sy, sz,
                SoundEvents.SHULKER_SHOOT, SoundSource.HOSTILE,
                1.15f, 0.74f
            )
        }
    }
}
