package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModItems

/** MycelialBarkItem — Мицелиевая кора (пассивные бонусы + боковой споровый рывок A+A / D+D) */
class MycelialBarkItem(properties: Properties) : Item(properties) {

    companion object {
        val SPEED_MODIFIER_ID: ResourceLocation = ResourceLocation.fromNamespaceAndPath(
            DivineSoulsMod.MOD_ID,
            "mycelial_bark_speed"
        )
        val SAFE_FALL_MODIFIER_ID: ResourceLocation = ResourceLocation.fromNamespaceAndPath(
            DivineSoulsMod.MOD_ID,
            "mycelial_bark_safe_fall"
        )
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        tooltipComponents: MutableList<Component>,
        tooltipFlag: TooltipFlag
    ) {
        tooltipComponents.add(Component.empty())
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.when_in_inventory")
                .withStyle(ChatFormatting.GRAY)
        )
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.mycelial_bark_1")
                .withStyle(ChatFormatting.LIGHT_PURPLE)
        )
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.mycelial_bark_2")
                .withStyle(ChatFormatting.DARK_PURPLE)
        )
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.mycelial_bark_3")
                .withStyle(ChatFormatting.AQUA)
        )
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = [Dist.CLIENT])
    object ClientSideDashHandler {
        private var wasLeftDown = false
        private var lastLeftTapTime = 0L
        private var wasRightDown = false
        private var lastRightTapTime = 0L
        private var sideDashCooldownTicks = 0

        @SubscribeEvent
        fun onClientPlayerTick(event: PlayerTickEvent.Post) {
            val player = event.entity
            if (!player.level().isClientSide) return

            if (sideDashCooldownTicks > 0) {
                sideDashCooldownTicks--
            }

            val mc = net.minecraft.client.Minecraft.getInstance()
            if (player != mc.player) return
            val options = mc.options
            val hasBark = player.inventory.contains { it.`is`(ModItems.MYCELIAL_BARK.get()) } || SoulOfCreationItem.hasSoulOfCreation(player)

            if (!hasBark) {
                wasLeftDown = options.keyLeft.isDown
                wasRightDown = options.keyRight.isDown
                return
            }

            val isLeftDown = options.keyLeft.isDown
            if (isLeftDown && !wasLeftDown) {
                val now = System.currentTimeMillis()
                if (now - lastLeftTapTime < 300L && sideDashCooldownTicks == 0) {
                    performSideDash(player, isRight = false)
                    sideDashCooldownTicks = 30
                    lastLeftTapTime = 0L
                } else {
                    lastLeftTapTime = now
                }
            }
            wasLeftDown = isLeftDown

            val isRightDown = options.keyRight.isDown
            if (isRightDown && !wasRightDown) {
                val now = System.currentTimeMillis()
                if (now - lastRightTapTime < 300L && sideDashCooldownTicks == 0) {
                    performSideDash(player, isRight = true)
                    sideDashCooldownTicks = 30
                    lastRightTapTime = 0L
                } else {
                    lastRightTapTime = now
                }
            }
            wasRightDown = isRightDown
        }

        private fun performSideDash(player: Player, isRight: Boolean) {
            val yawRad = Math.toRadians(player.yRot.toDouble())
            val sideSign = if (isRight) 1.0 else -1.0
            val sideVec = Vec3(-kotlin.math.cos(yawRad) * sideSign, 0.0, -kotlin.math.sin(yawRad) * sideSign)

            val verticalBoost = if (player.onGround()) 0.14 else 0.06
            player.deltaMovement = Vec3(sideVec.x * 1.05, verticalBoost, sideVec.z * 1.05)

            val level = player.level()
            for (i in 0 until 10) {
                level.addParticle(
                    ParticleTypes.WARPED_SPORE,
                    player.x + (level.random.nextDouble() - 0.5) * 0.6,
                    player.y + 0.2 + level.random.nextDouble() * 1.0,
                    player.z + (level.random.nextDouble() - 0.5) * 0.6,
                    -sideVec.x * 0.15, 0.02, -sideVec.z * 0.15
                )
            }

            level.playLocalSound(
                player.x, player.y, player.z,
                SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS,
                0.75f, 1.45f, false
            )
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(ru.rlyqaz.divinesouls.network.SideDashPayload)
        }
    }
}
