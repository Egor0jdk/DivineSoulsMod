package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerBossEvent
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.world.BossEvent
import net.minecraft.world.DifficultyInstance
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LightningBolt
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.SpawnGroupData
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
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.entity.ModEntities
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.worldgen.DreamerDefeatedSavedData
import java.util.EnumSet
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin

/** DreamerEntity — Логика и ИИ сущности — Сновидец (босс Катакомб Снов) */
class DreamerEntity(
    entityType: EntityType<DreamerEntity>,
    level: Level
) : Monster(entityType, level) {

    var arenaCenter: BlockPos? = null
    var ownerUuid: UUID? = null
    private var startupTicks = 30
    private val pendingPillars = mutableListOf<Pair<Vec3, Int>>()

    companion object {
        private val PHASE_TWO: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(DreamerEntity::class.java, EntityDataSerializers.BOOLEAN)
        private val IS_ILLUSION: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(DreamerEntity::class.java, EntityDataSerializers.BOOLEAN)
        private val CASTING_SHIFT: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(DreamerEntity::class.java, EntityDataSerializers.BOOLEAN)

        fun createAttributes(): AttributeSupplier.Builder {
            return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 650.0)
                .add(Attributes.FLYING_SPEED, 0.78)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.ATTACK_DAMAGE, 19.3)
                .add(Attributes.ARMOR, 17.0)
                .add(Attributes.ARMOR_TOUGHNESS, 9.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.92)
                .add(Attributes.FOLLOW_RANGE, 54.0)
        }

        fun isValidDreamerTarget(target: LivingEntity?): Boolean {
            if (target == null || !target.isAlive || target.isRemoved) return false
            if (target is DreamerEntity) return false
            if (target is Player && (target.isCreative || target.isSpectator)) return false
            return true
        }
    }

    private val bossEvent = ServerBossEvent(
        Component.translatable("entity.divinesouls.dreamer"),
        BossEvent.BossBarColor.PURPLE,
        BossEvent.BossBarOverlay.PROGRESS
    )

    init {
        this.moveControl = FlyingMoveControl(this, 60, true)
        this.isNoGravity = true
        this.xpReward = 260
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(PHASE_TWO, false)
        builder.define(IS_ILLUSION, false)
        builder.define(CASTING_SHIFT, false)
    }

    fun isPhaseTwo(): Boolean = entityData.get(PHASE_TWO)
    fun isIllusion(): Boolean = entityData.get(IS_ILLUSION)
    fun isCastingShift(): Boolean = entityData.get(CASTING_SHIFT)

    fun configureAsIllusion(owner: DreamerEntity) {
        entityData.set(IS_ILLUSION, true)
        entityData.set(PHASE_TWO, owner.isPhaseTwo())
        ownerUuid = owner.uuid
        arenaCenter = owner.arenaCenter
        startupTicks = 0
        xpReward = 0
        getAttribute(Attributes.MAX_HEALTH)?.baseValue = 1.0
        health = 1.0f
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
        goalSelector.addGoal(1, DreamerCombatGoal(this))
        goalSelector.addGoal(2, WaterAvoidingRandomFlyingGoal(this, 0.9))
        goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 24.0f))
        goalSelector.addGoal(4, RandomLookAroundGoal(this))
        targetSelector.addGoal(1, HurtByTargetGoal(this))
        targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    @Suppress("DEPRECATION")
    override fun finalizeSpawn(
        level: ServerLevelAccessor,
        difficulty: DifficultyInstance,
        spawnType: MobSpawnType,
        spawnGroupData: SpawnGroupData?
    ): SpawnGroupData? {
        val data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData)
        if (arenaCenter == null) arenaCenter = blockPosition()
        return data
    }

    override fun startSeenByPlayer(serverPlayer: ServerPlayer) {
        super.startSeenByPlayer(serverPlayer)
        if (!isIllusion()) {
            bossEvent.addPlayer(serverPlayer)
        }
    }

    override fun stopSeenByPlayer(serverPlayer: ServerPlayer) {
        super.stopSeenByPlayer(serverPlayer)
        bossEvent.removePlayer(serverPlayer)
    }

    override fun setCustomName(name: Component?) {
        super.setCustomName(name)
        bossEvent.name = displayName ?: Component.translatable("entity.divinesouls.dreamer")
    }

    override fun hurt(source: DamageSource, amount: Float): Boolean {
        if (source.entity is DreamerEntity) return false
        if (startupTicks != 0 && !isIllusion()) return false

        val ok = super.hurt(source, amount)
        if (!ok || level().isClientSide) return ok

        val serverLevel = level() as ServerLevel
        if (isIllusion()) {
            serverLevel.sendParticles(ParticleTypes.END_ROD, x, y + 1.5, z, 28, 0.5, 0.9, 0.5, 0.08)
            serverLevel.sendParticles(ParticleTypes.WITCH, x, y + 1.5, z, 20, 0.5, 0.9, 0.5, 0.06)
            serverLevel.playSound(null, x, y, z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.2f, 1.35f)
            discard()
            return true
        }

        dispelAllIllusions(serverLevel)
        return true
    }

    private fun dispelAllIllusions(serverLevel: ServerLevel) {
        val illusions = serverLevel.getEntitiesOfClass(DreamerEntity::class.java, boundingBox.inflate(64.0)) {
            it != this && it.isIllusion() && it.ownerUuid == this.uuid && it.isAlive
        }
        for (mirage in illusions) {
            serverLevel.sendParticles(ParticleTypes.END_ROD, mirage.x, mirage.y + 1.5, mirage.z, 18, 0.4, 0.8, 0.4, 0.06)
            mirage.discard()
        }
    }

    override fun customServerAiStep() {
        super.customServerAiStep()
        val serverLevel = level() as? ServerLevel ?: return

        if (target != null && !isValidDreamerTarget(target)) {
            target = null
        }

        if (isIllusion()) {
            val owner = ownerUuid?.let { serverLevel.getEntity(it) as? DreamerEntity }
            if (owner == null || !owner.isAlive || tickCount >= 260) {
                serverLevel.sendParticles(ParticleTypes.WITCH, x, y + 1.4, z, 14, 0.4, 0.7, 0.4, 0.05)
                discard()
            }
            return
        }

        bossEvent.progress = (health / maxHealth).coerceIn(0.0f, 1.0f)

        if (startupTicks != 0) {
            startupTicks--
            deltaMovement = Vec3(0.0, Mth.sin(tickCount * 0.25f) * 0.025, 0.0)
            if (startupTicks % 5 == 0) {
                serverLevel.sendParticles(ParticleTypes.END_ROD, x, y + 1.6, z, 14, 0.8, 1.0, 0.8, 0.06)
            }
            return
        }

        if (!isPhaseTwo() && health <= maxHealth * 0.5f) {
            entityData.set(PHASE_TWO, true)
            dispelAllIllusions(serverLevel)
            serverLevel.playSound(null, x, y, z, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 1.8f, 0.65f)
            serverLevel.playSound(null, x, y, z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.5f, 1.25f)
            serverLevel.sendParticles(ParticleTypes.END_ROD, x, y + 1.6, z, 80, 2.2, 1.8, 2.2, 0.14)
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1.6, z, 80, 2.2, 1.8, 2.2, 0.14)
        }
        val anchor = arenaCenter
        if (anchor != null) {
            val centerVec = Vec3(anchor.x + 0.5, anchor.y + 3.0, anchor.z + 0.5)
            if (position().distanceToSqr(centerVec) > 22.0 * 22.0) {
                teleportTo(centerVec.x, centerVec.y, centerVec.z)
            }
        }
        if (pendingPillars.isNotEmpty()) {
            val iter = pendingPillars.iterator()
            val nextList = mutableListOf<Pair<Vec3, Int>>()
            while (iter.hasNext()) {
                val (pPos, timer) = iter.next()
                iter.remove()
                if (timer > 1) {
                    for (py in 0..8) {
                        serverLevel.sendParticles(
                            ParticleTypes.END_ROD,
                            pPos.x, pPos.y + py * 1.1, pPos.z,
                            2, 0.35, 0.15, 0.35, 0.01
                        )
                    }
                    serverLevel.sendParticles(ParticleTypes.WITCH, pPos.x, pPos.y + 0.4, pPos.z, 6, 0.65, 0.1, 0.65, 0.02)
                    nextList.add(pPos to (timer - 1))
                } else {
                    for (h in 0..14) {
                        serverLevel.sendParticles(
                            ParticleTypes.SOUL_FIRE_FLAME,
                            pPos.x, pPos.y + h * 0.95, pPos.z,
                            12, 0.5, 0.35, 0.5, 0.05
                        )
                        serverLevel.sendParticles(
                            ParticleTypes.END_ROD,
                            pPos.x, pPos.y + h * 0.95, pPos.z,
                            8, 0.4, 0.35, 0.4, 0.04
                        )
                    }
                    serverLevel.playSound(null, pPos.x, pPos.y + 1.0, pPos.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.3f, 1.35f)
                    val pillarBox = AABB(pPos.x - 1.85, pPos.y - 1.0, pPos.z - 1.85, pPos.x + 1.85, pPos.y + 14.5, pPos.z + 1.85)
                    val hits = serverLevel.getEntitiesOfClass(LivingEntity::class.java, pillarBox) {
                        isValidDreamerTarget(it)
                    }
                    for (victim in hits) {
                        victim.invulnerableTime = 0
                        victim.hurt(damageSources().indirectMagic(this, this), 11.5f)
                        victim.addEffect(MobEffectInstance(MobEffects.DARKNESS, 60, 0), this)
                    }
                }
            }
            pendingPillars.addAll(nextList)
        }
    }
    override fun aiStep() {
        super.aiStep()
        if (level().isClientSide && random.nextInt(if (isIllusion()) 3 else 1) == 0) {
            level().addParticle(
                if (isPhaseTwo()) ParticleTypes.SOUL_FIRE_FLAME else ParticleTypes.WITCH,
                x + (random.nextDouble() - 0.5) * 1.3,
                y + 0.4 + random.nextDouble() * 2.4,
                z + (random.nextDouble() - 0.5) * 1.3,
                0.0, 0.02, 0.0
            )
        }
    }
    override fun die(damageSource: DamageSource) {
        super.die(damageSource)
        if (isIllusion() || level().isClientSide) return
        val serverLevel = level() as ServerLevel
        dispelAllIllusions(serverLevel)
        DreamerDefeatedSavedData.markDefeatedAndAnnounce(serverLevel)
        val center = arenaCenter ?: blockPosition()
        val sealBlock = ru.rlyqaz.divinesouls.block.ModBlocks.DREAM_SEAL_BARRIER.get()
        val chestBlock = ru.rlyqaz.divinesouls.block.ModBlocks.DREAM_CHEST.get()
        for (dx in -48..48) {
            for (dy in -26..16) {
                for (dz in -48..48) {
                    val p = center.offset(dx, dy, dz)
                    val st = serverLevel.getBlockState(p)
                    if (st.`is`(sealBlock)) {
                        serverLevel.destroyBlock(p, false)
                        serverLevel.sendParticles(ParticleTypes.END_ROD, p.x + 0.5, p.y + 0.5, p.z + 0.5, 8, 0.3, 0.3, 0.3, 0.05)
                    } else if (st.`is`(chestBlock) && !st.getValue(ru.rlyqaz.divinesouls.block.custom.DreamChestBlock.UNLOCKED)) {
                        serverLevel.setBlock(p, st.setValue(ru.rlyqaz.divinesouls.block.custom.DreamChestBlock.UNLOCKED, true), 3)
                    }
                }
            }
        }
        val bolt = LightningBolt(EntityType.LIGHTNING_BOLT, serverLevel)
        bolt.moveTo(x, y, z)
        bolt.setVisualOnly(true)
        serverLevel.addFreshEntity(bolt)
        serverLevel.playSound(null, x, y, z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.5f, 0.9f)
        serverLevel.sendParticles(ParticleTypes.END_ROD, x, y + 1.5, z, 75, 1.2, 1.2, 1.2, 0.12)
        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1.5, z, 75, 1.2, 1.2, 1.2, 0.12)
        serverLevel.addFreshEntity(
            ItemEntity(serverLevel, x, y + 1.2, z, ItemStack(ModItems.DREAMER_SOUL.get(), 1))
        )
    }
    override fun addAdditionalSaveData(compound: CompoundTag) {
        super.addAdditionalSaveData(compound)
        arenaCenter?.let { compound.putLong("ArenaCenter", it.asLong()) }
        ownerUuid?.let { compound.putUUID("OwnerUuid", it) }
        compound.putBoolean("PhaseTwo", isPhaseTwo())
        compound.putBoolean("IsIllusion", isIllusion())
    }
    override fun readAdditionalSaveData(compound: CompoundTag) {
        super.readAdditionalSaveData(compound)
        if (compound.contains("ArenaCenter")) arenaCenter = BlockPos.of(compound.getLong("ArenaCenter"))
        if (compound.hasUUID("OwnerUuid")) ownerUuid = compound.getUUID("OwnerUuid")
        if (compound.getBoolean("PhaseTwo")) entityData.set(PHASE_TWO, true)
        if (compound.getBoolean("IsIllusion")) entityData.set(IS_ILLUSION, true)
    }
    override fun fireImmune(): Boolean = true
    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false
    override fun checkFallDamage(y: Double, onGround: Boolean, state: BlockState, pos: BlockPos) {}
    override fun getAmbientSound(): SoundEvent = ru.rlyqaz.divinesouls.sound.ModSounds.DREAMER_AMBIENT.get()
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = ru.rlyqaz.divinesouls.sound.ModSounds.DREAMER_HURT.get()
    override fun getDeathSound(): SoundEvent = ru.rlyqaz.divinesouls.sound.ModSounds.DREAMER_DEATH.get()
    override fun getVoicePitch(): Float = 1.0f
    private class DreamerCombatGoal(private val boss: DreamerEntity) : Goal() {
        private var orbitalCooldown = 45
        private var mirageCooldown = 140
        private var shiftCooldown = 110
        private var repulseCooldown = 50
        private var swoopCooldown = 95
        private var repulseWindup = 0
        private var shiftCastTicks = 0
        private var phaseDashTicks = 0
        private var phaseDashDir = Vec3.ZERO
        private var phaseDashHit = false
        private var orbitAngle = 0.0

        init {
            flags = EnumSet.of(Flag.MOVE, Flag.LOOK)
        }

        override fun canUse(): Boolean =
            (boss.startupTicks == 0 || boss.isIllusion()) && isValidDreamerTarget(boss.target)

        override fun canContinueToUse(): Boolean = isValidDreamerTarget(boss.target)

        override fun stop() {
            shiftCastTicks = 0
            phaseDashTicks = 0
            repulseWindup = 0
            boss.noPhysics = false
            boss.entityData.set(CASTING_SHIFT, false)
        }

        override fun tick() {
            val target = boss.target ?: return
            if (!isValidDreamerTarget(target)) {
                boss.target = null
                return
            }
            val level = boss.level() as? ServerLevel ?: return
            val p2 = boss.isPhaseTwo()
            val illusion = boss.isIllusion()

            if (orbitalCooldown != 0) orbitalCooldown--
            if (mirageCooldown != 0) mirageCooldown--
            if (shiftCooldown != 0) shiftCooldown--
            if (repulseCooldown != 0) repulseCooldown--
            if (swoopCooldown != 0) swoopCooldown--

            if (repulseWindup != 0) {
                repulseWindup--
                boss.deltaMovement = Vec3(0.0, 0.04, 0.0)
                boss.lookControl.setLookAt(target, 45.0f, 45.0f)
                level.sendParticles(ParticleTypes.END_ROD, boss.x, boss.y + 1.4, boss.z, 6, 1.2, 0.6, 1.2, -0.08)
                if (repulseWindup == 0) {
                    performAstralRepulse(level, target, p2)
                }
                return
            }

            if (shiftCastTicks != 0) {
                shiftCastTicks--
                boss.deltaMovement = Vec3(0.0, 0.03, 0.0)
                boss.lookControl.setLookAt(target, 45.0f, 45.0f)
                if (shiftCastTicks == 0) {
                    boss.entityData.set(CASTING_SHIFT, false)
                    performDreamShift(level, target)
                }
                return
            }

            if (phaseDashTicks != 0) {
                phaseDashTicks--
                boss.noPhysics = true
                boss.deltaMovement = phaseDashDir.scale(if (p2) 1.32 else 1.15)
                level.sendParticles(ParticleTypes.END_ROD, boss.x, boss.y + 1.4, boss.z, 8, 0.4, 0.6, 0.4, 0.04)
                if (!phaseDashHit && boss.boundingBox.inflate(1.1).intersects(target.boundingBox)) {
                    phaseDashHit = true
                    target.invulnerableTime = 0
                    target.hurt(boss.damageSources().indirectMagic(boss, boss), if (p2) 10.5f else 8.5f)
                    target.addEffect(MobEffectInstance(MobEffects.DARKNESS, 40, 0), boss)
                    target.push(phaseDashDir.x * 0.90, 0.30, phaseDashDir.z * 0.90)
                    target.hurtMarked = true
                }
                if (phaseDashTicks == 0) {
                    boss.noPhysics = false
                    boss.deltaMovement = boss.deltaMovement.scale(0.2)
                    if (!illusion) {
                        spawnDreamOrbitals(level, target, 2, 8.0f)
                    }
                }
                return
            }

            val noSight = !boss.sensing.hasLineOfSight(target)
            boss.noPhysics = noSight
            val distSq = boss.distanceToSqr(target)

            if (!illusion && swoopCooldown == 0 && distSq in 36.0..256.0) {
                swoopCooldown = if (p2) 115 else 145
                val toPrey = Vec3(target.x - boss.x, (target.y + 0.4) - boss.y, target.z - boss.z)
                phaseDashDir = if (toPrey.lengthSqr() > 0.01) toPrey.normalize() else boss.lookAngle
                phaseDashTicks = 11
                phaseDashHit = false
                boss.playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.3f, 1.15f)
                return
            }

            if (!illusion && repulseCooldown == 0 && distSq in 0.0..6.25) {
                repulseCooldown = if (p2) 135 else 165
                repulseWindup = 14
                boss.playSound(SoundEvents.BEACON_POWER_SELECT, 1.3f, 1.4f)
                return
            }

            boss.lookControl.setLookAt(target, 45.0f, 45.0f)
            val faceYaw = (Mth.atan2(target.z - boss.z, target.x - boss.x) * (180.0 / Math.PI)).toFloat() - 90.0f
            boss.yRot = faceYaw
            boss.yBodyRot = faceYaw
            boss.yHeadRot = faceYaw

            orbitAngle += if (illusion) -0.055 else if (p2) 0.072 else 0.055
            val desiredR = if (illusion) 8.5 else 5.2
            var destX = target.x + cos(orbitAngle) * desiredR
            var destZ = target.z + sin(orbitAngle) * desiredR
            val anchor = boss.arenaCenter
            if (anchor != null) {
                val fromCenter = Vec3(destX - (anchor.x + 0.5), 0.0, destZ - (anchor.z + 0.5))
                if (fromCenter.length() > 17.0) {
                    val clamped = fromCenter.normalize().scale(15.0)
                    destX = anchor.x + 0.5 + clamped.x
                    destZ = anchor.z + 0.5 + clamped.z
                }
            }
            val destY = target.y + 1.55 + Mth.sin(boss.tickCount * 0.12f) * 0.35
            boss.moveControl.setWantedPosition(destX, destY, destZ, if (p2) 1.32 else 1.18)

            if (!illusion && mirageCooldown == 0 && distSq in 0.0..1024.0) {
                mirageCooldown = if (p2) 250 else 310
                summonMirageCircle(level, target, if (p2) 3 else 2)
                return
            }

            if (!illusion && p2 && shiftCooldown == 0 && distSq in 0.0..784.0) {
                shiftCooldown = 175
                shiftCastTicks = 14
                boss.entityData.set(CASTING_SHIFT, true)
                boss.playSound(SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, 1.4f, 0.8f)
                return
            }

            if (orbitalCooldown == 0 && distSq in 0.0..1024.0) {
                if (illusion) {
                    orbitalCooldown = 60
                    spawnDreamOrbitals(level, target, 1, 7.0f)
                } else {
                    orbitalCooldown = if (p2) 105 else 115
                    spawnDreamOrbitals(level, target, if (p2) 4 else 3, if (p2) 10.0f else 8.0f)
                }
            }
        }

        private fun performAstralRepulse(level: ServerLevel, target: LivingEntity, p2: Boolean) {
            level.playSound(null, boss.x, boss.y, boss.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.15f, 1.35f)
            level.sendParticles(ParticleTypes.SONIC_BOOM, boss.x, boss.y + 1.5, boss.z, 1, 0.0, 0.0, 0.0, 0.0)
            level.sendParticles(ParticleTypes.END_ROD, boss.x, boss.y + 1.4, boss.z, 45, 2.2, 1.0, 2.2, 0.16)
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, boss.x, boss.y + 1.4, boss.z, 35, 2.0, 0.8, 2.0, 0.14)

            val blastBox = boss.boundingBox.inflate(2.9, 2.0, 2.9)
            val nearby = level.getEntitiesOfClass(LivingEntity::class.java, blastBox) {
                isValidDreamerTarget(it)
            }
            val dmg = if (p2) 9.0f else 7.0f
            for (victim in nearby) {
                val pushDir = Vec3(victim.x - boss.x, 0.0, victim.z - boss.z).let {
                    if (it.lengthSqr() > 0.001) it.normalize() else Vec3(0.0, 0.0, 1.0)
                }
                victim.invulnerableTime = 0
                victim.hurt(boss.damageSources().indirectMagic(boss, boss), dmg)
                victim.deltaMovement = Vec3(pushDir.x * 1.15, 0.38, pushDir.z * 1.15)
                victim.hurtMarked = true
            }

            val away = Vec3(boss.x - target.x, 0.0, boss.z - target.z).let {
                if (it.lengthSqr() > 0.001) it.normalize() else Vec3(0.0, 0.0, -1.0)
            }
            boss.deltaMovement = Vec3(away.x * 0.95, 0.25, away.z * 0.95)
        }

        private fun summonMirageCircle(level: ServerLevel, target: LivingEntity, cloneCount: Int) {
            boss.dispelAllIllusions(level)
            val totalSlots = cloneCount + 1
            val center = boss.arenaCenter?.let { Vec3(it.x + 0.5, (it.y + 2.2).toDouble(), it.z + 0.5) }
                ?: Vec3(target.x, target.y + 2.2, target.z)
            val radius = 10.0
            val baseAngle = boss.random.nextDouble() * Math.PI * 2.0
            val realSlot = boss.random.nextInt(totalSlots)

            level.playSound(null, boss.x, boss.y, boss.z, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 1.5f, 0.85f)

            for (i in 0 until totalSlots) {
                val ang = baseAngle + (i.toDouble() / totalSlots.toDouble()) * Math.PI * 2.0
                val sx = center.x + cos(ang) * radius
                val sz = center.z + sin(ang) * radius
                val sy = center.y

                level.sendParticles(ParticleTypes.END_ROD, sx, sy + 1.2, sz, 22, 0.4, 0.8, 0.4, 0.06)
                level.sendParticles(ParticleTypes.WITCH, sx, sy + 1.2, sz, 18, 0.4, 0.8, 0.4, 0.06)

                if (i == realSlot) {
                    boss.teleportTo(sx, sy, sz)
                    orbitAngle = ang
                } else {
                    val clone = ModEntities.DREAMER.get().create(level) ?: continue
                    clone.moveTo(sx, sy, sz, boss.yRot, 0.0f)
                    clone.configureAsIllusion(boss)
                    clone.target = target
                    level.addFreshEntity(clone)
                }
            }
        }

        private fun spawnDreamOrbitals(level: ServerLevel, target: LivingEntity, count: Int, damage: Float) {
            val toTarget = Vec3(target.x - boss.x, 0.0, target.z - boss.z).let {
                if (it.lengthSqr() > 0.001) it.normalize() else Vec3(0.0, 0.0, 1.0)
            }
            val right = Vec3(-toTarget.z, 0.0, toTarget.x)
            for (i in 0 until count) {
                val offset = (i - (count - 1) * 0.5) * 1.15
                val spawnX = boss.x + right.x * offset + toTarget.x * 0.9
                val spawnY = boss.eyeY + 0.5 + (i % 2) * 0.35
                val spawnZ = boss.z + right.z * offset + toTarget.z * 0.9
                val orb = NightmareOrbEntity(level, boss, damage, hoverTicks = 10 + i * 4)
                orb.setPos(spawnX, spawnY, spawnZ)
                orb.deltaMovement = Vec3.ZERO
                level.addFreshEntity(orb)
            }
            level.playSound(null, boss.x, boss.y, boss.z, SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.3f, 0.8f)
        }

        private fun performDreamShift(level: ServerLevel, target: LivingEntity) {
            level.playSound(null, target.x, target.y, target.z, SoundEvents.SHULKER_SHOOT, SoundSource.HOSTILE, 1.5f, 0.72f)
            target.addEffect(MobEffectInstance(MobEffects.LEVITATION, 20, 0), boss)
            target.push(0.0, 0.50, 0.0)
            target.hurtMarked = true

            val cx = target.x + target.deltaMovement.x * 5.0
            val cz = target.z + target.deltaMovement.z * 5.0
            val surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(cx), Mth.floor(cz)).toDouble()
            val groundY = if (surfY > 20.0) surfY else (boss.arenaCenter?.y?.plus(1)?.toDouble() ?: target.y)

            DreamBeamEntity.spawnAt(level, boss, cx, groundY, cz, delayTicks = 28, damage = 10.5f)

            val baseAngle = boss.random.nextDouble() * Math.PI * 2.0
            val spinDir = if (boss.random.nextBoolean()) 1.0 else -1.0
            for (i in 0 until 4) {
                val angle = baseAngle + i * (Math.PI * 0.5)
                DreamBeamEntity.spawnOrbiting(
                    level = level,
                    owner = boss,
                    centerX = cx,
                    fallbackY = groundY,
                    centerZ = cz,
                    radius = 3.6,
                    startAngle = angle,
                    angularSpeed = 0.095 * spinDir,
                    delayTicks = 30 + i * 2,
                    damage = 10.5f
                )
            }
        }
    }

    @net.neoforged.fml.common.EventBusSubscriber(modid = ru.rlyqaz.divinesouls.DivineSoulsMod.MOD_ID)
    object DreamerAuraSpawnBlocker {
        @net.neoforged.bus.api.SubscribeEvent
        fun onNaturalSpawn(event: net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck) {
            if (event.spawnType != net.minecraft.world.entity.MobSpawnType.NATURAL &&
                event.spawnType != net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION
            ) return
            val level = event.level.level
            val box = net.minecraft.world.phys.AABB(event.x - 56.0, event.y - 40.0, event.z - 56.0, event.x + 56.0, event.y + 40.0, event.z + 56.0)
            if (level.getEntitiesOfClass(DreamerEntity::class.java, box) { it.isAlive }.isNotEmpty()) {
                event.result = net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck.Result.FAIL
            }
        }
    }
}
