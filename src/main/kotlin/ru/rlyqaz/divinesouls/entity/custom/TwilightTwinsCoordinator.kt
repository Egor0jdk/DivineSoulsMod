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
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.entity.player.Player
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

/** TwilightTwinsCoordinator — Координатор парного боя, фазы ярости и общего боссбара Сумеречных Близнецов */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object TwilightTwinsCoordinator {
    private val playerBars = ConcurrentHashMap<UUID, ServerBossEvent>()

    private var swapCooldown = 0

    @SubscribeEvent
    fun onTwinIncomingDamage(event: net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent) {
        val victim = event.entity as? Monster ?: return
        if (victim.level().isClientSide) return
        if (victim !is TwilightTwinAxeEntity && victim !is TwilightTwinBowEntity) return
        val level = victim.level() as ServerLevel

        val partnerUuid = when (victim) {
            is TwilightTwinAxeEntity -> victim.partnerUuid
            is TwilightTwinBowEntity -> victim.partnerUuid
            else -> null
        } ?: return
        val partner = level.getEntity(partnerUuid) as? Monster ?: return
        if (!partner.isAlive || partner.isRemoved) return

        // 1. Узы Сумерек: если разница HP между братьями > 60, лидер по урону получает броню душ (-55% урона),
        // а 35% урона перетекает в напарника с визуальным лучом связи!
        val hpGap = partner.health - victim.health
        if (hpGap > 60.0f && event.amount > 1.0f) {
            val shared = event.amount * 0.35f
            event.amount = event.amount * 0.45f
            partner.hurt(level.damageSources().magic(), shared)
            val steps = 8
            for (i in 1 until steps) {
                val t = i.toDouble() / steps.toDouble()
                level.sendParticles(
                    ParticleTypes.SOUL_FIRE_FLAME,
                    victim.x + (partner.x - victim.x) * t,
                    victim.y + 1.2 + (partner.y - victim.y) * t,
                    victim.z + (partner.z - victim.z) * t,
                    2, 0.1, 0.1, 0.1, 0.01
                )
            }
        }

        // 2. Спасительная рокировка: если игрока зажал Лазурного лучника вблизи, Багровый с секирой меняет его местами!
        if (victim is TwilightTwinBowEntity && partner is TwilightTwinAxeEntity && swapCooldown == 0) {
            val attacker = event.source.entity as? LivingEntity
            if (attacker != null && victim.distanceToSqr(attacker) < 36.0) {
                swapCooldown = 260
                val bowPos = victim.position()
                val axePos = partner.position()
                victim.teleportTo(axePos.x, axePos.y, axePos.z)
                partner.teleportTo(bowPos.x, bowPos.y, bowPos.z)
                level.playSound(null, bowPos.x, bowPos.y, bowPos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.4f, 0.75f)
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, bowPos.x, bowPos.y + 1.1, bowPos.z, 35, 0.5, 0.8, 0.5, 0.08)
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, axePos.x, axePos.y + 1.1, axePos.z, 35, 0.5, 0.8, 0.5, 0.08)
            }
        }
    }

    fun isValidTwinTarget(target: LivingEntity?): Boolean {
        if (target == null || !target.isAlive || target.isRemoved) return false
        if (target is TwilightTwinAxeEntity || target is TwilightTwinBowEntity) return false
        if (target is Player && (target.isCreative || target.isSpectator)) return false
        return true
    }

    fun spawnDuoAtAltar(level: ServerLevel, altarPos: BlockPos) {
        restoreSanctuaryIslandFloor(level, altarPos.below(3))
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
        val partnerDead = when (self) {
            is TwilightTwinAxeEntity -> self.partnerDead
            is TwilightTwinBowEntity -> self.partnerDead
            else -> false
        }
        if (partnerDead) return

        val existing = when (self) {
            is TwilightTwinAxeEntity -> self.partnerUuid?.let { level.getEntity(it) }
            is TwilightTwinBowEntity -> self.partnerUuid?.let { level.getEntity(it) }
            else -> null
        }
        if (existing != null) return

        if (self is TwilightTwinAxeEntity) {
            if (self.arenaCenter == null) self.arenaCenter = self.blockPosition()
            val freeBow = level.getEntitiesOfClass(TwilightTwinBowEntity::class.java, self.boundingBox.inflate(28.0)) {
                it.isAlive && !it.partnerDead && (it.partnerUuid == null || it.partnerUuid == self.uuid)
            }.firstOrNull()
            if (freeBow != null) {
                self.partnerUuid = freeBow.uuid
                freeBow.partnerUuid = self.uuid
                if (freeBow.arenaCenter == null) freeBow.arenaCenter = self.arenaCenter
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
            if (self.arenaCenter == null) self.arenaCenter = self.blockPosition()
            val freeAxe = level.getEntitiesOfClass(TwilightTwinAxeEntity::class.java, self.boundingBox.inflate(28.0)) {
                it.isAlive && !it.partnerDead && (it.partnerUuid == null || it.partnerUuid == self.uuid)
            }.firstOrNull()
            if (freeAxe != null) {
                self.partnerUuid = freeAxe.uuid
                freeAxe.partnerUuid = self.uuid
                if (freeAxe.arenaCenter == null) freeAxe.arenaCenter = self.arenaCenter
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

    fun syncPartnerTarget(level: ServerLevel, self: Mob, partnerUuid: UUID?, candidate: LivingEntity?) {
        if (!isValidTwinTarget(candidate)) {
            if (self.target != null && !isValidTwinTarget(self.target)) {
                self.target = null
            }
            return
        }
        val partner = partnerUuid?.let { level.getEntity(it) as? Mob } ?: return
        if (partner.isAlive && !isValidTwinTarget(partner.target)) {
            partner.target = candidate
        }
    }

    fun breakObstaclesAboveFloor(level: ServerLevel, twin: Monster, inflateXZ: Double = 0.9) {
        val anchor = when (twin) {
            is TwilightTwinAxeEntity -> twin.arenaCenter
            is TwilightTwinBowEntity -> twin.arenaCenter
            else -> null
        } ?: return
        val currentFloorY = maxOf(anchor.y, kotlin.math.floor(twin.y - 0.15).toInt())
        val box = twin.boundingBox.inflate(inflateXZ, 0.35, inflateXZ)
        val minX = kotlin.math.floor(box.minX).toInt()
        val maxX = kotlin.math.floor(box.maxX).toInt()
        val minY = maxOf(currentFloorY + 1, kotlin.math.floor(box.minY + 0.25).toInt())
        val maxY = kotlin.math.floor(box.maxY).toInt()
        val minZ = kotlin.math.floor(box.minZ).toInt()
        val maxZ = kotlin.math.floor(box.maxZ).toInt()
        if (minY > maxY) return

        val pos = BlockPos.MutableBlockPos()
        for (bx in minX..maxX) {
            for (by in minY..maxY) {
                for (bz in minZ..maxZ) {
                    pos.set(bx, by, bz)
                    val st = level.getBlockState(pos)
                    if (st.isAir || !st.fluidState.isEmpty) continue
                    if (st.`is`(ru.rlyqaz.divinesouls.block.ModBlocks.TWIN_ALTAR.get())) continue
                    if (st.getDestroySpeed(level, pos) >= 0.0f) {
                        level.destroyBlock(pos, false, twin)
                    }
                }
            }
        }
    }

    private fun teleportEnragedToNearestBlockNearTarget(level: ServerLevel, twin: Monster, target: LivingEntity, sideOffset: Int = 0) {
        val origin = target.blockPosition().offset(sideOffset, 0, -sideOffset)
        var bestPos: BlockPos? = null
        var bestDistSq = Double.MAX_VALUE

        // Поиск ближайшей твёрдой площадки расширяющимися кольцами до R = 32 (на случай, если игрок висит над пропастью)
        ringSearch@ for (r in 0..32 step 2) {
            for (dx in -r..r) {
                for (dz in -r..r) {
                    if (kotlin.math.abs(dx) < r - 1 && kotlin.math.abs(dz) < r - 1) continue
                    for (dy in 12 downTo -20) {
                        val check = origin.offset(dx, dy, dz)
                        val below = check.below()
                        if (!level.isEmptyBlock(below) && level.getBlockState(below).blocksMotion() &&
                            level.isEmptyBlock(check) && level.isEmptyBlock(check.above()) && level.isEmptyBlock(check.above(2))
                        ) {
                            val dSq = check.distSqr(origin)
                            if (dSq < bestDistSq) {
                                bestDistSq = dSq
                                bestPos = check
                            }
                        }
                    }
                }
            }
            if (bestPos != null) break@ringSearch
        }

        val anchor = (twin as? TwilightTwinAxeEntity)?.arenaCenter ?: (twin as? TwilightTwinBowEntity)?.arenaCenter
        val dest = bestPos ?: anchor?.above() ?: origin
        twin.fallDistance = 0.0f
        twin.deltaMovement = net.minecraft.world.phys.Vec3.ZERO
        twin.teleportTo(dest.x + 0.5, dest.y + 0.1, dest.z + 0.5)
        level.playSound(null, twin.x, twin.y, twin.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.3f, 0.7f)
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, twin.x, twin.y + 1.0, twin.z, 30, 0.5, 0.9, 0.5, 0.06)
    }

    fun onTwinDamagedOrTick(level: ServerLevel, self: Monster, partnerUuid: UUID?) {
        breakObstaclesAboveFloor(level, self, 0.9)

        val enraged = (self as? TwilightTwinAxeEntity)?.isEnraged() == true || (self as? TwilightTwinBowEntity)?.isEnraged() == true
        val anchor = when (self) {
            is TwilightTwinAxeEntity -> self.arenaCenter
            is TwilightTwinBowEntity -> self.arenaCenter
            else -> null
        }
        val target = self.target
        if (enraged) {
            if (target != null && isValidTwinTarget(target)) {
                val fellIntoVoid = self.y < 15.0 || (anchor != null && self.y < anchor.y - 22.0)
                val tooFarFromTarget = self.tickCount % 48 == 0 && self.distanceToSqr(target) > 28.0 * 28.0
                if (fellIntoVoid || tooFarFromTarget) {
                    val offset = if (self is TwilightTwinAxeEntity) -2 else 2
                    teleportEnragedToNearestBlockNearTarget(level, self, target, offset)
                }
            } else {
                val anyValidPlayerNearby = level.getEntitiesOfClass(Player::class.java, self.boundingBox.inflate(128.0)) {
                    isValidTwinTarget(it)
                }.isNotEmpty()
                if (!anyValidPlayerNearby) {
                    (self as? TwilightTwinAxeEntity)?.resetEnraged()
                    (self as? TwilightTwinBowEntity)?.resetEnraged()
                    if (anchor != null) {
                        val ox = if (self is TwilightTwinAxeEntity) -3.5 else 4.5
                        self.fallDistance = 0.0f
                        self.deltaMovement = net.minecraft.world.phys.Vec3.ZERO
                        self.teleportTo(anchor.x + ox, (anchor.y + 1).toDouble(), anchor.z + 0.5)
                    }
                }
            }
        }

        val partnerDead = when (self) {
            is TwilightTwinAxeEntity -> self.partnerDead
            is TwilightTwinBowEntity -> self.partnerDead
            else -> false
        }
        val partner = partnerUuid?.let { level.getEntity(it) as? Monster }
        // Если напарник ещё жив (или временно не догрузился после входа в мир), не считаем его HP равным 0!
        if (!partnerDead && partner == null) return

        val partnerCurHp = if (!partnerDead && partner != null && partner.isAlive) partner.health.coerceAtLeast(0.0f) else 0.0f
        val partnerMaxHp = if (partner != null) partner.maxHealth.coerceAtLeast(1.0f) else 240.0f
        val totalMax = self.maxHealth + partnerMaxHp
        val totalCur = self.health.coerceAtLeast(0.0f) + partnerCurHp
        val ratio = (totalCur / totalMax).coerceIn(0.0f, 1.0f)

        val anyBelowHalf = self.health <= self.maxHealth * 0.5f ||
            (!partnerDead && partner != null && partner.isAlive && partner.health <= partner.maxHealth * 0.5f)
        if (ratio <= 0.55f || anyBelowHalf) {
            if (self is TwilightTwinAxeEntity && !self.isPhaseTwo()) self.enterPhaseTwo(level)
            if (self is TwilightTwinBowEntity && !self.isPhaseTwo()) self.enterPhaseTwo(level)
            if (partner is TwilightTwinAxeEntity && !partner.isPhaseTwo()) partner.enterPhaseTwo(level)
            if (partner is TwilightTwinBowEntity && !partner.isPhaseTwo()) partner.enterPhaseTwo(level)
        }
    }

    fun onTwinDeath(level: ServerLevel, deadTwin: Monster, partnerUuid: UUID?) {
        val partner = partnerUuid?.let { level.getEntity(it) as? Monster }
        val partnerStillAlive = partner != null && partner.isAlive && !partner.isRemoved

        if (partnerStillAlive) {
            if (partner is TwilightTwinAxeEntity) {
                partner.partnerDead = true
                if (!partner.isPhaseTwo()) partner.enterPhaseTwo(level)
            } else if (partner is TwilightTwinBowEntity) {
                partner.partnerDead = true
                if (!partner.isPhaseTwo()) partner.enterPhaseTwo(level)
            }
            level.playSound(null, deadTwin.x, deadTwin.y, deadTwin.z, SoundEvents.WITHER_HURT, SoundSource.HOSTILE, 1.5f, 0.65f)
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, deadTwin.x, deadTwin.y + 1.4, deadTwin.z, 35, 0.6, 0.9, 0.6, 0.08)
            return
        }

        val bolt = LightningBolt(EntityType.LIGHTNING_BOLT, level)
        bolt.moveTo(deadTwin.x, deadTwin.y, deadTwin.z)
        bolt.setVisualOnly(true)
        level.addFreshEntity(bolt)

        level.playSound(null, deadTwin.x, deadTwin.y, deadTwin.z, SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 1.25f, 0.85f)
        level.playSound(null, deadTwin.x, deadTwin.y, deadTwin.z, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 1.35f, 0.65f)
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, deadTwin.x, deadTwin.y + 1.4, deadTwin.z, 60, 1.0, 1.0, 1.0, 0.1)
        level.sendParticles(ParticleTypes.CRIMSON_SPORE, deadTwin.x, deadTwin.y + 1.4, deadTwin.z, 60, 1.0, 1.0, 1.0, 0.1)

        level.addFreshEntity(ItemEntity(level, deadTwin.x - 0.35, deadTwin.y + 1.1, deadTwin.z, ItemStack(ModItems.LEFT_TWIN_SOUL.get(), 1)))
        level.addFreshEntity(ItemEntity(level, deadTwin.x + 0.35, deadTwin.y + 1.1, deadTwin.z, ItemStack(ModItems.RIGHT_TWIN_SOUL.get(), 1)))

        if (deadTwin.random.nextFloat() < 0.38f) {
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
        if (swapCooldown > 0) swapCooldown = (swapCooldown - 1).coerceAtLeast(0)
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
            if (cluster.size == 1) {
                val solo = cluster.values.first()
                val hadPartner = when (solo) {
                    is TwilightTwinAxeEntity -> solo.partnerUuid != null || solo.partnerDead
                    is TwilightTwinBowEntity -> solo.partnerUuid != null || solo.partnerDead
                    else -> false
                }
                if (hadPartner) {
                    maxHp += 300.0f
                }
            }
            val title = Component.translatable("bossbar.divinesouls.twilight_twins")
            val bar = playerBars.computeIfAbsent(player.uuid) {
                ServerBossEvent(title, BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10).apply {
                    addPlayer(player)
                }
            }
            bar.name = title
            bar.progress = if (maxHp > 0.0f) (curHp / maxHp).coerceIn(0.0f, 1.0f) else 0.0f
            if (!bar.players.contains(player)) {
                bar.addPlayer(player)
            }

            // Проверка выхода игрока за пределы острова Святилища (R = 54) -> Террариевская Ярость!
            val firstTwin = cluster.values.first()
            val anchor = when (firstTwin) {
                is TwilightTwinAxeEntity -> firstTwin.arenaCenter
                is TwilightTwinBowEntity -> firstTwin.arenaCenter
                else -> null
            }
            if (anchor != null && !player.isCreative && !player.isSpectator) {
                val dx = player.x - (anchor.x + 0.5)
                val dz = player.z - (anchor.z + 0.5)
                val horizDist = kotlin.math.sqrt(dx * dx + dz * dz)
                if (horizDist > 54.5 || player.y < anchor.y - 12.0) {
                    var triggeredNow = false
                    for (m in cluster.values) {
                        if (m is TwilightTwinAxeEntity && !m.isEnraged()) {
                            m.enterEnraged(level)
                            triggeredNow = true
                        } else if (m is TwilightTwinBowEntity && !m.isEnraged()) {
                            m.enterEnraged(level)
                            triggeredNow = true
                        }
                    }
                    if (triggeredNow) {
                        for (m in cluster.values) {
                            m.target = player
                            val offset = if (m is TwilightTwinAxeEntity) -2 else 2
                            teleportEnragedToNearestBlockNearTarget(level, m, player, offset)
                        }
                        val bolt = LightningBolt(EntityType.LIGHTNING_BOLT, level)
                        bolt.moveTo(player.x, player.y, player.z)
                        bolt.setVisualOnly(true)
                        level.addFreshEntity(bolt)
                        player.displayClientMessage(
                            Component.translatable("message.divinesouls.twins_enraged")
                                .withStyle(net.minecraft.ChatFormatting.DARK_RED, net.minecraft.ChatFormatting.BOLD),
                            true
                        )
                    }
                } else if (horizDist <= 52.0 && player.y >= anchor.y - 8.0) {
                    for (m in cluster.values) {
                        val wasEnraged = (m as? TwilightTwinAxeEntity)?.isEnraged() == true || (m as? TwilightTwinBowEntity)?.isEnraged() == true
                        if (wasEnraged) {
                            (m as? TwilightTwinAxeEntity)?.resetEnraged()
                            (m as? TwilightTwinBowEntity)?.resetEnraged()
                            val distFromIslandSq = m.position().distanceToSqr(anchor.x + 0.5, anchor.y + 1.0, anchor.z + 0.5)
                            if (distFromIslandSq > 54.0 * 54.0) {
                                val ox = if (m is TwilightTwinAxeEntity) -3.5 else 4.5
                                m.fallDistance = 0.0f
                                m.deltaMovement = net.minecraft.world.phys.Vec3.ZERO
                                m.teleportTo(anchor.x + ox, (anchor.y + 1).toDouble(), anchor.z + 0.5)
                            }
                        }
                    }
                }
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

    private fun restoreSanctuaryIslandFloor(level: ServerLevel, center: BlockPos) {
        val grassState = ru.rlyqaz.divinesouls.block.ModBlocks.MIDNIGHT_GRASS_BLOCK.get().defaultBlockState()
        val dirtState = ru.rlyqaz.divinesouls.block.ModBlocks.MIDNIGHT_DIRT.get().defaultBlockState()
        val bricks = ru.rlyqaz.divinesouls.block.ModBlocks.MIDNIGHT_BRICKS.get().defaultBlockState()
        val chiseled = ru.rlyqaz.divinesouls.block.ModBlocks.CHISELED_MIDNIGHT_BRICKS.get().defaultBlockState()
        val polished = ru.rlyqaz.divinesouls.block.ModBlocks.POLISHED_MIDNIGHT_SLATE.get().defaultBlockState()

        for (dx in -54..54) {
            for (dz in -54..54) {
                val distSq = dx * dx + dz * dz
                if (distSq > 54 * 54) continue
                val wx = center.x + dx
                val wz = center.z + dz
                val topPos = BlockPos(wx, center.y, wz)
                val underPos = BlockPos(wx, center.y - 1, wz)
                val onPath = (kotlin.math.abs(dx) <= 2 || kotlin.math.abs(dz) <= 2)
                val onPlaza = distSq <= 144

                val desiredTop = when {
                    onPlaza -> if (dx == 0 || dz == 0) polished else bricks
                    onPath -> when {
                        kotlin.math.abs(dx) == 2 || kotlin.math.abs(dz) == 2 -> polished
                        dx == 0 || dz == 0 -> chiseled
                        else -> bricks
                    }
                    else -> grassState
                }
                val topCur = level.getBlockState(topPos)
                if (topCur.isAir || !topCur.fluidState.isEmpty || topCur.canBeReplaced()) {
                    level.setBlock(topPos, desiredTop, 2)
                }
                val underCur = level.getBlockState(underPos)
                if (underCur.isAir || !underCur.fluidState.isEmpty || underCur.canBeReplaced()) {
                    level.setBlock(underPos, dirtState, 2)
                }
            }
        }
    }

    private fun isInsideActiveTwinsArena(level: ServerLevel, pos: BlockPos): Boolean {
        val searchBox = net.minecraft.world.phys.AABB(pos).inflate(64.0)
        val twins = level.getEntitiesOfClass(Monster::class.java, searchBox) {
            (it is TwilightTwinAxeEntity || it is TwilightTwinBowEntity) && it.isAlive && !it.isRemoved
        }
        for (twin in twins) {
            val anchor = when (twin) {
                is TwilightTwinAxeEntity -> twin.arenaCenter
                is TwilightTwinBowEntity -> twin.arenaCenter
                else -> null
            } ?: twin.blockPosition()
            val dx = (pos.x - anchor.x).toDouble()
            val dz = (pos.z - anchor.z).toDouble()
            if (dx * dx + dz * dz <= 58.0 * 58.0 && pos.y in (anchor.y - 22)..(anchor.y + 30)) {
                return true
            }
        }
        return false
    }

    @SubscribeEvent
    fun onArenaBlockBreak(event: net.neoforged.neoforge.event.level.BlockEvent.BreakEvent) {
        val level = event.level as? ServerLevel ?: return
        if (event.player.isCreative) return
        if (isInsideActiveTwinsArena(level, event.pos)) {
            event.isCanceled = true
            event.player.displayClientMessage(
                Component.translatable("message.divinesouls.twins_arena_protected")
                    .withStyle(net.minecraft.ChatFormatting.DARK_PURPLE),
                true
            )
        }
    }

    @SubscribeEvent
    fun onArenaExplosion(event: net.neoforged.neoforge.event.level.ExplosionEvent.Detonate) {
        val level = event.level as? ServerLevel ?: return
        event.affectedBlocks.removeIf { pos -> isInsideActiveTwinsArena(level, pos) }
    }
}
