package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.Projectile
import net.minecraft.world.entity.projectile.ProjectileUtil
import net.minecraft.world.level.Level
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import ru.rlyqaz.divinesouls.entity.ModEntities
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.sqrt

/** EternitySlashEntity — Логика и ИИ сущности — Пронзающий энергетический серп Двуручного меча Вечности */
class EternitySlashEntity : Projectile {
    private var damage: Float = 20.0f
    private var lifeTicks: Int = 0
    private val hitEntities = HashSet<UUID>()

    constructor(type: EntityType<out EternitySlashEntity>, level: Level) : super(type, level)
    constructor(level: ServerLevel, owner: LivingEntity, damage: Float) : super(ModEntities.ETERNITY_SLASH.get(), level) {
        this.owner = owner
        this.damage = damage
        this.noPhysics = true
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {}

    override fun tick() {
        super.tick()
        lifeTicks++
        if (lifeTicks > 28) { discard(); return }

        val motion = deltaMovement
        val horiz = sqrt(motion.x * motion.x + motion.z * motion.z)
        yRot = (atan2(motion.x, motion.z) * (180.0 / Math.PI)).toFloat()
        xRot = (atan2(motion.y, horiz) * (180.0 / Math.PI)).toFloat()

        if (!level().isClientSide) {
            val serverLevel = level() as ServerLevel
            val hit: HitResult = ProjectileUtil.getHitResultOnMoveVector(this) { !it.isSpectator && it != owner }
            if (hit is BlockHitResult && hit.type == HitResult.Type.BLOCK) {
                serverLevel.sendParticles(ParticleTypes.END_ROD, x, y, z, 16, 0.45, 0.25, 0.45, 0.06)
                discard()
                return
            }
            val targets = serverLevel.getEntitiesOfClass(LivingEntity::class.java, boundingBox.inflate(0.65, 0.35, 0.65)) {
                it != owner && it.isAlive && !hitEntities.contains(it.uuid) && !(owner is Player && it is Player && !(owner as Player).canHarmPlayer(it))
            }
            for (victim in targets) {
                hitEntities.add(victim.uuid)
                val attacker = owner as? LivingEntity
                val src = if (attacker != null) serverLevel.damageSources().indirectMagic(this, attacker) else serverLevel.damageSources().magic()
                victim.hurt(src, damage)
                serverLevel.sendParticles(ParticleTypes.END_ROD, victim.x, victim.getY(0.5), victim.z, 12, 0.35, 0.35, 0.35, 0.05)
            }
            serverLevel.sendParticles(ParticleTypes.END_ROD, x, y + 0.15, z, 3, 0.45, 0.08, 0.45, 0.01)
        }

        setPos(x + motion.x, y + motion.y, z + motion.z)
        yRotO = yRot
        xRotO = xRot
    }
}
