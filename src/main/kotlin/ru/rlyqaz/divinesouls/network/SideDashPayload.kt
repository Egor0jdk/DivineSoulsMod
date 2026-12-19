package ru.rlyqaz.divinesouls.network

import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.network.handling.IPayloadContext
import ru.rlyqaz.divinesouls.DivineSoulsMod

/** SideDashPayload — Сетевой пакет фиксации бокового рывка для достижения */
object SideDashPayload : CustomPacketPayload {
    val TYPE = CustomPacketPayload.Type<SideDashPayload>(
        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "side_dash_adv")
    )
    val STREAM_CODEC: StreamCodec<ByteBuf, SideDashPayload> = StreamCodec.unit(this)
    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    fun handleServer(@Suppress("UNUSED_PARAMETER") payload: SideDashPayload, context: IPayloadContext) {
        context.enqueueWork {
            val player = context.player() as? ServerPlayer ?: return@enqueueWork
            val adv = player.server.advancements.get(
                ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "mycelial_bark_dash")
            ) ?: return@enqueueWork
            player.advancements.award(adv, "dashed")
        }
    }
}
