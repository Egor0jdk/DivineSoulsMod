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

/** TwinsDefeatedSavedData — Сохранение прогресса победы над Сумеречными Близнецами */
class TwinsDefeatedSavedData : SavedData() {
    var isTwinsDefeated: Boolean = false
        private set

    fun markDefeated() {
        if (!isTwinsDefeated) {
            isTwinsDefeated = true
            setDirty()
        }
    }

    override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
        tag.putBoolean("TwinsDefeated", isTwinsDefeated)
        return tag
    }

    companion object {
        private const val DATA_NAME = "divinesouls_twins_defeated_state"
        private val FACTORY = Factory(
            { TwinsDefeatedSavedData() },
            { tag, _ ->
                val data = TwinsDefeatedSavedData()
                data.isTwinsDefeated = tag.getBoolean("TwinsDefeated")
                data
            }
        )

        fun get(level: ServerLevel): TwinsDefeatedSavedData {
            return level.server.overworld().dataStorage.computeIfAbsent(FACTORY, DATA_NAME)
        }

        fun markDefeatedAndAnnounce(level: ServerLevel) {
            val state = get(level)
            if (!state.isTwinsDefeated) {
                state.markDefeated()
                val msg = Component.translatable("message.divinesouls.twins_defeated")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                level.server.playerList.broadcastSystemMessage(msg, false)
                for (player in level.server.playerList.players) {
                    player.level().playSound(
                        null, player.x, player.y, player.z,
                        SoundEvents.WITHER_SPAWN, SoundSource.MASTER,
                        0.85f, 0.85f
                    )
                }
            }
        }
    }
}

@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object TwinsCommandHandler {
    @SubscribeEvent
    fun onRegisterPostTwinsCommand(event: RegisterCommandsEvent) {
        event.dispatcher.register(
            Commands.literal("posttwins")
                .requires { it.hasPermission(2) }
                .executes { ctx ->
                    TwinsDefeatedSavedData.markDefeatedAndAnnounce(ctx.source.level)
                    ctx.source.sendSuccess(
                        { Component.literal("Post-Twilight-Twins stage activated!").withStyle(ChatFormatting.GREEN) },
                        true
                    )
                    1
                }
        )
    }
}
