package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.nbt.CompoundTag
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.level.Level
import ru.rlyqaz.divinesouls.entity.ModEntities

/** EternityCutEntity — Логика и ИИ сущности — Пространственный разрез Двуручного меча Вечности */
class EternityCutEntity : Entity {
    companion object {
        private val DATA_ANGLE: EntityDataAccessor<Float> =
            SynchedEntityData.defineId(EternityCutEntity::class.java, EntityDataSerializers.FLOAT)
        const val MAX_LIFE = 8
    }

    var cutAngle: Float
        get() = entityData.get(DATA_ANGLE)
        set(value) = entityData.set(DATA_ANGLE, value)

    constructor(type: EntityType<out EternityCutEntity>, level: Level) : super(type, level) {
        this.noPhysics = true
    }

    constructor(level: ServerLevel, x: Double, y: Double, z: Double, angle: Float) : super(ModEntities.ETERNITY_CUT.get(), level) {
        this.noPhysics = true
        this.setPos(x, y, z)
        this.cutAngle = angle
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        builder.define(DATA_ANGLE, 0.0f)
    }

    override fun tick() {
        super.tick()
        if (tickCount > MAX_LIFE) {
            discard()
        }
    }

    override fun readAdditionalSaveData(compound: CompoundTag) {
        cutAngle = compound.getFloat("CutAngle")
    }

    override fun addAdditionalSaveData(compound: CompoundTag) {
        compound.putFloat("CutAngle", cutAngle)
    }
}
