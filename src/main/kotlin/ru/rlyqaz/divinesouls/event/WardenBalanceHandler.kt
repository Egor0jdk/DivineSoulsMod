package ru.rlyqaz.divinesouls.event

import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerBossEvent
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.BossEvent
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.monster.warden.Warden
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModItems
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** WardenBalanceHandler — Балансировка Вардена (До-Хардмод / Хардмод), его боссбар и дроп пробуждённой души */
object WardenBalanceHandler {

    private val activeBossEvents = ConcurrentHashMap<UUID, ServerBossEvent>()
    private data class WardenCooldownEntry(val x: Double, val y: Double, val z: Double, val expiresAtTick: Long)
    private val recentKillsByDim = ConcurrentHashMap<String, java.util.concurrent.CopyOnWriteArrayList<WardenCooldownEntry>>()
    private const val WARDEN_RESPAWN_COOLDOWN_TICKS = 1200L

    private fun isHardmodeUnlocked(level: ServerLevel): Boolean {
        val endLevel = level.server.getLevel(Level.END)
        return endLevel?.dragonFight?.hasPreviouslyKilledDragon() ?: false
    }

    @SubscribeEvent
    fun onWardenSpawn(event: EntityJoinLevelEvent) {
        val entity = event.entity
        val level = event.level

        if (!level.isClientSide && entity is Warden) {
            val serverLevel = level as ServerLevel
            val isDragonKilled = isHardmodeUnlocked(serverLevel)

            val maxHealthAttr = entity.getAttribute(Attributes.MAX_HEALTH)
            val attackDamageAttr = entity.getAttribute(Attributes.ATTACK_DAMAGE)

            val targetMaxHp = if (isDragonKilled) 500.0 else 200.0
            val targetDamage = if (isDragonKilled) 30.0 else 14.0
            maxHealthAttr?.baseValue = targetMaxHp
            attackDamageAttr?.baseValue = targetDamage
            val alreadyScaled = entity.persistentData.getBoolean("DivineSoulsScaled")
            if (!alreadyScaled) {
                entity.health = targetMaxHp.toFloat()
                entity.persistentData.putBoolean("DivineSoulsScaled", true)
            } else if (entity.health > targetMaxHp.toFloat()) {
                entity.health = targetMaxHp.toFloat()
            }

            activeBossEvents.remove(entity.uuid)?.removeAllPlayers()
            val bossEvent = ServerBossEvent(
                Component.translatable("entity.minecraft.warden"),
                BossEvent.BossBarColor.PURPLE,
                BossEvent.BossBarOverlay.PROGRESS
            )
            bossEvent.progress = 1.0f
            activeBossEvents[entity.uuid] = bossEvent
        }
    }

    @SubscribeEvent
    fun onSonicBoomDamage(event: LivingDamageEvent.Pre) {
        val damageSource = event.source
        val attacker = damageSource.entity
        val level = event.entity.level()

        if (!level.isClientSide && attacker is Warden && damageSource.`is`(DamageTypes.SONIC_BOOM)) {
            val serverLevel = level as ServerLevel
            if (!isHardmodeUnlocked(serverLevel)) {
                event.container.setNewDamage(6.0f)
            }
        }
    }

    // Подменяем обычную душу Вардена на Пробуждённую душу в хардмоде!
    @SubscribeEvent
    fun onWardenDrops(event: LivingDropsEvent) {
        val warden = event.entity as? Warden ?: return
        val serverLevel = warden.level() as? ServerLevel ?: return

        if (isHardmodeUnlocked(serverLevel)) {
            val iterator = event.drops.iterator()
            var replaced = false
            while (iterator.hasNext()) {
                val dropEntity = iterator.next()
                if (dropEntity.item.`is`(ModItems.WARDEN_SOUL.get())) {
                    dropEntity.item = ItemStack(ModItems.AWOKEN_WARDEN_SOUL.get(), dropEntity.item.count)
                    replaced = true
                }
            }
            if (!replaced) {
                event.drops.add(
                    ItemEntity(
                        serverLevel,
                        warden.x,
                        warden.y,
                        warden.z,
                        ItemStack(ModItems.AWOKEN_WARDEN_SOUL.get(), 1)
                    )
                )
            }
        }
    }

    @SubscribeEvent
    fun onPlayerTick(event: PlayerTickEvent.Post) {
        val player = event.entity
        val level = player.level()

        if (!level.isClientSide && player is ServerPlayer && player.tickCount % 5 == 0) {
            val serverLevel = level as ServerLevel

            val iterator = activeBossEvents.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                val wardenUuid = entry.key
                val bossEvent = entry.value
                val warden = serverLevel.getEntity(wardenUuid)

                if (warden is Warden && warden.isAlive && !warden.isRemoved) {
                    val healthPercent = warden.health / warden.maxHealth
                    bossEvent.progress = healthPercent.coerceIn(0.0f, 1.0f)

                    for (tracked in ArrayList(bossEvent.players)) {
                        if (tracked.hasDisconnected() || tracked.isRemoved || !tracked.isAlive) {
                            bossEvent.removePlayer(tracked)
                        }
                    }
                    val distanceSq = player.distanceToSqr(warden)
                    if (player.isAlive && distanceSq <= 32.0 * 32.0) {
                        bossEvent.addPlayer(player)
                    } else {
                        bossEvent.removePlayer(player)
                    }
                } else {
                    bossEvent.removeAllPlayers()
                    iterator.remove()
                }
            }
        }
    }

    @SubscribeEvent
    fun onWardenDeath(event: LivingDeathEvent) {
        val entity = event.entity
        if (!entity.level().isClientSide && entity is Warden) {
            val bossEvent = activeBossEvents.remove(entity.uuid)
            bossEvent?.removeAllPlayers()

            val serverLevel = entity.level() as ServerLevel
            val dimKey = serverLevel.dimension().location().toString()
            val list = recentKillsByDim.computeIfAbsent(dimKey) { java.util.concurrent.CopyOnWriteArrayList() }
            val now = serverLevel.gameTime
            list.removeIf { it.expiresAtTick in 0..now }
            list.add(WardenCooldownEntry(entity.x, entity.y, entity.z, now + WARDEN_RESPAWN_COOLDOWN_TICKS))
        }
    }

    fun clearAllBars() {
        for (bossEvent in activeBossEvents.values) {
            bossEvent.removeAllPlayers()
        }
        activeBossEvents.clear()
    }

    @SubscribeEvent
    fun onPreventDuplicateWarden(event: net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck) {
        if (event.entity.type != net.minecraft.world.entity.EntityType.WARDEN) return
        if (event.spawnType == net.minecraft.world.entity.MobSpawnType.SPAWN_EGG ||
            event.spawnType == net.minecraft.world.entity.MobSpawnType.COMMAND
        ) return

        val level = event.level.level
        val box = net.minecraft.world.phys.AABB(
            event.x - 140.0, event.y - 64.0, event.z - 140.0,
            event.x + 140.0, event.y + 64.0, event.z + 140.0
        )
        val hasActiveWarden = level.getEntitiesOfClass(Warden::class.java, box) { it.isAlive && !it.isRemoved }.isNotEmpty()
        if (hasActiveWarden) {
            event.result = net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck.Result.FAIL
            return
        }

        val dimKey = level.dimension().location().toString()
        val list = recentKillsByDim[dimKey]
        if (list != null && list.isNotEmpty()) {
            val now = level.gameTime
            list.removeIf { it.expiresAtTick in 0..now }
            for (entry in list) {
                val dx = event.x - entry.x
                val dz = event.z - entry.z
                if (dx * dx + dz * dz in 0.0..(160.0 * 160.0)) {
                    event.result = net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck.Result.FAIL
                    return
                }
            }
        }
    }
}
