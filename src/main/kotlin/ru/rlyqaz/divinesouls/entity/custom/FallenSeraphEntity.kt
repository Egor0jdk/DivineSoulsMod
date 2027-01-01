package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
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
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LightningBolt
import net.minecraft.world.entity.LivingEntity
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
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.worldgen.SeraphDefeatedSavedData
import java.util.EnumSet
import kotlin.math.cos
import kotlin.math.sin

/** FallenSeraphEntity — Логика и ИИ сущности — Падший Серафим (босс Усопших земель) */
class FallenSeraphEntity(
    entityType: EntityType<FallenSeraphEntity>,
    level: Level
) : Monster(entityType, level) {

    companion object {
        private val PHASE_TWO: EntityDataAccessor<Boolean> = SynchedEntityData.defineId(
            FallenSeraphEntity::class.java,
            EntityDataSerializers.BOOLEAN
        )

        fun createAttributes(): AttributeSupplier.Builder {
            return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 480.0)
                .add(Attributes.FLYING_SPEED, 0.85)
                .add(Attributes.MOVEMENT_SPEED, 0.38)
                .add(Attributes.ATTACK_DAMAGE, 21.0)
                .add(Attributes.ARMOR, 14.0)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 48.0)
        }
    }

    private val bossEvent = ServerBossEvent(
        Component.translatable("entity.divinesouls.fallen_seraph"),
        BossEvent.BossBarColor.PURPLE,
        BossEvent.BossBarOverlay.PROGRESS
    )

    private var startupTicks = 40
    private val pendingStrikes = mutableListOf<Pair<Vec3, Int>>()
    var altarAnchorPos: BlockPos? = null

    init {
        this.moveControl = FlyingMoveControl(this, 60, true)
        this.isNoGravity = true
        this.xpReward = 250
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(PHASE_TWO, false)
    }

    fun isPhaseTwo(): Boolean = entityData.get(PHASE_TWO)

    override fun createNavigation(level: Level): PathNavigation {
        val nav = FlyingPathNavigation(this, level)
        nav.setCanOpenDoors(false)
        nav.setCanFloat(true)
        nav.setCanPassDoors(true)
        return nav
    }

    override fun registerGoals() {
        goalSelector.addGoal(0, FloatGoal(this))
        goalSelector.addGoal(1, SeraphBossCombatGoal(this))
        goalSelector.addGoal(2, WaterAvoidingRandomFlyingGoal(this, 1.0))
        goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 24.0f))
        goalSelector.addGoal(4, RandomLookAroundGoal(this))

        targetSelector.addGoal(1, HurtByTargetGoal(this))
        targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    override fun startSeenByPlayer(serverPlayer: ServerPlayer) {
        super.startSeenByPlayer(serverPlayer)
        bossEvent.addPlayer(serverPlayer)
    }

    override fun stopSeenByPlayer(serverPlayer: ServerPlayer) {
        super.stopSeenByPlayer(serverPlayer)
        bossEvent.removePlayer(serverPlayer)
    }

    override fun setCustomName(name: Component?) {
        super.setCustomName(name)
        bossEvent.name = displayName ?: Component.translatable("entity.divinesouls.fallen_seraph")
    }

    private var dodgeCooldown = 0

    override fun hurt(source: DamageSource, amount: Float): Boolean {
        if (startupTicks > 0) return false
        val ok = super.hurt(source, amount)
        if (ok && !level().isClientSide && isAlive && dodgeCooldown == 0 && random.nextFloat() < 0.35f) {
            val attacker = source.entity as? LivingEntity
            if (attacker != null && distanceToSqr(attacker) < 36.0) {
                dodgeCooldown = 55
                val away = position().subtract(attacker.position())
                val side = Vec3(-away.z, 0.0, away.x).normalize().scale(if (random.nextBoolean()) 1.25 else -1.25)
                val back = Vec3(away.x, 0.0, away.z).normalize().scale(0.85)
                deltaMovement = Vec3(side.x + back.x, 0.38, side.z + back.z)
                hurtMarked = true
                playSound(SoundEvents.BLAZE_SHOOT, 1.3f, 1.35f)
            }
        }
        return ok
    }

    override fun customServerAiStep() {
        super.customServerAiStep()
        val serverLevel = level() as? ServerLevel ?: return
        bossEvent.progress = (health / maxHealth).coerceIn(0.0f, 1.0f)

        if (startupTicks > 0) {
            startupTicks--
            deltaMovement = Vec3(0.0, Mth.sin(tickCount * 0.25f) * 0.025, 0.0)
            if (startupTicks % 5 == 0) {
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1.5, z, 14, 0.9, 0.9, 0.9, 0.08)
            }
            return
        }

        if (!isPhaseTwo() && health <= maxHealth * 0.5f) {
            entityData.set(PHASE_TWO, true)
            triggerPhaseTwoTransition(serverLevel)
        }

        val iterator = pendingStrikes.iterator()
        val toAdd = mutableListOf<Pair<Vec3, Int>>()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            val pos = entry.first
                val timer = entry.second
                iterator.remove()
                if (timer > 1) {
                    serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y + 0.15, pos.z, 8, 0.75, 0.05, 0.75, 0.02)
                    toAdd.add(Pair(pos, timer - 1))
                } else {
                    val bolt = LightningBolt(EntityType.LIGHTNING_BOLT, serverLevel)
                    bolt.moveTo(pos)
                    bolt.setVisualOnly(true)
                    serverLevel.addFreshEntity(bolt)
                    serverLevel.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 0.5, pos.z, 32, 1.3, 0.6, 1.3, 0.08)

                    val strikeBox = boundingBox.move(pos.subtract(position())).inflate(2.5)
                    val victims = serverLevel.getEntitiesOfClass(LivingEntity::class.java, strikeBox) { targetEntity ->
                        targetEntity != this && targetEntity.isAlive
                    }
                    for (victim in victims) {
                        victim.hurt(damageSources().indirectMagic(this, this), 10.5f)
                        victim.igniteForSeconds(2.0f)
                        victim.addEffect(MobEffectInstance(MobEffects.WITHER, 40, 0))
                    }
                }
            }
        pendingStrikes.addAll(toAdd)
    }

    private fun triggerPhaseTwoTransition(serverLevel: ServerLevel) {
        serverLevel.playSound(null, x, y, z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.8f, 0.72f)
        serverLevel.playSound(null, x, y, z, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.HOSTILE, 1.6f, 0.85f)
        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y + 1.5, z, 2, 0.5, 0.5, 0.5, 0.0)
        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1.5, z, 110, 2.8, 2.2, 2.8, 0.15)

        val bolt = LightningBolt(EntityType.LIGHTNING_BOLT, serverLevel)
        bolt.moveTo(x, y + 1.0, z)
        bolt.setVisualOnly(true)
        serverLevel.addFreshEntity(bolt)

        val nearby = serverLevel.getEntitiesOfClass(LivingEntity::class.java, boundingBox.inflate(8.0)) { it != this && it.isAlive }
        for (entity in nearby) {
            val push = entity.position().subtract(position()).normalize()
            entity.push(push.x * 1.9, 0.7, push.z * 1.9)
            entity.hurtMarked = true
            entity.igniteForSeconds(2.0f)
        }
    }

    override fun aiStep() {
        super.aiStep()
        if (level().isClientSide) {
            val count = if (isPhaseTwo()) 3 else 1
            for (i in 0 until count) {
                level().addParticle(
                    if (isPhaseTwo()) ParticleTypes.SOUL_FIRE_FLAME else ParticleTypes.FLAME,
                    x + (random.nextDouble() - 0.5) * 1.8,
                    y + 0.4 + random.nextDouble() * 2.4,
                    z + (random.nextDouble() - 0.5) * 1.8,
                    0.0, 0.02, 0.0
                )
            }
        }
    }

    override fun addAdditionalSaveData(compound: net.minecraft.nbt.CompoundTag) {
        super.addAdditionalSaveData(compound)
        val anchor = altarAnchorPos
        if (anchor != null) {
            compound.putLong("AltarAnchorPos", anchor.asLong())
        }
    }

    override fun readAdditionalSaveData(compound: net.minecraft.nbt.CompoundTag) {
        super.readAdditionalSaveData(compound)
        if (compound.contains("AltarAnchorPos")) {
            altarAnchorPos = BlockPos.of(compound.getLong("AltarAnchorPos"))
        }
    }

    override fun die(damageSource: DamageSource) {
        super.die(damageSource)
        val serverLevel = level() as? ServerLevel ?: return
        val state = SeraphDefeatedSavedData.get(serverLevel)
        if (!state.isSeraphDefeated) {
            state.markDefeated()
            val msg = Component.translatable("message.divinesouls.seraph_defeated")
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
            serverLevel.server.playerList.broadcastSystemMessage(msg, false)
        }
        serverLevel.playSound(null, x, y, z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.7f, 0.65f)
        serverLevel.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.3f, 0.85f)

        // Разрушаем призрачную платформу арены вокруг алтаря
        val anchor = altarAnchorPos
        if (anchor != null) {
            val barrierBlock = ru.rlyqaz.divinesouls.block.ModBlocks.SERAPH_BARRIER_BLOCK.get()
            for (dx in -25..25) {
                for (dy in -3..3) {
                    for (dz in -25..25) {
                        val checkPos = anchor.offset(dx, dy, dz)
                        if (serverLevel.getBlockState(checkPos).`is`(barrierBlock)) {
                            serverLevel.setBlock(checkPos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3)
                            if (random.nextInt(4) == 0) {
                                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, checkPos.x + 0.5, checkPos.y + 0.5, checkPos.z + 0.5, 2, 0.2, 0.2, 0.2, 0.02)
                            }
                        }
                    }
                }
            }
        }

        // Спавним оба трофея прямо на месте смерти босса — оба парят в воздухе (isNoGravity = true) и не упадут в пропасть!
        val soulItem = net.minecraft.world.entity.item.ItemEntity(
            serverLevel, x, y + 1.0, z,
            net.minecraft.world.item.ItemStack(ru.rlyqaz.divinesouls.item.ModItems.SERAPH_SOUL.get(), 1)
        )
        serverLevel.addFreshEntity(soulItem)

        val templateItem = net.minecraft.world.entity.item.ItemEntity(
            serverLevel, x, y + 1.25, z,
            net.minecraft.world.item.ItemStack(ru.rlyqaz.divinesouls.item.ModItems.ENRICHED_ABYSSALITE_UPGRADE_SMITHING_TEMPLATE.get(), 1)
        )
        templateItem.isNoGravity = true
        templateItem.setDeltaMovement(0.0, 0.0, 0.0)
        templateItem.setUnlimitedLifetime()
        serverLevel.addFreshEntity(templateItem)
    }

    override fun doHurtTarget(entity:Entity): Boolean {
        if (super.doHurtTarget(entity)) {
            entity.igniteForSeconds(2.0f)
            if (entity is LivingEntity) {
                entity.addEffect(MobEffectInstance(MobEffects.WITHER, 40, 0), this)
            }
            return true
        }
        return false
    }

    override fun fireImmune(): Boolean = true
    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false
    override fun checkFallDamage(y: Double, onGround: Boolean, state: BlockState, pos: BlockPos) {}

    override fun getAmbientSound(): SoundEvent = ru.rlyqaz.divinesouls.sound.ModSounds.FALLEN_SERAPH_AMBIENT.get()
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = ru.rlyqaz.divinesouls.sound.ModSounds.FALLEN_SERAPH_HURT.get()
    override fun getDeathSound(): SoundEvent = ru.rlyqaz.divinesouls.sound.ModSounds.FALLEN_SERAPH_DEATH.get()
    override fun getVoicePitch(): Float = 1.0f

    private class SeraphBossCombatGoal(private val seraph: FallenSeraphEntity) : Goal() {
        private var fanCooldown = 30
        private var ringCooldown = 65
        private var smiteCooldown = 75
        private var dashCooldown = 70
        private var dashesLeft = 1
        private var dashTicks = 0
        private var dashDir = Vec3.ZERO
        private var hitInDash = false
        private var strafeAngle = 0.0

        init {
            flags = EnumSet.of(Flag.MOVE, Flag.LOOK)
        }

        override fun canUse(): Boolean = seraph.startupTicks == 0 && seraph.target?.isAlive == true

        override fun tick() {
            val target = seraph.target ?: return
            val level = seraph.level() as? ServerLevel ?: return
            val p2 = seraph.isPhaseTwo()

            if (seraph.dodgeCooldown != 0) seraph.dodgeCooldown--
            if (fanCooldown != 0) fanCooldown--
            if (ringCooldown != 0) ringCooldown--
            if (smiteCooldown != 0) smiteCooldown--
            if (dashCooldown != 0) dashCooldown--

            if (dashTicks != 0) {
                dashTicks--
                seraph.noPhysics = true
                seraph.deltaMovement = dashDir.scale(if (p2) 1.55 else 1.32)
                level.sendParticles(
                    if (p2) ParticleTypes.SOUL_FIRE_FLAME else ParticleTypes.FLAME,
                    seraph.x, seraph.y + 1.4, seraph.z, 8, 0.5, 0.5, 0.5, 0.04
                )

                if (!hitInDash && seraph.boundingBox.inflate(0.95).intersects(target.boundingBox)) {
                    hitInDash = true
                    target.invulnerableTime = 0
                    target.hurt(seraph.damageSources().mobAttack(seraph), if (p2) 17.0f else 13.5f)
                    target.igniteForSeconds(2.0f)
                    target.push(dashDir.x * 1.55, 0.48, dashDir.z * 1.55)
                    target.hurtMarked = true
                    level.playSound(null, target.x, target.y, target.z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1.1f, 0.8f)
                }
                if (dashTicks == 0) {
                    seraph.noPhysics = false
                    seraph.deltaMovement = seraph.deltaMovement.scale(0.18)
                    dashesLeft--
                    if (dashesLeft != 0) {
                        dashCooldown = 28
                    }
                }
                return
            }
            seraph.noPhysics = !seraph.sensing.hasLineOfSight(target)

            seraph.lookControl.setLookAt(target, 45.0f, 45.0f)
            val distSq = seraph.distanceToSqr(target)

            val anchor = seraph.altarAnchorPos
            if (anchor != null) {
                val anchorCenter = Vec3(anchor.x + 0.5, anchor.y + 3.5, anchor.z + 0.5)
                if (seraph.position().distanceToSqr(anchorCenter) > 25.0 * 25.0) {
                    seraph.moveControl.setWantedPosition(anchorCenter.x, anchorCenter.y, anchorCenter.z, 1.65)
                    return
                }
            }

            strafeAngle += if (p2) 0.085 else 0.06
            val desiredRadius = if (p2) 7.5 else 9.0
            val orbitX = target.x + cos(strafeAngle) * desiredRadius
            val orbitZ = target.z + sin(strafeAngle) * desiredRadius
            val orbitY = target.y + 2.4 + Mth.sin(seraph.tickCount * 0.12f) * 0.7
            seraph.moveControl.setWantedPosition(orbitX, orbitY, orbitZ, if (p2) 1.55 else 1.3)

            if (fanCooldown == 0 && distSq <= 900.0) {
                fanCooldown = if (p2) 36 else 52
                castFanVolley(level, target, if (p2) 7 else 5, p2)
            }

            if (ringCooldown == 0 && distSq <= 225.0) {
                ringCooldown = if (p2) 70 else 100
                castRingNova(level, p2)
            }

            if (dashCooldown == 0 && distSq >= 25.0 && distSq <= 400.0) {
                dashesLeft = if (p2) 2 else 1
                dashCooldown = if (p2) 75 else 105
                dashTicks = 10
                hitInDash = false
                val toTarget = Vec3(target.x - seraph.x, (target.y + 0.35) - seraph.y, target.z - seraph.z)
                dashDir = if (toTarget.lengthSqr() > 0.01) toTarget.normalize() else seraph.lookAngle
                seraph.playSound(SoundEvents.BLAZE_SHOOT, 1.5f, 0.55f)
            }

            if (smiteCooldown == 0 && distSq <= 900.0) {
                smiteCooldown = if (p2) 65 else 95
                seraph.pendingStrikes.add(target.position() to 22)
                if (p2) {
                    val lead1 = target.position().add(target.deltaMovement.x * 8.0, 0.0, target.deltaMovement.z * 8.0)
                    val lead2 = target.position().add(-target.deltaMovement.z * 4.5, 0.0, target.deltaMovement.x * 4.5)
                    seraph.pendingStrikes.add(lead1 to 32)
                    seraph.pendingStrikes.add(lead2 to 42)
                }
                level.playSound(null, target.x, target.y, target.z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.5f, 0.55f)
            }
        }

        private fun castFanVolley(level: ServerLevel, target: LivingEntity, count: Int, p2: Boolean) {
            val start = Vec3(seraph.x, seraph.eyeY - 0.3, seraph.z)
            val toTarget = Vec3(target.x - start.x, target.getY(0.5) - start.y, target.z - start.z).normalize()
            val side = toTarget.cross(Vec3(0.0, 1.0, 0.0)).normalize()
            val half = count / 2

            for (i in -half..half) {
                val spread = i * 0.13
                val dir = toTarget.add(side.scale(spread)).normalize()
                val fireball = object : SmallFireball(level, seraph, dir.scale(1.25)) {
                    override fun onHitEntity(result: net.minecraft.world.phys.EntityHitResult) {
                        super.onHitEntity(result)
                        val hit = result.entity
                        if (hit != seraph && hit is LivingEntity) {
                            hit.remainingFireTicks = hit.remainingFireTicks.coerceAtMost(40)
                            hit.hurt(seraph.damageSources().indirectMagic(seraph, seraph), if (p2) 6.5f else 5.0f)
                        }
                    }
                }
                fireball.setPos(start.x + dir.x * 1.1, start.y, start.z + dir.z * 1.1)
                level.addFreshEntity(fireball)
            }
            level.playSound(null, seraph.x, seraph.y, seraph.z, SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.6f, 0.6f)
        }

        private fun castRingNova(level: ServerLevel, p2: Boolean) {
            val start = Vec3(seraph.x, seraph.y + 1.4, seraph.z)
            val count = if (p2) 14 else 10
            for (i in 0 until count) {
                val angle = (i.toDouble() / count.toDouble()) * Math.PI * 2.0
                val dir = Vec3(cos(angle), -0.15, sin(angle)).normalize()
                val fireball = object : SmallFireball(level, seraph, dir.scale(1.1)) {
                    override fun onHitEntity(result: net.minecraft.world.phys.EntityHitResult) {
                        super.onHitEntity(result)
                        val hit = result.entity
                        if (hit != seraph && hit is LivingEntity) {
                            hit.remainingFireTicks = hit.remainingFireTicks.coerceAtMost(40)
                            hit.hurt(seraph.damageSources().indirectMagic(seraph, seraph), if (p2) 5.5f else 4.5f)
                        }
                    }
                }
                fireball.setPos(start.x + dir.x * 1.2, start.y, start.z + dir.z * 1.2)
                level.addFreshEntity(fireball)
            }
            level.playSound(null, seraph.x, seraph.y, seraph.z, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.6f, 0.55f)
        }
    }

    @net.neoforged.fml.common.EventBusSubscriber(modid = ru.rlyqaz.divinesouls.DivineSoulsMod.MOD_ID)
    object SeraphAuraSpawnBlocker {
        @net.neoforged.bus.api.SubscribeEvent
        fun onNaturalSpawn(event: net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck) {
            if (event.spawnType != net.minecraft.world.entity.MobSpawnType.NATURAL &&
                event.spawnType != net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION
            ) return
            val level = event.level.level
            if (level.dimension() != ru.rlyqaz.divinesouls.block.custom.AbyssPortalBlock.THE_ABYSS_KEY) return
            val box = net.minecraft.world.phys.AABB(event.x - 56.0, event.y - 40.0, event.z - 56.0, event.x + 56.0, event.y + 40.0, event.z + 56.0)
            if (level.getEntitiesOfClass(FallenSeraphEntity::class.java, box) { it.isAlive }.isNotEmpty()) {
                event.result = net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck.Result.FAIL
            }
        }
    }
}
