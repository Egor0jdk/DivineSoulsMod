package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.util.Mth
import net.minecraft.util.RandomSource
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.PathfinderMob
import net.minecraft.world.entity.ai.attributes.AttributeSupplier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.ai.control.FlyingMoveControl
import net.minecraft.world.entity.ai.goal.FloatGoal
import net.minecraft.world.entity.ai.goal.Goal
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation
import net.minecraft.world.entity.ai.navigation.PathNavigation
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.level.block.LeavesBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.block.ModBlocks
import java.util.EnumSet
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** AetherFinchEntity — Атмосферная небесная пичуга Финальной Аллеи (нативный полёт + посадка на острова и листву) */
class AetherFinchEntity(
    entityType: EntityType<out PathfinderMob>,
    level: Level
) : PathfinderMob(entityType, level) {

    companion object {
        private val DATA_PERCHED: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(AetherFinchEntity::class.java, EntityDataSerializers.BOOLEAN)

        fun createAttributes(): AttributeSupplier.Builder = createMobAttributes()
            .add(Attributes.MAX_HEALTH, 8.0)
            .add(Attributes.FLYING_SPEED, 0.85)
            .add(Attributes.MOVEMENT_SPEED, 0.24)
            .add(Attributes.FOLLOW_RANGE, 16.0)

        fun isValidPerchBlock(state: BlockState): Boolean {
            if (state.isAir || !state.fluidState.isEmpty) return false
            if (state.`is`(ModBlocks.AETHER_CLOUD.get())) return false
            return state.`is`(ModBlocks.GREAT_GRASS_BLOCK.get()) ||
                state.`is`(ModBlocks.MIDNIGHT_LEAVES.get()) ||
                state.`is`(ModBlocks.MIDNIGHT_LOG.get()) ||
                state.`is`(ModBlocks.MIDNIGHT_BRICKS.get()) ||
                state.`is`(ModBlocks.MIDNIGHT_PILLAR.get()) ||
                state.block is LeavesBlock
        }

        fun findIslandSurfaceY(level: Level, x: Int, z: Int, startY: Int): Int? {
            val minY = (startY - 14).coerceAtLeast(65)
            val maxY = (startY + 10).coerceAtMost(130)
            val pos = BlockPos.MutableBlockPos()
            for (y in maxY downTo minY) {
                pos.set(x, y, z)
                if (isValidPerchBlock(level.getBlockState(pos))) {
                    if (level.getBlockState(pos.above()).isAir && level.getBlockState(pos.above(2)).isAir) {
                        return y + 1
                    }
                }
            }
            return null
        }

        fun checkAetherFinchSpawnRules(
            type: EntityType<AetherFinchEntity>,
            level: ServerLevelAccessor,
            spawnType: MobSpawnType,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            if (pos.y < 60 || pos.y > 135 || !level.getBlockState(pos).isAir) return false
            if (!isValidPerchBlock(level.getBlockState(pos.below()))) return false
            val nearby = level.getEntitiesOfClass(AetherFinchEntity::class.java, AABB(pos).inflate(32.0))
            return nearby.size < 3
        }
    }

    init {
        this.moveControl = FlyingMoveControl(this, 16, true)
        this.isNoGravity = true
        this.xpReward = 2
    }

    var isPerched: Boolean
        get() = entityData.get(DATA_PERCHED)
        set(value) {
            entityData.set(DATA_PERCHED, value)
            this.isNoGravity = !value
        }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(DATA_PERCHED, false)
    }

    override fun createNavigation(level: Level): PathNavigation {
        val nav = FlyingPathNavigation(this, level)
        nav.setCanOpenDoors(false)
        nav.setCanFloat(true)
        nav.setCanPassDoors(true)
        return nav
    }

    override fun registerGoals() {
        goalSelector.addGoal(0, FloatGoal(this))
        goalSelector.addGoal(1, FinchNaturalFlightGoal(this))
        goalSelector.addGoal(2, LookAtPlayerGoal(this, Player::class.java, 8.0f))
        goalSelector.addGoal(3, RandomLookAroundGoal(this))
    }

    override fun aiStep() {
        super.aiStep()
        if (level().isClientSide) {
            if (!isPerched && random.nextInt(6) == 0) {
                level().addParticle(
                    ParticleTypes.END_ROD,
                    x + (random.nextDouble() - 0.5) * 0.35,
                    y + 0.15,
                    z + (random.nextDouble() - 0.5) * 0.35,
                    0.0, -0.01, 0.0
                )
            }
            return
        }
        fallDistance = 0.0f
        if (isPerched) {
            val below = level().getBlockState(blockPosition().below())
            if (below.isAir && below.fluidState.isEmpty && !onGround()) {
                isPerched = false
            }
        }
    }

    override fun dropCustomDeathLoot(level: ServerLevel, damageSource: DamageSource, recentlyHit: Boolean) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit)
        if (random.nextFloat() < 0.55f) {
            val count = if (random.nextFloat() < 0.3f) 2 else 1
            spawnAtLocation(ItemStack(Items.FEATHER, count))
        }
    }

    override fun travel(travelVector: Vec3) {
        if (!isPerched) {
            val speed = getAttributeValue(Attributes.FLYING_SPEED).toFloat() * 0.42f
            moveRelative(speed, travelVector)
            move(net.minecraft.world.entity.MoverType.SELF, deltaMovement)
            val vx = deltaMovement.x * 0.84
            val vy = (deltaMovement.y * 0.72).coerceIn(-0.15, 0.16)
            val vz = deltaMovement.z * 0.84
            deltaMovement = Vec3(vx, vy, vz)
            calculateEntityAnimation(false)
            return
        }
        super.travel(travelVector)
    }

    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false
    override fun checkFallDamage(y: Double, onGround: Boolean, state: BlockState, pos: BlockPos) {}

    override fun getAmbientSound(): SoundEvent = SoundEvents.PARROT_AMBIENT
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = SoundEvents.PARROT_HURT
    override fun getDeathSound(): SoundEvent = SoundEvents.PARROT_DEATH
    override fun getVoicePitch(): Float = 1.45f + random.nextFloat() * 0.25f
    override fun getSoundVolume(): Float = 0.55f

    private class FinchNaturalFlightGoal(private val finch: AetherFinchEntity) : Goal() {
        private var targetPos: Vec3? = null
        private var wantingToPerch = false
        private var escapingTunnel = false
        private var stateTimer = 0
        private var takeOffTicks = 0
        private var startleCooldown = 0
        private var headingRad: Double = 0.0

        init {
            flags = EnumSet.of(Flag.MOVE)
        }

        override fun canUse(): Boolean = true
        override fun canContinueToUse(): Boolean = true

        override fun start() {
            headingRad = finch.random.nextDouble() * Math.PI * 2.0
            chooseNextWaypoint(startled = false)
        }

        override fun tick() {
            if (startleCooldown != 0) startleCooldown--
            if (takeOffTicks != 0) takeOffTicks--

            // 1. Посадка при касании твёрдой поверхности острова
            if (!finch.isPerched && takeOffTicks == 0 && finch.hurtTime == 0 && !escapingTunnel) {
                val belowPos = finch.blockPosition().below()
                val belowState = finch.level().getBlockState(belowPos)
                val closeToGround = (finch.y - finch.blockY) <= 0.20 && isValidPerchBlock(belowState)
                if ((finch.onGround() && !belowState.`is`(ModBlocks.AETHER_CLOUD.get())) || closeToGround) {
                    val snapY = if (closeToGround) finch.blockY.toDouble() else finch.y
                    finch.navigation.stop()
                    finch.setPos(finch.x, snapY, finch.z)
                    finch.deltaMovement = Vec3.ZERO
                    finch.isPerched = true
                    wantingToPerch = false
                    stateTimer = 85 + finch.random.nextInt(120)
                    targetPos = null
                    return
                }
            }

            // 2. Отдых на блоке (осматривается по сторонам, пугается игрока или удара)
            if (finch.isPerched) {
                if (finch.hurtTime != 0) {
                    chooseNextWaypoint(startled = true)
                    return
                }
                finch.navigation.stop()
                finch.deltaMovement = Vec3(0.0, if (finch.onGround()) 0.0 else -0.15, 0.0)
                if (startleCooldown == 0 && finch.tickCount % 5 == 0) {
                    val player = finch.level().getNearestPlayer(finch, 6.0)
                    if (player != null && !player.isCreative && !player.isSpectator) {
                        startleCooldown = 45
                        finch.playSound(SoundEvents.PARROT_FLY, 0.75f, 1.55f)
                        chooseNextWaypoint(startled = true)
                        return
                    }
                }
                if (stateTimer != 0) {
                    stateTimer--
                    return
                }
                chooseNextWaypoint(startled = false)
                return
            }

            // 3. Полёт и выход из туннеля только при реальном столкновении со стеной/потолком
            if (stateTimer != 0) stateTimer--

            if (finch.verticalCollision || finch.horizontalCollision) {
                navigateOutOfCover()
                return
            }

            val dest = targetPos
            if (dest == null || stateTimer == 0) {
                escapingTunnel = false
                chooseNextWaypoint(startled = false)
                return
            }

            val distSq = finch.position().distanceToSqr(dest)
            if (escapingTunnel && distSq <= 2.25) {
                escapingTunnel = false
                chooseNextWaypoint(startled = false)
                return
            }
            if (!wantingToPerch && distSq <= 2.25) {
                chooseNextWaypoint(startled = false)
                return
            }

            finch.moveControl.setWantedPosition(dest.x, dest.y, dest.z, 1.35)
        }

        private fun navigateOutOfCover() {
            val level = finch.level()
            val basePos = finch.blockPosition()
            val safeY = basePos.y + 0.25
            var bestDirX = cos(headingRad)
            var bestDirZ = sin(headingRad)
            var bestScore = -1

            // Сканируем 8 направлений строго по горизонтали на текущей высоте
            for (i in 0 until 8) {
                val ang = i * (Math.PI / 4.0)
                val dx = cos(ang)
                val dz = sin(ang)
                var freeSteps = 0
                var hasOpenRoof = false
                for (step in 1..8) {
                    val checkPos = BlockPos.containing(finch.x + dx * step, safeY, finch.z + dz * step)
                    if (!level.getBlockState(checkPos).isAir) break
                    freeSteps++
                    if (level.getBlockState(checkPos.above()).isAir && level.getBlockState(checkPos.above(2)).isAir) {
                        hasOpenRoof = true
                    }
                }
                val forwardDot = dx * cos(headingRad) + dz * sin(headingRad)
                val score = freeSteps * 10 + (if (hasOpenRoof) 25 else 0) + (forwardDot * 6.0).toInt()
                if (score > bestScore) {
                    bestScore = score
                    bestDirX = dx
                    bestDirZ = dz
                }
            }

            headingRad = atan2(bestDirZ, bestDirX)
            escapingTunnel = true
            wantingToPerch = false
            finch.deltaMovement = Vec3(bestDirX * 0.25, 0.0, bestDirZ * 0.25)
            targetPos = Vec3(finch.x + bestDirX * 6.0, safeY, finch.z + bestDirZ * 6.0)
            stateTimer = 30
        }

        private fun chooseNextWaypoint(startled: Boolean) {
            val level = finch.level()
            val blockedAbove = !level.getBlockState(finch.blockPosition().above()).isAir
            if (finch.isPerched) {
                finch.isPerched = false
                val jumpVy = if (blockedAbove) 0.02 else 0.24
                finch.deltaMovement = Vec3(0.0, jumpVy, 0.0)
            }
            takeOffTicks = 14
            if (blockedAbove) {
                navigateOutOfCover()
                return
            }

            escapingTunnel = false
            wantingToPerch = !startled && finch.random.nextFloat() < 0.42f
            val rnd = finch.random

            if (startled) {
                val player = level.getNearestPlayer(finch, 7.5)
                if (player != null) {
                    headingRad = atan2(finch.z - player.z, finch.x - player.x) + (rnd.nextDouble() - 0.5) * 0.5
                }
            } else {
                headingRad = Mth.wrapDegrees(((headingRad * 180.0 / Math.PI) + (rnd.nextDouble() - 0.5) * 70.0).toFloat()) * (Math.PI / 180.0)
            }

            for (step in 0 until 8) {
                val testAngle = headingRad + (if (step % 2 == 0) 1 else -1) * (step / 2) * 0.65
                val dist = if (startled) 9.0 + rnd.nextDouble() * 5.0 else 8.0 + rnd.nextDouble() * 8.0
                val tx = (finch.x + cos(testAngle) * dist).toInt()
                val tz = (finch.z + sin(testAngle) * dist).toInt()
                val surfY = findIslandSurfaceY(level, tx, tz, finch.blockY)
                if (surfY != null) {
                    headingRad = testAngle
                    if (wantingToPerch) {
                        targetPos = Vec3(tx + 0.5, surfY.toDouble(), tz + 0.5)
                        stateTimer = 140
                    } else {
                        val hover = if (startled) 3.0 + rnd.nextDouble() * 2.0 else 2.2 + rnd.nextDouble() * 2.5
                        val destY = (surfY.toDouble() + hover).coerceAtMost(128.0)
                        targetPos = Vec3(tx + 0.5, destY, tz + 0.5)
                        stateTimer = 110 + rnd.nextInt(40)
                    }
                    return
                }
            }

            wantingToPerch = false
            headingRad = atan2(-finch.z, -finch.x)
            targetPos = Vec3(finch.x + cos(headingRad) * 9.0, 99.0, finch.z + sin(headingRad) * 9.0)
            stateTimer = 90
        }
    }
}
