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

@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object EnrichedAbyssaliteEquipmentHandler {
    @SubscribeEvent
    fun onEnrichedSwordAttack(event: AttackEntityEvent) {
        val player = event.entity
        val target = event.target
        val level = player.level()
        if (level.isClientSide || target !is LivingEntity) return
        val isEnriched = player.mainHandItem.`is`(ModWeapons.ENRICHED_ABYSSALITE_SWORD.get())
        val isOneirite = player.mainHandItem.`is`(ModWeapons.ONEIRITE_SWORD.get())
        if (!isEnriched && !isOneirite) return
        val attackStrength = player.getAttackStrengthScale(0.5f)
        if (attackStrength.compareTo(0.5f) == -1) return
        val chance = if (isOneirite) 0.62f else 0.55f
        val bonusDmg = if (isOneirite) 17.5f else 12.5f
        if (player.random.nextFloat().compareTo(chance * attackStrength) == -1) {
            val serverLevel = level as ServerLevel
            target.hurt(serverLevel.damageSources().indirectMagic(player, player), bonusDmg * attackStrength)
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 1.15f, if (isOneirite) 1.55f else 1.35f)
            serverLevel.sendParticles(if (isOneirite) ParticleTypes.END_ROD else ParticleTypes.SOUL_FIRE_FLAME, target.x, target.getY(0.5), target.z, 26, 0.4, 0.45, 0.4, 0.09)
        }
    }
}
