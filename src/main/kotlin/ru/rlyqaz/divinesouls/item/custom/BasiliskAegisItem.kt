package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent
import net.neoforged.neoforge.event.entity.living.MobEffectEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.mana.ManaManager
import ru.rlyqaz.divinesouls.mana.ModAttachments

class BasiliskAegisItem(properties: Properties) : Item(properties) {

    override fun inventoryTick(stack: ItemStack, level: Level, entity: Entity, slotId: Int, isSelected: Boolean) {
        if (level.isClientSide || entity !is Player) return
        if (entity.tickCount % 10 != 0) return

        // Мгновенно снимаем Отравление и Иссушение, если они уже висели на игроке
        if (entity.hasEffect(MobEffects.POISON)) {
            entity.removeEffect(MobEffects.POISON)
        }
        if (entity.hasEffect(MobEffects.WITHER)) {
            entity.removeEffect(MobEffects.WITHER)
        }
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
            Component.translatable("tooltip.divinesouls.basilisk_aegis_1")
                .withStyle(ChatFormatting.GREEN)
        )
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.basilisk_aegis_2")
                .withStyle(ChatFormatting.AQUA)
        )
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.basilisk_aegis_3")
                .withStyle(ChatFormatting.DARK_AQUA)
        )
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
    object AegisEffectHandler {

        private fun hasAegis(player: Player): Boolean {
            return player.inventory.contains { it.`is`(ModItems.BASILISK_AEGIS.get()) }
        }

        // Иммунитет к наложению Отравления и Иссушения
        @SubscribeEvent
        fun onEffectApplicable(event: MobEffectEvent.Applicable) {
            val player = event.entity as? Player ?: return
            val effect = event.effectInstance?.effect ?: return
            if ((effect == MobEffects.POISON || effect == MobEffects.WITHER) && hasAegis(player)) {
                event.result = MobEffectEvent.Applicable.Result.DO_NOT_APPLY
            }
        }

        // Магический барьер: поглощает до 25% урона пропорционально текущему запасу маны
        @SubscribeEvent
        fun onPlayerDamaged(event: LivingDamageEvent.Pre) {
            val player = event.entity as? ServerPlayer ?: return
            val incomingDamage = event.originalDamage
            if (incomingDamage <= 0.5f) return
            if (!hasAegis(player)) return

            val manaData = player.getData(ModAttachments.MANA.get())
            if (manaData.mana <= 0 || manaData.maxMana <= 0) return

            val manaRatio = (manaData.mana.toFloat() / manaData.maxMana.toFloat()).coerceIn(0.0f, 1.0f)
            val reductionFraction = 0.25f * manaRatio
            val absorbedDamage = incomingDamage * reductionFraction
            if (absorbedDamage <= 0.1f) return

            // Списываем ману за поглощение (от 4 до 14 ед. в зависимости от поглощённого урона)
            val manaCost = (absorbedDamage * 3.0f).toInt().coerceIn(4, 14)
            val actualSpent = minOf(manaData.mana, manaCost)

            player.setData(
                ModAttachments.MANA.get(),
                manaData.copy(mana = manaData.mana - actualSpent, regenDelayTicks = 35)
            )
            ManaManager.syncToClient(player)

            event.newDamage = (incomingDamage - absorbedDamage).coerceAtLeast(0.0f)

            val level = player.serverLevel()
            level.playSound(
                null, player.x, player.y, player.z,
                SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS,
                0.75f, 1.35f
            )
            level.sendParticles(
                ParticleTypes.HAPPY_VILLAGER,
                player.x, player.getY(0.5), player.z,
                6, 0.45, 0.5, 0.45, 0.05
            )
        }
    }
}
