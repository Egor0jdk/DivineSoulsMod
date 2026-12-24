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
import net.minecraft.world.BossEvent
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LightningBolt
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.ai.attributes.AttributeSupplier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.ai.goal.FloatGoal
import net.minecraft.world.entity.ai.goal.Goal
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.entity.ModEntities
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.item.ModWeapons
import ru.rlyqaz.divinesouls.worldgen.FinalAlleyFeature
import java.util.EnumSet
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin

/** PrimordialOphanimEntity — Первозданный Офаним (финальный босс Финальной Аллеи) */
class PrimordialOphanimEntity(type: EntityType<out Monster>, level: Level) : Monster(type, level) {
    var arenaCenter: BlockPos? = null
    val crystalUuids = ArrayList<UUID>()
    val minionUuids = ArrayList<UUID>()
    private var minionsSummoned = false

    private val bossBar = ServerBossEvent(
        Component.translatable("entity.divinesouls.primordial_ophanim"),
        BossEvent.BossBarColor.PURPLE,
        BossEvent.BossBarOverlay.PROGRESS
    )

    companion object {
        private val DATA_PHASE: EntityDataAccessor<Int> =
            SynchedEntityData.defineId(PrimordialOphanimEntity::class.java, EntityDataSerializers.INT)
        private val DATA_CRYSTAL_RATIO: EntityDataAccessor<Float> =
            SynchedEntityData.defineId(PrimordialOphanimEntity::class.java, EntityDataSerializers.FLOAT)
        private val DATA_DEATH_TICKS: EntityDataAccessor<Int> =
            SynchedEntityData.defineId(PrimordialOphanimEntity::class.java, EntityDataSerializers.INT)

        fun createAttributes(): AttributeSupplier.Builder = createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 850.0)
            .add(Attributes.MOVEMENT_SPEED, 0.34)
            .add(Attributes.ATTACK_DAMAGE, 18.0)
            .add(Attributes.ARMOR, 14.0)
            .add(Attributes.ARMOR_TOUGHNESS, 6.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.FOLLOW_RANGE, 56.0)
    }

    init {
        isNoGravity = true
        xpReward = 450
    }

    var phase: Int
        get() = entityData.get(DATA_PHASE)
        set(v) = entityData.set(DATA_PHASE, v)

    var crystalShieldRatio: Float
        get() = entityData.get(DATA_CRYSTAL_RATIO)
        set(v) = entityData.set(DATA_CRYSTAL_RATIO, v)

    var customDeathTicks: Int
        get() = entityData.get(DATA_DEATH_TICKS)
        set(v) = entityData.set(DATA_DEATH_TICKS, v)

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(DATA_PHASE, 1)
        builder.define(DATA_CRYSTAL_RATIO, 0.0f)
        builder.define(DATA_DEATH_TICKS, 0)
    }

    override fun registerGoals() {
        goalSelector.addGoal(0, FloatGoal(this))
        goalSelector.addGoal(1, OphanimCombatGoal(this))
        goalSelector.addGoal(2, LookAtPlayerGoal(this, Player::class.java, 32.0f))
        targetSelector.addGoal(1, HurtByTargetGoal(this))
        targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    @Deprecated("Deprecated in Java")
    @Suppress("OVERRIDE_DEPRECATION")
    override fun finalizeSpawn(
        level: net.minecraft.world.level.ServerLevelAccessor,
        difficulty: net.minecraft.world.DifficultyInstance,
        spawnType: MobSpawnType,
        spawnGroupData: net.minecraft.world.entity.SpawnGroupData?
    ): net.minecraft.world.entity.SpawnGroupData? {
        val data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData)
        if (spawnType == MobSpawnType.SPAWN_EGG) {
            phase = 2
        }
        return data
    }

    fun spawnThreeCrystals(serverLevel: ServerLevel, center: BlockPos) {
        arenaCenter = center
        crystalUuids.clear()
        for (idx in FinalAlleyFeature.CRYSTAL_PYLON_OFFSETS.indices) {
            val off = FinalAlleyFeature.CRYSTAL_PYLON_OFFSETS[idx]
            val cPos = center.offset(off.x, off.y, off.z)
            val crystal = ModEntities.CREATION_CRYSTAL.get().create(serverLevel) ?: continue
            crystal.bossUuid = this.uuid
            crystal.slotIndex = idx
            crystal.homePos = cPos
            crystal.moveTo(cPos.x + 0.5, cPos.y.toDouble(), cPos.z + 0.5, 0.0f, 0.0f)
            crystal.setPersistenceRequired()
            crystal.health = crystal.maxHealth
            serverLevel.addFreshEntity(crystal)
            crystalUuids.add(crystal.uuid)
        }
    }

    override fun customServerAiStep() {
        super.customServerAiStep()
        val serverLevel = level() as? ServerLevel ?: return
        val center = arenaCenter ?: blockPosition().also { arenaCenter = it }
        target?.takeIf { it.isAlive }?.let { prey ->
            val desiredYaw = (kotlin.math.atan2(prey.z - z, prey.x - x) * (180.0 / Math.PI)).toFloat() - 90.0f
            val step = net.minecraft.util.Mth.wrapDegrees(desiredYaw - yBodyRot) * 0.25f
            yBodyRot += step
            yHeadRot = yBodyRot
            yRot = yBodyRot
        }

        var aliveCrystals = 0
        var crystalCurHp = 0.0f
        val totalCrystalMaxHp = if (crystalUuids.isNotEmpty()) crystalUuids.size * 180.0f else 540.0f
        for (id in crystalUuids) {
            val ent = serverLevel.getEntity(id)
            if (ent is CreationCrystalEntity && ent.isAlive && !ent.isRemoved) {
                aliveCrystals++
                crystalCurHp += ent.health.coerceAtLeast(0.0f)
            }
        }

        val nextPhase = when {
            aliveCrystals != 0 -> 1
            health > maxHealth * 0.5f -> 2
            else -> 3
        }
        if (nextPhase != phase) {
            phase = nextPhase
            serverLevel.playSound(null, x, y, z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.5f, if (nextPhase == 2) 1.15f else 0.85f)
            serverLevel.sendParticles(ParticleTypes.END_ROD, x, y + 1.6, z, 75, 1.5, 1.5, 1.5, 0.14)
        }

        if (phase == 3 && !minionsSummoned) {
            minionsSummoned = true
            minionUuids.clear()
            for (angle in listOf(0.0, Math.PI)) {
                val sx = center.x + cos(angle) * 10.0
                val sz = center.z + sin(angle) * 10.0
                val drifter = ModEntities.AETHER_DRIFTER.get().create(serverLevel)
                if (drifter != null) {
                    drifter.moveTo(sx, (center.y + 2).toDouble(), sz, 0.0f, 0.0f)
                    serverLevel.addFreshEntity(drifter)
                    minionUuids.add(drifter.uuid)
                }
            }
            val weaver = ModEntities.STARLIGHT_WEAVER.get().create(serverLevel)
            if (weaver != null) {
                weaver.moveTo(center.x + 0.5, (center.y + 3).toDouble(), center.z + 10.5, 0.0f, 0.0f)
                serverLevel.addFreshEntity(weaver)
                minionUuids.add(weaver.uuid)
            }
        }

        if (phase == 1) {
            val hoverY = center.y + 4.5 + sin(tickCount * 0.08) * 0.6
            val toHome = Vec3(center.x + 0.5 - x, hoverY - y, center.z + 0.5 - z)
            deltaMovement = toHome.scale(0.12)
            val tooClose = serverLevel.getEntitiesOfClass(Player::class.java, boundingBox.inflate(5.5)) {
                it.isAlive && !it.isCreative && !it.isSpectator
            }
            for (pl in tooClose) {
                val push = pl.position().subtract(position()).let { if (it.lengthSqr() > 0.01) it.normalize() else Vec3(0.0, 0.0, 1.0) }
                pl.push(push.x * 1.15, 0.35, push.z * 1.15)
                pl.hurtMarked = true
            }
        }



        if (phase == 3 && tickCount % 20 == 0) {
            for (idx in minionUuids.indices) {
                val ent = serverLevel.getEntity(minionUuids[idx])
                if (ent is net.minecraft.world.entity.Mob && ent.isAlive && !ent.isRemoved) {
                    if (ent.distanceToSqr(this) > 676.0 || ent.y < center.y - 18.0) {
                        val ang = idx * 2.1 + tickCount * 0.05
                        val tx = x + cos(ang) * 4.5
                        val tz = z + sin(ang) * 4.5
                        ent.teleportTo(tx, y + 0.5, tz)
                        ent.fallDistance = 0.0f
                        serverLevel.sendParticles(ParticleTypes.END_ROD, tx, y + 1.0, tz, 14, 0.4, 0.4, 0.4, 0.05)
                    }
                    if (target?.isAlive == true && ent.target != target) {
                        ent.target = target
                    }
                }
            }
        }

        bossBar.progress = (health / maxHealth).coerceIn(0.0f, 1.0f)
        crystalShieldRatio = if (aliveCrystals != 0) (crystalCurHp / totalCrystalMaxHp).coerceIn(0.0f, 1.0f) else 0.0f
    }

    fun hasAliveMinions(serverLevel: ServerLevel): Boolean {
        for (id in minionUuids) {
            val ent = serverLevel.getEntity(id)
            if (ent is LivingEntity && ent.isAlive && !ent.isRemoved && ent.distanceToSqr(this) <= 576.0) return true
        }
        return false
    }

    override fun startSeenByPlayer(player: ServerPlayer) {
        super.startSeenByPlayer(player)
        bossBar.addPlayer(player)
    }

    override fun stopSeenByPlayer(player: ServerPlayer) {
        super.stopSeenByPlayer(player)
        bossBar.removePlayer(player)
    }

    override fun die(source: DamageSource) {
        super.die(source)
        val serverLevel = level() as? ServerLevel ?: return
        bossBar.removeAllPlayers()
        for (id in crystalUuids) serverLevel.getEntity(id)?.discard()
        serverLevel.playSound(null, x, y, z, SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 1.5f, 1.15f)
        if (serverLevel.dimension() == ru.rlyqaz.divinesouls.block.custom.AlleyPortalBlock.THE_ALLEY_KEY) {
            for (pl in serverLevel.players()) {
                val pData = pl.persistentData
                if (!pData.getBoolean("divinesouls_final_credits_shown")) {
                    pData.putBoolean("divinesouls_pending_final_credits", true)
                    pl.seenCredits = false
                }
            }
        }
    }

    override fun tickDeath() {
        deathTime = 1
        deltaMovement = Vec3.ZERO
        val next = customDeathTicks + 1
        customDeathTicks = next

        val serverLevel = level() as? ServerLevel ?: return
        if (next % 4 == 0) {
            serverLevel.sendParticles(ParticleTypes.END_ROD, x, y + 1.75, z, 18, 1.6, 1.6, 1.6, 0.09)
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1.75, z, 8, 1.2, 1.2, 1.2, 0.05)
        }
        if (next in listOf(25, 55, 85)) {
            val bolt = LightningBolt(EntityType.LIGHTNING_BOLT, serverLevel)
            bolt.moveTo(x + (serverLevel.random.nextDouble() - 0.5) * 3.0, y, z + (serverLevel.random.nextDouble() - 0.5) * 3.0)
            bolt.setVisualOnly(true)
            serverLevel.addFreshEntity(bolt)
        }
        if (next >= 100) {
            serverLevel.sendParticles(ParticleTypes.END_ROD, x, y + 1.75, z, 120, 2.2, 2.2, 2.2, 0.18)
            serverLevel.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5f, 0.95f)
            serverLevel.addFreshEntity(ItemEntity(serverLevel, x - 0.4, y + 1.4, z, ItemStack(ModItems.DIVINE_SOUL.get(), 1)))
            serverLevel.addFreshEntity(ItemEntity(serverLevel, x + 0.4, y + 1.4, z, ItemStack(ModWeapons.ETERNITY_GREATSWORD.get(), 1)))
            remove(RemovalReason.KILLED)
        }
    }

    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false
    override fun getAmbientSound(): SoundEvent = SoundEvents.BEACON_AMBIENT
    override fun getHurtSound(source: DamageSource): SoundEvent = SoundEvents.AMETHYST_BLOCK_RESONATE
    override fun getDeathSound(): SoundEvent = SoundEvents.BEACON_DEACTIVATE

    override fun addAdditionalSaveData(tag: CompoundTag) {
        super.addAdditionalSaveData(tag)
        arenaCenter?.let { tag.putLong("ArenaCenter", it.asLong()) }
        tag.putBoolean("MinionsSummoned", minionsSummoned)
        tag.putInt("CrystalCount", crystalUuids.size)
        for (i in crystalUuids.indices) tag.putUUID("Crystal_$i", crystalUuids[i])
    }

    override fun readAdditionalSaveData(tag: CompoundTag) {
        super.readAdditionalSaveData(tag)
        if (tag.contains("ArenaCenter")) arenaCenter = BlockPos.of(tag.getLong("ArenaCenter"))
        minionsSummoned = tag.getBoolean("MinionsSummoned")
        crystalUuids.clear()
        val cnt = tag.getInt("CrystalCount")
        for (i in 0 until cnt) if (tag.hasUUID("Crystal_$i")) crystalUuids.add(tag.getUUID("Crystal_$i"))
    }

    private class OphanimCombatGoal(private val boss: PrimordialOphanimEntity) : Goal() {
        private var actionCooldown = 36
        private var patternIdx = 0
        private var dashTicks = 0
        private var dashVec = Vec3.ZERO
        private var dashHitDone = false

        init { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)) }
        override fun canUse(): Boolean = boss.target?.isAlive == true

        override fun tick() {
            val prey = boss.target ?: return
            val level = boss.level() as? ServerLevel ?: return
            boss.lookControl.setLookAt(prey, 45.0f, 45.0f)

            val ph = boss.phase
            if (ph == 1) {
                if (actionCooldown != 0) { actionCooldown--; return }
                actionCooldown = 55
                shootHomingFan(level, prey, count = 2, speed = 1.25f, damage = 11.0f)
                return
            }

            // Активный рывок сквозь игрока со вспышкой света
            if (dashTicks != 0) {
                dashTicks--
                val desiredDir = prey.position().add(0.0, 0.6, 0.0).subtract(boss.position()).let {
                    if (it.lengthSqr() > 0.01) it.normalize() else dashVec.normalize()
                }
                val speed = dashVec.length()
                dashVec = dashVec.normalize().lerp(desiredDir, 0.12).normalize().scale(speed)
                boss.deltaMovement = dashVec
                level.sendParticles(ParticleTypes.END_ROD, boss.x, boss.y + 1.5, boss.z, 6, 0.5, 0.5, 0.5, 0.03)
                if (!dashHitDone) {
                    val victims = level.getEntitiesOfClass(Player::class.java, boss.boundingBox.inflate(2.2, 2.5, 2.2)) {
                        it.isAlive && !it.isCreative && !it.isSpectator
                    }
                    if (victims.isNotEmpty()) {
                        dashHitDone = true
                        for (v in victims) {
                            v.hurt(level.damageSources().indirectMagic(boss, boss), if (ph == 3) 22.0f else 18.0f)
                            v.push(dashVec.x * 1.1, 0.45, dashVec.z * 1.1)
                            v.hurtMarked = true
                        }
                        level.playSound(null, boss.x, boss.y, boss.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.3f, 0.85f)
                    }
                }
                return
            }

            // Тактическое преследование: держит оптимальную дистанцию 8..13 блоков и парит над игроком
            val desiredY = prey.y + 3.0 + sin(boss.tickCount * 0.08) * 0.4
            val dx = prey.x - boss.x
            val dz = prey.z - boss.z
            val horizDist = kotlin.math.sqrt(dx * dx + dz * dz)
            val nx = if (horizDist > 0.05) dx / horizDist else 0.0
            val nz = if (horizDist > 0.05) dz / horizDist else 1.0
            val strafeSign = if ((boss.tickCount / 80) % 2 == 0) 1.0 else -1.0
            val radialSpeed = when {
                horizDist > 15.0 -> 0.36
                horizDist < 6.0 -> -0.26
                else -> 0.0
            }
            val strafeSpeed = if (ph == 3) 0.28 else 0.20
            val vy = ((desiredY - boss.y) * 0.12).coerceIn(-0.35, 0.35)
            boss.deltaMovement = Vec3(
                nx * radialSpeed - nz * strafeSpeed * strafeSign,
                vy,
                nz * radialSpeed + nx * strafeSpeed * strafeSign
            )

            if (actionCooldown != 0) {
                actionCooldown--
                return
            }

            val minionsActive = ph == 3 && boss.hasAliveMinions(level)
            actionCooldown = when {
                minionsActive -> 68
                ph == 3 -> 32
                else -> 46
            }
            if (minionsActive) {
                if (patternIdx % 2 == 0) shootHomingFan(level, prey, count = 2, speed = 1.45f, damage = 12.0f)
                else summonSkyPillars(level, prey, count = 2)
                patternIdx++
                return
            }
            when (patternIdx % 4) {
                0 -> shootHomingFan(level, prey, count = if (ph == 3) 5 else 3, speed = 1.65f, damage = 15.0f)
                1 -> startCelestialDash(level, prey, ph)
                2 -> summonSkyPillars(level, prey, count = if (ph == 3) 5 else 3)
                else -> {
                    val behind = prey.lookAngle.let { Vec3(-it.x, 0.0, -it.z) }.let { if (it.lengthSqr() > 0.01) it.normalize() else Vec3(0.0, 0.0, 1.0) }
                    val side = Vec3(-behind.z, 0.0, behind.x).scale(if (level.random.nextBoolean()) 5.0 else -5.0)
                    val tp = prey.position().add(behind.scale(9.0)).add(side).add(0.0, 2.5, 0.0)
                    boss.teleportTo(tp.x, tp.y, tp.z)
                    level.playSound(null, boss.x, boss.y, boss.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.3f, 1.15f)
                    fireCrescentNova(level, if (ph == 3) 14 else 10, if (ph == 3) 18.0f else 15.0f)
                }
            }
            patternIdx++
        }

        private fun startCelestialDash(level: ServerLevel, prey: LivingEntity, ph: Int) {
            val aim = Vec3(prey.x + prey.deltaMovement.x * 4.0, prey.y + 0.6, prey.z + prey.deltaMovement.z * 4.0)
            val raw = aim.subtract(boss.position())
            val clamped = Vec3(raw.x, raw.y.coerceIn(-6.0, 6.0), raw.z)
            val dir = if (clamped.lengthSqr() > 0.01) clamped.normalize() else boss.lookAngle
            dashVec = dir.scale(if (ph == 3) 1.55 else 1.35)
            dashTicks = 12
            dashHitDone = false
            boss.playSound(SoundEvents.BREEZE_JUMP, 1.3f, 0.8f)
        }

        private fun shootHomingFan(level: ServerLevel, prey: LivingEntity, count: Int, speed: Float, damage: Float) {
            val start = boss.eyePosition
            val predicted = prey.getEyePosition(0.5f).add(prey.deltaMovement.scale(7.0))
            val to = predicted.subtract(start).normalize()
            val right = to.cross(Vec3(0.0, 1.0, 0.0)).let { if (it.lengthSqr() > 0.001) it.normalize() else Vec3(1.0, 0.0, 0.0) }
            val half = count / 2
            for (i in -half..half) {
                if (count % 2 == 0 && i == 0) continue
                val bolt = OneiriteBoltEntity(level, boss, damage, true)
                bolt.setPos(start.x, start.y, start.z)
                bolt.deltaMovement = to.add(right.scale(i * 0.14)).normalize().scale(speed.toDouble())
                level.addFreshEntity(bolt)
            }
            boss.playSound(SoundEvents.BEACON_POWER_SELECT, 1.2f, 1.35f)
        }

        private fun fireCrescentNova(level: ServerLevel, count: Int, damage: Float) {
            val start = boss.position().add(0.0, 1.3, 0.0)
            for (i in 0 until count) {
                val ang = (Math.PI * 2.0 * i) / count
                val dx = cos(ang)
                val dz = sin(ang)
                val slash = EternitySlashEntity(level, boss, damage)
                slash.setPos(start.x + dx * 1.4, start.y, start.z + dz * 1.4)
                slash.shoot(dx, -0.06, dz, 1.45f, 0.0f)
                level.addFreshEntity(slash)
            }
            boss.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.75f)
        }

        private fun summonSkyPillars(level: ServerLevel, prey: LivingEntity, count: Int) {
            val players = level.getEntitiesOfClass(Player::class.java, boss.boundingBox.inflate(46.0)) {
                it.isAlive && !it.isCreative && !it.isSpectator
            }
            repeat(count) { idx ->
                val target = if (players.isNotEmpty()) players[idx % players.size] else prey
                val lead = target.deltaMovement.scale(8.0)
                val ox = (level.random.nextDouble() - 0.5) * 4.5
                val oz = (level.random.nextDouble() - 0.5) * 4.5
                val px = target.x + lead.x + ox
                val pz = target.z + lead.z + oz
                var checkPos = BlockPos.containing(px, target.y + 1.0, pz)
                val minCheckY = (target.y.toInt() - 24).coerceAtLeast(level.minBuildHeight)
                while (checkPos.y > minCheckY && !level.getBlockState(checkPos.below()).blocksMotion()) {
                    checkPos = checkPos.below()
                }
                val groundY = if (level.getBlockState(checkPos.below()).blocksMotion()) checkPos.y.toDouble() else target.y
                val pillar = CelestialPillarEntity(level, boss, px, groundY, pz, 17.0f)
                level.addFreshEntity(pillar)
            }
            boss.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.25f, 1.2f)
        }
    }
}
