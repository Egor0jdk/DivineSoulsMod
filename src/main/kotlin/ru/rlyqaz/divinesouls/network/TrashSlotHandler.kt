package ru.rlyqaz.divinesouls.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.item.ItemStack
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.network.PacketDistributor
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import net.neoforged.neoforge.network.handling.IPayloadContext
import ru.rlyqaz.divinesouls.DivineSoulsMod
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** TrashSlotHandler — Серверная и сетевая логика слота-мусорки (как в Terraria) */
object TrashSlotHandler {
    private val serverTrashItems = ConcurrentHashMap<UUID, ItemStack>()
    @Volatile var clientTrashStack: ItemStack = ItemStack.EMPTY

    fun getTrash(player: ServerPlayer): ItemStack =
        serverTrashItems[player.uuid]?.copy() ?: ItemStack.EMPTY

    fun setTrash(player: ServerPlayer, stack: ItemStack) {
        if (stack.isEmpty) {
            serverTrashItems.remove(player.uuid)
        } else {
            serverTrashItems[player.uuid] = stack.copy()
        }
        PacketDistributor.sendToPlayer(player, TrashSyncPayload(stack.copy()))
    }

    // action: 0 = клик по слоту мусорки курсором, 1 = отправить слот под курсором (Delete) в мусорку
    data class TrashActionPayload(val action: Int, val containerSlotId: Int) : CustomPacketPayload {
        override fun type(): CustomPacketPayload.Type<TrashActionPayload> = TYPE

        companion object {
            val TYPE = CustomPacketPayload.Type<TrashActionPayload>(
                ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "trash_action")
            )
            val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TrashActionPayload> = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, TrashActionPayload::action,
                ByteBufCodecs.VAR_INT, TrashActionPayload::containerSlotId,
                ::TrashActionPayload
            )

            fun handleServer(payload: TrashActionPayload, context: IPayloadContext) {
                context.enqueueWork {
                    val player = context.player() as? ServerPlayer ?: return@enqueueWork
                    val menu = player.containerMenu
                    if (payload.action == 0) {
                        val carried = menu.carried
                        val currentTrash = getTrash(player)
                        if (!carried.isEmpty) {
                            setTrash(player, carried)
                            menu.carried = ItemStack.EMPTY
                            player.level().playSound(null, player.x, player.y, player.z, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.45f, 0.85f)
                        } else if (!currentTrash.isEmpty) {
                            menu.carried = currentTrash
                            setTrash(player, ItemStack.EMPTY)
                            player.level().playSound(null, player.x, player.y, player.z, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.45f, 1.15f)
                        }
                    } else if (payload.action == 1) {
                        val idx = payload.containerSlotId
                        if (idx in 0 until menu.slots.size) {
                            val slot = menu.slots[idx]
                            if (slot.container === player.inventory && slot.hasItem() && slot.mayPickup(player)) {
                                val taken = slot.remove(slot.item.count)
                                if (!taken.isEmpty) {
                                    setTrash(player, taken)
                                    slot.setChanged()
                                    player.level().playSound(null, player.x, player.y, player.z, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.45f, 0.85f)
                                }
                            }
                        }
                    } else if (payload.action == 2 && player.isCreative) {
                        val cSlot = payload.containerSlotId
                        if (cSlot in 0 until player.inventory.containerSize) {
                            player.inventory.setItem(cSlot, ItemStack.EMPTY)
                            player.inventoryMenu.broadcastChanges()
                            player.level().playSound(null, player.x, player.y, player.z, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.45f, 0.85f)
                        }
                    }
                }
            }
        }
    }

    data class TrashSyncPayload(val stack: ItemStack) : CustomPacketPayload {
        override fun type(): CustomPacketPayload.Type<TrashSyncPayload> = TYPE

        companion object {
            val TYPE = CustomPacketPayload.Type<TrashSyncPayload>(
                ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "trash_sync")
            )
            val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TrashSyncPayload> = StreamCodec.composite(
                ItemStack.OPTIONAL_STREAM_CODEC, TrashSyncPayload::stack,
                ::TrashSyncPayload
            )

            fun handleClient(payload: TrashSyncPayload, context: IPayloadContext) {
                context.enqueueWork {
                    clientTrashStack = payload.stack
                }
            }
        }
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    object NetworkReg {
        @SubscribeEvent
        fun onRegisterPayloads(event: RegisterPayloadHandlersEvent) {
            val registrar = event.registrar("1")
            registrar.playToServer(TrashActionPayload.TYPE, TrashActionPayload.STREAM_CODEC, TrashActionPayload::handleServer)
            registrar.playToClient(TrashSyncPayload.TYPE, TrashSyncPayload.STREAM_CODEC, TrashSyncPayload::handleClient)
        }
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
    object PlayerEvents {
        @SubscribeEvent
        fun onLogout(event: PlayerEvent.PlayerLoggedOutEvent) {
            serverTrashItems.remove(event.entity.uuid)
        }
    }
}
