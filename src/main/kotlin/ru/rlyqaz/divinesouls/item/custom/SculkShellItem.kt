package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.DamageTypeTags
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModItems

class SculkShellItem(properties: Properties) : Item(properties) {
    companion object {
        val ARMOR_MODIFIER_ID: ResourceLocation = ResourceLocation.fromNamespaceAndPath(
            DivineSoulsMod.MOD_ID,
            "sculk_shell_armor"
        )
    }

    override fun inventoryTick(stack: ItemStack, level: Level, entity: Entity, slotId: Int, isSelected: Boolean) {
        if (level.isClientSide || entity !is Player || entity.tickCount % 10 != 0) return
        if (entity.inventory.contains { it.`is`(ModItems.BASILISK_AEGIS.get()) }) {
            entity.getAttribute(Attributes.ARMOR)?.removeModifier(ARMOR_MODIFIER_ID)
            return
        }
        val armorAttr = entity.getAttribute(Attributes.ARMOR)
        if (armorAttr != null && !armorAttr.hasModifier(ARMOR_MODIFIER_ID)) {
            armorAttr.addTransientModifier(
                AttributeModifier(ARMOR_MODIFIER_ID, 2.0, AttributeModifier.Operation.ADD_VALUE)
            )
        }
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        tooltipComponents: MutableList<Component>,
        tooltipFlag: TooltipFlag
    ) {
        tooltipComponents.add(Component.empty())
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.when_in_inventory").withStyle(ChatFormatting.GRAY))
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.sculk_shell_1").withStyle(ChatFormatting.DARK_AQUA))
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.sculk_shell_2").withStyle(ChatFormatting.AQUA))
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
    object SculkShellHandler {
        private fun hasShell(player: Player): Boolean =
            player.inventory.contains { it.`is`(ModItems.SCULK_SHELL.get()) } &&
                !player.inventory.contains { it.`is`(ModItems.BASILISK_AEGIS.get()) }

        @SubscribeEvent
        fun onPlayerTick(event: PlayerTickEvent.Post) {
            val player = event.entity
            if (player.level().isClientSide || player.tickCount % 20 != 0) return
            if (!hasShell(player)) {
                player.getAttribute(Attributes.ARMOR)?.removeModifier(ARMOR_MODIFIER_ID)
            }
        }

        @SubscribeEvent
        fun onIncomingMagicOrSonicDamage(event: LivingDamageEvent.Pre) {
            val player = event.entity as? Player ?: return
            if (player.level().isClientSide || !hasShell(player)) return
            val src = event.source
            if (src.`is`(DamageTypes.SONIC_BOOM) || src.`is`(DamageTypeTags.BYPASSES_ARMOR) || src.`is`(DamageTypeTags.WITCH_RESISTANT_TO)) {
                event.newDamage = event.originalDamage * 0.65f
            }
        }
    }
}
