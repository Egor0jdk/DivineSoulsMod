package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerBossEvent
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.BossEvent
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LightningBolt
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.item.ItemStack
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.server.ServerStoppingEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.ModEntities
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.item.ModWeapons
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object TwilightTwinsCoordinator {
    private val playerBars = ConcurrentHashMap<UUID, ServerBossEvent>()

    fun spawnDuoAtAltar(level: ServerLevel, altarPos: BlockPos) {
        val axeTwin = ModEntities.TWILIGHT_TWIN_AXE.get().create(level) ?: return
        val bowTwin = ModEntities.TWILIGHT_TWIN_BOW.get().create(level) ?: return

        val axePos = BlockPos.containing(altarPos.x - 3.5, (altarPos.y + 1).toDouble(), altarPos.z + 0.5)
        val bowPos = BlockPos.containing(altarPos.x + 4.5, (altarPos.y + 1).toDouble(), altarPos.z + 0.5)

        axeTwin.moveTo(altarPos.x - 3.5, (altarPos.y + 1).toDouble(), altarPos.z + 0.5, -90.0f, 0.0f)
        bowTwin.moveTo(altarPos.x + 4.5, (altarPos.y + 1).toDouble(), altarPos.z + 0.5, 90.0f, 0.0f)

        axeTwin.partnerUuid = bowTwin.uuid
        bowTwin.partnerUuid = axeTwin.uuid
        axeTwin.arenaCenter = altarPos
        bowTwin.arenaCenter = altarPos
        axeTwin.setPersistenceRequired()
        bowTwin.setPersistenceRequired()

        axeTwin.finalizeSpawn(level, level.getCurrentDifficultyAt(axePos), MobSpawnType.EVENT, null)
        bowTwin.finalizeSpawn(level, level.getCurrentDifficultyAt(bowPos), MobSpawnType.EVENT, null)

        level.addFreshEntity(axeTwin)
        level.addFreshEntity(bowTwin)
    }

    fun ensurePartnerExists(level: ServerLevel, self: Monster) {
        val existing = when (self) {
            is TwilightTwinAxeEntity -> self.partnerUuid?.let { level.getEntity(it) }
            is TwilightTwinBowEntity -> self.partnerUuid?.let { level.getEntity(it) }
            else -> null
        }
        if (existing != null) return

        // Ищем несвязанного напарника в радиусе 24 блоков
        if (self is TwilightTwinAxeEntity) {
            val freeBow = level.getEntitiesOfClass(TwilightTwinBowEntity::class.java, self.boundingBox.inflate(24.0)) {
                it.isAlive && it.partnerUuid == null
            }.firstOrNull()
            if (freeBow != null) {
                self.partnerUuid = freeBow.uuid
                freeBow.partnerUuid = self.uuid
                return
            }
            val spawnedBow = ModEntities.TWILIGHT_TWIN_BOW.get().create(level) ?: return
            spawnedBow.moveTo(self.x + 2.5, self.y, self.z, self.yRot, 0.0f)
            spawnedBow.partnerUuid = self.uuid
            self.partnerUuid = spawnedBow.uuid
            spawnedBow.arenaCenter = self.arenaCenter
            spawnedBow.setPersistenceRequired()
            spawnedBow.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnedBow.blockPosition()), MobSpawnType.EVENT, null)
            level.addFreshEntity(spawnedBow)
        } else if (self is TwilightTwinBowEntity) {
            val freeAxe = level.getEntitiesOfClass(TwilightTwinAxeEntity::class.java, self.boundingBox.inflate(24.0)) {
                it.isAlive && it.partnerUuid == null
            }.firstOrNull()
            if (freeAxe != null) {
                self.partnerUuid = freeAxe.uuid
                freeAxe.partnerUuid = self.uuid
                return
            }
            val spawnedAxe = ModEntities.TWILIGHT_TWIN_AXE.get().create(level) ?: return
            spawnedAxe.moveTo(self.x - 2.5, self.y, self.z, self.yRot, 0.0f)
            spawnedAxe.partnerUuid = self.uuid
            self.partnerUuid = spawnedAxe.uuid
            spawnedAxe.arenaCenter = self.arenaCenter
            spawnedAxe.setPersistenceRequired()
            spawnedAxe.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnedAxe.blockPosition()), MobSpawnType.EVENT, null)
            level.addFreshEntity(spawnedAxe)
        }
    }

    fun syncPartnerTarget(level: ServerLevel, partnerUuid: UUID?, newTarget: net.minecraft.world.entity.LivingEntity?) {
        if (newTarget == null || !newTarget.isAlive) return
        if (newTarget is TwilightTwinAxeEntity || newTarget is TwilightTwinBowEntity) return
        val partner = partnerUuid?.let { level.getEntity(it) as? net.minecraft.world.entity.Mob } ?: return
        if (partner.isAlive && partner.target != newTarget) {
            partner.target = newTarget
        }
    }

    fun onTwinDamagedOrTick(level: ServerLevel, self: Monster, partnerUuid: UUID?) {
        val partner = partnerUuid?.let { level.getEntity(it) as? Monster }
        val totalMax = self.maxHealth + (partner?.maxHealth ?: 230.0f)
        val totalCur = self.health.coerceAtLeast(0.0f) + (if (partner != null && partner.isAlive) partner.health.coerceAtLeast(0.0f) else 0.0f)
        val ratio = (totalCur / totalMax).coerceIn(0.0f, 1.0f)

        if (ratio.compareTo(0.5f) != 1) {
            if (self is TwilightTwinAxeEntity && !self.isPhaseTwo()) {
                self.enterPhaseTwo(level)
            } else if (self is TwilightTwinBowEntity && !self.isPhaseTwo()) {
                self.enterPhaseTwo(level)
            }
            if (partner is TwilightTwinAxeEntity && !partner.isPhaseTwo()) {
                partner.enterPhaseTwo(level)
            } else if (partner is TwilightTwinBowEntity && !partner.isPhaseTwo()) {
                partner.enterPhaseTwo(level)
            }
        }
    }

    fun onTwinDeath(level: ServerLevel, deadTwin: Monster, partnerUuid: UUID?) {
        val partner = partnerUuid?.let { level.getEntity(it) as? Monster }
        val partnerStillAlive = partner != null && partner.isAlive && !partner.isRemoved

        if (partnerStillAlive) {
            // Первый Близнец пал — второй впадает в ярость (2-я фаза) и сражается до конца!
            if (partner is TwilightTwinAxeEntity && !partner.isPhaseTwo()) partner.enterPhaseTwo(level)
            if (partner is TwilightTwinBowEntity && !partner.isPhaseTwo()) partner.enterPhaseTwo(level)
            level.playSound(null, deadTwin.x, deadTwin.y, deadTwin.z, SoundEvents.WITHER_HURT, SoundSource.HOSTILE, 1.5f, 0.65f)
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, deadTwin.x, deadTwin.y + 1.4, deadTwin.z, 35, 0.6, 0.9, 0.6, 0.08)
            return
        }

        // Умер ПОСЛЕДНИЙ Близнец — выдаём полный дроп дуэта прямо на месте его гибели!
        val bolt = LightningBolt(EntityType.LIGHTNING_BOLT, level)
        bolt.moveTo(deadTwin.x, deadTwin.y, deadTwin.z)
        bolt.setVisualOnly(true)
        level.addFreshEntity(bolt)

        level.playSound(null, deadTwin.x, deadTwin.y, deadTwin.z, SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 1.4f, 0.95f)
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, deadTwin.x, deadTwin.y + 1.4, deadTwin.z, 60, 1.0, 1.0, 1.0, 0.1)
        level.sendParticles(ParticleTypes.CRIMSON_SPORE, deadTwin.x, deadTwin.y + 1.4, deadTwin.z, 60, 1.0, 1.0, 1.0, 0.1)

        // 100% Левый и Правый фрагменты души
        level.addFreshEntity(ItemEntity(level, deadTwin.x - 0.35, deadTwin.y + 1.1, deadTwin.z, ItemStack(ModItems.LEFT_TWIN_SOUL.get(), 1)))
        level.addFreshEntity(ItemEntity(level, deadTwin.x + 0.35, deadTwin.y + 1.1, deadTwin.z, ItemStack(ModItems.RIGHT_TWIN_SOUL.get(), 1)))

        // 38% шанс на выпадение Сумеречного большого лука
        if (deadTwin.random.nextFloat().compareTo(0.38f) == -1) {
            level.addFreshEntity(ItemEntity(level, deadTwin.x, deadTwin.y + 1.25, deadTwin.z, ItemStack(ModWeapons.TWILIGHT_GREATBOW.get(), 1)))
        }
    }

    @SubscribeEvent
    fun onServerStopping(@Suppress("UNUSED_PARAMETER") event: ServerStoppingEvent) {
        playerBars.values.forEach { it.removeAllPlayers() }
        playerBars.clear()
    }

    @SubscribeEvent
    fun onServerTick(event: ServerTickEvent.Post) {
        val server = event.server
        if (server.tickCount % 5 != 0) return

        val onlineIds = HashSet<UUID>()
        for (player: ServerPlayer in server.playerList.players) {
            onlineIds.add(player.uuid)
            val level = player.serverLevel()
            if (!player.isAlive || player.isSpectator) {
                removeBar(player)
                continue
            }

            val nearbyTwins = level.getEntitiesOfClass(Monster::class.java, player.boundingBox.inflate(64.0)) {
                (it is TwilightTwinAxeEntity || it is TwilightTwinBowEntity) && it.isAlive && !it.isRemoved
            }
            if (nearbyTwins.isEmpty()) {
                removeBar(player)
                continue
            }

            val cluster = LinkedHashMap<UUID, Monster>()
            for (t in nearbyTwins) {
                cluster[t.uuid] = t
                val pUuid = when (t) {
                    is TwilightTwinAxeEntity -> t.partnerUuid
                    is TwilightTwinBowEntity -> t.partnerUuid
                    else -> null
                }
                if (pUuid != null && !cluster.containsKey(pUuid)) {
                    val partner = level.getEntity(pUuid) as? Monster
                    if (partner != null && partner.isAlive && !partner.isRemoved) {
                        cluster[partner.uuid] = partner
                    }
                }
            }

            var curHp = 0.0f
            var maxHp = 0.0f
            for (m in cluster.values) {
                curHp += m.health.coerceAtLeast(0.0f)
                maxHp += m.maxHealth.coerceAtLeast(1.0f)
            }
            // Если один из пары уже умер, учитываем его maxHealth в общей шкале (460 HP), чтобы полоска не прыгала обратно вверх!
            if (cluster.size == 1) {
                val solo = cluster.values.first()
                val hadPartner = when (solo) {
                    is TwilightTwinAxeEntity -> solo.partnerUuid != null
                    is TwilightTwinBowEntity -> solo.partnerUuid != null
                    else -> false
                }
                if (hadPartner) {
                    maxHp += 230.0f
                }
            }

            val title = Component.translatable("bossbar.divinesouls.twilight_twins")
            val bar = playerBars.computeIfAbsent(player.uuid) {
                ServerBossEvent(title, BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10).apply {
                    addPlayer(player)
                }
            }
            bar.name = title
            bar.progress = if (maxHp.compareTo(0.0f) == 1) (curHp / maxHp).coerceIn(0.0f, 1.0f) else 0.0f
            if (!bar.players.contains(player)) {
                bar.addPlayer(player)
            }
        }

        val iter = playerBars.entries.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            if (e.key !in onlineIds) {
                e.value.removeAllPlayers()
                iter.remove()
            }
        }
    }

    private fun removeBar(player: ServerPlayer) {
        playerBars.remove(player.uuid)?.removePlayer(player)
    }
}
