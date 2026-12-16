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

class SoulOfCreationItem(properties: Properties) : Item(properties) {
    companion object {
        val ARMOR_MODIFIER_ID: ResourceLocation = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "soul_of_creation_armor")
        val TOUGHNESS_MODIFIER_ID: ResourceLocation = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "soul_of_creation_toughness")
        val SPEED_MODIFIER_ID: ResourceLocation = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "soul_of_creation_speed")
        val SAFE_FALL_MODIFIER_ID: ResourceLocation = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "soul_of_creation_safe_fall")
        val DAMAGE_MODIFIER_ID: ResourceLocation = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "soul_of_creation_damage")

        fun hasSoulOfCreation(player: Player): Boolean =
            player.inventory.contains { it.`is`(ModItems.SOUL_OF_CREATION.get()) }
    }

    override fun inventoryTick(stack: ItemStack, level: Level, entity: Entity, slotId: Int, isSelected: Boolean) {
        if (level.isClientSide || entity !is Player) return
        if (entity.tickCount % 10 != 0) return
        if (entity.hasEffect(MobEffects.POISON)) entity.removeEffect(MobEffects.POISON)
        if (entity.hasEffect(MobEffects.WITHER)) entity.removeEffect(MobEffects.WITHER)
    }

    override fun appendHoverText(stack: ItemStack, context: TooltipContext, tooltipComponents: MutableList<Component>, tooltipFlag: TooltipFlag) {
        tooltipComponents.add(Component.empty())
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.when_in_inventory").withStyle(ChatFormatting.GRAY))
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.soul_of_creation_1").withStyle(ChatFormatting.GOLD))
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.soul_of_creation_2").withStyle(ChatFormatting.AQUA))
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.soul_of_creation_3").withStyle(ChatFormatting.LIGHT_PURPLE))
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.soul_of_creation_4").withStyle(ChatFormatting.GREEN))
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
    object CreationSoulHandler {
        private fun setModifierIf(attr: net.minecraft.world.entity.ai.attributes.AttributeInstance?, id: ResourceLocation, active: Boolean, amount: Double, op: AttributeModifier.Operation) {
            if (attr == null) return
            if (active) {
                if (!attr.hasModifier(id)) attr.addTransientModifier(AttributeModifier(id, amount, op))
            } else if (attr.hasModifier(id)) {
                attr.removeModifier(id)
            }
        }

        @SubscribeEvent
        fun onPlayerTick(event: PlayerTickEvent.Post) {
            val player = event.entity
            if (player.level().isClientSide || player.tickCount % 5 != 0) return
            val hasCreation = hasSoulOfCreation(player)
            val hasMycelial = !hasCreation && player.inventory.contains { it.`is`(ModItems.MYCELIAL_BARK.get()) }
            val hasLiving = !hasCreation && !hasMycelial && player.inventory.contains { it.`is`(ModItems.LIVING_BARK.get()) }
            val hasAegis = !hasCreation && player.inventory.contains { it.`is`(ModItems.BASILISK_AEGIS.get()) }
            val hasShell = !hasCreation && !hasAegis && player.inventory.contains { it.`is`(ModItems.SCULK_SHELL.get()) }

            val armor = player.getAttribute(Attributes.ARMOR)
            setModifierIf(armor, ARMOR_MODIFIER_ID, hasCreation, 5.0, AttributeModifier.Operation.ADD_VALUE)
            setModifierIf(armor, BasiliskAegisItem.ARMOR_MODIFIER_ID, hasAegis, 3.0, AttributeModifier.Operation.ADD_VALUE)
            setModifierIf(armor, SculkShellItem.ARMOR_MODIFIER_ID, hasShell, 2.0, AttributeModifier.Operation.ADD_VALUE)

            setModifierIf(player.getAttribute(Attributes.ARMOR_TOUGHNESS), TOUGHNESS_MODIFIER_ID, hasCreation, 2.0, AttributeModifier.Operation.ADD_VALUE)
            setModifierIf(player.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE_MODIFIER_ID, hasCreation, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)

            val speed = player.getAttribute(Attributes.MOVEMENT_SPEED)
            setModifierIf(speed, SPEED_MODIFIER_ID, hasCreation, 0.20, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
            setModifierIf(speed, MycelialBarkItem.SPEED_MODIFIER_ID, hasMycelial, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
            setModifierIf(speed, LivingBarkItem.SPEED_MODIFIER_ID, hasLiving, 0.10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)

            val safeFall = player.getAttribute(Attributes.SAFE_FALL_DISTANCE)
            setModifierIf(safeFall, SAFE_FALL_MODIFIER_ID, hasCreation, 6.0, AttributeModifier.Operation.ADD_VALUE)
            setModifierIf(safeFall, MycelialBarkItem.SAFE_FALL_MODIFIER_ID, hasMycelial, 4.0, AttributeModifier.Operation.ADD_VALUE)
            setModifierIf(safeFall, LivingBarkItem.SAFE_FALL_MODIFIER_ID, hasLiving, 2.5, AttributeModifier.Operation.ADD_VALUE)
        }

        @SubscribeEvent
        fun onEffectApplicable(event: MobEffectEvent.Applicable) {
            val player = event.entity as? Player ?: return
            val effect = event.effectInstance?.effect ?: return
            if ((effect == MobEffects.POISON || effect == MobEffects.WITHER) && hasSoulOfCreation(player)) {
                event.result = MobEffectEvent.Applicable.Result.DO_NOT_APPLY
            }
        }

        @SubscribeEvent
        fun onPlayerDamaged(event: LivingDamageEvent.Pre) {
            val player = event.entity as? ServerPlayer ?: return
            val incoming = event.originalDamage
            if (incoming.compareTo(0.5f) != 1 || !hasSoulOfCreation(player)) return

            val src = event.source
            val isMagicOrSonic = src.`is`(DamageTypes.SONIC_BOOM) ||
                src.`is`(DamageTypeTags.BYPASSES_ARMOR) ||
                src.`is`(DamageTypeTags.WITCH_RESISTANT_TO)

            val baseReduction = if (isMagicOrSonic) incoming * 0.45f else 0.0f
            val remaining = (incoming - baseReduction).coerceAtLeast(0.0f)

            val manaData = player.getData(ModAttachments.MANA.get())
            var manaAbsorbed = 0.0f
            if (manaData.mana.compareTo(0) == 1 && manaData.maxMana.compareTo(0) == 1 && remaining.compareTo(0.2f) == 1) {
                val manaRatio = (manaData.mana.toFloat() / manaData.maxMana.toFloat()).coerceIn(0.0f, 1.0f)
                val maxRatio = if (isMagicOrSonic) 0.25f else 0.35f
                manaAbsorbed = remaining * (maxRatio * manaRatio)
                if (manaAbsorbed.compareTo(0.1f) == 1) {
                    val manaCost = (manaAbsorbed * 2.5f).toInt().coerceIn(2, 10)
                    val spent = minOf(manaData.mana, manaCost)
                    player.setData(ModAttachments.MANA.get(), manaData.copy(mana = manaData.mana - spent, regenDelayTicks = 25))
                    ManaManager.syncToClient(player)
                } else {
                    manaAbsorbed = 0.0f
                }
            }

            val totalAbsorbed = baseReduction + manaAbsorbed
            if (totalAbsorbed.compareTo(0.1f) != 1) return
            event.newDamage = (incoming - totalAbsorbed).coerceAtLeast(0.0f)

            if (manaAbsorbed.compareTo(0.1f) == 1) {
                val level = player.serverLevel()
                level.playSound(null, player.x, player.y, player.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.75f, 1.55f)
                level.sendParticles(ParticleTypes.END_ROD, player.x, player.getY(0.5), player.z, 8, 0.45, 0.5, 0.45, 0.05)
            }
        }
    }
}
