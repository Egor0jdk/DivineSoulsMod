package ru.rlyqaz.divinesouls.block.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.StringTag
import net.minecraft.nbt.Tag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerBossEvent
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.BossEvent
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.EventHooks
import net.neoforged.neoforge.event.entity.EntityTeleportEvent
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent
import net.neoforged.neoforge.event.level.BlockEvent
import net.neoforged.neoforge.event.level.ExplosionEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlockEntities
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.entity.ModEntities
import ru.rlyqaz.divinesouls.item.ModItems
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** AlleyTrialAnchorBlockEntity — Логика 4 боевых волн, изоляция участников и защита Зала испытаний */
class AlleyTrialAnchorBlockEntity(pos: BlockPos, state: BlockState) :
    BlockEntity(ModBlockEntities.ALLEY_TRIAL_ANCHOR_BE.get(), pos, state) {

    private var currentWave: Int = 0
    private var waveTotalMobs: Int = 1
    private var waveActive: Boolean = false
    private var noPlayerTicks: Int = 0
    private val trackedMobs = HashSet<UUID>()
    private val participants = HashSet<UUID>()
    private val bossBar = ServerBossEvent(
        Component.translatable("bossbar.divinesouls.alley_wave", 1, 0),
        BossEvent.BossBarColor.PURPLE,
        BossEvent.BossBarOverlay.NOTCHED_10
    )

    fun isWaveRunning(): Boolean = waveActive

    fun startNextWave(level: ServerLevel, pos: BlockPos, state: BlockState) {
        val nextWave = if (currentWave >= 4) 1 else currentWave + 1
        currentWave = nextWave
        waveActive = true
        noPlayerTicks = 0
        trackedMobs.clear()
        participants.clear()

        for (p in level.players()) {
            if (!p.isAlive || p.isSpectator) continue
            val dx = abs(p.blockX - pos.x)
            val dz = p.blockZ - pos.z
            if (dx <= 2 && dz in -20..-18 && p.blockY in (pos.y - 1)..(pos.y + 3)) {
                p.teleportTo(p.x, p.y, pos.z - 16.5)
            }
            if (isInsideColiseum(pos, p.blockPosition())) {
                participants.add(p.uuid)
            }
        }

        level.setBlock(pos, state.setValue(AlleyTrialAnchorBlock.CHARGES, nextWave), 3)
        setHallGateSealed(level, pos, true)
        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.3f, 0.85f + nextWave * 0.1f)
        level.sendParticles(ParticleTypes.END_ROD, pos.x + 0.5, pos.y + 1.3, pos.z + 0.5, 45, 1.2, 0.8, 1.2, 0.08)
        spawnWaveGuardians(level, pos, nextWave)
        waveTotalMobs = trackedMobs.size.coerceAtLeast(1)
        setChanged()
    }

    private fun spawnWaveGuardians(level: ServerLevel, center: BlockPos, wave: Int) {
        val drifters = 2 + wave
        val weavers = 1 + wave
        val colossi = if (wave >= 3) wave - 2 else 0
        val extraPlayers = (participants.size - 1).coerceAtLeast(0)
        val hpMult = 1.0 + extraPlayers * 0.40

        fun spawnAtOffset(entity: LivingEntity?, index: Int, total: Int) {
            if (entity == null) return
            val angle = (index.toDouble() / total.coerceAtLeast(1).toDouble()) * Math.PI * 2.0
            val r = 6.5 + (index % 2) * 2.5
            val sx = center.x + 0.5 + cos(angle) * r
            val sz = center.z + 0.5 + sin(angle) * r
            val sy = center.y + 1.0
            entity.moveTo(sx, sy, sz, level.random.nextFloat() * 360.0f, 0.0f)
            if (entity is Mob) {
                entity.setPersistenceRequired()
                EventHooks.finalizeMobSpawn(entity, level, level.getCurrentDifficultyAt(BlockPos.containing(sx, sy, sz)), MobSpawnType.EVENT, null)
            }
            if (extraPlayers > 0) {
                val maxHpAttr = entity.getAttribute(Attributes.MAX_HEALTH)
                if (maxHpAttr != null) {
                    val scaled = maxHpAttr.baseValue * hpMult
                    maxHpAttr.baseValue = scaled
                    entity.health = scaled.toFloat()
                }
            }
            entity.persistentData.putBoolean("divinesouls_coliseum_mob", true)
            level.addFreshEntity(entity)
            trackedMobs.add(entity.uuid)
            level.sendParticles(ParticleTypes.END_ROD, sx, sy + 1.0, sz, 18, 0.4, 0.6, 0.4, 0.05)
        }

        val total = drifters + weavers + colossi
        var idx = 0
        repeat(drifters) { spawnAtOffset(ModEntities.AETHER_DRIFTER.get().create(level), idx++, total) }
        repeat(weavers) { spawnAtOffset(ModEntities.STARLIGHT_WEAVER.get().create(level), idx++, total) }
        repeat(colossi) { spawnAtOffset(ModEntities.ASTRAL_COLOSSUS.get().create(level), idx++, total) }
    }

    override fun setRemoved() { bossBar.removeAllPlayers(); super.setRemoved() }

    override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.saveAdditional(tag, registries)
        tag.putInt("CurrentWave", currentWave)
        tag.putInt("WaveTotalMobs", waveTotalMobs)
        tag.putBoolean("WaveActive", waveActive)
        val mobList = ListTag()
        for (id in trackedMobs) mobList.add(StringTag.valueOf(id.toString()))
        tag.put("TrackedMobs", mobList)
        val partList = ListTag()
        for (id in participants) partList.add(StringTag.valueOf(id.toString()))
        tag.put("Participants", partList)
    }

    override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.loadAdditional(tag, registries)
        currentWave = tag.getInt("CurrentWave")
        waveTotalMobs = tag.getInt("WaveTotalMobs").coerceAtLeast(1)
        waveActive = tag.getBoolean("WaveActive")
        trackedMobs.clear()
        for (el in tag.getList("TrackedMobs", Tag.TAG_STRING.toInt())) {
            runCatching { trackedMobs.add(UUID.fromString(el.asString)) }
        }
        participants.clear()
        for (el in tag.getList("Participants", Tag.TAG_STRING.toInt())) {
            runCatching { participants.add(UUID.fromString(el.asString)) }
        }
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
    companion object {
        fun isInsideColiseum(anchorPos: BlockPos, targetPos: BlockPos): Boolean {
            val ax = abs(targetPos.x - anchorPos.x)
            val az = abs(targetPos.z - anchorPos.z)
            val dy = targetPos.y - anchorPos.y
            return ax <= 18 && az <= 18 && (ax + az) <= 26 && dy in -2..16
        }

        fun isProtectedColiseumStructure(level: Level, pos: BlockPos): Boolean {
            if (level.dimension().location().toString() != "divinesouls:the_alley") return false
            val ax = abs(pos.x)
            val az = abs(pos.z - 142)
            return ax <= 20 && az <= 20 && (ax + az) <= 28 && pos.y in 94..117
        }

        @SubscribeEvent
        fun onColiseumBlockBreak(event: BlockEvent.BreakEvent) {
            if (event.player.isCreative) return
            val level = event.level as? Level ?: return
            if (isProtectedColiseumStructure(level, event.pos)) {
                event.isCanceled = true
            }
        }

        @SubscribeEvent
        fun onColiseumBlockPlace(event: BlockEvent.EntityPlaceEvent) {
            val player = event.entity as? Player
            if (player != null && player.isCreative) return
            val level = event.level as? Level ?: return
            if (isProtectedColiseumStructure(level, event.pos)) {
                event.isCanceled = true
            }
        }

        @SubscribeEvent
        fun onColiseumExplosion(event: ExplosionEvent.Detonate) {
            val level = event.level
            if (level.dimension().location().toString() != "divinesouls:the_alley") return
            event.affectedBlocks.removeIf { isProtectedColiseumStructure(level, it) }
        }

        @SubscribeEvent
        fun onColiseumMobDamaged(event: LivingIncomingDamageEvent) {
            val victim = event.entity
            if (!victim.persistentData.getBoolean("divinesouls_coliseum_mob")) return
            val attacker = event.source.entity as? Player ?: return
            if (attacker.isCreative) return
            val level = victim.level()
            if (level.dimension().location().toString() != "divinesouls:the_alley") {
                event.isCanceled = true
                return
            }
            val ax = abs(attacker.blockX)
            val az = abs(attacker.blockZ - 142)
            val inside = ax <= 18 && az <= 18 && (ax + az) <= 26 && attacker.blockY in 96..114
            if (!inside) {
                event.isCanceled = true
                return
            }
            val be = level.getBlockEntity(BlockPos(0, 98, 142)) as? AlleyTrialAnchorBlockEntity
            if (be != null && be.waveActive && be.participants.isNotEmpty() && attacker.uuid !in be.participants) {
                event.isCanceled = true
            }
        }

        @SubscribeEvent
        fun onColiseumTeleport(event: EntityTeleportEvent) {
            if (event is EntityTeleportEvent.TeleportCommand) return
            val player = event.entity as? Player ?: return
            if (player.isCreative || player.isSpectator) return
            val level = player.level()
            if (level.dimension().location().toString() != "divinesouls:the_alley") return
            val be = level.getBlockEntity(BlockPos(0, 98, 142)) as? AlleyTrialAnchorBlockEntity ?: return
            if (!be.waveActive) return

            val anchor = BlockPos(0, 98, 142)
            val fromInside = isInsideColiseum(anchor, BlockPos.containing(event.prevX, event.prevY, event.prevZ))
            val toInside = isInsideColiseum(anchor, BlockPos.containing(event.targetX, event.targetY, event.targetZ))
            if (fromInside != toInside) {
                event.isCanceled = true
            }
        }

        private fun setHallGateSealed(level: ServerLevel, anchorPos: BlockPos, sealed: Boolean) {
            val sealBlock = ModBlocks.DREAM_SEAL_BARRIER.get()
            val sealState = sealBlock.defaultBlockState()
            val airState = Blocks.AIR.defaultBlockState()

            for (dx in -2..2) {
                for (dy in -1..3) {
                    val gatePos = anchorPos.offset(dx, dy, -19)
                    val cur = level.getBlockState(gatePos)
                    if (sealed && cur.isAir) {
                        level.setBlock(gatePos, sealState, 3)
                    } else if (!sealed && cur.`is`(sealBlock)) {
                        level.setBlock(gatePos, airState, 3)
                    }
                }
            }

            for (dx in -19..19) {
                for (dz in -19..19) {
                    val ax = abs(dx)
                    val az = abs(dz)
                    if (ax + az > 27) continue
                    val rad = sqrt((dx * dx + dz * dz).toDouble())
                    val domeLift = if (rad <= 5.0) 6 else ((1.0 - (rad - 5.0) / 14.5) * 6.0).toInt().coerceIn(0, 6)
                    val roofPos = anchorPos.offset(dx, 11 + domeLift, dz)
                    val cur = level.getBlockState(roofPos)
                    if (sealed && cur.isAir) {
                        level.setBlock(roofPos, sealState, 3)
                    } else if (!sealed && cur.`is`(sealBlock)) {
                        level.setBlock(roofPos, airState, 3)
                    }
                }
            }
        }

        fun serverTick(level: ServerLevel, pos: BlockPos, state: BlockState, be: AlleyTrialAnchorBlockEntity) {
            if (level.gameTime % 10L != 0L) return
            if (!be.waveActive) {
                if (be.bossBar.players.isNotEmpty()) be.bossBar.removeAllPlayers()
                return
            }

            val activeParticipants = level.players().filter { p ->
                p.isAlive && !p.isSpectator && isInsideColiseum(pos, p.blockPosition()) &&
                    (be.participants.isEmpty() || p.uuid in be.participants)
            }
            for (p in ArrayList(be.bossBar.players)) if (p !in activeParticipants) be.bossBar.removePlayer(p)
            for (p in activeParticipants) if (p !in be.bossBar.players) be.bossBar.addPlayer(p)

            if (activeParticipants.isEmpty()) {
                be.noPlayerTicks++
                if (be.noPlayerTicks >= 10) {
                    for (id in be.trackedMobs) level.getEntity(id)?.discard()
                    be.trackedMobs.clear()
                    be.participants.clear()
                    be.waveActive = false
                    be.noPlayerTicks = 0
                    val prevCharge = (be.currentWave - 1).coerceIn(0, 3)
                    be.currentWave = prevCharge
                    if (state.hasProperty(AlleyTrialAnchorBlock.CHARGES)) {
                        level.setBlock(pos, state.setValue(AlleyTrialAnchorBlock.CHARGES, prevCharge), 3)
                    }
                    setHallGateSealed(level, pos, false)
                    be.bossBar.removeAllPlayers()
                    be.setChanged()
                }
                return
            }
            be.noPlayerTicks = 0

            val iter = be.trackedMobs.iterator()
            var idx = 0
            while (iter.hasNext()) {
                val ent = level.getEntity(iter.next())
                if (ent == null || !ent.isAlive || ent.isRemoved) {
                    iter.remove()
                    continue
                }
                if (!isInsideColiseum(pos, ent.blockPosition())) {
                    val ang = idx * 1.9 + level.gameTime * 0.05
                    val rx = pos.x + 0.5 + cos(ang) * 6.0
                    val rz = pos.z + 0.5 + sin(ang) * 6.0
                    ent.teleportTo(rx, pos.y + 1.0, rz)
                    ent.fallDistance = 0.0f
                    level.sendParticles(ParticleTypes.END_ROD, rx, pos.y + 1.5, rz, 14, 0.4, 0.4, 0.4, 0.05)
                }
                idx++
            }

            val remaining = be.trackedMobs.size
            val denominator = be.waveTotalMobs.coerceAtLeast(remaining.coerceAtLeast(1))
            be.bossBar.name = Component.translatable("bossbar.divinesouls.alley_wave", be.currentWave, remaining)
            be.bossBar.progress = (remaining.toFloat() / denominator.toFloat()).coerceIn(0.0f, 1.0f)

            if (remaining == 0) {
                be.waveActive = false
                be.participants.clear()
                setHallGateSealed(level, pos, false)
                be.bossBar.removeAllPlayers()
                level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.2f, 1.25f)
                level.sendParticles(ParticleTypes.END_ROD, pos.x + 0.5, pos.y + 1.5, pos.z + 0.5, 35, 1.0, 0.8, 1.0, 0.08)
                if (be.currentWave >= 4) {
                    be.currentWave = 0
                    level.setBlock(pos, state.setValue(AlleyTrialAnchorBlock.CHARGES, 0), 3)
                    level.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.3f, 1.0f)
                    level.addFreshEntity(ItemEntity(level, pos.x + 0.5, pos.y + 1.35, pos.z + 0.5, ItemStack(ModItems.CREATION_FRAGMENT.get(), 4)))
                }
                be.setChanged()
            }
        }
    }
}
