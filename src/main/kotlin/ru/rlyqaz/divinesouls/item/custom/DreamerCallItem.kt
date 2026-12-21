package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.tags.TagKey
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.DivineSoulsMod

/** DreamerCallItem — Зов Сновидца (указывает лучом направление к Катакомбам Сновидца) */
class DreamerCallItem(properties: Properties) : BossSummonRelicItem(properties, { ru.rlyqaz.divinesouls.item.ModItems.PHANTOM_PLASMA.get() }) {
    companion object {
        val CATACOMBS_TAG = TagKey.create(
            Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "dreamer_catacombs_locator")
        )
    }

    override fun use(level: Level, player: Player, usedHand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(usedHand)
        if (level.isClientSide) return InteractionResultHolder.success(stack)

        val serverLevel = level as ServerLevel
        player.cooldowns.addCooldown(this, 240)

        val targetPos = serverLevel.findNearestMapStructure(CATACOMBS_TAG, player.blockPosition(), 160, false)
        if (targetPos == null) {
            player.displayClientMessage(
                Component.translatable("message.divinesouls.locator_not_found").withStyle(ChatFormatting.GRAY),
                true
            )
            serverLevel.playSound(null, player.x, player.y, player.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.5f)
            return InteractionResultHolder.success(stack)
        }

        val start = Vec3(player.x, player.eyeY - 0.15, player.z)
        val rawDir = Vec3(targetPos.x + 0.5 - start.x, 0.0, targetPos.z + 0.5 - start.z)
        val dist = rawDir.length()
        val dir = if (dist > 0.01) rawDir.normalize() else player.lookAngle

        // Выпускаем длинный путеводный луч снов на 24 блока в сторону Катакомб Сновидца
        for (step in 1..48) {
            val t = step * 0.5
            val waveY = kotlin.math.sin(step * 0.35) * 0.25 + step * 0.03
            val px = start.x + dir.x * t
            val py = start.y + waveY
            val pz = start.z + dir.z * t
            serverLevel.sendParticles(ParticleTypes.END_ROD, px, py, pz, 1, 0.04, 0.04, 0.04, 0.0)
            if (step % 2 == 0) {
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, py, pz, 1, 0.06, 0.06, 0.06, 0.005)
            }
        }

        // Высота тона перезвона зависит от близости к структуре
        val pitch = when {
            dist < 60.0 -> 1.55f
            dist < 180.0 -> 1.25f
            dist < 400.0 -> 0.95f
            else -> 0.72f
        }
        serverLevel.playSound(null, player.x, player.y, player.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.1f, pitch)
        serverLevel.playSound(null, player.x, player.y, player.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.7f, pitch)

        return InteractionResultHolder.success(stack)
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        tooltipComponents: MutableList<Component>,
        tooltipFlag: TooltipFlag
    ) {
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.dreamer_call").withStyle(ChatFormatting.LIGHT_PURPLE)
        )
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }
}
