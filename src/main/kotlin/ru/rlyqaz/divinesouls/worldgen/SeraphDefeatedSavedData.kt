package ru.rlyqaz.divinesouls.worldgen

import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.saveddata.SavedData

class SeraphDefeatedSavedData : SavedData() {

    var isSeraphDefeated: Boolean = false
        private set

    fun markDefeated() {
        if (!isSeraphDefeated) {
            isSeraphDefeated = true
            setDirty()
        }
    }

    override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
        tag.putBoolean("SeraphDefeated", isSeraphDefeated)
        return tag
    }

    companion object {
        private const val DATA_NAME = "divinesouls_seraph_state"

        private val FACTORY = Factory(
            { SeraphDefeatedSavedData() },
            { tag, _ ->
                val data = SeraphDefeatedSavedData()
                data.isSeraphDefeated = tag.getBoolean("SeraphDefeated")
                data
            }
        )

        fun get(level: ServerLevel): SeraphDefeatedSavedData {
            return level.server.overworld().dataStorage.computeIfAbsent(FACTORY, DATA_NAME)
        }
    }
}
