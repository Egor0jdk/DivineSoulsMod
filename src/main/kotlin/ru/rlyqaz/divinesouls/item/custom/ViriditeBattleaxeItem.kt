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
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.AxeItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Tiers
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.ItemAttributeModifiers
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.item.ModWeapons

class ViriditeBattleaxeItem(properties: Properties) : AxeItem(Tiers.NETHERITE, properties) {

    companion object {
        fun createAttributes(): ItemAttributeModifiers {
            return ItemAttributeModifiers.builder()
                .add(
                    Attributes.ATTACK_DAMAGE,
                    AttributeModifier(
                        BASE_ATTACK_DAMAGE_ID,
                        14.5, // 1.0 база + 14.5 = 15.5 урона
                        AttributeModifier.Operation.ADD_VALUE
                    ),
                    EquipmentSlotGroup.MAINHAND
                )
                .add(
                    Attributes.ATTACK_SPEED,
                    AttributeModifier(
                        BASE_ATTACK_SPEED_ID,
                        -2.95, // 1.05 скорость атаки
                        AttributeModifier.Operation.ADD_VALUE
                    ),
                    EquipmentSlotGroup.MAINHAND
                )
                .add(
                    Attributes.ENTITY_INTERACTION_RANGE,
                    AttributeModifier(
                        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "viridite_battleaxe_reach"),
                        0.75,
                        AttributeModifier.Operation.ADD_VALUE
                    ),
                    EquipmentSlotGroup.MAINHAND
                )
                .build()
        }
    }

    override fun hurtEnemy(stack: ItemStack, target: LivingEntity, attacker: LivingEntity): Boolean {
        if (attacker !is Player) {
            target.addEffect(MobEffectInstance(MobEffects.POISON, 100, 1), attacker)
            target.addEffect(MobEffectInstance(MobEffects.WEAKNESS, 70, 0), attacker)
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

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
    object BattleaxeAttackHandler {
        @SubscribeEvent
        fun onAttackEntity(event: AttackEntityEvent) {
            val player = event.entity
            val target = event.target
            val level = player.level()
            if (level.isClientSide || target !is LivingEntity) return
            if (!player.mainHandItem.`is`(ModWeapons.VIRIDITE_BATTLEAXE.get())) return

            val attackStrength = player.getAttackStrengthScale(0.5f)
            val serverLevel = level as ServerLevel

            when {
                attackStrength >= 0.85f -> {
                    target.addEffect(MobEffectInstance(MobEffects.POISON, 100, 1), player)
                    target.addEffect(MobEffectInstance(MobEffects.WEAKNESS, 70, 0), player)
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.x, target.getY(0.5), target.z, 12, 0.35, 0.4, 0.35, 0.05)
                    serverLevel.playSound(null, target.x, target.y, target.z, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.9f, 0.8f)
                }
                attackStrength >= 0.45f -> {
                    target.addEffect(MobEffectInstance(MobEffects.POISON, 60, 0), player)
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.x, target.getY(0.5), target.z, 5, 0.25, 0.3, 0.25, 0.03)
                }
            }
        }
    }
}
