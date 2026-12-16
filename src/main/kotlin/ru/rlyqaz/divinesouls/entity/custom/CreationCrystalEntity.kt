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
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.ai.attributes.AttributeSupplier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import java.util.UUID

class CreationCrystalEntity(type: EntityType<out Monster>, level: Level) : Monster(type, level) {
    var bossUuid: UUID? = null
    var slotIndex: Int = 0
    var homePos: BlockPos? = null
    private var beamTargetPos: Vec3? = null

    companion object {
        private val DATA_CHARGING: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(CreationCrystalEntity::class.java, EntityDataSerializers.BOOLEAN)

        fun createAttributes(): AttributeSupplier.Builder = createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 180.0)
            .add(Attributes.MOVEMENT_SPEED, 0.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.ARMOR, 6.0)
    }

    init {
        isNoGravity = true
        xpReward = 25
    }

    var isChargingBeam: Boolean
        get() = entityData.get(DATA_CHARGING)
        set(v) = entityData.set(DATA_CHARGING, v)

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(DATA_CHARGING, false)
    }

    override fun registerGoals() {}

    override fun aiStep() {
        super.aiStep()
        deltaMovement = Vec3.ZERO
        fallDistance = 0.0f
        homePos?.let { setPos(it.x + 0.5, it.y.toDouble(), it.z + 0.5) }
    }

    override fun customServerAiStep() {
        super.customServerAiStep()
        val serverLevel = level() as? ServerLevel ?: return
        val boss = bossUuid?.let { serverLevel.getEntity(it) as? PrimordialOphanimEntity }
        if (boss == null || !boss.isAlive || boss.isRemoved) {
            if (tickCount.compareTo(40) == 1) discard()
            return
        }

        // Каждые 20 тиков лечим Офанима на 25 HP и рисуем связующий золотой луч
        if (tickCount % 20 == 0 && boss.health.compareTo(boss.maxHealth) == -1) {
            boss.heal(25.0f)
            drawBeam(serverLevel, position().add(0.0, 0.9, 0.0), boss.position().add(0.0, 1.6, 0.0), true)
        }

        // Синхронизированный 120-тиковый цикл всех 3 кристаллов (адаптирован под мультиплеер)
        val cycle = (boss.tickCount + slotIndex * 40) % 120
        val players = serverLevel.getEntitiesOfClass(Player::class.java, boundingBox.inflate(46.0)) {
            it.isAlive && !it.isCreative && !it.isSpectator
        }
        if (players.isEmpty()) {
            isChargingBeam = false
            beamTargetPos = null
            return
        }

        if (cycle == 10) {
            val chosen = players[slotIndex % players.size]
            beamTargetPos = chosen.position().add(0.0, 0.9, 0.0)
            isChargingBeam = true
            playSound(SoundEvents.BEACON_ACTIVATE, 1.1f, 1.35f)
        } else if (cycle in 11..34) {
            val aim = beamTargetPos ?: return
            if (cycle % 2 == 0) drawBeam(serverLevel, position().add(0.0, 0.9, 0.0), aim, false)
        } else if (cycle == 35) {
            val aim = beamTargetPos
            isChargingBeam = false
            beamTargetPos = null
            if (aim != null) fireChargedBeam(serverLevel, aim)
        } else if (cycle == 75) {
            fireMultiplayerOrbVolley(serverLevel, players)
        }
    }

    private fun drawBeam(level: ServerLevel, from: Vec3, to: Vec3, isHeal: Boolean) {
        val dist = from.distanceTo(to)
        val steps = (dist * 2.5).toInt().coerceIn(4, 60)
        for (i in 1..steps) {
            val p = from.lerp(to, i.toDouble() / steps)
            level.sendParticles(if (isHeal) ParticleTypes.END_ROD else ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0)
        }
    }

    private fun fireChargedBeam(level: ServerLevel, targetPoint: Vec3) {
        val start = position().add(0.0, 0.9, 0.0)
        val dir = targetPoint.subtract(start).let { if (it.lengthSqr().compareTo(0.001) == 1) it.normalize() else Vec3(0.0, -1.0, 0.0) }
        val end = start.add(dir.scale(38.0))
        for (i in 1..76) {
            val p = start.lerp(end, i / 76.0)
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 2, 0.08, 0.08, 0.08, 0.0)
        }
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.9f, 1.55f)
        val hitPlayers = level.getEntitiesOfClass(Player::class.java, boundingBox.inflate(40.0)) {
            it.isAlive && !it.isCreative && !it.isSpectator && it.boundingBox.inflate(0.75).clip(start, end).isPresent
        }
        for (hp in hitPlayers) hp.hurt(level.damageSources().indirectMagic(this, this), 18.0f)
    }

    private fun fireMultiplayerOrbVolley(level: ServerLevel, players: List<Player>) {
        val start = position().add(0.0, 0.9, 0.0)
        for (idx in players.indices) {
            if (players.size > 1 && idx % 3 != slotIndex) continue
            val target = players[idx]
            val to = target.getEyePosition(0.5f).subtract(start).normalize()
            val bolt = OneiriteBoltEntity(level, this, 11.0f, false)
            bolt.setPos(start.x, start.y, start.z)
            bolt.deltaMovement = to.scale(1.35)
            level.addFreshEntity(bolt)
        }
        playSound(SoundEvents.BEACON_POWER_SELECT, 0.9f, 1.6f)
    }

    override fun push(x: Double, y: Double, z: Double) {}
    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false
    override fun getHurtSound(source: DamageSource): SoundEvent = SoundEvents.AMETHYST_CLUSTER_BREAK
    override fun getDeathSound(): SoundEvent = SoundEvents.AMETHYST_BLOCK_BREAK

    override fun addAdditionalSaveData(tag: CompoundTag) {
        super.addAdditionalSaveData(tag)
        bossUuid?.let { tag.putUUID("BossUuid", it) }
        tag.putInt("SlotIndex", slotIndex)
        homePos?.let { tag.putLong("HomePos", it.asLong()) }
    }

    override fun readAdditionalSaveData(tag: CompoundTag) {
        super.readAdditionalSaveData(tag)
        if (tag.hasUUID("BossUuid")) bossUuid = tag.getUUID("BossUuid")
        slotIndex = tag.getInt("SlotIndex")
        if (tag.contains("HomePos")) homePos = BlockPos.of(tag.getLong("HomePos"))
    }
}
