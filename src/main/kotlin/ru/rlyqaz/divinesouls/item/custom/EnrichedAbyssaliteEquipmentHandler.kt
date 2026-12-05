package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ArmorItem
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent
import net.neoforged.neoforge.event.entity.living.MobEffectEvent
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModArmorMaterials
import ru.rlyqaz.divinesouls.item.ModWeapons

@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object EnrichedAbyssaliteEquipmentHandler {

    @SubscribeEvent
    fun onArmorChange(event: LivingEquipmentChangeEvent) {
        val player = event.entity as? Player ?: return
        if (player.level().isClientSide || !event.slot.isArmor) return

        if (isFullEnrichedSetEquipped(player)) {
            val res = player.getEffect(MobEffects.DAMAGE_RESISTANCE)
            if (res == null || (!res.isInfiniteDuration && res.amplifier == 0)) {
                player.addEffect(
                    MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false, true)
                )
            }
            val nv = player.getEffect(MobEffects.NIGHT_VISION)
            if (nv == null || !nv.isInfiniteDuration) {
                player.addEffect(
                    MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, false, false, true)
                )
            }
            player.removeEffect(MobEffects.LEVITATION)
            player.removeEffect(MobEffects.DARKNESS)
        } else {
            val res = player.getEffect(MobEffects.DAMAGE_RESISTANCE)
            if (res != null && res.isInfiniteDuration && res.amplifier == 0) {
                player.removeEffect(MobEffects.DAMAGE_RESISTANCE)
            }
            val nv = player.getEffect(MobEffects.NIGHT_VISION)
            if (nv != null && nv.isInfiniteDuration) {
                player.removeEffect(MobEffects.NIGHT_VISION)
            }
        }
    }

    @SubscribeEvent
    fun onNegativeEffectApplicable(event: MobEffectEvent.Applicable) {
        val player = event.entity as? Player ?: return
        val eff = event.effectInstance?.effect ?: return
        if ((eff == MobEffects.LEVITATION || eff == MobEffects.DARKNESS) && isFullEnrichedSetEquipped(player)) {
            event.result = MobEffectEvent.Applicable.Result.DO_NOT_APPLY
        }
    }

    @SubscribeEvent
    fun onEnrichedSwordAttack(event: AttackEntityEvent) {
        val player = event.entity
        val target = event.target
        val level = player.level()
        if (level.isClientSide || target !is LivingEntity) return
        if (!player.mainHandItem.`is`(ModWeapons.ENRICHED_ABYSSALITE_SWORD.get())) return

        val attackStrength = player.getAttackStrengthScale(0.5f)
        if (attackStrength.compareTo(0.5f) == -1) return

        if (player.random.nextFloat().compareTo(0.45f * attackStrength) == -1) {
            val serverLevel = level as ServerLevel
            target.hurt(serverLevel.damageSources().indirectMagic(player, player), 8.5f * attackStrength)
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 1.1f, 1.35f)
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.x, target.getY(0.5), target.z, 22, 0.35, 0.4, 0.35, 0.08)
        }
    }

    private fun isFullEnrichedSetEquipped(player: Player): Boolean {
        val h = player.getItemBySlot(EquipmentSlot.HEAD).item
        val c = player.getItemBySlot(EquipmentSlot.CHEST).item
        val l = player.getItemBySlot(EquipmentSlot.LEGS).item
        val b = player.getItemBySlot(EquipmentSlot.FEET).item
        return h is ArmorItem && h.material == ModArmorMaterials.ENRICHED_ABYSSALITE &&
                c is ArmorItem && c.material == ModArmorMaterials.ENRICHED_ABYSSALITE &&
                l is ArmorItem && l.material == ModArmorMaterials.ENRICHED_ABYSSALITE &&
                b is ArmorItem && b.material == ModArmorMaterials.ENRICHED_ABYSSALITE
    }
}
