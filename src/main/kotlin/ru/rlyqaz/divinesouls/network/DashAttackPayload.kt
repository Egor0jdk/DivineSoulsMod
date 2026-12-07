package ru.rlyqaz.divinesouls.network

import io.netty.buffer.ByteBuf
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.neoforged.neoforge.network.handling.IPayloadContext
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModWeapons

object DashAttackPayload : CustomPacketPayload {
    val TYPE = CustomPacketPayload.Type<DashAttackPayload>(
        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "dash_attack")
    )
    val STREAM_CODEC: StreamCodec<ByteBuf, DashAttackPayload> = StreamCodec.unit(this)
    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    fun handleServer(@Suppress("UNUSED_PARAMETER") payload: DashAttackPayload, context: IPayloadContext) {
        context.enqueueWork {
            val player = context.player() as? Player ?: return@enqueueWork
            val level = player.level()
            if (!player.isUsingItem) return@enqueueWork

            val usedItem = player.useItem.item
            val isCrystalShield = usedItem == ModWeapons.END_CRYSTAL_SHIELD.get()
            val isEnrichedShield = usedItem == ModWeapons.ENRICHED_ABYSSALITE_SHIELD.get()
            if (!isCrystalShield && !isEnrichedShield) return@enqueueWork

            val dashDamage = if (isEnrichedShield) 11.0f else 6.0f
            val knockbackStrength = if (isEnrichedShield) 1.15 else 0.8
            val reach = if (isEnrichedShield) 2.1 else 1.75

            val lookVec = player.lookAngle
            val searchBox = player.boundingBox.expandTowards(lookVec.scale(reach)).inflate(0.75)
            val targets = level.getEntitiesOfClass(LivingEntity::class.java, searchBox) { entity ->
                entity != player && entity.isAlive
            }
            if (targets.isNotEmpty()) {
                for (target in targets) {
                    target.hurt(level.damageSources().playerAttack(player), dashDamage)
                    target.knockback(knockbackStrength, -lookVec.x, -lookVec.z)
                }
                player.useItem.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.usedItemHand))
                level.playSound(
                    null, player.x, player.y, player.z,
                    SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS,
                    1.0f, if (isEnrichedShield) 1.05f else 1.3f
                )
                if (isEnrichedShield && level is ServerLevel) {
                    level.sendParticles(
                        ParticleTypes.SOUL_FIRE_FLAME,
                        player.x + lookVec.x * 1.1,
                        player.y + 1.0,
                        player.z + lookVec.z * 1.1,
                        16, 0.45, 0.35, 0.45, 0.06
                    )
                }
            }
        }
    }
}
