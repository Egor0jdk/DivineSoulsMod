package ru.rlyqaz.divinesouls.event

import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerBossEvent
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.BossEvent
import net.minecraft.world.entity.monster.ElderGuardian
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.event.server.ServerStoppingEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import java.util.ArrayList
import java.util.Comparator
import java.util.HashMap
import java.util.HashSet
import java.util.UUID

/** ElderGuardianBossBarHandler — Объединённый боссбар Древних стражей группами до 3 особей с сохранением общего пула HP */
object ElderGuardianBossBarHandler {

    private const val MAX_PER_CLUSTER = 3

    private class GuardianCluster(
        val id: UUID,
        val dim: ResourceKey<Level>,
        var center: Vec3,
        val memberIds: HashSet<UUID>,
        var lockedMaxHp: Float
    )

    private val playerClusterBars = HashMap<UUID, HashMap<UUID, ServerBossEvent>>()
    private val activeClusters = ArrayList<GuardianCluster>()

    @Suppress("unused")
    @SubscribeEvent
    fun onServerStopping(@Suppress("UNUSED_PARAMETER") event: ServerStoppingEvent) {
        playerClusterBars.values.forEach { map -> map.values.forEach { it.removeAllPlayers() } }
        playerClusterBars.clear()
        activeClusters.clear()
    }

    @Suppress("unused")
    @SubscribeEvent
    fun onServerTick(event: ServerTickEvent.Post) {
        val server = event.server
        if (server.tickCount % 5 != 0) return

        val onlineIds = HashSet<UUID>()
        val aliveByCluster = HashMap<UUID, ArrayList<ElderGuardian>>()

        for (lvl in server.allLevels) {
            val dim = lvl.dimension()
            val allAlive = ArrayList<ElderGuardian>()
            for (e in lvl.allEntities) {
                if (e is ElderGuardian && e.isAlive && !e.isRemoved) {
                    allAlive.add(e)
                }
            }
            allAlive.sortWith(Comparator.comparingInt { it.tickCount })

            for (g in allAlive) {
                val cluster = assignToCluster(dim, g)
                aliveByCluster.computeIfAbsent(cluster.id) { ArrayList() }.add(g)
            }
        }

        val cIter = activeClusters.iterator()
        while (cIter.hasNext()) {
            val c = cIter.next()
            val members = aliveByCluster[c.id]
            if (members.isNullOrEmpty()) {
                cIter.remove()
                continue
            }
            var sx = 0.0
            var sy = 0.0
            var sz = 0.0
            for (m in members) {
                sx += m.x
                sy += m.y
                sz += m.z
            }
            c.center = Vec3(sx / members.size, sy / members.size, sz / members.size)
        }

        for (player: ServerPlayer in server.playerList.players) {
            onlineIds.add(player.uuid)
            val pBars = playerClusterBars.computeIfAbsent(player.uuid) { HashMap() }

            if (!player.isAlive || player.isSpectator) {
                pBars.values.forEach { it.removePlayer(player) }
                pBars.clear()
                continue
            }

            val dim = player.serverLevel().dimension()
            val visibleClusterIds = HashSet<UUID>()

            for (c in activeClusters) {
                if (c.dim != dim) continue
                val members = aliveByCluster[c.id] ?: continue
                val inRange = members.any { it.distanceToSqr(player) <= 4096.0 }
                if (!inRange) continue

                visibleClusterIds.add(c.id)
                var currentHp = 0.0f
                var aliveMaxHp = 0.0f
                for (m in members) {
                    currentHp += m.health.coerceAtLeast(0.0f)
                    aliveMaxHp += m.maxHealth.coerceAtLeast(1.0f)
                }
                val totalMaxHp = maxOf(c.lockedMaxHp, aliveMaxHp)
                val title = members.first().displayName ?: Component.translatable("entity.minecraft.elder_guardian")

                val bar = pBars.computeIfAbsent(c.id) {
                    ServerBossEvent(
                        title,
                        BossEvent.BossBarColor.BLUE,
                        BossEvent.BossBarOverlay.NOTCHED_10
                    ).apply { addPlayer(player) }
                }
                bar.name = title
                bar.progress = if (totalMaxHp > 0.0f) (currentHp / totalMaxHp).coerceIn(0.0f, 1.0f) else 0.0f
                if (!bar.players.contains(player)) {
                    bar.addPlayer(player)
                }
            }

            val bIter = pBars.entries.iterator()
            while (bIter.hasNext()) {
                val entry = bIter.next()
                if (entry.key !in visibleClusterIds) {
                    entry.value.removePlayer(player)
                    bIter.remove()
                }
            }
        }

        val pIter = playerClusterBars.entries.iterator()
        while (pIter.hasNext()) {
            val entry = pIter.next()
            if (entry.key !in onlineIds) {
                entry.value.values.forEach { it.removeAllPlayers() }
                pIter.remove()
            }
        }
    }

    private fun assignToCluster(dim: ResourceKey<Level>, g: ElderGuardian): GuardianCluster {
        for (c in activeClusters) {
            if (c.dim == dim && g.uuid in c.memberIds) {
                return c
            }
        }
        var bestCluster: GuardianCluster? = null
        var bestDistSq = Double.MAX_VALUE
        val gPos = g.position()
        for (c in activeClusters) {
            if (c.dim != dim || c.memberIds.size >= MAX_PER_CLUSTER) continue
            val dSq = c.center.distanceToSqr(gPos)
            if (dSq <= 4624.0 && dSq < bestDistSq) {
                bestDistSq = dSq
                bestCluster = c
            }
        }
        if (bestCluster != null) {
            bestCluster.memberIds.add(g.uuid)
            bestCluster.lockedMaxHp += g.maxHealth.coerceAtLeast(1.0f)
            return bestCluster
        }
        val ids = HashSet<UUID>()
        ids.add(g.uuid)
        val created = GuardianCluster(UUID.randomUUID(), dim, gPos, ids, g.maxHealth.coerceAtLeast(1.0f))
        activeClusters.add(created)
        return created
    }
}
