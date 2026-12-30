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
import org.joml.Vector3f
import java.util.Optional
import java.util.UUID

/** CreationCrystalEntity — Логика и ИИ сущности — Кристалл Мироздания (связанный кристалл Офанима) */
class CreationCrystalEntity(type: EntityType<out Monster>, level: Level) : Monster(type, level) {
    var bossUuid: UUID? = null
    var slotIndex: Int = 0
    var homePos: BlockPos? = null

    companion object {
        private val DATA_BOSS_ID: EntityDataAccessor<Int> =
            SynchedEntityData.defineId(CreationCrystalEntity::class.java, EntityDataSerializers.INT)
        private val DATA_BEAM_STATE: EntityDataAccessor<Int> =
            SynchedEntityData.defineId(CreationCrystalEntity::class.java, EntityDataSerializers.INT)
        private val DATA_AIM_POS: EntityDataAccessor<Optional<BlockPos>> =
            SynchedEntityData.defineId(CreationCrystalEntity::class.java, EntityDataSerializers.OPTIONAL_BLOCK_POS)
        private val DATA_AIM_OFFSET: EntityDataAccessor<Vector3f> =
            SynchedEntityData.defineId(CreationCrystalEntity::class.java, EntityDataSerializers.VECTOR3)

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

    var syncedBossEntityId: Int
        get() = entityData.get(DATA_BOSS_ID)
        set(v) = entityData.set(DATA_BOSS_ID, v)

    // 0 = нет луча по игроку, 1 = тонкий луч прицеливания, 2 = яркий выстрел лучом
    var beamState: Int
        get() = entityData.get(DATA_BEAM_STATE)
        set(v) = entityData.set(DATA_BEAM_STATE, v)

    val isChargingBeam: Boolean
        get() = beamState != 0

    fun getAimVec(): Vec3? {
        val base = entityData.get(DATA_AIM_POS).orElse(null) ?: return null
        val off = entityData.get(DATA_AIM_OFFSET)
        return Vec3(base.x + off.x.toDouble(), base.y + off.y.toDouble(), base.z + off.z.toDouble())
    }

    private fun setAimVec(vec: Vec3?) {
        if (vec == null) {
            entityData.set(DATA_AIM_POS, Optional.empty())
        } else {
            val bp = BlockPos.containing(vec)
            entityData.set(DATA_AIM_POS, Optional.of(bp))
            entityData.set(DATA_AIM_OFFSET, Vector3f((vec.x - bp.x).toFloat(), (vec.y - bp.y).toFloat(), (vec.z - bp.z).toFloat()))
        }
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(DATA_BOSS_ID, -1)
        builder.define(DATA_BEAM_STATE, 0)
        builder.define(DATA_AIM_POS, Optional.empty())
        builder.define(DATA_AIM_OFFSET, Vector3f())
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
        var boss = bossUuid?.let { serverLevel.getEntity(it) as? PrimordialOphanimEntity }
        if (boss == null) {
            boss = serverLevel.getEntitiesOfClass(
                PrimordialOphanimEntity::class.java,
                boundingBox.inflate(96.0)
            ) { it.isAlive && !it.isRemoved }.firstOrNull()
            if (boss != null) {
                bossUuid = boss.uuid
            }
        }
        if (boss != null && (!boss.isAlive || boss.isRemoved)) {
            discard()
            return
        }
        if (boss == null) {
            return
        }
        if (syncedBossEntityId != boss.id) syncedBossEntityId = boss.id

        // Лечим Офанима на 25 HP каждую секунду (3D-луч от кристалла к боссу рисуется рендерером постоянно!)
        if (tickCount % 20 == 0 && boss.health < boss.maxHealth) {
            boss.heal(25.0f)
        }

        val cycle = (boss.tickCount + slotIndex * 36) % 108
        val players = serverLevel.getEntitiesOfClass(Player::class.java, boundingBox.inflate(48.0)) {
            it.isAlive && !it.isCreative && !it.isSpectator
        }
        if (players.isEmpty()) {
            beamState = 0
            setAimVec(null)
            return
        }

        if (cycle == 8) {
            val chosen = players[slotIndex % players.size]
            val lead = chosen.deltaMovement.scale(8.0)
            val aimPoint = chosen.position().add(lead.x, 0.9, lead.z)
            setAimVec(aimPoint)
            beamState = 1
            playSound(SoundEvents.BEACON_ACTIVATE, 1.1f, 1.4f)
        } else if (cycle == 32) {
            val aim = getAimVec()
            beamState = 2
            if (aim != null) fireChargedBeam(serverLevel, aim)
        } else if (cycle == 40) {
            beamState = 0
            setAimVec(null)
        } else if (cycle == 68) {
            fireMultiplayerOrbVolley(serverLevel, players)
        }
    }

    private fun fireChargedBeam(level: ServerLevel, targetPoint: Vec3) {
        val start = position().add(0.0, 1.1, 0.0)
        val dir = targetPoint.subtract(start).let { if (it.lengthSqr() > 0.001) it.normalize() else Vec3(0.0, -1.0, 0.0) }
        val end = start.add(dir.scale(42.0))
        setAimVec(end)
        level.sendParticles(ParticleTypes.END_ROD, end.x, end.y, end.z, 18, 0.35, 0.35, 0.35, 0.06)
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.9f, 1.6f)
        val hitPlayers = level.getEntitiesOfClass(Player::class.java, boundingBox.inflate(44.0)) {
            it.isAlive && !it.isCreative && !it.isSpectator && it.boundingBox.inflate(0.85).clip(start, end).isPresent
        }
        for (hp in hitPlayers) hp.hurt(level.damageSources().indirectMagic(this, this), 18.0f)
    }

    private fun fireMultiplayerOrbVolley(level: ServerLevel, players: List<Player>) {
        val start = position().add(0.0, 1.1, 0.0)
        for (idx in players.indices) {
            if (players.size > 1 && idx % 3 != slotIndex) continue
            val target = players[idx]
            val predicted = target.getEyePosition(0.5f).add(target.deltaMovement.scale(6.0))
            val to = predicted.subtract(start).normalize()
            val bolt = OneiriteBoltEntity(level, this, 12.0f, true)
            bolt.setPos(start.x, start.y, start.z)
            bolt.deltaMovement = to.scale(1.45)
            level.addFreshEntity(bolt)
        }
        playSound(SoundEvents.BEACON_POWER_SELECT, 1.0f, 1.55f)
    }

    override fun hurt(source: DamageSource, amount: Float): Boolean {
        val attacker = source.entity
        if (attacker !is Player) return false
        return super.hurt(source, amount)
    }

    override fun addAdditionalSaveData(compound: CompoundTag) {
        super.addAdditionalSaveData(compound)
        bossUuid?.let { compound.putUUID("BossUuid", it) }
        compound.putInt("SlotIndex", slotIndex)
        homePos?.let { compound.putLong("HomePos", it.asLong()) }
    }

    override fun readAdditionalSaveData(compound: CompoundTag) {
        super.readAdditionalSaveData(compound)
        if (compound.hasUUID("BossUuid")) bossUuid = compound.getUUID("BossUuid")
        slotIndex = compound.getInt("SlotIndex")
        if (compound.contains("HomePos")) homePos = BlockPos.of(compound.getLong("HomePos"))
    }

    override fun push(x: Double, y: Double, z: Double) {}
    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false
    override fun getHurtSound(source: DamageSource): SoundEvent = SoundEvents.AMETHYST_CLUSTER_BREAK
    override fun getDeathSound(): SoundEvent = SoundEvents.AMETHYST_BLOCK_BREAK

    override fun die(cause: DamageSource) {
        val serverLevel = level() as? ServerLevel
        if (serverLevel != null && !isRemoved) {
            val cx = x
            val cy = y + 1.0
            val cz = z
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, cx, cy, cz, 4, 0.35, 0.35, 0.35, 0.0)
            serverLevel.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 18, 0.5, 0.5, 0.5, 0.09)
            serverLevel.playSound(null, cx, cy, cz, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.95f, 1.35f)

            val radius = 6.0
            val targets = serverLevel.getEntitiesOfClass(
                net.minecraft.world.entity.LivingEntity::class.java,
                boundingBox.inflate(radius)
            ) { it != this && it.isAlive && it !is PrimordialOphanimEntity && it !is CreationCrystalEntity }

            for (entity in targets) {
                if (entity.isSpectator) continue
                val diff = entity.position().subtract(cx, y, cz)
                val horiz = Vec3(diff.x, 0.0, diff.z)
                val dist = horiz.length()
                val dir = if (dist > 0.001) horiz.normalize() else Vec3(1.0, 0.0, 0.0)
                val strength = (1.0 - (dist / radius).coerceIn(0.0, 0.85)) * 1.35
                entity.setDeltaMovement(dir.x * strength, 0.45, dir.z * strength)
                entity.hurtMarked = true
                if (entity is net.minecraft.server.level.ServerPlayer) {
                    entity.connection.send(net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(entity))
                }
            }

            val anchorPos = homePos ?: blockPosition()
            for (dy in 0 downTo -6) {
                val firePos = anchorPos.offset(0, dy, 0)
                val below = firePos.below()
                if (serverLevel.getBlockState(firePos).isAir &&
                    serverLevel.getBlockState(below).isFaceSturdy(serverLevel, below, net.minecraft.core.Direction.UP)
                ) {
                    serverLevel.setBlock(firePos, net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState(), 3)
                    break
                }
            }
        }
        super.die(cause)
        if (!level().isClientSide) discard()
    }
}
