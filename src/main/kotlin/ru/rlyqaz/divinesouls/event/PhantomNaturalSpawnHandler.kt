package ru.rlyqaz.divinesouls.event

import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Difficulty
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.monster.Phantom
import net.minecraft.world.level.Level
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.EventHooks
import net.neoforged.neoforge.event.tick.LevelTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod

/** PhantomNaturalSpawnHandler — Естественный ночной спавн Фантомов в Верхнем мире */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object PhantomNaturalSpawnHandler {

    @SubscribeEvent
    fun onOverworldNightTick(event: LevelTickEvent.Post) {
        val level = event.level as? ServerLevel ?: return
        if (level.dimension() != Level.OVERWORLD) return
        if (level.difficulty == Difficulty.PEACEFUL) return
        if (!level.isNight) return
        if (level.gameTime % 1200L != 0L) return

        val players = level.players()
        if (players.isEmpty()) return
        val targetPlayer = players[level.random.nextInt(players.size)]
        if (targetPlayer.isSpectator || targetPlayer.isCreative) return

        val playerPos = targetPlayer.blockPosition()
        if (!level.canSeeSky(playerPos.above())) return
        if (level.random.nextFloat() >= 0.12f) return

        val existing = level.getEntitiesOfClass(Phantom::class.java, targetPlayer.boundingBox.inflate(96.0))
        if (existing.isNotEmpty()) return

        val ox = level.random.nextInt(25) - 12
        val oz = level.random.nextInt(25) - 12
        val oy = 22 + level.random.nextInt(11)
        val spawnPos = playerPos.offset(ox, oy, oz)
        if (!level.canSeeSky(spawnPos) || !level.isEmptyBlock(spawnPos) || !level.isEmptyBlock(spawnPos.above())) return

        val phantom = EntityType.PHANTOM.create(level) ?: return
        phantom.moveTo(spawnPos.x + 0.5, spawnPos.y.toDouble(), spawnPos.z + 0.5, level.random.nextFloat() * 360.0f, 0.0f)
        EventHooks.finalizeMobSpawn(phantom, level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.NATURAL, null)
        level.addFreshEntity(phantom)
    }
}
