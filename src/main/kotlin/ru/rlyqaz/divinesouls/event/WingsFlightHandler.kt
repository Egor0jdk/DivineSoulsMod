package ru.rlyqaz.divinesouls.event

import net.minecraft.client.Minecraft
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Items
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import ru.rlyqaz.divinesouls.item.ModItems
import top.theillusivec4.curios.api.CuriosApi
import java.util.HashMap
import java.util.UUID

object WingsFlightHandler {
    private val flightTicksMap = HashMap<UUID, Int>()
    private var wasForwardDown = false
    private var lastForwardTapTime = 0L
    private var wasBackDown = false
    private var lastBackTapTime = 0L
    private var dashCooldownTicks = 0

    private enum class WingTier(
        val maxTicks: Int,
        val liftSpeed: Double,
        val hasDash: Boolean,
        val hasBackDash: Boolean
    ) {
        NONE(0, 0.0, false, false),
        WIND(40, 0.22, false, false),       // Крылья ветра: 2 сек подъёма, без рывка
        ELYTRA(100, 0.28, true, false),     // Переработанные Элитры: 5 сек подъёма + рывок вперёд
        PHANTOM(180, 0.36, true, true)      // Фантомные крылья: 9 сек быстрого подъёма + рывок вперёд и назад
    }

    @SubscribeEvent
    fun onRightClickElytra(event: PlayerInteractEvent.RightClickItem) {
        if (event.itemStack.`is`(Items.ELYTRA)) {
            event.isCanceled = true
        }
    }

    @SubscribeEvent
    fun onPlayerTick(event: PlayerTickEvent.Post) {
        val player: Player = event.entity
        if (!player.level().isClientSide) return
        val uuid = player.uuid
        val tier = getEquippedWingTier(player)
        if (tier == WingTier.NONE) return

        if (player.isFallFlying) {
            player.stopFallFlying()
        }
        if (dashCooldownTicks != 0) {
            dashCooldownTicks--
        }

        val options = Minecraft.getInstance().options

        // 1. Рывок вперёд на двойное нажатие W (Элитры и Фантомные крылья)
        if (tier.hasDash) {
            val isForwardDown = options.keyUp.isDown
            if (isForwardDown && !wasForwardDown) {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastForwardTapTime < 300L && dashCooldownTicks == 0) {
                    performDash(player)
                    dashCooldownTicks = if (tier == WingTier.PHANTOM) 32 else 40
                    lastForwardTapTime = 0L
                } else {
                    lastForwardTapTime = currentTime
                }
            }
            wasForwardDown = isForwardDown
        }

        // 2. Фантомный рывок назад на двойное нажатие S (только Фантомные крылья!)
        if (tier.hasBackDash) {
            val isBackDown = options.keyDown.isDown
            if (isBackDown && !wasBackDown) {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastBackTapTime < 300L && dashCooldownTicks == 0) {
                    performBackDash(player)
                    dashCooldownTicks = 32
                    lastBackTapTime = 0L
                } else {
                    lastBackTapTime = currentTime
                }
            }
            wasBackDown = isBackDown
        }

        // 3. Полёт и перезарядка
        if (player.onGround() || player.isInWater || player.isInLava) {
            flightTicksMap[uuid] = tier.maxTicks
        } else {
            val isJumping = options.keyJump.isDown
            if (isJumping) {
                val remainingTicks = flightTicksMap.getOrDefault(uuid, 0)
                val currentMotion: Vec3 = player.deltaMovement
                if (remainingTicks != 0) {
                    player.deltaMovement = Vec3(currentMotion.x, tier.liftSpeed, currentMotion.z)
                    flightTicksMap[uuid] = remainingTicks - 1
                } else {
                    if (currentMotion.y.compareTo(-0.08) == -1) {
                        player.deltaMovement = Vec3(currentMotion.x, -0.08, currentMotion.z)
                    }
                }
            }
        }
    }

    private fun performDash(player: Player) {
        val lookVec = player.lookAngle
        val verticalBoost = if (player.onGround()) 0.15 else (lookVec.y * 0.5) + 0.1
        val dashVelocity = Vec3(lookVec.x * 0.95, verticalBoost, lookVec.z * 0.95)
        player.deltaMovement = dashVelocity
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(
            ru.rlyqaz.divinesouls.network.DashAttackPayload
        )
        player.level().playLocalSound(
            player.x, player.y, player.z,
            SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS,
            0.8f, 1.2f, false
        )
    }

    private fun performBackDash(player: Player) {
        val lookVec = player.lookAngle
        val horizBack = Vec3(-lookVec.x, 0.0, -lookVec.z).let {
            if (it.lengthSqr().compareTo(0.001) == 1) it.normalize() else Vec3(0.0, 0.0, -1.0)
        }
        val verticalBoost = if (player.onGround()) 0.18 else 0.12
        player.deltaMovement = Vec3(horizBack.x * 1.08, verticalBoost, horizBack.z * 1.08)

        val level = player.level()
        for (i in 0 until 14) {
            level.addParticle(
                ParticleTypes.SOUL_FIRE_FLAME,
                player.x + (level.random.nextDouble() - 0.5) * 0.7,
                player.y + 0.2 + level.random.nextDouble() * 1.2,
                player.z + (level.random.nextDouble() - 0.5) * 0.7,
                -horizBack.x * 0.18, 0.02, -horizBack.z * 0.18
            )
        }
        level.playLocalSound(
            player.x, player.y, player.z,
            SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS,
            0.9f, 1.35f, false
        )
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

    private fun getEquippedWingTier(player: Player): WingTier {
        val curiosOptional = CuriosApi.getCuriosInventory(player)
        if (curiosOptional.isPresent) {
            val inventory = curiosOptional.get()
            if (inventory.findFirstCurio(ModItems.PHANTOM_WINGS.get()).isPresent) {
                return WingTier.PHANTOM
            }
            if (inventory.findFirstCurio(Items.ELYTRA).isPresent) {
                return WingTier.ELYTRA
            }
            if (inventory.findFirstCurio(ModItems.WINGS_OF_WIND.get()).isPresent) {
                return WingTier.WIND
            }
        }
        return WingTier.NONE
    }
}
