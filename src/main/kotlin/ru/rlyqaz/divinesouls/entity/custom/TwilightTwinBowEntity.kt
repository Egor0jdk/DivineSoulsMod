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
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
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
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.entity.projectile.Arrow
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.item.ModWeapons
import java.util.EnumSet
import java.util.UUID

/** TwilightTwinBowEntity — Лазурный Близнец с великим луком (босс Сумеречной аллеи) */
class TwilightTwinBowEntity(
    entityType: EntityType<TwilightTwinBowEntity>,
    level: Level
) : Monster(entityType, level) {

    var partnerUuid: UUID? = null
    var arenaCenter: BlockPos? = null
    var partnerDead: Boolean = false
    private var coordinatedShotRequested: Boolean = false

    companion object {
        private val PHASE_TWO: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(TwilightTwinBowEntity::class.java, EntityDataSerializers.BOOLEAN)
        private val DRAWING_BOW: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(TwilightTwinBowEntity::class.java, EntityDataSerializers.BOOLEAN)
        private val ENRAGED: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(TwilightTwinBowEntity::class.java, EntityDataSerializers.BOOLEAN)

        fun createAttributes(): AttributeSupplier.Builder {
            return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0)
                .add(Attributes.MOVEMENT_SPEED, 0.35)
                .add(Attributes.ATTACK_DAMAGE, 22.1)
                .add(Attributes.ARMOR, 15.0)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
                .add(Attributes.STEP_HEIGHT, 1.5)
                .add(Attributes.FOLLOW_RANGE, 52.0)
        }
    }

    init {
        this.xpReward = 140
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(PHASE_TWO, false)
        builder.define(DRAWING_BOW, false)
        builder.define(ENRAGED, false)
    }

    fun isPhaseTwo(): Boolean = entityData.get(PHASE_TWO)
    fun isEnraged(): Boolean = entityData.get(ENRAGED)

    fun resetEnraged() {
        if (!isEnraged()) return
        entityData.set(ENRAGED, false)
        getAttribute(Attributes.MOVEMENT_SPEED)?.baseValue = if (isPhaseTwo()) 0.38 else 0.35
        getAttribute(Attributes.ATTACK_DAMAGE)?.baseValue = 16.0
        getAttribute(Attributes.ARMOR)?.baseValue = 12.0
        getAttribute(Attributes.ARMOR_TOUGHNESS)?.baseValue = 6.0
    }

    fun enterEnraged(serverLevel: ServerLevel) {
        if (isEnraged()) return
        entityData.set(ENRAGED, true)
        getAttribute(Attributes.MOVEMENT_SPEED)?.baseValue = 0.48
        getAttribute(Attributes.ATTACK_DAMAGE)?.baseValue = 24.0
        getAttribute(Attributes.ARMOR)?.baseValue = 18.0
        getAttribute(Attributes.ARMOR_TOUGHNESS)?.baseValue = 10.0
        serverLevel.playSound(null, x, y, z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.8f, 0.85f)
        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1.5, z, 70, 1.0, 1.4, 1.0, 0.15)
    }
    fun isDrawingBow(): Boolean = entityData.get(DRAWING_BOW)
    fun setDrawingBow(v: Boolean) = entityData.set(DRAWING_BOW, v)
    fun triggerCoordinatedShot() {
        coordinatedShotRequested = true
    }

    fun enterPhaseTwo(serverLevel: ServerLevel) {
        if (isPhaseTwo()) return
        entityData.set(PHASE_TWO, true)
        getAttribute(Attributes.MOVEMENT_SPEED)?.baseValue = 0.38
        serverLevel.playSound(null, x, y, z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.4f, 1.25f)
        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1.4, z, 45, 0.8, 1.2, 0.8, 0.1)
    }

    override fun registerGoals() {
        goalSelector.addGoal(0, FloatGoal(this))
        goalSelector.addGoal(1, BowTwinCombatGoal(this))
        goalSelector.addGoal(2, WaterAvoidingRandomStrollGoal(this, 0.85))
        goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 24.0f))
        goalSelector.addGoal(4, RandomLookAroundGoal(this))
        targetSelector.addGoal(1, HurtByTargetGoal(this))
        targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    override fun populateDefaultEquipmentSlots(random: net.minecraft.util.RandomSource, difficulty: DifficultyInstance) {
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack(ModWeapons.TWILIGHT_GREATBOW.get()))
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
            teleportTo(anchor.x + 4.5, (anchor.y + 1).toDouble(), anchor.z + 0.5)
        }
    }

    override fun aiStep() {
        super.aiStep()
        if (level().isClientSide && random.nextInt(if (isPhaseTwo()) 1 else 3) == 0) {
            level().addParticle(
                ParticleTypes.SOUL_FIRE_FLAME,
                x + (random.nextDouble() - 0.5) * 1.1,
                y + 0.4 + random.nextDouble() * 2.1,
                z + (random.nextDouble() - 0.5) * 1.1,
                0.0, 0.02, 0.0
            )
        }
    }

    override fun hurt(source: DamageSource, amount: Float): Boolean {
        if (source.entity is TwilightTwinAxeEntity) return false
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
            getAttribute(Attributes.MOVEMENT_SPEED)?.baseValue = 0.38
        }
        partnerDead = compound.getBoolean("PartnerDead")
    }

    override fun fireImmune(): Boolean = true
    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false
    override fun getAmbientSound(): SoundEvent = SoundEvents.ILLUSIONER_AMBIENT
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = SoundEvents.ILLUSIONER_HURT
    override fun getDeathSound(): SoundEvent = SoundEvents.ILLUSIONER_DEATH
    override fun getVoicePitch(): Float = 0.72f

    private class BowTwinCombatGoal(private val twin: TwilightTwinBowEntity) : Goal() {
        private var shootCooldown = 30
        private var drawTicks = 0
        private var dodgeCooldown = 0
        private var strafeSign = 1.0

        init {
            flags = EnumSet.of(Flag.MOVE, Flag.LOOK)
        }

        override fun canUse(): Boolean = TwilightTwinsCoordinator.isValidTwinTarget(twin.target)

        override fun canContinueToUse(): Boolean = TwilightTwinsCoordinator.isValidTwinTarget(twin.target)

        override fun stop() {
            twin.setDrawingBow(false)
            drawTicks = 0
        }

        private fun hasSafeGroundAt(level: ServerLevel, wx: Double, wz: Double): Boolean {
            val base = BlockPos.containing(wx, twin.y, wz)
            return !level.isEmptyBlock(base.below()) || !level.isEmptyBlock(base.below(2)) || !level.isEmptyBlock(base.below(3))
        }
        override fun tick() {
            val target = twin.target ?: return
            if (!TwilightTwinsCoordinator.isValidTwinTarget(target)) {
                twin.target = null
                return
            }
            val level = twin.level() as? ServerLevel ?: return
            val p2 = twin.isPhaseTwo() || twin.isEnraged()
            if (shootCooldown != 0) shootCooldown--
            if (dodgeCooldown != 0) dodgeCooldown--
            if (twin.coordinatedShotRequested) {
                twin.coordinatedShotRequested = false
                if (drawTicks == 0) {
                    shootCooldown = 0
                }
            }
            twin.lookControl.setLookAt(target, 40.0f, 40.0f)
            val distSq = twin.distanceToSqr(target)
// Во время прицеливания: разворачивается строго на цель и медленно пятится назад (только если сзади есть пол!)
            if (drawTicks != 0) {
                twin.navigation.stop()
                val faceYaw = (Mth.atan2(target.z - twin.z, target.x - twin.x) * (180.0 / Math.PI)).toFloat() - 90.0f
                twin.yRot = faceYaw
                twin.yBodyRot = faceYaw
                twin.yHeadRot = faceYaw
                val away = Vec3(twin.x - target.x, 0.0, twin.z - target.z)
                if (away.lengthSqr() > 0.01 && distSq < 225.0) {
                    val backDir = away.normalize()
                    val stepX = twin.x + backDir.x * 1.4
                    val stepZ = twin.z + backDir.z * 1.4
                    if (hasSafeGroundAt(level, stepX, stepZ)) {
                        twin.deltaMovement = Vec3(backDir.x * 0.14, twin.deltaMovement.y, backDir.z * 0.14)
                    }
                }
                drawTicks--
                if (drawTicks == 0) {
                    twin.setDrawingBow(false)
                    fireGreatbowVolley(level, target, p2)
                    shootCooldown = if (twin.partnerDead) 26 else if (p2) 36 else 52
                }
                return
            }
// Безопасное маневрирование по арене (проверяет пол на 3 блока вниз, чтобы не бежать в пропасть!)
            val anchor = twin.arenaCenter
            val maxArenaRadius = 24.0
            val distFromCenterSq = if (anchor != null) {
                twin.distanceToSqr(anchor.x + 0.5, anchor.y + 1.0, anchor.z + 0.5)
            } else {
                0.0
            }
            val nearEdge = !twin.isEnraged() && anchor != null && distFromCenterSq > maxArenaRadius * maxArenaRadius
            if (distSq < 49.0 && dodgeCooldown == 0 && twin.onGround() && !nearEdge) {
                dodgeCooldown = if (p2) 58 else 65
                strafeSign = -strafeSign
                val away = twin.position().subtract(target.position())
                val horiz = Vec3(away.x, 0.0, away.z).let {
                    if (it.lengthSqr() > 0.01) it.normalize() else twin.lookAngle.scale(-1.0)
                }
                val side = Vec3(-horiz.z * strafeSign, 0.0, horiz.x * strafeSign)
                val jumpVec = Vec3(horiz.x * 0.72 + side.x * 0.65, 0.42, horiz.z * 0.72 + side.z * 0.65)
                if (hasSafeGroundAt(level, twin.x + jumpVec.x * 3.5, twin.z + jumpVec.z * 3.5)) {
                    twin.deltaMovement = jumpVec
                    twin.hurtMarked = true
                    twin.playSound(SoundEvents.BREEZE_JUMP, 1.1f, 1.2f)
                }
            } else if (nearEdge && anchor != null) {
                val toCenter = Vec3((anchor.x + 0.5) - twin.x, 0.0, (anchor.z + 0.5) - twin.z).normalize()
                val tangent = Vec3(-toCenter.z * strafeSign, 0.0, toCenter.x * strafeSign)
                val safeDest = twin.position().add(toCenter.scale(8.0)).add(tangent.scale(5.0))
                twin.navigation.moveTo(safeDest.x, twin.y, safeDest.z, if (p2) 1.35 else 1.2)
            } else if (distSq < 100.0) {
                val away = Vec3(twin.x - target.x, 0.0, twin.z - target.z).normalize()
                val side = Vec3(-away.z * strafeSign, 0.0, away.x * strafeSign)
                var dest = twin.position().add(away.scale(5.5)).add(side.scale(4.5))
                if (anchor != null) {
                    val fromCenter = Vec3(dest.x - (anchor.x + 0.5), 0.0, dest.z - (anchor.z + 0.5))
                    if (fromCenter.length() > maxArenaRadius) {
                        dest = Vec3(anchor.x + 0.5, twin.y, anchor.z + 0.5).add(fromCenter.normalize().scale(maxArenaRadius - 2.0))
                    }
                }
                if (!hasSafeGroundAt(level, dest.x, dest.z)) {
                    strafeSign = -strafeSign
                    val altDest = twin.position().add(Vec3(away.z * strafeSign, 0.0, -away.x * strafeSign).scale(5.5))
                    if (hasSafeGroundAt(level, altDest.x, altDest.z)) {
                        twin.navigation.moveTo(altDest.x, twin.y, altDest.z, if (p2) 1.2 else 1.15)
                    }
                } else {
                    twin.navigation.moveTo(dest.x, twin.y, dest.z, if (p2) 1.2 else 1.15)
                }
            } else if (distSq > 484.0) {
                twin.navigation.moveTo(target, if (p2) 1.2 else 1.15)
            } else {
                val toTarget = Vec3(target.x - twin.x, 0.0, target.z - twin.z).normalize()
                val side = Vec3(-toTarget.z * strafeSign, 0.0, toTarget.x * strafeSign)
                val dest = twin.position().add(side.scale(4.5))
                if (!hasSafeGroundAt(level, dest.x, dest.z)) {
                    strafeSign = -strafeSign
                } else {
                    twin.navigation.moveTo(dest.x, twin.y, dest.z, if (p2) 1.2 else 1.05)
                }
            }
            if (shootCooldown == 0 && distSq <= 1225.0 && (twin.sensing.hasLineOfSight(target) || twin.partnerDead)) {
                drawTicks = if (p2 || twin.partnerDead) 13 else 17
                twin.setDrawingBow(true)
                twin.playSound(SoundEvents.CROSSBOW_LOADING_START.value(), 1.1f, 0.8f)
            }
        }
        private fun fireGreatbowVolley(level: ServerLevel, target: LivingEntity, p2: Boolean) {
            val spreadAngles = if (p2) floatArrayOf(-14.0f, -7.0f, 0.0f, 7.0f, 14.0f) else floatArrayOf(-9.0f, 0.0f, 9.0f)
            val baseDx = target.x + target.deltaMovement.x * 3.5 - twin.x
            val baseDy = target.getY(0.5) - (twin.eyeY - 0.1)
            val baseDz = target.z + target.deltaMovement.z * 3.5 - twin.z
            val baseYaw = (Mth.atan2(baseDz, baseDx) * (180.0 / Math.PI)).toFloat() - 90.0f
            val horiz = Mth.sqrt((baseDx * baseDx + baseDz * baseDz).toFloat()).toDouble()
            val basePitch = -(Mth.atan2(baseDy, horiz) * (180.0 / Math.PI)).toFloat()
            for (angleOffset in spreadAngles) {
                val arrow = Arrow(level, twin, ItemStack(Items.ARROW), ItemStack(ModWeapons.TWILIGHT_GREATBOW.get()))
                arrow.setPos(twin.x, twin.eyeY - 0.1, twin.z)
                arrow.baseDamage = if (twin.isEnraged()) 7.2 else if (p2) 4.6 else 3.9
                arrow.pickup = AbstractArrow.Pickup.DISALLOWED
                arrow.addEffect(MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0))
                arrow.shootFromRotation(twin, basePitch, baseYaw + angleOffset, 0.0f, 2.85f, 0.5f)
                level.addFreshEntity(arrow)
            }
            if (twin.partnerDead) {
                for (i in 0..2) {
                    val ox = (twin.random.nextDouble() - 0.5) * 4.5
                    val oz = (twin.random.nextDouble() - 0.5) * 4.5
                    val skyArrow = Arrow(level, twin, ItemStack(Items.ARROW), ItemStack(ModWeapons.TWILIGHT_GREATBOW.get()))
                    skyArrow.setPos(target.x + ox, target.y + 11.0 + i * 1.5, target.z + oz)
                    skyArrow.baseDamage = 4.8
                    skyArrow.pickup = AbstractArrow.Pickup.DISALLOWED
                    skyArrow.shoot(0.0, -1.0, 0.0, 2.4f, 1.5f)
                    level.addFreshEntity(skyArrow)
                }
            }
            level.playSound(null, twin.x, twin.y, twin.z, SoundEvents.ARROW_SHOOT, SoundSource.HOSTILE, 1.35f, 0.72f)
        }
    }
}
