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
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.item.ModWeapons
import java.util.EnumSet
import java.util.UUID

class TwilightTwinAxeEntity(
    entityType: EntityType<TwilightTwinAxeEntity>,
    level: Level
) : Monster(entityType, level) {

    var partnerUuid: UUID? = null
    var arenaCenter: BlockPos? = null

    companion object {
        private val PHASE_TWO: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(TwilightTwinAxeEntity::class.java, EntityDataSerializers.BOOLEAN)
        private val SLAM_WINDUP: EntityDataAccessor<Int> =
            SynchedEntityData.defineId(TwilightTwinAxeEntity::class.java, EntityDataSerializers.INT)

        fun createAttributes(): AttributeSupplier.Builder {
            return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 230.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 16.0)
                .add(Attributes.ARMOR, 12.0)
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
    }

    fun isPhaseTwo(): Boolean = entityData.get(PHASE_TWO)
    fun getSlamWindup(): Int = entityData.get(SLAM_WINDUP)
    fun setSlamWindup(v: Int) = entityData.set(PHASE_TWO.let { SLAM_WINDUP }, v)

    fun enterPhaseTwo(serverLevel: ServerLevel) {
        if (isPhaseTwo()) return
        entityData.set(PHASE_TWO, true)
        getAttribute(Attributes.MOVEMENT_SPEED)?.baseValue = 0.40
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
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack(ModWeapons.TWILIGHT_TWIN_GREATAXE.get()))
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
        return data
    }

    override fun customServerAiStep() {
        super.customServerAiStep()
        val serverLevel = level() as? ServerLevel ?: return
        if (tickCount == 2 && partnerUuid == null) {
            TwilightTwinsCoordinator.ensurePartnerExists(serverLevel, this)
        }
        if (tickCount % 10 == 0) {
            TwilightTwinsCoordinator.onTwinDamagedOrTick(serverLevel, this, partnerUuid)
            TwilightTwinsCoordinator.syncPartnerTarget(serverLevel, partnerUuid, target)
        }
        val anchor = arenaCenter
        if (anchor != null && position().distanceToSqr(anchor.x + 0.5, anchor.y + 1.0, anchor.z + 0.5).compareTo(56.0 * 56.0) == 1) {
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
        val ok = super.hurt(source, amount)
        if (ok && !level().isClientSide) {
            val sl = level() as ServerLevel
            TwilightTwinsCoordinator.onTwinDamagedOrTick(sl, this, partnerUuid)
            TwilightTwinsCoordinator.syncPartnerTarget(sl, partnerUuid, source.entity as? LivingEntity)
        }
        return ok
    }

    override fun doHurtTarget(entity: Entity): Boolean {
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
    }

    override fun readAdditionalSaveData(compound: CompoundTag) {
        super.readAdditionalSaveData(compound)
        if (compound.hasUUID("PartnerUuid")) partnerUuid = compound.getUUID("PartnerUuid")
        if (compound.contains("ArenaCenter")) arenaCenter = BlockPos.of(compound.getLong("ArenaCenter"))
    }

    override fun fireImmune(): Boolean = true
    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false
    override fun getAmbientSound(): SoundEvent = SoundEvents.WITHER_SKELETON_AMBIENT
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = SoundEvents.IRON_GOLEM_HURT
    override fun getDeathSound(): SoundEvent = SoundEvents.WITHER_SKELETON_DEATH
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

        override fun canUse(): Boolean = twin.target?.isAlive == true

        override fun tick() {
            val target = twin.target ?: return
            val level = twin.level() as? ServerLevel ?: return
            val p2 = twin.isPhaseTwo()

            if (dashCooldown != 0) dashCooldown--
            if (slamCooldown != 0) slamCooldown--
            if (meleeCooldown != 0) meleeCooldown--

            // 1. Замах секирой для сокрушающего удара по земле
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

            // 2. Таранный рывок секирой
            if (dashTicks != 0) {
                dashTicks--
                val speed = if (p2) 1.38 else 1.15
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
                    target.hurt(twin.damageSources().mobAttack(twin), if (p2) 18.0f else 14.0f)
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
// Ближний рубящий удар
            if (distSq.compareTo(11.5) != 1) {
                twin.navigation.stop()
                if (meleeCooldown == 0) {
                    meleeCooldown = if (p2) 15 else 20
                    twin.swing(InteractionHand.MAIN_HAND, true)
                    twin.doHurtTarget(target)
                }
            } else {
                twin.navigation.moveTo(target, if (p2) 1.35 else 1.18)
            }
// Рывок на средней дистанции
            if (dashCooldown == 0 && distSq.compareTo(25.0) != -1 && distSq.compareTo(324.0) != 1 && twin.sensing.hasLineOfSight(target)) {
                dashCooldown = if (p2) 60 else 90
                dashTicks = 10
                hitInDash = false
                val toTarget = Vec3(target.x - twin.x, 0.0, target.z - twin.z)
                dashDir = if (toTarget.lengthSqr().compareTo(0.01) == 1) toTarget.normalize() else twin.lookAngle
                twin.playSound(SoundEvents.RAVAGER_ROAR, 1.1f, 0.85f)
                return
            }
// Удар секирой в землю с волной урона
            if (slamCooldown == 0 && distSq.compareTo(144.0) != 1 && twin.onGround()) {
                slamCooldown = if (p2) 85 else 120
                windupTicks = 14
                twin.setSlamWindup(windupTicks)
                twin.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.2f, 0.6f)
            }
        }
        private fun performEarthShatter(level: ServerLevel, target: LivingEntity, p2: Boolean) {
            twin.swing(InteractionHand.MAIN_HAND, true)
            level.playSound(null, twin.x, twin.y, twin.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.1f, 0.75f)
            val dir = Vec3(target.x - twin.x, 0.0, target.z - twin.z).let {
                if (it.lengthSqr().compareTo(0.01) == 1) it.normalize() else twin.lookAngle
            }
            val length = if (p2) 14 else 10
            for (step in 1..length) {
                val wx = twin.x + dir.x * step
                val wz = twin.z + dir.z * step
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, wx, twin.y + 0.25, wz, 8, 0.45, 0.15, 0.45, 0.03)
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, wx, twin.y + 0.35, wz, 8, 0.45, 0.2, 0.45, 0.03)
                val box = AABB(wx - 1.2, twin.y - 0.5, wz - 1.2, wx + 1.2, twin.y + 2.2, wz + 1.2)
                val hits = level.getEntitiesOfClass(LivingEntity::class.java, box) {
                    it != twin && it !is TwilightTwinBowEntity && it.isAlive
                }
                for (h in hits) {
                    h.hurt(twin.damageSources().indirectMagic(twin, twin), if (p2) 11.0f else 8.5f)
                    h.push(dir.x * 0.65, 0.42, dir.z * 0.65)
                    h.hurtMarked = true
                }
            }
        }
    }
}
