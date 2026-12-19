package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.LivingEntity
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModWeapons

/** EnrichedAbyssaliteEquipmentHandler — Бонусный урон пламенем душ меча из Обогащённого абиссалита */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object EnrichedAbyssaliteEquipmentHandler {
    @SubscribeEvent
    fun onEnrichedSwordAttack(event: AttackEntityEvent) {
        val player = event.entity
        val target = event.target
        val level = player.level()
        if (level.isClientSide || target !is LivingEntity) return
        if (!player.mainHandItem.`is`(ModWeapons.ENRICHED_ABYSSALITE_SWORD.get())) return
        val attackStrength = player.getAttackStrengthScale(0.5f)
        if (attackStrength < 0.5f) return
        if (player.random.nextFloat() < 0.55f * attackStrength) {
            val serverLevel = level as ServerLevel
            target.hurt(serverLevel.damageSources().indirectMagic(player, player), 12.5f * attackStrength)
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 1.1f, 1.35f)
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.x, target.getY(0.5), target.z, 22, 0.35, 0.4, 0.35, 0.08)
        }
    }
}
