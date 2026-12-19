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
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import ru.rlyqaz.divinesouls.block.ModBlockEntities
import ru.rlyqaz.divinesouls.entity.ModEntities
import ru.rlyqaz.divinesouls.item.ModItems
import java.util.UUID

/** AlleyTrialAnchorBlockEntity — Логика 4 боевых волн и боссбара Якоря испытаний */
class AlleyTrialAnchorBlockEntity(pos: BlockPos, state: BlockState) :
    BlockEntity(ModBlockEntities.ALLEY_TRIAL_ANCHOR_BE.get(), pos, state) {

    private var currentWave: Int = 0
    private var waveActive: Boolean = false
    private val trackedMobs = HashSet<UUID>()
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
        trackedMobs.clear()

        level.setBlock(pos, state.setValue(AlleyTrialAnchorBlock.CHARGES, nextWave), 3)
        setHallGateSealed(level, pos, true)
        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.3f, 0.85f + nextWave * 0.1f)
        level.sendParticles(ParticleTypes.END_ROD, pos.x + 0.5, pos.y + 1.3, pos.z + 0.5, 45, 1.2, 0.8, 1.2, 0.08)
        spawnWaveGuardians(level, pos, nextWave)
        setChanged()
    }

    private fun spawnWaveGuardians(level: ServerLevel, center: BlockPos, wave: Int) {
        val drifters = 2 + wave
        val weavers = 1 + wave
        val colossi = if (wave >= 3) wave - 2 else 0

        fun spawnAtOffset(entity: LivingEntity?, index: Int, total: Int) {
            if (entity == null) return
            val angle = (index.toDouble() / total.coerceAtLeast(1).toDouble()) * Math.PI * 2.0
            val r = 6.5 + (index % 2) * 2.5
            val sx = center.x + 0.5 + kotlin.math.cos(angle) * r
            val sz = center.z + 0.5 + kotlin.math.sin(angle) * r
            val sy = center.y + 1.0
            entity.moveTo(sx, sy, sz, level.random.nextFloat() * 360.0f, 0.0f)
            if (entity is Mob) {
                entity.setPersistenceRequired()
                entity.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(sx, sy, sz)), MobSpawnType.EVENT, null)
            }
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
        tag.putBoolean("WaveActive", waveActive)
        val list = ListTag()
        for (id in trackedMobs) list.add(StringTag.valueOf(id.toString()))
        tag.put("TrackedMobs", list)
    }

    override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.loadAdditional(tag, registries)
        currentWave = tag.getInt("CurrentWave")
        waveActive = tag.getBoolean("WaveActive")
        trackedMobs.clear()
        val list = tag.getList("TrackedMobs", Tag.TAG_STRING.toInt())
        for (el in list) runCatching { trackedMobs.add(UUID.fromString(el.asString)) }
    }

    companion object {
        private fun setHallGateSealed(level: ServerLevel, anchorPos: BlockPos, sealed: Boolean) {
            val sealState = ru.rlyqaz.divinesouls.block.ModBlocks.DREAM_SEAL_BARRIER.get().defaultBlockState()
            val airState = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
            for (dx in -2..2) {
                for (dy in 0..3) {
                    val gatePos = anchorPos.offset(dx, dy, -19)
                    val cur = level.getBlockState(gatePos)
                    if (sealed && cur.isAir) {
                        level.setBlock(gatePos, sealState, 3)
                    } else if (!sealed && cur.`is`(ru.rlyqaz.divinesouls.block.ModBlocks.DREAM_SEAL_BARRIER.get())) {
                        level.setBlock(gatePos, airState, 3)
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
            val iter = be.trackedMobs.iterator()
            while (iter.hasNext()) {
                val ent = level.getEntity(iter.next())
                if (ent == null || !ent.isAlive || ent.isRemoved) iter.remove()
            }
            val playersNear = level.players().filter { it.isAlive && !it.isSpectator && it.blockPosition().distSqr(pos) <= 42.0 * 42.0 }
            for (p in ArrayList(be.bossBar.players)) if (p !in playersNear) be.bossBar.removePlayer(p)
            for (p in playersNear) if (p !in be.bossBar.players) be.bossBar.addPlayer(p)

            val remaining = be.trackedMobs.size
            val totalEst = (3 + be.currentWave * 2).coerceAtLeast(remaining.coerceAtLeast(1))
            be.bossBar.name = Component.translatable("bossbar.divinesouls.alley_wave", be.currentWave, remaining)
            be.bossBar.progress = (remaining.toFloat() / totalEst.toFloat()).coerceIn(0.0f, 1.0f)

            if (remaining == 0) {
                be.waveActive = false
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
