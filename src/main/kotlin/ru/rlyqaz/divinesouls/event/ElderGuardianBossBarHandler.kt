package ru.rlyqaz.divinesouls.event

import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerBossEvent
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.BossEvent
import net.minecraft.world.entity.monster.ElderGuardian
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.event.server.ServerStoppingEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import java.util.HashMap
import java.util.UUID

/** ElderGuardianBossBarHandler — Объединённый боссбар Древних стражей в подводных крепостях */
object ElderGuardianBossBarHandler {

    private val playerBars = HashMap<UUID, ServerBossEvent>()

    @Suppress("unused")
    @SubscribeEvent
    fun onServerStopping(@Suppress("UNUSED_PARAMETER") event: ServerStoppingEvent) {
        playerBars.values.forEach { it.removeAllPlayers() }
        playerBars.clear()
    }

    @Suppress("unused")
    @SubscribeEvent
    fun onServerTick(event: ServerTickEvent.Post) {
        val server = event.server
        if (server.tickCount % 5 != 0) return

        val onlineIds = HashSet<UUID>()

        for (player: ServerPlayer in server.playerList.players) {
            onlineIds.add(player.uuid)
            val level = player.serverLevel()

            if (!player.isAlive || player.isSpectator) {
                removePlayerBar(player)
                continue
            }

            val nearbyGuardians = level.getEntitiesOfClass(
                ElderGuardian::class.java,
                player.boundingBox.inflate(64.0)
            ) { it.isAlive && !it.isRemoved }

            if (nearbyGuardians.isEmpty()) {
                removePlayerBar(player)
                continue
            }

            val mergedGuardians = LinkedHashSet<ElderGuardian>()
            for (g in nearbyGuardians) {
                mergedGuardians.addAll(
                    level.getEntitiesOfClass(
                        ElderGuardian::class.java,
                        g.boundingBox.inflate(56.0)
                    ) { it.isAlive && !it.isRemoved }
                )
            }

            var currentHp = 0.0f
            var maxHp = 0.0f
            for (g in mergedGuardians) {
                currentHp += g.health.coerceAtLeast(0.0f)
                maxHp += g.maxHealth.coerceAtLeast(1.0f)
            }

            val title = mergedGuardians.first().displayName ?: Component.translatable("entity.minecraft.elder_guardian")

            val bossBar = playerBars.computeIfAbsent(player.uuid) {
                ServerBossEvent(
                    title,
                    BossEvent.BossBarColor.BLUE,
                    BossEvent.BossBarOverlay.NOTCHED_10
                ).apply { addPlayer(player) }
            }

            bossBar.name = title
            bossBar.progress = if (maxHp > 0.0f) (currentHp / maxHp).coerceIn(0.0f, 1.0f) else 0.0f
            if (!bossBar.players.contains(player)) {
                bossBar.addPlayer(player)
            }
        }

        val iter = playerBars.entries.iterator()
        while (iter.hasNext()) {
            val entry = iter.next()
            if (entry.key !in onlineIds) {
                entry.value.removeAllPlayers()
                iter.remove()
            }
        }
    }

    private fun removePlayerBar(player: ServerPlayer) {
        val bar = playerBars.remove(player.uuid) ?: return
        bar.removePlayer(player)
    }
}
