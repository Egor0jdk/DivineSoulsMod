package ru.rlyqaz.divinesouls.worldgen

import net.minecraft.ChatFormatting
import net.minecraft.commands.Commands
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.level.saveddata.SavedData
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.RegisterCommandsEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod

/** DreamerDefeatedSavedData — Сохранение прогресса победы над Сновидцем и разблокировка сундуков снов */
class DreamerDefeatedSavedData : SavedData() {
    var isDreamerDefeated: Boolean = false
        private set

    fun markDefeated() {
        if (!isDreamerDefeated) {
            isDreamerDefeated = true
            setDirty()
        }
    }

    override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
        tag.putBoolean("DreamerDefeated", isDreamerDefeated)
        return tag
    }

    companion object {
        private const val DATA_NAME = "divinesouls_dreamer_defeated_state"
        private val FACTORY = Factory(
            { DreamerDefeatedSavedData() },
            { tag, _ ->
                val data = DreamerDefeatedSavedData()
                data.isDreamerDefeated = tag.getBoolean("DreamerDefeated")
                data
            }
        )

        fun get(level: ServerLevel): DreamerDefeatedSavedData {
            return level.server.overworld().dataStorage.computeIfAbsent(FACTORY, DATA_NAME)
        }

        fun markDefeatedAndAnnounce(level: ServerLevel) {
            val state = get(level)
            if (!state.isDreamerDefeated) {
                state.markDefeated()
                val msg = Component.translatable("message.divinesouls.dreamer_defeated")
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                level.server.playerList.broadcastSystemMessage(msg, false)
                for (player in level.server.playerList.players) {
                    player.level().playSound(
                        null, player.x, player.y, player.z,
                        SoundEvents.BEACON_ACTIVATE, SoundSource.MASTER,
                        0.95f, 1.15f
                    )
                }
            }
        }
    }
}

@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object DreamerCommandHandler {
    @SubscribeEvent
    fun onRegisterPostDreamerCommand(event: RegisterCommandsEvent) {
        event.dispatcher.register(
            Commands.literal("postdreamer")
                .requires { it.hasPermission(2) }
                .executes { ctx ->
                    DreamerDefeatedSavedData.markDefeatedAndAnnounce(ctx.source.level)
                    ctx.source.sendSuccess(
                        { Component.literal("Post-Dreamer stage activated! Sealed Dream Chests are now unlocked.").withStyle(ChatFormatting.GREEN) },
                        true
                    )
                    1
                }
        )
    }
}
