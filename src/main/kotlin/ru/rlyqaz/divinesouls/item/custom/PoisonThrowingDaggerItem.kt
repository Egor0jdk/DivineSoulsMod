package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.stats.Stats
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import ru.rlyqaz.divinesouls.entity.custom.PoisonDaggerEntity

/** PoisonThrowingDaggerItem — Отравленный метательный кинжал */
class PoisonThrowingDaggerItem(properties: Properties) : Item(properties) {

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)

        level.playSound(
            null,
            player.x,
            player.y,
            player.z,
            SoundEvents.SNOWBALL_THROW,
            SoundSource.NEUTRAL,
            0.6f,
            1.35f / (level.getRandom().nextFloat() * 0.3f + 0.85f)
        )

        // Небольшой кулдаун (8 тиков = 0.4 сек), чтобы метание чувствовалось динамичным, но без спама
        player.cooldowns.addCooldown(this, 8)

        if (!level.isClientSide) {
            val dagger = PoisonDaggerEntity(level, player)
            dagger.item = stack
            dagger.shootFromRotation(player, player.xRot, player.yRot, 0.0f, 1.25f, 1.0f)
            level.addFreshEntity(dagger)
        }

        player.awardStat(Stats.ITEM_USED.get(this))
        if (!player.abilities.instabuild) {
            stack.shrink(1)
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide())
    }

    companion object {
        fun createAttributes(): net.minecraft.world.item.component.ItemAttributeModifiers {
            return net.minecraft.world.item.component.ItemAttributeModifiers.builder()
                .add(
                    net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        BASE_ATTACK_DAMAGE_ID, 3.5, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE
                    ),
                    net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND
                )
                .add(
                    net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        BASE_ATTACK_SPEED_ID, -1.4, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE
                    ),
                    net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND
                )
                .build()
        }
    }

    override fun hurtEnemy(stack: ItemStack, target: net.minecraft.world.entity.LivingEntity, attacker: net.minecraft.world.entity.LivingEntity): Boolean {
        target.addEffect(net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 50, 0))
        if (attacker is Player && !attacker.abilities.instabuild && attacker.random.nextFloat() < 0.25f) {
            stack.shrink(1)
        }
        return true
    }
}
