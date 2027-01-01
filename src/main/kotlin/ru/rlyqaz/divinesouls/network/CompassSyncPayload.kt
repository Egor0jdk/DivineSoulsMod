package ru.rlyqaz.divinesouls.network

import io.netty.buffer.ByteBuf
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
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
import ru.rlyqaz.divinesouls.worldgen.DevilAltarManager
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** CompassSyncPayload — Сетевая синхронизация координат для компасов */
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
        private val citySearched = ConcurrentHashMap<UUID, Boolean>()
        private val altarSearched = ConcurrentHashMap<UUID, Boolean>()
        private val lastSearchPos = ConcurrentHashMap<UUID, BlockPos>()
        private val nextSearchTick = ConcurrentHashMap<UUID, Int>()
        private val lastDimension = ConcurrentHashMap<UUID, ResourceKey<Level>>()

        private const val SEARCH_COOLDOWN_TICKS = 100 // Раз в 5 секунд максимум
        private const val RESEARCH_DISTANCE_SQ = 1024.0 // Пересчёт только если отошёл на 32+ блока
        private const val CITY_SEARCH_RADIUS_CHUNKS = 120 // Вместо 250 — в 4+ раза быстрее без фриза входа

        fun invalidateAndSyncAll(level: ServerLevel) {
            for (player in level.players()) {
                clearPlayerCache(player.uuid)
                updateAndSend(player, forceSearch = true)
            }
        }

        private fun clearPlayerCache(uuid: UUID) {
            cachedCity.remove(uuid)
            cachedAltar.remove(uuid)
            citySearched.remove(uuid)
            altarSearched.remove(uuid)
            lastSearchPos.remove(uuid)
            nextSearchTick.remove(uuid)
        }

        @SubscribeEvent
        fun onPlayerLogout(event: PlayerEvent.PlayerLoggedOutEvent) {
            val uuid = event.entity.uuid
            clearPlayerCache(uuid)
            lastDimension.remove(uuid)
        }

        @SubscribeEvent
        fun onPlayerChangeDim(event: PlayerEvent.PlayerChangedDimensionEvent) {
            val uuid = event.entity.uuid
            clearPlayerCache(uuid)
            val player = event.entity as? ServerPlayer ?: return
            lastDimension[uuid] = player.serverLevel().dimension()
            // Сбрасываем кэш, а первый поиск произойдёт через пару секунд в onPlayerTick (без фриза портала)
        }

        @SubscribeEvent
        fun onPlayerTick(event: PlayerTickEvent.Post) {
            val player = event.entity as? ServerPlayer ?: return
            // Ждём 40 тиков (2 сек) после входа, чтобы клиент друга полностью завершил логин и регистрацию пакетов
            if (player.tickCount < 40 || player.tickCount % 20 != 0) return
            updateAndSend(player, forceSearch = false)
        }

        fun updateAndSend(player: ServerPlayer, forceSearch: Boolean) {
            // Защита от отправки пакета до готовности канала на клиенте
            if (!player.connection.hasChannel(TYPE)) return

            val level = player.serverLevel()
            val currentDim = level.dimension()
            if (lastDimension[player.uuid] != currentDim) {
                lastDimension[player.uuid] = currentDim
                clearPlayerCache(player.uuid)
            }

            val hasCityCompass = player.inventory.contains { it.`is`(ModItems.ANCIENT_CITY_LOCATOR.get()) }
            val hasAshenCompass = player.inventory.contains { it.`is`(ModItems.ASHEN_COMPASS.get()) }
            if (!hasCityCompass && !hasAshenCompass) {
                clearPlayerCache(player.uuid)
                return
            }

            val pos = player.blockPosition()
            val prevPos = lastSearchPos[player.uuid]
            val movedFar = prevPos == null || prevPos.distSqr(pos) > RESEARCH_DISTANCE_SQ
            val dueTick = nextSearchTick[player.uuid] ?: 0

            val needCity = hasCityCompass && currentDim == Level.OVERWORLD &&
                    (citySearched[player.uuid] != true || movedFar)
            val needAltar = hasAshenCompass && currentDim == AbyssPortalBlock.THE_ABYSS_KEY &&
                    (altarSearched[player.uuid] != true || movedFar)

            if (forceSearch || ((needCity || needAltar) && player.tickCount >= dueTick)) {
                lastSearchPos[player.uuid] = pos
                nextSearchTick[player.uuid] = player.tickCount + SEARCH_COOLDOWN_TICKS

                if (hasCityCompass && currentDim == Level.OVERWORLD) {
                    citySearched[player.uuid] = true
                    val found = level.findNearestMapStructure(ANCIENT_CITY_TAG, pos, CITY_SEARCH_RADIUS_CHUNKS, false)
                    if (found != null) {
                        cachedCity[player.uuid] = found
                    } else {
                        cachedCity.remove(player.uuid)
                    }
                }

                if (hasAshenCompass && currentDim == AbyssPortalBlock.THE_ABYSS_KEY) {
                    altarSearched[player.uuid] = true
                    val foundAltar = DevilAltarManager.findOrPredictNearestAltar(level, pos)
                    if (foundAltar != null) {
                        cachedAltar[player.uuid] = foundAltar
                    } else {
                        cachedAltar.remove(player.uuid)
                    }
                }
            }

            val city = if (hasCityCompass && currentDim == Level.OVERWORLD) cachedCity[player.uuid] else null
            val altar = if (hasAshenCompass && currentDim == AbyssPortalBlock.THE_ABYSS_KEY) cachedAltar[player.uuid] else null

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
