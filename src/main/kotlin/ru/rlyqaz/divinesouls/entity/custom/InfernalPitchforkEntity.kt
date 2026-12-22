package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.Level
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.entity.ModEntities
import ru.rlyqaz.divinesouls.item.ModWeapons
import ru.rlyqaz.divinesouls.item.custom.InfernalPitchforkItem

/** InfernalPitchforkEntity — Брошенные Адские вилы с возвратом по Верности и адским столбом пламени */
class InfernalPitchforkEntity : AbstractArrow {

    companion object {
        private val ID_FOIL: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(InfernalPitchforkEntity::class.java, EntityDataSerializers.BOOLEAN)
    }

    private var dealtDamage = false
    var clientSideReturnTridentTickCount = 0

    constructor(type: EntityType<out InfernalPitchforkEntity>, level: Level) : super(type, level)

    constructor(level: Level, shooter: LivingEntity, stack: ItemStack) : super(ModEntities.INFERNAL_PITCHFORK.get(), shooter, level, stack, null) {
        entityData.set(ID_FOIL, stack.hasFoil())
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(ID_FOIL, false)
    }

    fun isFoil(): Boolean = entityData.get(ID_FOIL)

    override fun tick() {
        if (inGroundTime >= 2) {
            dealtDamage = true
        }
        val owner = owner
        val loyaltyLvl = InfernalPitchforkItem.getEnchantmentLevel(level(), pickupItemStackOrigin, Enchantments.LOYALTY)
        if (dealtDamage && loyaltyLvl != 0 && owner != null) {
            if (!isAcceptableReturnOwner()) {
                if (!level().isClientSide && pickup == Pickup.ALLOWED) {
                    spawnAtLocation(pickupItem, 0.1f)
                }
                discard()
            } else {
                isNoPhysics = true
                val toOwner = owner.eyePosition.subtract(position())
                setPosRaw(x, y + toOwner.y * 0.025, z)
                if (level().isClientSide) {
                    yOld = y
                }
                val pullSpeed = 0.09 + loyaltyLvl * 0.035
                deltaMovement = deltaMovement.scale(0.92).add(toOwner.normalize().scale(pullSpeed))
                if (clientSideReturnTridentTickCount == 0) {
                    playSound(SoundEvents.TRIDENT_RETURN, 10.0f, 0.9f)
                }
                clientSideReturnTridentTickCount++
            }
        }
        super.tick()
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.0, 0.0)
        }
    }

    private fun isAcceptableReturnOwner(): Boolean {
        val owner = owner
        return owner != null && owner.isAlive && (owner !is ServerPlayer || !owner.isSpectator)
    }

    override fun findHitEntity(startVec: Vec3, endVec: Vec3): EntityHitResult? {
        return if (dealtDamage) null else super.findHitEntity(startVec, endVec)
    }

    override fun onHitEntity(result: EntityHitResult) {
        val target = result.entity
        val shooter = owner
        var dmg = 14.5f
        val impalingLvl = InfernalPitchforkItem.getEnchantmentLevel(level(), pickupItemStackOrigin, Enchantments.IMPALING)
        if (impalingLvl != 0) {
            dmg += impalingLvl * 2.5f
        }
        val source = damageSources().trident(this, shooter ?: this)
        dealtDamage = true
        if (target.hurt(source, dmg)) {
            if (target.type == EntityType.ENDERMAN) return
            if (target is LivingEntity) {
                target.igniteForSeconds(6.0f)
                doPostHurtEffects(target)
            }
        }
        deltaMovement = deltaMovement.multiply(-0.02, -0.15, -0.02)
        playSound(SoundEvents.TRIDENT_HIT, 1.0f, 0.85f)

        val serverLevel = level() as? ServerLevel ?: return
        val channelingLvl = InfernalPitchforkItem.getEnchantmentLevel(level(), pickupItemStackOrigin, Enchantments.CHANNELING)
        if (channelingLvl != 0) {
            triggerInfernalFlamePillar(serverLevel, target.position(), shooter)
        }
    }

    override fun onHitBlock(result: BlockHitResult) {
        super.onHitBlock(result)
        dealtDamage = true
        val serverLevel = level() as? ServerLevel ?: return
        val channelingLvl = InfernalPitchforkItem.getEnchantmentLevel(level(), pickupItemStackOrigin, Enchantments.CHANNELING)
        if (channelingLvl != 0) {
            triggerInfernalFlamePillar(serverLevel, result.location, owner)
        }
    }

    private fun triggerInfernalFlamePillar(serverLevel: ServerLevel, pos: Vec3, shooter: net.minecraft.world.entity.Entity?) {
        serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85f, 1.15f)
        serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 0.75f)
        for (step in 0..8) {
            serverLevel.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + step * 0.55, pos.z, 10, 0.45, 0.25, 0.45, 0.04)
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y + step * 0.55, pos.z, 3, 0.3, 0.2, 0.3, 0.02)
        }
        val box = net.minecraft.world.phys.AABB(pos.x - 3.2, pos.y - 1.0, pos.z - 3.2, pos.x + 3.2, pos.y + 4.5, pos.z + 3.2)
        val victims = serverLevel.getEntitiesOfClass(LivingEntity::class.java, box) { it.isAlive && it != shooter }
        for (v in victims) {
            v.igniteForSeconds(6.0f)
            v.hurt(damageSources().inFire(), 9.0f)
        }
    }

    override fun tryPickup(player: Player): Boolean {
        return super.tryPickup(player) || (isNoPhysics && ownedBy(player) && player.inventory.add(pickupItem))
    }

    override fun getDefaultHitGroundSoundEvent(): SoundEvent = SoundEvents.TRIDENT_HIT_GROUND
    override fun getDefaultPickupItem(): ItemStack = ItemStack(ModWeapons.INFERNAL_PITCHFORK.get())
    override fun getWaterInertia(): Float = 0.99f
}
