package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.level.Level
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.phys.AABB
import ru.rlyqaz.divinesouls.entity.ModEntities
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin

/** DreamBeamEntity — Логика и ИИ сущности — Столп сновидений (атака Сновидца) */
class DreamBeamEntity(
    entityType: EntityType<DreamBeamEntity>,
    level: Level
) : Entity(entityType, level) {

    var ownerUuid: UUID? = null
    var beamDamage: Float = 14.5f
    private var dealtDamage = false

    private var orbitCenterX = 0.0
    private var orbitCenterZ = 0.0
    private var orbitRadius = 0.0
    private var orbitAngle = 0.0
    private var orbitSpeed = 0.0
    private var fallbackY = 0.0

    companion object {
        private val TELEGRAPH_TICKS: EntityDataAccessor<Int> =
            SynchedEntityData.defineId(DreamBeamEntity::class.java, EntityDataSerializers.INT)
        private val ERUPTED: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(DreamBeamEntity::class.java, EntityDataSerializers.BOOLEAN)

        fun spawnAt(
            level: ServerLevel,
            owner: DreamerEntity,
            x: Double,
            y: Double,
            z: Double,
            delayTicks: Int,
            damage: Float = 14.5f
        ) {
            val beam = ModEntities.DREAM_BEAM.get().create(level) ?: return
            beam.setPos(x, y, z)
            beam.fallbackY = y
            beam.ownerUuid = owner.uuid
            beam.beamDamage = damage
            beam.entityData.set(TELEGRAPH_TICKS, delayTicks)
            beam.entityData.set(ERUPTED, false)
            level.addFreshEntity(beam)
        }

        fun spawnOrbiting(
            level: ServerLevel,
            owner: DreamerEntity,
            centerX: Double,
            fallbackY: Double,
            centerZ: Double,
            radius: Double,
            startAngle: Double,
            angularSpeed: Double,
            delayTicks: Int,
            damage: Float = 14.5f
        ) {
            val beam = ModEntities.DREAM_BEAM.get().create(level) ?: return
            beam.orbitCenterX = centerX
            beam.orbitCenterZ = centerZ
            beam.orbitRadius = radius
            beam.orbitAngle = startAngle
            beam.orbitSpeed = angularSpeed
            beam.fallbackY = fallbackY

            val sx = centerX + cos(startAngle) * radius
            val sz = centerZ + sin(startAngle) * radius
            val sy = resolveGroundY(level, sx, sz, fallbackY)
            beam.setPos(sx, sy, sz)

            beam.ownerUuid = owner.uuid
            beam.beamDamage = damage
            beam.entityData.set(TELEGRAPH_TICKS, delayTicks)
            beam.entityData.set(ERUPTED, false)
            level.addFreshEntity(beam)
        }

        private fun resolveGroundY(level: ServerLevel, px: Double, pz: Double, fallback: Double): Double {
            val surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(px), Mth.floor(pz)).toDouble()
            return if (surfY > 20.0) surfY else fallback
        }
    }

    init {
        this.noPhysics = true
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        builder.define(TELEGRAPH_TICKS, 24)
        builder.define(ERUPTED, false)
    }

    fun isErupted(): Boolean = entityData.get(ERUPTED)
    fun getTelegraphTicks(): Int = entityData.get(TELEGRAPH_TICKS)

    override fun tick() {
        super.tick()
        if (level().isClientSide) return

        val serverLevel = level() as ServerLevel

        if (orbitRadius > 0.01) {
            orbitAngle += orbitSpeed
            val nx = orbitCenterX + cos(orbitAngle) * orbitRadius
            val nz = orbitCenterZ + sin(orbitAngle) * orbitRadius
            val ny = resolveGroundY(serverLevel, nx, nz, fallbackY)
            setPos(nx, ny, nz)
        }

        val left = entityData.get(TELEGRAPH_TICKS)

        if (!isErupted()) {
            if (left > 1) {
                entityData.set(TELEGRAPH_TICKS, left - 1)
            } else {
                entityData.set(TELEGRAPH_TICKS, 12)
                entityData.set(ERUPTED, true)
                erupt(serverLevel)
            }
        } else {
            if (left > 1) {
                entityData.set(TELEGRAPH_TICKS, left - 1)
            } else {
                discard()
            }
        }
    }

    private fun erupt(serverLevel: ServerLevel) {
        if (dealtDamage) return
        dealtDamage = true

        serverLevel.playSound(null, x, y + 1.0, z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.35f, 1.35f)
        serverLevel.sendParticles(ParticleTypes.END_ROD, x, y + 0.6, z, 18, 0.9, 0.3, 0.9, 0.08)

        val ownerEntity = ownerUuid?.let { serverLevel.getEntity(it) as? LivingEntity }
        val pillarBox = AABB(x - 1.85, y - 1.0, z - 1.85, x + 1.85, y + 96.0, z + 1.85)
        val hits = serverLevel.getEntitiesOfClass(LivingEntity::class.java, pillarBox) {
            DreamerEntity.isValidDreamerTarget(it)
        }
        for (victim in hits) {
            victim.invulnerableTime = 0
            victim.hurt(damageSources().indirectMagic(this, ownerEntity), beamDamage)
            victim.addEffect(MobEffectInstance(MobEffects.DARKNESS, 60, 0), ownerEntity)
        }
    }

    override fun shouldRenderAtSqrDistance(distance: Double): Boolean = distance < 128.0 * 128.0

    override fun readAdditionalSaveData(compound: CompoundTag) {
        if (compound.hasUUID("OwnerUuid")) ownerUuid = compound.getUUID("OwnerUuid")
        beamDamage = compound.getFloat("BeamDamage")
        entityData.set(TELEGRAPH_TICKS, compound.getInt("TelegraphTicks"))
        entityData.set(ERUPTED, compound.getBoolean("Erupted"))
        orbitCenterX = compound.getDouble("OrbitCenterX")
        orbitCenterZ = compound.getDouble("OrbitCenterZ")
        orbitRadius = compound.getDouble("OrbitRadius")
        orbitAngle = compound.getDouble("OrbitAngle")
        orbitSpeed = compound.getDouble("OrbitSpeed")
        fallbackY = compound.getDouble("FallbackY")
    }

    override fun addAdditionalSaveData(compound: CompoundTag) {
        ownerUuid?.let { compound.putUUID("OwnerUuid", it) }
        compound.putFloat("BeamDamage", beamDamage)
        compound.putInt("TelegraphTicks", getTelegraphTicks())
        compound.putBoolean("Erupted", isErupted())
        compound.putDouble("OrbitCenterX", orbitCenterX)
        compound.putDouble("OrbitCenterZ", orbitCenterZ)
        compound.putDouble("OrbitRadius", orbitRadius)
        compound.putDouble("OrbitAngle", orbitAngle)
        compound.putDouble("OrbitSpeed", orbitSpeed)
        compound.putDouble("FallbackY", fallbackY)
    }
}
