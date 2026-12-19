package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.LivingEntity
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent
import ru.rlyqaz.divinesouls.item.ModWeapons

/** EndCrystalEquipmentHandler — Бонусный магический урон меча Самоцвета Энда */
object EndCrystalEquipmentHandler {
    @SubscribeEvent
    fun onCrystalWeaponAttack(event: AttackEntityEvent) {
        val player = event.entity
        val target = event.target
        val level = player.level()
        if (!level.isClientSide && target is LivingEntity) {
            if (player.mainHandItem.`is`(ModWeapons.END_CRYSTAL_SWORD.get())) {
                val attackStrength = player.getAttackStrengthScale(0.5f)
                if (attackStrength < 0.5f) return
                val procChance = 0.35f * attackStrength
                if (player.random.nextFloat() < procChance) {
                    val serverLevel = level as ServerLevel
                    val pos = target.blockPosition()
                    val bonusDamage = 5.5f * attackStrength
                    target.hurt(serverLevel.damageSources().magic(), bonusDamage)
                    serverLevel.playSound(
                        null, pos,
                        SoundEvents.AMETHYST_CLUSTER_BREAK,
                        SoundSource.PLAYERS, 1.5f, 1.2f
                    )
                    serverLevel.sendParticles(
                        ParticleTypes.WITCH,
                        target.x, target.getY(0.5), target.z,
                        25, 0.3, 0.3, 0.3, 0.1
                    )
                }
            }
        }
    }
}
