package ru.rlyqaz.divinesouls.event

import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import ru.rlyqaz.divinesouls.block.custom.AlleyPortalBlock
import ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity
import kotlin.math.sqrt

/** AlleyAuraHandler — Аура Пустоты Финальной Аллеи (запрет выхода за центральный остров во время боя с Офанимом) */
object AlleyAuraHandler {

    @SubscribeEvent
    fun onPlayerTick(event: PlayerTickEvent.Post) {
        val player = event.entity
        val level = player.level()

        if (!level.isClientSide && player is ServerPlayer && player.tickCount % 15 == 0 && !player.isCreative && !player.isSpectator) {
            if (level.dimension() == AlleyPortalBlock.THE_ALLEY_KEY) {
                val serverLevel = level as ServerLevel
                val ophanimAlive = serverLevel.getEntitiesOfClass(
                    PrimordialOphanimEntity::class.java,
                    player.boundingBox.inflate(320.0)
                ) { it.isAlive && it.customDeathTicks == 0 }.isNotEmpty()

                if (ophanimAlive) {
                    val horizDist = sqrt((player.x * player.x) + (player.z * player.z))
                    val inTrialBridgeOrHall = (player.x in -24.0..24.0 && player.z in 100.0..166.0)
                    val outOfMainIsland = (!inTrialBridgeOrHall && horizDist > 108.0) || player.y < 58.0

                    if (outOfMainIsland) {
                        val extraDist = (horizDist - 108.0).coerceAtLeast(0.0)
                        val voidDmg = (6.0 + extraDist * 0.1).toFloat().coerceAtMost(24.0f)
                        EndAuraHandler.applyVoidPunishment(
                            player = player,
                            damageSource = serverLevel.damageSources().fellOutOfWorld(),
                            damage = voidDmg,
                            messageKey = "message.divinesouls.ophanim_out_of_bounds",
                            applyBlindness = false
                        )
                    }
                }
            }
        }
    }
}
