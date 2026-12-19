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

/** SeraphDefeatedSavedData — Сохранение прогресса победы над Падшим Серафимом */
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

@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object SeraphCommandHandler {
    @SubscribeEvent
    fun onRegisterPostSeraphCommand(event: RegisterCommandsEvent) {
        event.dispatcher.register(
            Commands.literal("postseraph")
                .requires { it.hasPermission(2) }
                .executes { ctx ->
                    val level = ctx.source.level
                    val state = SeraphDefeatedSavedData.get(level)
                    if (!state.isSeraphDefeated) {
                        state.markDefeated()
                        val msg = Component.translatable("message.divinesouls.seraph_defeated")
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
                        level.server.playerList.broadcastSystemMessage(msg, false)
                        for (player in level.server.playerList.players) {
                            player.level().playSound(
                                null, player.x, player.y, player.z,
                                SoundEvents.WITHER_SPAWN, SoundSource.MASTER,
                                0.85f, 0.65f
                            )
                        }
                    }
                    ctx.source.sendSuccess(
                        { Component.literal("Post-Fallen-Seraph stage activated!").withStyle(ChatFormatting.GREEN) },
                        true
                    )
                    1
                }
        )
    }
}
