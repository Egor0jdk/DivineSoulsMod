package ru.rlyqaz.divinesouls.worldgen

import net.minecraft.core.BlockPos
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Difficulty
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.raid.Raid
import net.minecraft.world.entity.raid.Raider
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.event.EventHooks
import net.neoforged.neoforge.event.tick.ServerTickEvent
import net.neoforged.neoforge.server.ServerLifecycleHooks
import ru.rlyqaz.divinesouls.DivineSoulsMod
import java.util.concurrent.ConcurrentHashMap

/** PillagerOutpostIllusionerInjector — Инжект Иллюзоров в волны Рейда (Хардмод+) и прогрессия статов рейдеров (Post-Mecha-Wither+) */
object PillagerOutpostIllusionerInjector {

    private val raidLastWave = ConcurrentHashMap<Int, Int>()
    private val RAID_HP_MOD = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "raid_progression_hp")
    private val RAID_DMG_MOD = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "raid_progression_dmg")
    private val RAID_ARMOR_MOD = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "raid_progression_armor")

    fun clearQueue() {
        raidLastWave.clear()
    }

    private fun isHardmode(level: ServerLevel): Boolean {
        val endLevel = level.server.getLevel(Level.END)
        return endLevel?.dragonFight?.hasPreviouslyKilledDragon() ?: false
    }

    private fun getRaidProgressionTier(level: ServerLevel): Int {
        return when {
            DreamerDefeatedSavedData.get(level).isDreamerDefeated -> 4
            TwinsDefeatedSavedData.get(level).isTwinsDefeated -> 3
            SeraphDefeatedSavedData.get(level).isSeraphDefeated -> 2
            MechaWitherProgress.isMechaWitherDefeated(level) -> 1
            else -> 0
        }
    }

    @SubscribeEvent
    fun onServerTick(@Suppress("UNUSED_PARAMETER") event: ServerTickEvent.Post) {
        val server = ServerLifecycleHooks.getCurrentServer() ?: return
        val overworld = server.overworld()
        if (overworld.gameTime % 15L != 0L) return
        if (!isHardmode(overworld)) return

        val tier = getRaidProgressionTier(overworld)
        val raids = overworld.raids
        val activeIds = HashSet<Int>()

        for (player in overworld.players()) {
            val raid = raids.getNearbyRaid(player.blockPosition(), 96) ?: continue
            if (!raid.isStarted || raid.isStopped || raid.isOver) continue
            activeIds.add(raid.id)

            val aliveRaiders = raid.allRaiders.filter { it.isAlive }
            val wave = raid.groupsSpawned
            val prevWave = raidLastWave.getOrDefault(raid.id, 0)
            if (wave > prevWave && wave >= 3 && aliveRaiders.isNotEmpty()) {
                raidLastWave[raid.id] = wave
                val anchor = aliveRaiders.first()
                val count = if (wave >= 5 && overworld.difficulty == Difficulty.HARD) 2 else 1
                repeat(count) { idx ->
                    spawnRaidIllusioner(overworld, raid, wave, anchor.blockPosition().offset(idx * 2 - 1, 0, idx % 2))
                }
            }

            if (tier >= 1) {
                for (raider in raid.allRaiders) {
                    if (raider.isAlive && raider.currentRaid != null) {
                        applyRaidTierBuff(raider, tier)
                    }
                }
            }
        }

        raidLastWave.keys.removeIf { it !in activeIds }
    }

    private fun applyRaidTierBuff(raider: Raider, tier: Int) {
        if (raider.persistentData.getInt("divinesouls_raid_tier") == tier) return
        raider.persistentData.putInt("divinesouls_raid_tier", tier)

        val (hpBonus, dmgBonus, armorBonus) = when (tier) {
            1 -> Triple(0.25, 0.15, 3.0)
            2 -> Triple(0.55, 0.30, 6.0)
            3 -> Triple(0.90, 0.50, 9.0)
            else -> Triple(1.30, 0.75, 12.0)
        }

        raider.getAttribute(Attributes.MAX_HEALTH)?.let { attr ->
            attr.removeModifier(RAID_HP_MOD)
            attr.addPermanentModifier(AttributeModifier(RAID_HP_MOD, hpBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE))
            raider.health = raider.maxHealth
        }
        raider.getAttribute(Attributes.ATTACK_DAMAGE)?.let { attr ->
            attr.removeModifier(RAID_DMG_MOD)
            attr.addPermanentModifier(AttributeModifier(RAID_DMG_MOD, dmgBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE))
        }
        raider.getAttribute(Attributes.ARMOR)?.let { attr ->
            attr.removeModifier(RAID_ARMOR_MOD)
            attr.addPermanentModifier(AttributeModifier(RAID_ARMOR_MOD, armorBonus, AttributeModifier.Operation.ADD_VALUE))
        }
    }

    private fun spawnRaidIllusioner(level: ServerLevel, raid: Raid, wave: Int, pos: BlockPos) {
        val illusioner = EntityType.ILLUSIONER.create(level) ?: return
        illusioner.moveTo(
            pos.x + 0.5,
            pos.y.toDouble(),
            pos.z + 0.5,
            level.random.nextFloat() * 360.0f,
            0.0f
        )
        EventHooks.finalizeMobSpawn(
            illusioner,
            level,
            level.getCurrentDifficultyAt(pos),
            MobSpawnType.EVENT,
            null
        )
        if (illusioner.mainHandItem.isEmpty) {
            illusioner.setItemSlot(EquipmentSlot.MAINHAND, ItemStack(Items.BOW))
        }
        raid.joinRaid(wave, illusioner, pos, false)
        DivineSoulsMod.LOGGER.debug("Divine Souls: Injected Illusioner into Raid #{} at wave {} ({})", raid.id, wave, pos)
    }
}
