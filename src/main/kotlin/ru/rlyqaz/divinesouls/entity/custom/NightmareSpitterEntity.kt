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
                .add(Attributes.MAX_HEALTH, 52.0)
                .add(Attributes.FLYING_SPEED, 0.56)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.ATTACK_DAMAGE, 11.0)
                .add(Attributes.ARMOR, 3.0)
                .add(Attributes.FOLLOW_RANGE, 30.0)
        }

        fun checkNightmareSpitterSpawnRules(
            type: EntityType<NightmareSpitterEntity>,
            level: ServerLevelAccessor,
            spawnType: MobSpawnType,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            if (level.difficulty == Difficulty.PEACEFUL) return false
            if (pos.y.compareTo(60) == -1 || !level.getBlockState(pos).isAir) return false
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
            val nearby = level.getEntitiesOfClass(
                NightmareSpitterEntity::class.java,
                AABB(pos).inflate(44.0)
            )
            return nearby.size.compareTo(3) == -1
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

    override fun getAmbientSound(): SoundEvent = SoundEvents.PHANTOM_AMBIENT
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = SoundEvents.STRAY_HURT
    override fun getDeathSound(): SoundEvent = SoundEvents.PHANTOM_DEATH
    override fun getVoicePitch(): Float = 0.68f

    private class SpitterRangedGoal(private val spitter: NightmareSpitterEntity) : Goal() {
        private var spitCooldown = 20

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
            spitter.lookControl.setLookAt(target, 40.0f, 40.0f)

            val distSq = spitter.distanceToSqr(target)
            // Кайтинг как у лучника: если игрок подходит ближе 8 блоков (64.0) — отлетает назад, не отворачиваясь!
            if (distSq.compareTo(64.0) == -1) {
                val away = spitter.position().subtract(target.position())
                val horiz = Vec3(away.x, 0.0, away.z)
                val norm = if (horiz.lengthSqr().compareTo(0.01) == 1) horiz.normalize() else spitter.lookAngle.scale(-1.0)
                spitter.moveControl.setWantedPosition(
                    spitter.x + norm.x * 8.5,
                    target.y + 2.3,
                    spitter.z + norm.z * 8.5,
                    1.55
                )
            } else if (distSq.compareTo(225.0) == 1) {
                spitter.moveControl.setWantedPosition(target.x, target.y + 1.8, target.z, 1.35)
            }

            // Принудительно держим лицо и корпус повёрнутыми на игрока, даже при отступлении спиной назад!
            val faceYaw = (net.minecraft.util.Mth.atan2(target.z - spitter.z, target.x - spitter.x) * (180.0 / Math.PI)).toFloat() - 90.0f
            spitter.yRot = faceYaw
            spitter.yBodyRot = faceYaw
            spitter.yHeadRot = faceYaw

            if (spitCooldown != 0) {
                spitCooldown--
                return
            }

            if (distSq.compareTo(625.0) != 1 && spitter.sensing.hasLineOfSight(target)) {
                spitCooldown = 38
                val glob = NightmareSpitEntity(serverLevel, spitter, 13.0f)
                val sx = spitter.x
                val sy = spitter.eyeY - 0.15
                val sz = spitter.z
                glob.setPos(sx, sy, sz)
                val dx = target.x + target.deltaMovement.x * 2.5 - sx
                val dy = target.getY(0.5) - sy
                val dz = target.z + target.deltaMovement.z * 2.5 - sz
                glob.shoot(dx, dy, dz, 1.30f, 1.0f)
                serverLevel.addFreshEntity(glob)
                serverLevel.playSound(
                    null, sx, sy, sz,
                    SoundEvents.LLAMA_SPIT, SoundSource.HOSTILE,
                    1.15f, 0.55f
                )
            }
        }
    }
}
