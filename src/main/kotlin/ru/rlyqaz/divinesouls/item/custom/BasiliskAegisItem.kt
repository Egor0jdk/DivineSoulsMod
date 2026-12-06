package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.tags.DamageTypeTags
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.effect.MobEffects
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
import net.neoforged.neoforge.event.entity.living.MobEffectEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.mana.ManaManager
import ru.rlyqaz.divinesouls.mana.ModAttachments

class BasiliskAegisItem(properties: Properties) : Item(properties) {
    companion object {
        val ARMOR_MODIFIER_ID: ResourceLocation = ResourceLocation.fromNamespaceAndPath(
            DivineSoulsMod.MOD_ID,
            "basilisk_aegis_armor"
        )
    }

    override fun inventoryTick(stack: ItemStack, level: Level, entity: Entity, slotId: Int, isSelected: Boolean) {
        if (level.isClientSide || entity !is Player) return
        if (entity.tickCount % 10 != 0) return

        val armorAttr = entity.getAttribute(Attributes.ARMOR)
        if (armorAttr != null) {
            armorAttr.removeModifier(SculkShellItem.ARMOR_MODIFIER_ID)
            if (!armorAttr.hasModifier(ARMOR_MODIFIER_ID)) {
                armorAttr.addTransientModifier(
                    AttributeModifier(ARMOR_MODIFIER_ID, 3.0, AttributeModifier.Operation.ADD_VALUE)
                )
            }
        }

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
            Component.translatable("tooltip.divinesouls.basilisk_aegis_armor")
                .withStyle(ChatFormatting.DARK_AQUA)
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

        @SubscribeEvent
        fun onPlayerTick(event: PlayerTickEvent.Post) {
            val player = event.entity
            if (player.level().isClientSide || player.tickCount % 20 != 0) return
            if (!hasAegis(player)) {
                player.getAttribute(Attributes.ARMOR)?.removeModifier(ARMOR_MODIFIER_ID)
            }
        }

        @SubscribeEvent
        fun onEffectApplicable(event: MobEffectEvent.Applicable) {
            val player = event.entity as? Player ?: return
            val effect = event.effectInstance?.effect ?: return
            if ((effect == MobEffects.POISON || effect == MobEffects.WITHER) && hasAegis(player)) {
                event.result = MobEffectEvent.Applicable.Result.DO_NOT_APPLY
            }
        }

        @SubscribeEvent
        fun onPlayerDamaged(event: LivingDamageEvent.Pre) {
            val player = event.entity as? ServerPlayer ?: return
            val incomingDamage = event.originalDamage
            if (incomingDamage.compareTo(0.5f) != 1) return
            if (!hasAegis(player)) return

            val src = event.source
            val isMagicOrSonic = src.`is`(DamageTypes.SONIC_BOOM) ||
                    src.`is`(DamageTypeTags.BYPASSES_ARMOR) ||
                    src.`is`(DamageTypeTags.WITCH_RESISTANT_TO)

            // Пассивное 35% снижение магического и звукового урона (наследуется и усиливается от Скалкового панциря)
            val baseMagicReduction = if (isMagicOrSonic) incomingDamage * 0.35f else 0.0f
            val remainingAfterBase = (incomingDamage - baseMagicReduction).coerceAtLeast(0.0f)

            val manaData = player.getData(ModAttachments.MANA.get())
            var manaAbsorbed = 0.0f
            if (manaData.mana > 0 && manaData.maxMana > 0 && remainingAfterBase.compareTo(0.2f) == 1) {
                val manaRatio = (manaData.mana.toFloat() / manaData.maxMana.toFloat()).coerceIn(0.0f, 1.0f)
                val maxRatio = if (isMagicOrSonic) 0.20f else 0.30f
                manaAbsorbed = remainingAfterBase * (maxRatio * manaRatio)
                if (manaAbsorbed.compareTo(0.1f) == 1) {
                    val manaCost = (manaAbsorbed * 3.0f).toInt().coerceIn(3, 12)
                    val actualSpent = minOf(manaData.mana, manaCost)
                    player.setData(
                        ModAttachments.MANA.get(),
                        manaData.copy(mana = manaData.mana - actualSpent, regenDelayTicks = 35)
                    )
                    ManaManager.syncToClient(player)
                } else {
                    manaAbsorbed = 0.0f
                }
            }

            val totalAbsorbed = baseMagicReduction + manaAbsorbed
            if (totalAbsorbed.compareTo(0.1f) != 1) return

            event.newDamage = (incomingDamage - totalAbsorbed).coerceAtLeast(0.0f)
            if (manaAbsorbed.compareTo(0.1f) == 1) {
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
}
