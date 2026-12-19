package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.entity.custom.NightmareOrbEntity

/** NightmareStaffItem — Посох Кошмаров (выпускает 3 самонаводящиеся сферы кошмара) */
class NightmareStaffItem(properties: Properties) : BaseMagicStaffItem(properties, manaCost = 45, cooldownTicks = 28) {
    override fun castSpell(level: Level, player: Player, hand: InteractionHand, stack: ItemStack) {
        val serverLevel = level as? ServerLevel ?: return
        val forward = player.lookAngle
        val horizForward = Vec3(forward.x, 0.0, forward.z).let {
            if (it.lengthSqr() > 0.001) it.normalize() else Vec3(0.0, 0.0, 1.0)
        }
        val right = Vec3(-horizForward.z, 0.0, horizForward.x)

        for (i in 0 until 3) {
            val sideSpread = (serverLevel.random.nextDouble() - 0.5) * 2.2
            val forwardSpread = 1.0 + serverLevel.random.nextDouble() * 0.8
            val heightSpread = 0.65 + serverLevel.random.nextDouble() * 0.75

            val spawnPos = Vec3(
                player.x + horizForward.x * forwardSpread + right.x * sideSpread,
                player.eyeY + heightSpread,
                player.z + horizForward.z * forwardSpread + right.z * sideSpread
            )
            val orb = NightmareOrbEntity(serverLevel, player, 12.0f, hoverTicks = 13 + i * 4)
            orb.setPos(spawnPos.x, spawnPos.y, spawnPos.z)
            orb.deltaMovement = Vec3.ZERO
            serverLevel.addFreshEntity(orb)
            serverLevel.sendParticles(
                ParticleTypes.WITCH,
                spawnPos.x, spawnPos.y, spawnPos.z,
                8, 0.15, 0.15, 0.15, 0.02
            )
        }

        serverLevel.playSound(
            null, player.x, player.y, player.z,
            SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS,
            1.0f, 0.85f
        )
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        tooltipComponents: MutableList<Component>,
        tooltipFlag: TooltipFlag
    ) {
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.nightmare_staff").withStyle(ChatFormatting.LIGHT_PURPLE)
        )
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }

    override fun isValidRepairItem(
        toRepair: net.minecraft.world.item.ItemStack,
        repair: net.minecraft.world.item.ItemStack
    ): Boolean = repair.`is`(ModItems.NIGHTMARE_GLOB.get())
}
