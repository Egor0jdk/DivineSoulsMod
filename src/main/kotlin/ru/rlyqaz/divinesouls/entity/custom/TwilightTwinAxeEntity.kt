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
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.world.DifficultyInstance
import net.minecraft.world.InteractionHand
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.SpawnGroupData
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
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.phys.Vec3
import java.util.EnumSet
import java.util.UUID

/** TwilightTwinAxeEntity — Багряный Близнец с секирой (босс Сумеречной аллеи) */
class TwilightTwinAxeEntity(
    entityType: EntityType<TwilightTwinAxeEntity>,
    level: Level
) : Monster(entityType, level) {

    var partnerUuid: UUID? = null
    var arenaCenter: BlockPos? = null
    var partnerDead: Boolean = false

    companion object {
        private val PHASE_TWO: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(TwilightTwinAxeEntity::class.java, EntityDataSerializers.BOOLEAN)
        private val SLAM_WINDUP: EntityDataAccessor<Int> =
            SynchedEntityData.defineId(TwilightTwinAxeEntity::class.java, EntityDataSerializers.INT)
        private val ENRAGED: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(TwilightTwinAxeEntity::class.java, EntityDataSerializers.BOOLEAN)

        fun createAttributes(): AttributeSupplier.Builder {
            return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 22.8)
                .add(Attributes.ARMOR, 17.0)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.STEP_HEIGHT, 1.5)
                .add(Attributes.FOLLOW_RANGE, 48.0)
        }
    }

    init {
        this.xpReward = 140
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(PHASE_TWO, false)
        builder.define(SLAM_WINDUP, 0)
        builder.define(ENRAGED, false)
    }

    fun isPhaseTwo(): Boolean = entityData.get(PHASE_TWO)
    fun isEnraged(): Boolean = entityData.get(ENRAGED)

    fun resetEnraged() {
        if (!isEnraged()) return
        entityData.set(ENRAGED, false)
        getAttribute(Attributes.MOVEMENT_SPEED)?.baseValue = if (isPhaseTwo()) 0.37 else 0.34
        getAttribute(Attributes.ATTACK_DAMAGE)?.baseValue = 16.5
        getAttribute(Attributes.ARMOR)?.baseValue = 14.0
        getAttribute(Attributes.ARMOR_TOUGHNESS)?.baseValue = 6.0
    }

    fun enterEnraged(serverLevel: ServerLevel) {
        if (isEnraged()) return
        entityData.set(ENRAGED, true)
        getAttribute(Attributes.MOVEMENT_SPEED)?.baseValue = 0.48
        getAttribute(Attributes.ATTACK_DAMAGE)?.baseValue = 26.0
        getAttribute(Attributes.ARMOR)?.baseValue = 20.0
        getAttribute(Attributes.ARMOR_TOUGHNESS)?.baseValue = 10.0
        serverLevel.playSound(null, x, y, z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.8f, 0.75f)
        serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE, x, y + 1.5, z, 70, 1.0, 1.4, 1.0, 0.15)
    }
    fun getSlamWindup(): Int = entityData.get(SLAM_WINDUP)
    fun setSlamWindup(v: Int) = entityData.set(SLAM_WINDUP, v)

    fun enterPhaseTwo(serverLevel: ServerLevel) {
        if (isPhaseTwo()) return
        entityData.set(PHASE_TWO, true)
        getAttribute(Attributes.MOVEMENT_SPEED)?.baseValue = 0.37
        serverLevel.playSound(null, x, y, z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.4f, 1.15f)
        serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE, x, y + 1.4, z, 45, 0.8, 1.2, 0.8, 0.1)
    }

    override fun registerGoals() {
        goalSelector.addGoal(0, FloatGoal(this))
        goalSelector.addGoal(1, AxeTwinCombatGoal(this))
        goalSelector.addGoal(2, WaterAvoidingRandomStrollGoal(this, 0.85))
        goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 24.0f))
        goalSelector.addGoal(4, RandomLookAroundGoal(this))
        targetSelector.addGoal(1, HurtByTargetGoal(this))
        targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    override fun populateDefaultEquipmentSlots(random: net.minecraft.util.RandomSource, difficulty: DifficultyInstance) {
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY)
        setDropChance(EquipmentSlot.MAINHAND, 0.0f)
    }

    @Suppress("DEPRECATION")
    override fun finalizeSpawn(
        level: ServerLevelAccessor,
        difficulty: DifficultyInstance,
        spawnType: MobSpawnType,
        spawnGroupData: SpawnGroupData?
    ): SpawnGroupData? {
        val data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData)
        populateDefaultEquipmentSlots(level.random, difficulty)
        if (arenaCenter == null) arenaCenter = blockPosition()
        return data
    }

    override fun customServerAiStep() {
        super.customServerAiStep()
        val serverLevel = level() as? ServerLevel ?: return

        // Мгновенно сбрасываем цель, если игрок переключился в Креатив или Наблюдателя
        if (target != null && !TwilightTwinsCoordinator.isValidTwinTarget(target)) {
            target = null
        }

        if (tickCount == 2 && partnerUuid == null && !partnerDead) {
            TwilightTwinsCoordinator.ensurePartnerExists(serverLevel, this)
        }
        if (tickCount % 8 == 0) {
            TwilightTwinsCoordinator.onTwinDamagedOrTick(serverLevel, this, partnerUuid)
            TwilightTwinsCoordinator.syncPartnerTarget(serverLevel, this, partnerUuid, target)
        }
        val anchor = arenaCenter
        if (!isEnraged() && anchor != null && position().distanceToSqr(anchor.x + 0.5, anchor.y + 1.0, anchor.z + 0.5) > 52.0 * 52.0) {
            teleportTo(anchor.x - 3.5, (anchor.y + 1).toDouble(), anchor.z + 0.5)
        }
    }

    override fun aiStep() {
        super.aiStep()
        if (level().isClientSide && random.nextInt(if (isPhaseTwo()) 1 else 3) == 0) {
            level().addParticle(
                ParticleTypes.CRIMSON_SPORE,
                x + (random.nextDouble() - 0.5) * 1.1,
                y + 0.4 + random.nextDouble() * 2.1,
                z + (random.nextDouble() - 0.5) * 1.1,
                0.0, 0.02, 0.0
            )
        }
    }

    override fun hurt(source: DamageSource, amount: Float): Boolean {
        if (source.entity is TwilightTwinBowEntity) return false
        val attacker = source.entity as? LivingEntity
        if (attacker is Player && (attacker.isCreative || attacker.isSpectator)) return super.hurt(source, amount)
        val ok = super.hurt(source, amount)
        if (ok && !level().isClientSide) {
            val sl = level() as ServerLevel
            TwilightTwinsCoordinator.onTwinDamagedOrTick(sl, this, partnerUuid)
            TwilightTwinsCoordinator.syncPartnerTarget(sl, this, partnerUuid, attacker)
        }
        return ok
    }

    override fun doHurtTarget(entity: Entity): Boolean {
        if (entity is Player && (entity.isCreative || entity.isSpectator)) return false
        val hit = super.doHurtTarget(entity)
        if (hit && entity is LivingEntity) {
            entity.addEffect(MobEffectInstance(MobEffects.DARKNESS, 60, 0), this)
        }
        return hit
    }

    override fun die(damageSource: DamageSource) {
        super.die(damageSource)
        if (!level().isClientSide) {
            TwilightTwinsCoordinator.onTwinDeath(level() as ServerLevel, this, partnerUuid)
        }
    }

    override fun addAdditionalSaveData(compound: CompoundTag) {
        super.addAdditionalSaveData(compound)
        partnerUuid?.let { compound.putUUID("PartnerUuid", it) }
        arenaCenter?.let { compound.putLong("ArenaCenter", it.asLong()) }
        compound.putBoolean("PhaseTwo", isPhaseTwo())
        compound.putBoolean("PartnerDead", partnerDead)
    }

    override fun readAdditionalSaveData(compound: CompoundTag) {
        super.readAdditionalSaveData(compound)
        if (compound.hasUUID("PartnerUuid")) partnerUuid = compound.getUUID("PartnerUuid")
        if (compound.contains("ArenaCenter")) arenaCenter = BlockPos.of(compound.getLong("ArenaCenter"))
        if (compound.getBoolean("PhaseTwo")) {
            entityData.set(PHASE_TWO, true)
            getAttribute(Attributes.MOVEMENT_SPEED)?.baseValue = 0.37
        }
        partnerDead = compound.getBoolean("PartnerDead")
    }

    override fun fireImmune(): Boolean = true
    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false
    override fun getAmbientSound(): SoundEvent = SoundEvents.RAVAGER_AMBIENT
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = SoundEvents.ZOMBIE_ATTACK_IRON_DOOR
    override fun getDeathSound(): SoundEvent = SoundEvents.RESPAWN_ANCHOR_DEPLETE.value()
    override fun getVoicePitch(): Float = 0.65f

    private class AxeTwinCombatGoal(private val twin: TwilightTwinAxeEntity) : Goal() {
        private var dashCooldown = 50
        private var slamCooldown = 85
        private var meleeCooldown = 0
        private var dashTicks = 0
        private var dashDir = Vec3.ZERO
        private var hitInDash = false
        private var windupTicks = 0

        init {
            flags = EnumSet.of(Flag.MOVE, Flag.LOOK)
        }

        override fun canUse(): Boolean = TwilightTwinsCoordinator.isValidTwinTarget(twin.target)
        override fun canContinueToUse(): Boolean = TwilightTwinsCoordinator.isValidTwinTarget(twin.target)
        override fun stop() {
            dashTicks = 0
            windupTicks = 0
            twin.setSlamWindup(0)
        }
        override fun tick() {
            val target = twin.target ?: return
            if (!TwilightTwinsCoordinator.isValidTwinTarget(target)) {
                twin.target = null
                return
            }
            val level = twin.level() as? ServerLevel ?: return
            val p2 = twin.isPhaseTwo() || twin.isEnraged()
            val enr = twin.isEnraged()
            if (dashCooldown != 0) dashCooldown--
            if (slamCooldown != 0) slamCooldown--
            if (meleeCooldown != 0) meleeCooldown--
            if (windupTicks != 0) {
                twin.navigation.stop()
                twin.lookControl.setLookAt(target, 40.0f, 40.0f)
                windupTicks--
                twin.setSlamWindup(windupTicks)
                if (windupTicks == 0) {
                    performEarthShatter(level, target, p2)
                }
                return
            }
            if (dashTicks != 0) {
                dashTicks--
                val speed = if (enr) 1.62 else if (p2) 1.26 else 1.15
                TwilightTwinsCoordinator.breakObstaclesAboveFloor(level, twin, 1.2)
                twin.deltaMovement = Vec3(dashDir.x * speed, twin.deltaMovement.y, dashDir.z * speed)
                val yaw = (Mth.atan2(dashDir.z, dashDir.x) * (180.0 / Math.PI)).toFloat() - 90.0f
                twin.yRot = yaw
                twin.yBodyRot = yaw
                twin.yHeadRot = yaw
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, twin.x, twin.y + 1.2, twin.z, 6, 0.4, 0.5, 0.4, 0.04)
                if (!hitInDash && twin.boundingBox.inflate(0.85).intersects(target.boundingBox)) {
                    hitInDash = true
                    twin.swing(InteractionHand.MAIN_HAND, true)
                    target.invulnerableTime = 0
                    target.hurt(twin.damageSources().mobAttack(twin), if (enr) 26.0f else if (p2) 18.5f else 14.5f)
                    target.push(dashDir.x * 1.45, 0.45, dashDir.z * 1.45)
                    target.hurtMarked = true
                    level.playSound(null, target.x, target.y, target.z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.HOSTILE, 1.3f, 0.7f)
                }
                if (twin.horizontalCollision || dashTicks == 0) {
                    dashTicks = 0
                    twin.deltaMovement = twin.deltaMovement.scale(0.2)
                }
                return
            }
            twin.lookControl.setLookAt(target, 35.0f, 35.0f)
            val distSq = twin.distanceToSqr(target)
            if (distSq <= 11.5) {
                twin.navigation.stop()
                if (meleeCooldown == 0) {
                    meleeCooldown = if (p2) 17 else 20
                    twin.swing(InteractionHand.MAIN_HAND, true)
                    twin.doHurtTarget(target)
                }
            } else {
                twin.navigation.moveTo(target, if (p2) 1.25 else 1.18)
            }
            if (dashCooldown == 0 && distSq >= 25.0 && distSq <= 324.0 && twin.sensing.hasLineOfSight(target)) {
                dashCooldown = if (p2) 65 else 95
                dashTicks = 10
                hitInDash = false
                val toTarget = Vec3(target.x - twin.x, 0.0, target.z - twin.z)
                dashDir = if (toTarget.lengthSqr() > 0.01) toTarget.normalize() else twin.lookAngle
                twin.playSound(SoundEvents.RAVAGER_ROAR, 1.1f, 0.85f)
// Командная синергия: при рывке Багрового брат-лучник сразу готовит поддерживающий залп!
                val partnerBow = twin.partnerUuid?.let { level.getEntity(it) as? TwilightTwinBowEntity }
                if (partnerBow != null && partnerBow.isAlive) {
                    partnerBow.triggerCoordinatedShot()
                }
                return
            }
            val targetElevated = (target.y - twin.y) >= 1.8
            if (targetElevated && slamCooldown != 0) {
                slamCooldown--
            }
            val maxSlamDistSq = if (targetElevated) 400.0 else 256.0
            if (slamCooldown == 0 && distSq <= maxSlamDistSq && (twin.onGround() || enr)) {
                slamCooldown = if (p2) 90 else 120
                windupTicks = 14
                twin.setSlamWindup(windupTicks)
                twin.playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 1.2f, 0.65f)
                val partnerBow = twin.partnerUuid?.let { level.getEntity(it) as? TwilightTwinBowEntity }
                if (partnerBow != null && partnerBow.isAlive) {
                    partnerBow.triggerCoordinatedShot()
                }
            }
        }
        private fun performEarthShatter(level: ServerLevel, target: LivingEntity, p2: Boolean) {
            twin.swing(InteractionHand.MAIN_HAND, true)
            level.playSound(null, twin.x, twin.y, twin.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.25f, 0.70f)

            val ringRadius = if (p2) 10.0 else 7.5
            for (deg in 0 until 360 step 12) {
                val rad = Math.toRadians(deg.toDouble())
                val rx = twin.x + kotlin.math.cos(rad) * ringRadius
                val rz = twin.z + kotlin.math.sin(rad) * ringRadius
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, rx, twin.y + 0.65, rz, 3, 0.25, 0.15, 0.25, 0.04)
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, rx, twin.y + 0.75, rz, 4, 0.3, 0.2, 0.3, 0.04)
            }

            val baseDir = Vec3(target.x - twin.x, 0.0, target.z - twin.z).let {
                if (it.lengthSqr() > 0.04) it.normalize()
                else Vec3(twin.lookAngle.x, 0.0, twin.lookAngle.z).normalize()
            }
            val forwardLength = if (p2) 22 else 18
            val spreadAngles = doubleArrayOf(-0.28, 0.0, 0.28)
            val hitTargets = HashSet<LivingEntity>()

            // Собираем цели из ближнего кольца вокруг босса
            val ringBox = twin.boundingBox.inflate(ringRadius, 3.0, ringRadius)
            level.getEntitiesOfClass(LivingEntity::class.java, ringBox) {
                TwilightTwinsCoordinator.isValidTwinTarget(it) &&
                    it.distanceToSqr(twin) <= ringRadius * ringRadius
            }.forEach { hitTargets.add(it) }

            // Длинный тройной разлом вперёд: стелется низко по земле (+2.4 блока), но умеет взбираться по любым стенам, столбам и огибать укрытия
            for (ang in spreadAngles) {
                val cosA = kotlin.math.cos(ang)
                val sinA = kotlin.math.sin(ang)
                val rayX = baseDir.x * cosA - baseDir.z * sinA
                val rayZ = baseDir.x * sinA + baseDir.z * cosA
                var trackY = Mth.floor(twin.y)

                for (step in 1..forwardLength) {
                    val wx = twin.x + rayX * step
                    val wz = twin.z + rayZ * step
                    val bx = Mth.floor(wx)
                    val bz = Mth.floor(wz)

                    // Если цель выше или ниже нас (на столбе, дереве или в коробке), волна активно карабкается по вертикали
                    val targetY = Mth.floor(target.y)
                    val searchTop = maxOf(trackY + 12, targetY + 3)
                    val searchBottom = minOf(trackY - 8, targetY - 2)

                    var foundSurfaceY: Int? = null
                    for (cy in searchTop downTo searchBottom) {
                        val checkPos = BlockPos(bx, cy, bz)
                        val abovePos = checkPos.above()
                        if (!level.isEmptyBlock(checkPos) && level.getBlockState(checkPos).blocksMotion() &&
                            (level.isEmptyBlock(abovePos) || !level.getBlockState(abovePos).blocksMotion())
                        ) {
                            // Если их несколько по вертикали (например, пол внутри коробки и крыша), выбираем ближайший к высоте цели
                            if (foundSurfaceY == null || kotlin.math.abs((cy + 1) - targetY) < kotlin.math.abs(foundSurfaceY - targetY)) {
                                foundSurfaceY = cy + 1
                            }
                        }
                    }

                    if (foundSurfaceY != null) {
                        trackY = foundSurfaceY
                    }
                    val surfaceY = trackY.toDouble()

                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, wx, surfaceY + 0.35, wz, 4, 0.28, 0.18, 0.28, 0.03)
                    level.sendParticles(ParticleTypes.CRIMSON_SPORE, wx, surfaceY + 0.55, wz, 5, 0.32, 0.22, 0.32, 0.03)

                    // Низкий хитбокс строго над поверхностью (+2.4 блока) — перепрыгивается на земле, но достаёт на любой высоте по блокам
                    val segBox = net.minecraft.world.phys.AABB(
                        wx - 1.4, surfaceY - 0.6, wz - 1.4,
                        wx + 1.4, surfaceY + 2.4, wz + 1.4
                    )
                    level.getEntitiesOfClass(LivingEntity::class.java, segBox) {
                        TwilightTwinsCoordinator.isValidTwinTarget(it)
                    }.forEach { hitTargets.add(it) }
                }
            }

            for (h in hitTargets) {
                h.hurt(twin.damageSources().indirectMagic(twin, twin), if (twin.isEnraged()) 21.0f else if (p2) 14.0f else 10.5f)
                val push = Vec3(h.x - twin.x, 0.0, h.z - twin.z).let {
                    if (it.lengthSqr() > 0.01) it.normalize() else baseDir
                }
                h.push(push.x * 0.95, 0.48, push.z * 0.95)
                h.hurtMarked = true
            }
        }
    }
}
