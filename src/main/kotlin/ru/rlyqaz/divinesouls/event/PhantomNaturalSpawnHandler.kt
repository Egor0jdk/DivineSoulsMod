package ru.rlyqaz.divinesouls.event

import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Difficulty
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.monster.Phantom
import net.minecraft.world.level.Level
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.tick.LevelTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod

@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object PhantomNaturalSpawnHandler {

    @SubscribeEvent
    fun onOverworldNightTick(event: LevelTickEvent.Post) {
        val level = event.level as? ServerLevel ?: return
        if (level.dimension() != Level.OVERWORLD) return
        if (level.difficulty == Difficulty.PEACEFUL) return
        if (!level.isNight) return
        if (level.gameTime % 240L != 0L) return

        val players = level.players()
        if (players.isEmpty()) return
        val targetPlayer = players[level.random.nextInt(players.size)]
        if (targetPlayer.isSpectator) return

        val playerPos = targetPlayer.blockPosition()
        if (!level.canSeeSky(playerPos.above())) return
        if (level.random.nextFloat().compareTo(0.22f) != -1) return

        val existing = level.getEntitiesOfClass(Phantom::class.java, targetPlayer.boundingBox.inflate(64.0))
        if (existing.isNotEmpty()) return

        val count = 1 + level.random.nextInt(2)
        repeat(count) {
            val ox = level.random.nextInt(25) - 12
            val oz = level.random.nextInt(25) - 12
            val oy = 18 + level.random.nextInt(9)
            val spawnPos = playerPos.offset(ox, oy, oz)
            if (!level.isEmptyBlock(spawnPos) || !level.isEmptyBlock(spawnPos.above())) return@repeat

            val phantom = EntityType.PHANTOM.create(level) ?: return@repeat
            phantom.moveTo(spawnPos.x + 0.5, spawnPos.y.toDouble(), spawnPos.z + 0.5, level.random.nextFloat() * 360.0f, 0.0f)
            phantom.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.NATURAL, null)
            level.addFreshEntity(phantom)
        }
    }
}
