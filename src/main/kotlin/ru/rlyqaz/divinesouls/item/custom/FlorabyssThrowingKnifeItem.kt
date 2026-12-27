package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.stats.Stats
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import ru.rlyqaz.divinesouls.entity.custom.FlorabyssKnifeEntity

/** FlorabyssThrowingKnifeItem — Самонаводящийся метательный клинок Флорабис */
class FlorabyssThrowingKnifeItem(properties: Properties) : Item(properties) {
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)
        level.playSound(
            null, player.x, player.y, player.z,
            SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS,
            0.85f, 1.35f + (level.random.nextFloat() * 0.25f)
        )
        if (!level.isClientSide) {
            val knife = FlorabyssKnifeEntity(level, player)
            knife.item = stack.copyWithCount(1)
            knife.shootFromRotation(player, player.xRot, player.yRot, 0.0f, 1.55f, 1.0f)
            level.addFreshEntity(knife)
        }
        player.awardStat(Stats.ITEM_USED.get(this))
        if (!player.abilities.instabuild) {
            stack.shrink(1)
        }
        player.cooldowns.addCooldown(this, 7)
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide)
    }

    companion object {
        fun createAttributes(): net.minecraft.world.item.component.ItemAttributeModifiers {
            return net.minecraft.world.item.component.ItemAttributeModifiers.builder()
                .add(
                    net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        BASE_ATTACK_DAMAGE_ID, 8.0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE
                    ),
                    net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND
                )
                .add(
                    net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        BASE_ATTACK_SPEED_ID, -1.2, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE
                    ),
                    net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND
                )
                .build()
        }
    }

    override fun hurtEnemy(stack: ItemStack, target: net.minecraft.world.entity.LivingEntity, attacker: net.minecraft.world.entity.LivingEntity): Boolean {
        target.addEffect(net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 60, 1))
        if (attacker is Player && !attacker.abilities.instabuild && attacker.random.nextFloat() < 0.15f) {
            stack.shrink(1)
        }
        return true
    }
}
