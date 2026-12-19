package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.nbt.CompoundTag
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.phys.AABB
import ru.rlyqaz.divinesouls.entity.ModEntities
import java.util.UUID

/** CelestialPillarEntity — Логика и ИИ сущности — Небесный луч (атака Первозданного Офанима) */
class CelestialPillarEntity(type: EntityType<out Entity>, level: Level) : Entity(type, level) {
    var ownerUuid: UUID? = null
    var damageAmount: Float = 17.0f
    private var damagedDone = false

    companion object {
        private val DATA_AGE: EntityDataAccessor<Int> =
            SynchedEntityData.defineId(CelestialPillarEntity::class.java, EntityDataSerializers.INT)
    }

    constructor(level: Level, owner: LivingEntity, x: Double, y: Double, z: Double, damage: Float) : this(
        ModEntities.CELESTIAL_PILLAR.get(), level
    ) {
        this.ownerUuid = owner.uuid
        this.damageAmount = damage
        setPos(x, y, z)
    }

    var pillarAge: Int
        get() = entityData.get(DATA_AGE)
        set(v) = entityData.set(DATA_AGE, v)

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        builder.define(DATA_AGE, 0)
    }

    override fun tick() {
        super.tick()
        if (!level().isClientSide) {
            val next = pillarAge + 1
            pillarAge = next
            val serverLevel = level() as ServerLevel
            if (next == 19 && !damagedDone) {
                damagedDone = true
                serverLevel.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.9f, 1.35f)
                val ownerEnt = ownerUuid?.let { serverLevel.getEntity(it) }
                val box = AABB(x - 1.45, y - 8.0, z - 1.45, x + 1.45, y + 18.0, z + 1.45)
                val victims = serverLevel.getEntitiesOfClass(Player::class.java, box) {
                    it.isAlive && !it.isCreative && !it.isSpectator
                }
                for (v in victims) {
                    v.hurt(serverLevel.damageSources().indirectMagic(this, ownerEnt), damageAmount)
                }
            }
            if (next >= 27) {
                discard()
            }
        }
    }

    override fun readAdditionalSaveData(tag: CompoundTag) {
        if (tag.hasUUID("OwnerUuid")) ownerUuid = tag.getUUID("OwnerUuid")
        damageAmount = tag.getFloat("DamageAmount")
    }

    override fun addAdditionalSaveData(tag: CompoundTag) {
        ownerUuid?.let { tag.putUUID("OwnerUuid", it) }
        tag.putFloat("DamageAmount", damageAmount)
    }
}
