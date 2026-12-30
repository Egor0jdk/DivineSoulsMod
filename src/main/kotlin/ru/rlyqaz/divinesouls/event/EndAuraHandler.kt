package ru.rlyqaz.divinesouls.event

import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import kotlin.math.sqrt

/** EndAuraHandler — Аура Пустоты (запрет выхода на внешние острова Энда до победы над Драконом) */
object EndAuraHandler {

    fun applyVoidPunishment(
        player: ServerPlayer,
        damageSource: DamageSource,
        damage: Float,
        messageKey: String,
        applyBlindness: Boolean = false
    ) {
        if (applyBlindness) {
            player.addEffect(MobEffectInstance(MobEffects.BLINDNESS, 100, 0, false, false))
            player.addEffect(MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, false))
        }
        player.hurt(damageSource, damage)
        player.sendSystemMessage(
            Component.translatable(messageKey).withStyle(net.minecraft.ChatFormatting.DARK_RED, net.minecraft.ChatFormatting.BOLD),
            true
        )
    }

    @SubscribeEvent
    fun onPlayerTick(event: PlayerTickEvent.Post) {
        val player = event.entity
        val level = player.level()

        if (!level.isClientSide && player is ServerPlayer && player.tickCount % 20 == 0 && !player.isCreative && !player.isSpectator) {
            if (level.dimension() == net.minecraft.world.level.Level.END) {
                val serverLevel = level as ServerLevel
                val isDragonKilled = serverLevel.dragonFight?.saveData()?.previouslyKilled ?: false

                if (!isDragonKilled) {
                    val distanceToCenter = sqrt((player.x * player.x) + (player.z * player.z))
                    if (distanceToCenter > 250.0) {
                        applyVoidPunishment(
                            player = player,
                            damageSource = serverLevel.damageSources().source(DamageTypes.WITHER),
                            damage = 4.0f,
                            messageKey = "message.divinesouls.void_aura",
                            applyBlindness = true
                        )
                    }
                }
            }
        }
    }
}
