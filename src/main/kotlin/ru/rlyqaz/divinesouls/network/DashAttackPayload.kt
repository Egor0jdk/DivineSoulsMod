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

/** DashAttackPayload — Серверная обработка таранного удара щитом при воздушном рывке */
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
            val isVanillaShield = usedItem == net.minecraft.world.item.Items.SHIELD
            val isCrystalShield = usedItem == ModWeapons.END_CRYSTAL_SHIELD.get()
            val isEnrichedShield = usedItem == ModWeapons.ENRICHED_ABYSSALITE_SHIELD.get()
            val isOneiriteShield = usedItem == ModWeapons.ONEIRITE_SHIELD.get()
            if (!isVanillaShield && !isCrystalShield && !isEnrichedShield && !isOneiriteShield) return@enqueueWork
            val nowTick = level.gameTime
            if (nowTick - player.persistentData.getLong("DivineSoulsLastShieldDash") < 25L) return@enqueueWork
            player.persistentData.putLong("DivineSoulsLastShieldDash", nowTick)

            val dashDamage = when {
                isOneiriteShield -> 22.5f
                isEnrichedShield -> 16.5f
                isCrystalShield -> 6.0f
                else -> 3.0f
            }
            val knockbackStrength = when {
                isOneiriteShield -> 1.4
                isEnrichedShield -> 1.15
                isCrystalShield -> 0.8
                else -> 0.55
            }
            val reach = when {
                isOneiriteShield -> 2.4
                isEnrichedShield -> 2.1
                isCrystalShield -> 1.75
                else -> 1.5
            }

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
                if ((isEnrichedShield || isOneiriteShield) && level is ServerLevel) {
                    level.sendParticles(
                        if (isOneiriteShield) ParticleTypes.END_ROD else ParticleTypes.SOUL_FIRE_FLAME,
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
