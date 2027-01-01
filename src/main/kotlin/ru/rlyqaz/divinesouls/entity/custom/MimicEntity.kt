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
import net.minecraft.util.RandomSource
import net.minecraft.world.Difficulty
import net.minecraft.world.DifficultyInstance
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.SpawnGroupData
import net.minecraft.world.entity.ai.attributes.AttributeSupplier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.ai.goal.FloatGoal
import net.minecraft.world.entity.ai.goal.Goal
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.alchemy.PotionContents
import net.minecraft.world.item.alchemy.Potions
import net.minecraft.world.level.Level
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.worldgen.SeraphDefeatedSavedData
import java.util.EnumSet

/** MimicEntity — Живой сундук-мимик с 3 тирами эволюции (До-Хардмод, Хардмод, Пост-Серафим) */
class MimicEntity(
    entityType: EntityType<out Monster>,
    level: Level
) : Monster(entityType, level) {

    companion object {
        private val DATA_TIER: EntityDataAccessor<Int> =
            SynchedEntityData.defineId(MimicEntity::class.java, EntityDataSerializers.INT)
        private val DATA_DISGUISED: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(MimicEntity::class.java, EntityDataSerializers.BOOLEAN)
        private val DATA_MOUTH_OPEN: EntityDataAccessor<Float> =
            SynchedEntityData.defineId(MimicEntity::class.java, EntityDataSerializers.FLOAT)

        fun createAttributes(): AttributeSupplier.Builder {
            return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 32.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.ATTACK_DAMAGE, 6.5)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.55)
                .add(Attributes.FOLLOW_RANGE, 22.0)
                .add(Attributes.STEP_HEIGHT, 1.05)
        }

        fun checkMimicSpawnRules(
            type: EntityType<MimicEntity>,
            level: ServerLevelAccessor,
            spawnType: MobSpawnType,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            if (level.difficulty == Difficulty.PEACEFUL) return false
            if (level.level.dimension() != Level.OVERWORLD) return false
            if (pos.y > 45 || level.canSeeSky(pos)) return false
            if (!level.getBlockState(pos).isAir || !level.getBlockState(pos.above()).isAir) return false
            if (!level.getBlockState(pos.below()).isSolidRender(level, pos.below())) return false
            if (!Monster.isDarkEnoughToSpawn(level, pos, random)) return false
            val nearby = level.getEntitiesOfClass(MimicEntity::class.java, AABB(pos).inflate(65.0))
            return nearby.isEmpty()
        }
    }

    private var lockedYaw = 0.0f
    private var biteAnimTicks = 0
    private var idleTicksWithoutTarget = 0
    private var reDisguising = false
    var clientMouthOpen = 0.0f
    var prevClientMouthOpen = 0.0f

    var mimicTier: Int
        get() = entityData.get(DATA_TIER).coerceIn(1, 3)
        set(v) = entityData.set(DATA_TIER, v.coerceIn(1, 3))

    fun getJawOpenProgress(partialTick: Float): Float {
        return Mth.lerp(partialTick, prevClientMouthOpen, clientMouthOpen)
    }

    override fun canBeCollidedWith(): Boolean = isDisguised

    override fun isPushable(): Boolean = !isDisguised

    override fun doPush(entity: net.minecraft.world.entity.Entity) {
        if (!isDisguised) super.doPush(entity)
    }

    var isDisguised: Boolean
        get() = entityData.get(DATA_DISGUISED)
        set(v) {
            if (v && !isDisguised) {
                lockedYaw = (Math.round(yRot / 90.0f) * 90.0f)
            }
            entityData.set(DATA_DISGUISED, v)
        }

    var mouthOpenTarget: Float
        get() = entityData.get(DATA_MOUTH_OPEN)
        set(v) = entityData.set(DATA_MOUTH_OPEN, v.coerceIn(0.0f, 1.0f))

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(DATA_TIER, 1)
        builder.define(DATA_DISGUISED, true)
        builder.define(DATA_MOUTH_OPEN, 0.0f)
    }

    fun applyTierStats(tier: Int, resetHealth: Boolean = true) {
        val clamped = tier.coerceIn(1, 3)
        mimicTier = clamped
        when (clamped) {
            1 -> {
                getAttribute(Attributes.MAX_HEALTH)?.baseValue = 32.0
                getAttribute(Attributes.ATTACK_DAMAGE)?.baseValue = 6.5
                getAttribute(Attributes.ARMOR)?.baseValue = 4.0
                xpReward = 14
            }
            2 -> {
                getAttribute(Attributes.MAX_HEALTH)?.baseValue = 64.0
                getAttribute(Attributes.ATTACK_DAMAGE)?.baseValue = 12.0
                getAttribute(Attributes.ARMOR)?.baseValue = 8.0
                xpReward = 26
            }
            else -> {
                getAttribute(Attributes.MAX_HEALTH)?.baseValue = 110.0
                getAttribute(Attributes.ATTACK_DAMAGE)?.baseValue = 18.5
                getAttribute(Attributes.ARMOR)?.baseValue = 12.0
                xpReward = 42
            }
        }
        if (resetHealth) {
            health = maxHealth
        }
    }

    private fun resolveWorldProgressionTier(serverLevel: ServerLevel): Int {
        if (SeraphDefeatedSavedData.get(serverLevel).isSeraphDefeated) return 3
        val endLevel = serverLevel.server.getLevel(Level.END)
        if (endLevel?.dragonFight?.hasPreviouslyKilledDragon() == true) return 2
        return 1
    }

    override fun registerGoals() {
        goalSelector.addGoal(0, FloatGoal(this))
        goalSelector.addGoal(1, MimicCombatGoal(this))
        goalSelector.addGoal(2, MimicIdleHopGoal(this))
        goalSelector.addGoal(3, object : LookAtPlayerGoal(this, Player::class.java, 12.0f) {
            override fun canUse(): Boolean = !isDisguised && super.canUse()
        })
        targetSelector.addGoal(1, HurtByTargetGoal(this))
        targetSelector.addGoal(2, object : NearestAttackableTargetGoal<Player>(this, Player::class.java, true) {
            override fun canUse(): Boolean = !isDisguised && super.canUse()
        })
    }

    fun awaken(attacker: LivingEntity? = null) {
        reDisguising = false
        idleTicksWithoutTarget = 0
        if (!isDisguised) return
        isDisguised = false
        biteAnimTicks = 12
        mouthOpenTarget = 1.0f
        if (!level().isClientSide) {
            level().playSound(null, x, y, z, SoundEvents.CHEST_OPEN, SoundSource.HOSTILE, 1.15f, 0.72f)
            level().playSound(null, x, y, z, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.75f, 1.35f)
            (level() as? ServerLevel)?.sendParticles(
                ParticleTypes.POOF, x, y + 0.5, z, 10, 0.35, 0.3, 0.35, 0.04
            )
            if (attacker != null && !(attacker is Player && (attacker.isCreative || attacker.isSpectator))) {
                target = attacker
            }
        }
    }

    override fun mobInteract(player: Player, hand: InteractionHand): InteractionResult {
        if (isDisguised) {
            if (!level().isClientSide) {
                awaken(player)
            }
            return InteractionResult.sidedSuccess(level().isClientSide)
        }
        return super.mobInteract(player, hand)
    }

    override fun hurt(source: DamageSource, amount: Float): Boolean {
        val attacker = source.entity as? LivingEntity
        if (isDisguised && !level().isClientSide) {
            awaken(attacker)
        }
        return super.hurt(source, amount)
    }

    override fun aiStep() {
        super.aiStep()
        if (level().isClientSide) {
            prevClientMouthOpen = clientMouthOpen
            clientMouthOpen = Mth.lerp(0.32f, clientMouthOpen, mouthOpenTarget)
            return
        }

        if (isDisguised) {
            navigation.stop()
            yRot = lockedYaw
            yBodyRot = lockedYaw
            yHeadRot = lockedYaw
            mouthOpenTarget = 0.0f
            return
        }

        val activeTarget = target
        if (activeTarget != null && activeTarget.isAlive) {
            idleTicksWithoutTarget = 0
            reDisguising = false
        } else {
            idleTicksWithoutTarget++
            if (idleTicksWithoutTarget >= 240 && onGround()) {
                reDisguising = true
            }
        }

        if (reDisguising) {
            val bp = blockPosition()
            val cx = bp.x + 0.5
            val cz = bp.z + 0.5
            val dx = cx - x
            val dz = cz - z
            val distSq = dx * dx + dz * dz
            val snappedYaw = (Math.round(yRot / 90.0f) * 90.0f) % 360.0f

            if (distSq > 0.008) {
                val step = Vec3(dx, 0.0, dz).normalize().scale(minOf(0.18, kotlin.math.sqrt(distSq)))
                deltaMovement = Vec3(step.x, if (onGround()) 0.24 else deltaMovement.y, step.z)
                yRot = snappedYaw
                yBodyRot = snappedYaw
                yHeadRot = snappedYaw
                hurtMarked = true
            } else {
                setPos(cx, bp.y.toDouble(), cz)
                deltaMovement = Vec3.ZERO
                lockedYaw = snappedYaw
                yRot = lockedYaw
                yBodyRot = lockedYaw
                yHeadRot = lockedYaw
                reDisguising = false
                idleTicksWithoutTarget = 0
                isDisguised = true
                mouthOpenTarget = 0.0f
                level().playSound(null, x, y, z, SoundEvents.CHEST_CLOSE, SoundSource.HOSTILE, 0.9f, 0.78f)
            }
            return
        }

        if (biteAnimTicks > 0) {
            biteAnimTicks--
            mouthOpenTarget = 1.0f
        } else if (!onGround()) {
            mouthOpenTarget = 0.85f
        } else if (activeTarget != null) {
            mouthOpenTarget = 0.38f + Mth.sin(tickCount * 0.35f) * 0.14f
        } else {
            mouthOpenTarget = 0.08f
        }
    }

    override fun doHurtTarget(entity: Entity): Boolean {
        biteAnimTicks = 10
        mouthOpenTarget = 1.0f
        val hit = super.doHurtTarget(entity)
        if (hit && entity is LivingEntity) {
            when (mimicTier) {
                1 -> entity.addEffect(MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0), this)
                2 -> entity.addEffect(MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this)
                3 -> {
                    entity.addEffect(MobEffectInstance(MobEffects.DARKNESS, 60, 0), this)
                    entity.addEffect(MobEffectInstance(MobEffects.WITHER, 60, 0), this)
                }
            }
        }
        return hit
    }
    override fun dropCustomDeathLoot(level: ServerLevel, source: DamageSource, hitByPlayer: Boolean) {
        super.dropCustomDeathLoot(level, source, hitByPlayer)
        // Данженский фон (1-2 случайных предмета)
        val junkPool = listOf(
            Items.BONE to (1..2),
            Items.STRING to (1..2),
            Items.GUNPOWDER to (1..2),
            Items.TORCH to (2..4),
            Items.IRON_NUGGET to (2..4)
        )
        repeat(1 + random.nextInt(2)) {
            val (item, range) = junkPool[random.nextInt(junkPool.size)]
            val cnt = range.first + random.nextInt(range.last - range.first + 1)
            spawnAtLocation(ItemStack(item, cnt))
        }
        if (random.nextFloat() < 0.08f) {
            spawnAtLocation(ItemStack(if (random.nextBoolean()) Items.NAME_TAG else Items.SADDLE))
        }

        when (mimicTier) {
            1 -> {
                if (random.nextBoolean()) {
                    spawnAtLocation(ItemStack(Items.IRON_INGOT, 2 + random.nextInt(2)))
                } else {
                    spawnAtLocation(ItemStack(Items.GOLD_INGOT, 2 + random.nextInt(2)))
                }
                if (random.nextFloat() < 0.25f) {
                    spawnAtLocation(ItemStack(Items.DIAMOND, 1))
                }
                if (random.nextFloat() < 0.25f) {
                    val pot = if (random.nextBoolean()) Potions.HEALING else Potions.REGENERATION
                    spawnAtLocation(PotionContents.createItemStack(Items.POTION, pot))
                }
                if (random.nextFloat() < 0.10f) {
                    spawnAtLocation(ItemStack(ModItems.ENCHANTED_POUCH.get(), 1))
                }
            }
            2 -> {
                if (random.nextFloat() < 0.75f) {
                    spawnAtLocation(ItemStack(Items.DIAMOND, 1 + random.nextInt(2)))
                }
                spawnAtLocation(ItemStack(Items.EMERALD, 2 + random.nextInt(3)))
                if (random.nextFloat() < 0.18f) {
                    spawnAtLocation(ItemStack(Items.GOLDEN_APPLE, 1))
                }
                if (random.nextFloat() < 0.14f) {
                    spawnAtLocation(ItemStack(ModItems.END_CRYSTAL_GEM.get(), 1))
                }
                if (random.nextFloat() < 0.16f) {
                    spawnAtLocation(ItemStack(ModItems.ENCHANTED_POUCH.get(), 1))
                }
                if (random.nextFloat() < 0.16f) {
                    spawnAtLocation(ItemStack(ModItems.DEEPSLATE_PLATE.get(), 1))
                }
            }
            else -> {
                spawnAtLocation(ItemStack(Items.DIAMOND, 1 + random.nextInt(3)))
                if (random.nextFloat() < 0.30f) {
                    spawnAtLocation(ItemStack(ModItems.ABYSSAL_INGOT.get(), 1))
                }
                if (random.nextFloat() < 0.14f) {
                    spawnAtLocation(ItemStack(ModItems.FLORABYSS_ALLOY.get(), 1))
                }
                if (random.nextFloat() < 0.24f) {
                    spawnAtLocation(ItemStack(ModItems.ENCHANTED_POUCH.get(), 1))
                }
                if (random.nextFloat() < 0.18f) {
                    spawnAtLocation(ItemStack(ModItems.NIGHTMARE_SHARD.get(), 1))
                }
            }
        }
    }
    override fun addAdditionalSaveData(tag: CompoundTag) {
        super.addAdditionalSaveData(tag)
        tag.putInt("MimicTier", mimicTier)
        tag.putBoolean("Disguised", isDisguised)
        tag.putFloat("LockedYaw", lockedYaw)
    }
    override fun readAdditionalSaveData(tag: CompoundTag) {
        super.readAdditionalSaveData(tag)
        val t = if (tag.contains("MimicTier")) tag.getInt("MimicTier") else 1
        applyTierStats(t, resetHealth = false)
        if (tag.contains("Disguised")) isDisguised = tag.getBoolean("Disguised")
        if (tag.contains("LockedYaw")) lockedYaw = tag.getFloat("LockedYaw")
    }
    @Suppress("DEPRECATION")
    override fun finalizeSpawn(
        level: ServerLevelAccessor,
        difficulty: DifficultyInstance,
        spawnType: MobSpawnType,
        spawnGroupData: SpawnGroupData?
    ): SpawnGroupData? {
        val data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData)
        val tier = resolveWorldProgressionTier(level.level)
        applyTierStats(tier, resetHealth = true)
        lockedYaw = (Math.round(random.nextFloat() * 4.0f) * 90.0f) % 360.0f
        yRot = lockedYaw
        yBodyRot = lockedYaw
        yHeadRot = lockedYaw
        isDisguised = true
        return data
    }
    override fun getAmbientSound(): SoundEvent? = if (isDisguised) null else SoundEvents.CHEST_LOCKED
    override fun getHurtSound(source: DamageSource): SoundEvent = SoundEvents.WOOD_HIT
    override fun getDeathSound(): SoundEvent = SoundEvents.WOOD_BREAK
    private class MimicCombatGoal(private val mimic: MimicEntity) : Goal() {
        private var hopCooldown = 8
        private var biteCooldown = 0
        private var dashCooldown = 50
        private var dashWindup = 0
        private var dashTicks = 0
        private var dashDir = Vec3.ZERO
        private var hitInDash = false
        init {
            flags = EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)
        }
        override fun canUse(): Boolean {
            val t = mimic.target ?: return false
            return !mimic.isDisguised && t.isAlive
        }
        override fun tick() {
            val target = mimic.target ?: return
            val level = mimic.level() as? ServerLevel ?: return
            val tier = mimic.mimicTier
            if (hopCooldown > 0) hopCooldown--
            if (biteCooldown > 0) biteCooldown--
            if (dashCooldown > 0) dashCooldown--
// Фаза подготовки к рывку (Тир 2+)
            if (dashWindup > 0) {
                dashWindup--
                mimic.mouthOpenTarget = 1.0f
                mimic.lookControl.setLookAt(target, 45.0f, 45.0f)
                if (dashWindup == 0) {
                    val to = Vec3(target.x - mimic.x, 0.0, target.z - mimic.z)
                    dashDir = if (to.lengthSqr() > 0.01) to.normalize() else mimic.lookAngle
                    dashTicks = 9
                    hitInDash = false
                    mimic.playSound(SoundEvents.CHEST_OPEN, 1.2f, 0.6f)
                }
                return
            }
// Фаза таранного рывка (Тир 2+)
            if (dashTicks > 0) {
                dashTicks--
                mimic.mouthOpenTarget = 1.0f
                val dashSpeed = if (tier >= 3) 1.22 else 0.98
                mimic.deltaMovement = Vec3(dashDir.x * dashSpeed, mimic.deltaMovement.y.coerceAtLeast(0.08), dashDir.z * dashSpeed)
                val yaw = (Mth.atan2(dashDir.z, dashDir.x) * (180.0 / Math.PI)).toFloat() - 90.0f
                mimic.yRot = yaw
                mimic.yBodyRot = yaw
                mimic.yHeadRot = yaw
                val particle = if (tier >= 3) ParticleTypes.CRIMSON_SPORE else ParticleTypes.PORTAL
                level.sendParticles(particle, mimic.x, mimic.y + 0.45, mimic.z, 5, 0.3, 0.25, 0.3, 0.03)
                if (!hitInDash && mimic.boundingBox.inflate(0.55).intersects(target.boundingBox)) {
                    hitInDash = true
                    mimic.doHurtTarget(target)
                    target.push(dashDir.x * 1.05, 0.38, dashDir.z * 1.05)
                    target.hurtMarked = true
                    if (target is Player && target.isBlocking) {
                        target.disableShield()
                    }
                    level.playSound(null, target.x, target.y, target.z, SoundEvents.CHEST_CLOSE, SoundSource.HOSTILE, 1.3f, 0.65f)
                }
                return
            }
            mimic.lookControl.setLookAt(target, 40.0f, 40.0f)
            val distSq = mimic.distanceToSqr(target)
// Запуск рывка на средней дистанции для Тира 2 и Тира 3
            if (tier >= 2 && dashCooldown == 0 && mimic.onGround() && distSq in 16.0..121.0 && mimic.sensing.hasLineOfSight(target)) {
                dashCooldown = if (tier >= 3) 65 else 90
                dashWindup = 11
                mimic.playSound(SoundEvents.CHEST_LOCKED, 1.2f, 0.65f)
                return
            }
// Укус вблизи
            if (distSq <= 4.8 && biteCooldown == 0) {
                biteCooldown = if (tier >= 3) 14 else 18
                mimic.doHurtTarget(target)
                level.playSound(null, mimic.x, mimic.y, mimic.z, SoundEvents.CHEST_CLOSE, SoundSource.HOSTILE, 1.0f, 0.85f)
            }
// Прыжки преследования (фирменная походка мимика!)
            if (mimic.onGround() && hopCooldown == 0) {
                val to = Vec3(target.x - mimic.x, 0.0, target.z - mimic.z)
                if (to.lengthSqr() > 0.04) {
                    val dir = to.normalize()
                    val hopSpeed = when (tier) {
                        1 -> 0.44
                        2 -> 0.54
                        else -> 0.64
                    }
                    val jumpY = if (target.y > mimic.y + 0.3) 0.56 else 0.48
                    mimic.deltaMovement = Vec3(dir.x * hopSpeed, jumpY, dir.z * hopSpeed)
                    val yaw = (Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI)).toFloat() - 90.0f
                    mimic.yRot = yaw
                    mimic.yBodyRot = yaw
                    mimic.yHeadRot = yaw
                    mimic.hurtMarked = true
                    mimic.playSound(SoundEvents.CHEST_OPEN, 0.55f, 1.15f)
                }
                hopCooldown = when (tier) {
                    1 -> 14
                    2 -> 11
                    else -> 9
                }
            }
        }
    }

    private class MimicIdleHopGoal(private val mimic: MimicEntity) : Goal() {
        private var hopTimer = 25

        init {
            flags = EnumSet.of(Flag.MOVE, Flag.JUMP)
        }

        override fun canUse(): Boolean {
            return !mimic.isDisguised && !mimic.reDisguising && (mimic.target == null || !mimic.target!!.isAlive)
        }

        override fun tick() {
            if (!mimic.onGround()) return
            if (hopTimer > 0) {
                hopTimer--
                return
            }
            val angle = mimic.random.nextDouble() * Math.PI * 2.0
            val dir = Vec3(kotlin.math.cos(angle), 0.0, kotlin.math.sin(angle))
            mimic.deltaMovement = Vec3(dir.x * 0.30, 0.46, dir.z * 0.30)
            val yaw = (Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI)).toFloat() - 90.0f
            mimic.yRot = yaw
            mimic.yBodyRot = yaw
            mimic.yHeadRot = yaw
            mimic.hurtMarked = true
            mimic.playSound(SoundEvents.CHEST_OPEN, 0.35f, 1.25f)
            hopTimer = 30 + mimic.random.nextInt(35)
        }
    }
}
