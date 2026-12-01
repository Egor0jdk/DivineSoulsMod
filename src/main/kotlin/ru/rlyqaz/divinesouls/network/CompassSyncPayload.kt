package ru.rlyqaz.divinesouls.network

import io.netty.buffer.ByteBuf
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import net.minecraft.tags.TagKey
import net.minecraft.world.level.Level
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import net.neoforged.neoforge.network.PacketDistributor
import net.neoforged.neoforge.network.handling.IPayloadContext
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.custom.AbyssPortalBlock
import ru.rlyqaz.divinesouls.client.AshenAltarClientCache
import ru.rlyqaz.divinesouls.item.ModItems
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class CompassSyncPayload(
    val hasCity: Boolean,
    val cityX: Int,
    val cityZ: Int,
    val hasAltar: Boolean,
    val altarX: Int,
    val altarZ: Int
) : CustomPacketPayload {

    companion object {
        val TYPE = CustomPacketPayload.Type<CompassSyncPayload>(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "compass_sync")
        )

        val STREAM_CODEC: StreamCodec<ByteBuf, CompassSyncPayload> = StreamCodec.composite(
            ByteBufCodecs.BOOL, CompassSyncPayload::hasCity,
            ByteBufCodecs.VAR_INT, CompassSyncPayload::cityX,
            ByteBufCodecs.VAR_INT, CompassSyncPayload::cityZ,
            ByteBufCodecs.BOOL, CompassSyncPayload::hasAltar,
            ByteBufCodecs.VAR_INT, CompassSyncPayload::altarX,
            ByteBufCodecs.VAR_INT, CompassSyncPayload::altarZ,
            ::CompassSyncPayload
        )

        fun handleClient(payload: CompassSyncPayload, context: IPayloadContext) {
            context.enqueueWork {
                AshenAltarClientCache.nearestAncientCity = if (payload.hasCity) {
                    BlockPos(payload.cityX, -51, payload.cityZ)
                } else {
                    null
                }
                AshenAltarClientCache.nearestAltar = if (payload.hasAltar) {
                    BlockPos(payload.altarX, 120, payload.altarZ)
                } else {
                    null
                }
            }
        }
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
    object ServerCompassUpdater {
        private val ANCIENT_CITY_TAG = TagKey.create(
            Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "ancient_city_locator")
        )

        private val cachedCity = ConcurrentHashMap<UUID, BlockPos>()
        private val cachedAltar = ConcurrentHashMap<UUID, BlockPos>()
        private val nextSearchTick = ConcurrentHashMap<UUID, Int>()

        var altarFinder: ((net.minecraft.server.level.ServerLevel, BlockPos) -> BlockPos?)? = null

        @SubscribeEvent
        fun onPlayerLogout(event: PlayerEvent.PlayerLoggedOutEvent) {
            val uuid = event.entity.uuid
            cachedCity.remove(uuid)
            cachedAltar.remove(uuid)
            nextSearchTick.remove(uuid)
        }

        @SubscribeEvent
        fun onPlayerChangeDim(event: PlayerEvent.PlayerChangedDimensionEvent) {
            val uuid = event.entity.uuid
            cachedCity.remove(uuid)
            cachedAltar.remove(uuid)
            nextSearchTick.remove(uuid)
        }

        @SubscribeEvent
        fun onPlayerTick(event: PlayerTickEvent.Post) {
            val player = event.entity as? ServerPlayer ?: return
            if (player.tickCount % 40 != 0) return

            val hasCityCompass = player.inventory.contains { it.`is`(ModItems.ANCIENT_CITY_LOCATOR.get()) }
            val hasAshenCompass = player.inventory.contains { it.`is`(ModItems.ASHEN_COMPASS.get()) }
            if (!hasCityCompass && !hasAshenCompass) return

            val level = player.serverLevel()
            val pos = player.blockPosition()
            val dueTick = nextSearchTick[player.uuid] ?: 0

            // Пересчитываем поиск не чаще раза в 15 секунд (300 тиков), чтобы стрелка не прыгала при полёте
            if (player.tickCount >= dueTick) {
                nextSearchTick[player.uuid] = player.tickCount + 300

                if (hasCityCompass && level.dimension() == Level.OVERWORLD) {
                    val found = level.findNearestMapStructure(ANCIENT_CITY_TAG, pos, 250, false)
                    if (found != null) cachedCity[player.uuid] = found
                }
                if (hasAshenCompass && level.dimension() == AbyssPortalBlock.THE_ABYSS_KEY) {
                    val foundAltar = altarFinder?.invoke(level, pos)
                    if (foundAltar != null) cachedAltar[player.uuid] = foundAltar
                }
            }

            val city = if (level.dimension() == Level.OVERWORLD) cachedCity[player.uuid] else null
            val altar = if (level.dimension() == AbyssPortalBlock.THE_ABYSS_KEY) cachedAltar[player.uuid] else null

            PacketDistributor.sendToPlayer(
                player,
                CompassSyncPayload(
                    hasCity = city != null,
                    cityX = city?.x ?: 0,
                    cityZ = city?.z ?: 0,
                    hasAltar = altar != null,
                    altarX = altar?.x ?: 0,
                    altarZ = altar?.z ?: 0
                )
            )
        }
    }
}
