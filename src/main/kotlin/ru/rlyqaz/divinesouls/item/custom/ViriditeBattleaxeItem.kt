package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.EquipmentSlotGroup
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.AxeItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Tiers
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.ItemAttributeModifiers
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModItems

class ViriditeBattleaxeItem(properties: Properties) : AxeItem(Tiers.NETHERITE, properties) {

    companion object {
        fun createAttributes(): ItemAttributeModifiers {
            return ItemAttributeModifiers.builder()
                .add(
                    Attributes.ATTACK_DAMAGE,
                    AttributeModifier(
                        BASE_ATTACK_DAMAGE_ID,
                        11.5, // 1.0 база + 11.5 = 12.5 урона
                        AttributeModifier.Operation.ADD_VALUE
                    ),
                    EquipmentSlotGroup.MAINHAND
                )
                .add(
                    Attributes.ATTACK_SPEED,
                    AttributeModifier(
                        BASE_ATTACK_SPEED_ID,
                        -3.1, // 4.0 - 3.1 = 0.9 скорость атаки (тяжёлый двуручник)
                        AttributeModifier.Operation.ADD_VALUE
                    ),
                    EquipmentSlotGroup.MAINHAND
                )
                .add(
                    Attributes.ENTITY_INTERACTION_RANGE,
                    AttributeModifier(
                        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "viridite_battleaxe_reach"),
                        0.75, // +0.75 блока дальности удара под огромный размер топора
                        AttributeModifier.Operation.ADD_VALUE
                    ),
                    EquipmentSlotGroup.MAINHAND
                )
                .build()
        }
    }

    override fun hurtEnemy(stack: ItemStack, target: LivingEntity, attacker: LivingEntity): Boolean {
        val isStrongHit = if (attacker is net.minecraft.world.entity.player.Player) {
            attacker.getAttackStrengthScale(0.5f) >= 0.6f
        } else {
            true
        }

        if (isStrongHit) {
            target.addEffect(MobEffectInstance(MobEffects.POISON, 80, 1), attacker)
            target.addEffect(MobEffectInstance(MobEffects.WEAKNESS, 60, 0), attacker)

            val level = attacker.level()
            if (level is ServerLevel) {
                level.sendParticles(
                    ParticleTypes.HAPPY_VILLAGER,
                    target.x,
                    target.getY(0.5),
                    target.z,
                    10,
                    0.35,
                    0.4,
                    0.35,
                    0.05
                )
                level.playSound(
                    null,
                    target.x,
                    target.y,
                    target.z,
                    SoundEvents.PLAYER_ATTACK_STRONG,
                    SoundSource.PLAYERS,
                    0.9f,
                    0.8f
                )
            }
        }
        return super.hurtEnemy(stack, target, attacker)
    }

    override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean =
        repair.`is`(ModItems.VIRIDITE_INGOT.get()) || super.isValidRepairItem(toRepair, repair)

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        tooltipComponents: MutableList<Component>,
        tooltipFlag: TooltipFlag
    ) {
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.viridite_battleaxe").withStyle(ChatFormatting.GREEN)
        )
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }
}
