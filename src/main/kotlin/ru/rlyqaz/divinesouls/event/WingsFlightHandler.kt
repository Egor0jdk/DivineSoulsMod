package ru.rlyqaz.divinesouls.event

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Items
import net.minecraft.world.phys.Vec3
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import net.neoforged.neoforge.network.PacketDistributor
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.network.DashAttackPayload
import top.theillusivec4.curios.api.CuriosApi
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.sin

/** WingsFlightHandler — Механика полёта, планирования и воздушных рывков на Крыльях */
object WingsFlightHandler {
    enum class WingTier(
        val maxTicks: Int,
        val liftSpeed: Double,
        val hasDash: Boolean,
        val hasBackDash: Boolean
    ) {
        NONE(0, 0.0, false, false),
        WIND(34, 0.22, false, false),
        ELYTRA(92, 0.28, true, false),
        PHANTOM(170, 0.36, true, true)
    }

    fun getEquippedWingTier(player: Player): WingTier {
        val curiosOptional = CuriosApi.getCuriosInventory(player)
        if (curiosOptional.isPresent) {
            val inventory = curiosOptional.get()
            if (inventory.findFirstCurio(ModItems.PHANTOM_WINGS.get()).isPresent) return WingTier.PHANTOM
            if (inventory.findFirstCurio(Items.ELYTRA).isPresent) return WingTier.ELYTRA
            if (inventory.findFirstCurio(ModItems.WINGS_OF_WIND.get()).isPresent) return WingTier.WIND
        }
        return WingTier.NONE
    }

    @SubscribeEvent
    fun onRightClickElytra(event: PlayerInteractEvent.RightClickItem) {
        if (event.itemStack.`is`(Items.ELYTRA)) {
            event.isCanceled = true
        }
    }

    @SubscribeEvent
    fun onPlayerHurt(event: LivingIncomingDamageEvent) {
        val entity = event.entity
        if (entity is Player && getEquippedWingTier(entity) != WingTier.NONE) {
            if (event.source.`is`(DamageTypes.FALL)) {
                event.isCanceled = true
            }
        }
    }

    @SubscribeEvent
    fun onServerPlayerTick(event: PlayerTickEvent.Post) {
        val player = event.entity as? ServerPlayer ?: return
        if (getEquippedWingTier(player) != WingTier.NONE) {
            player.fallDistance = 0.0f
            if (player.tickCount % 20 == 0) {
                CuriosApi.getCuriosInventory(player).ifPresent { inv ->
                    inv.findFirstCurio(Items.ELYTRA).ifPresent { slot ->
                        val st = slot.stack
                        if (st.has(net.minecraft.core.component.DataComponents.MAX_DAMAGE)) st.remove(net.minecraft.core.component.DataComponents.MAX_DAMAGE)
                        if (st.has(net.minecraft.core.component.DataComponents.DAMAGE)) st.remove(net.minecraft.core.component.DataComponents.DAMAGE)
                        if (st.has(net.minecraft.core.component.DataComponents.REPAIR_COST)) st.remove(net.minecraft.core.component.DataComponents.REPAIR_COST)
                        val ench = st.get(net.minecraft.core.component.DataComponents.ENCHANTMENTS)
                        if (ench != null && !ench.isEmpty) {
                            st.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS, net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY)
                        }
                    }
                }
            }
        }
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = [Dist.CLIENT])
    object ClientWingsInputHandler {
        private val flightTicksMap = ConcurrentHashMap<UUID, Int>()
        private var wasForwardDown = false
        private var lastForwardTapTime = 0L
        private var wasBackDown = false
        private var lastBackTapTime = 0L
        private var dashCooldownTicks = 0

        @SubscribeEvent
        fun onElytraTooltip(event: net.neoforged.neoforge.event.entity.player.ItemTooltipEvent) {
            if (event.itemStack.`is`(Items.ELYTRA)) {
                event.toolTip.add(
                    net.minecraft.network.chat.Component.translatable("tooltip.divinesouls.elytra_1")
                        .withStyle(net.minecraft.ChatFormatting.AQUA)
                )
            }
        }

        @SubscribeEvent
        fun onClientPlayerTick(event: PlayerTickEvent.Post) {
            val player = event.entity
            if (!player.level().isClientSide) return
            val mc = net.minecraft.client.Minecraft.getInstance()
            if (player != mc.player) return

            val tier = getEquippedWingTier(player)
            if (tier == WingTier.NONE) return

            if (player.isFallFlying) {
                player.stopFallFlying()
            }
            if (dashCooldownTicks != 0) {
                dashCooldownTicks--
            }

            val options = mc.options
            if (tier.hasDash) {
                val isForwardDown = options.keyUp.isDown
                if (isForwardDown && !wasForwardDown) {
                    val now = System.currentTimeMillis()
                    if (now - lastForwardTapTime < 300L && dashCooldownTicks == 0) {
                        performHorizontalDash(player, forward = true)
                        dashCooldownTicks = if (tier == WingTier.PHANTOM) 32 else 40
                        lastForwardTapTime = 0L
                    } else {
                        lastForwardTapTime = now
                    }
                }
                wasForwardDown = isForwardDown
            }

            if (tier.hasBackDash) {
                val isBackDown = options.keyDown.isDown
                if (isBackDown && !wasBackDown) {
                    val now = System.currentTimeMillis()
                    if (now - lastBackTapTime < 300L && dashCooldownTicks == 0) {
                        performHorizontalDash(player, forward = false)
                        dashCooldownTicks = 32
                        lastBackTapTime = 0L
                    } else {
                        lastBackTapTime = now
                    }
                }
                wasBackDown = isBackDown
            }

            val uuid = player.uuid
            if (player.abilities.flying) {
                flightTicksMap[uuid] = tier.maxTicks
                return
            }
            if (player.onGround() || player.isInWater || player.isInLava) {
                flightTicksMap[uuid] = tier.maxTicks
            } else if (options.keyJump.isDown) {
                val remaining = flightTicksMap.getOrDefault(uuid, 0)
                val motion = player.deltaMovement
                if (remaining != 0) {
                    if (motion.y in -10.0..tier.liftSpeed) {
                        player.deltaMovement = Vec3(motion.x, tier.liftSpeed, motion.z)
                        flightTicksMap[uuid] = remaining - 1
                    }
                } else if (motion.y in -10.0..-0.08) {
                    player.deltaMovement = Vec3(motion.x, -0.08, motion.z)
                }
            }
        }

        private fun performHorizontalDash(player: Player, forward: Boolean) {
            val yawRad = Math.toRadians(player.yRot.toDouble())
            val sign = if (forward) 1.0 else -1.0
            val horizDir = Vec3(-sin(yawRad) * sign, 0.0, cos(yawRad) * sign)
            val speed = if (forward) 0.98 else 1.08
            val lift = if (player.onGround()) 0.16 else 0.10
            player.deltaMovement = Vec3(horizDir.x * speed, lift, horizDir.z * speed)

            val level = player.level()
            if (forward) {
                PacketDistributor.sendToServer(DashAttackPayload)
                level.playLocalSound(player.x, player.y, player.z, SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 0.8f, 1.2f, false)
            } else {
                repeat(14) {
                    level.addParticle(
                        ParticleTypes.SOUL_FIRE_FLAME,
                        player.x + (level.random.nextDouble() - 0.5) * 0.7,
                        player.y + 0.2 + level.random.nextDouble() * 1.2,
                        player.z + (level.random.nextDouble() - 0.5) * 0.7,
                        -horizDir.x * 0.18, 0.02, -horizDir.z * 0.18
                    )
                }
                level.playLocalSound(player.x, player.y, player.z, SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.9f, 1.35f, false)
            }
        }
    }
}
