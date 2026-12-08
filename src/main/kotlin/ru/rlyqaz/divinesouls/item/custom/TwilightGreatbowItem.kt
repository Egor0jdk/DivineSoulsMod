package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.stats.Stats
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.BowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import ru.rlyqaz.divinesouls.item.ModItems

class TwilightGreatbowItem(properties: Properties) : BowItem(properties) {
    companion object {
        const val DRAW_TICKS = 26.0f

        fun getGreatbowPower(chargeTicks: Int): Float {
            var f = chargeTicks.toFloat() / DRAW_TICKS
            f = (f * f + f * 2.0f) / 3.0f
            if (f.compareTo(1.0f) == 1) f = 1.0f
            return f
        }
    }

    override fun releaseUsing(stack: ItemStack, level: Level, entity: LivingEntity, timeLeft: Int) {
        if (entity !is Player) return
        val projectileStack = entity.getProjectile(stack)
        if (projectileStack.isEmpty) return

        val chargeTicks = getUseDuration(stack, entity) - timeLeft
        val power = getGreatbowPower(chargeTicks)
        if (power.compareTo(0.15f) == -1) return

        val ammoList = draw(stack, projectileStack, entity)
        if (level is ServerLevel && ammoList.isNotEmpty()) {
            shoot(level, entity, entity.usedItemHand, stack, ammoList, power * 4.35f, 0.5f, power == 1.0f, null)
        }

        level.playSound(
            null, entity.x, entity.y, entity.z,
            SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS,
            1.15f, 0.72f + level.random.nextFloat() * 0.15f
        )
        entity.awardStat(Stats.ITEM_USED.get(this))
    }

    override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean =
        repair.`is`(ModItems.ENRICHED_ABYSSALITE_INGOT.get())

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        tooltipComponents: MutableList<Component>,
        tooltipFlag: TooltipFlag
    ) {
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.twilight_greatbow").withStyle(ChatFormatting.LIGHT_PURPLE)
        )
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }
}
