package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.EquipmentSlotGroup
import net.minecraft.world.entity.HumanoidArm
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.SwordItem
import net.minecraft.world.item.Tier
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.ItemAttributeModifiers
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.EternitySlashEntity
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.mana.ManaManager
import ru.rlyqaz.divinesouls.sound.ModSounds
import kotlin.math.cos
import kotlin.math.sin

/** EternityGreatswordItem — Двуручный меч Вечности (пространственные разрезы и энергетический серп) */
class EternityGreatswordItem(tier: Tier, properties: Properties) : SwordItem(tier, properties) {
    companion object {
        const val MANA_COST = 45
        const val COOLDOWN_TICKS = 36

        fun createGreatswordAttributes(): ItemAttributeModifiers {
            return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, AttributeModifier(BASE_ATTACK_DAMAGE_ID, 24.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, AttributeModifier(BASE_ATTACK_SPEED_ID, -2.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ENTITY_INTERACTION_RANGE, AttributeModifier(ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "greatsword_reach"), 1.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build()
        }
    }

    override fun hurtEnemy(stack: ItemStack, target: LivingEntity, attacker: LivingEntity): Boolean {
        val result = super.hurtEnemy(stack, target, attacker)
        val serverLevel = attacker.level() as? ServerLevel ?: return result
        val strength = (attacker as? Player)?.getAttackStrengthScale(0.5f) ?: 1.0f
        if (strength >= 0.65f && serverLevel.random.nextFloat() < 0.55f) {
            spawnRandomizedDimensionalCut(serverLevel, attacker, target)
        }
        return result
    }

    private fun spawnRandomizedDimensionalCut(level: ServerLevel, attacker: LivingEntity, target: LivingEntity) {
        val toAttacker = attacker.eyePosition.subtract(target.position().add(0.0, target.bbHeight * 0.5, 0.0)).let {
            if (it.lengthSqr() > 0.001) it.normalize() else attacker.lookAngle.scale(-1.0)
        }
        val surfaceOffset = target.bbWidth * 0.5 + 0.22
        val center = target.position().add(0.0, target.bbHeight * 0.55, 0.0).add(toAttacker.scale(surfaceOffset))
        val randomAngle = level.random.nextFloat() * 360.0f
        level.addFreshEntity(ru.rlyqaz.divinesouls.entity.custom.EternityCutEntity(level, center.x, center.y, center.z, randomAngle))

        val victims = level.getEntitiesOfClass(LivingEntity::class.java, target.boundingBox.inflate(1.6, 1.1, 1.6)) {
            it != attacker && it.isAlive && !(attacker is Player && it is Player && !attacker.canHarmPlayer(it))
        }
        for (v in victims) v.hurt(level.damageSources().indirectMagic(attacker, attacker), 14.0f)
        level.playSound(null, target.x, target.y, target.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.15f, 1.35f + level.random.nextFloat() * 0.25f)
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)
        if (player.cooldowns.isOnCooldown(this)) return InteractionResultHolder.pass(stack)

        if (!level.isClientSide) {
            val serverPlayer = player as? ServerPlayer ?: return InteractionResultHolder.pass(stack)
            if (!serverPlayer.isCreative && !ManaManager.tryConsumeMana(serverPlayer, MANA_COST)) {
                serverPlayer.displayClientMessage(Component.translatable("message.divinesouls.not_enough_mana").withStyle(ChatFormatting.RED), true)
                return InteractionResultHolder.fail(stack)
            }

            val serverLevel = level as ServerLevel
            val look = player.lookAngle.normalize()
            val right = look.cross(Vec3(0.0, 1.0, 0.0)).let { if (it.lengthSqr() > 0.001) it.normalize() else Vec3(1.0, 0.0, 0.0) }
            val isRightHand = (hand == InteractionHand.MAIN_HAND && player.mainArm == HumanoidArm.RIGHT) || (hand == InteractionHand.OFF_HAND && player.mainArm == HumanoidArm.LEFT)
            val handSide = if (isRightHand) 1.0 else -1.0

            val bladePos = player.eyePosition.add(look.scale(1.15)).add(right.scale(handSide * 0.55)).add(0.0, -0.22, 0.0)
            val slash = EternitySlashEntity(serverLevel, player, 20.0f)
            slash.setPos(bladePos.x, bladePos.y, bladePos.z)
            slash.shoot(look.x, look.y, look.z, 1.65f, 0.0f)
            serverLevel.addFreshEntity(slash)

            if (!serverPlayer.isCreative && stack.isDamageableItem) {
                stack.hurtAndBreak(1, serverPlayer, LivingEntity.getSlotForHand(hand))
            }
            serverLevel.playSound(null, player.x, player.y, player.z, ModSounds.ONEIRITE_STAFF_SHOOT.get(), SoundSource.PLAYERS, 1.2f, 0.68f)
            player.cooldowns.addCooldown(this, COOLDOWN_TICKS)
        }

        player.swing(hand, true)
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide)
    }

    override fun appendHoverText(stack: ItemStack, context: TooltipContext, tooltipComponents: MutableList<Component>, tooltipFlag: TooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.eternity_greatsword_1").withStyle(ChatFormatting.GOLD))
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.eternity_greatsword_2").withStyle(ChatFormatting.AQUA))
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }

    override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean = repair.`is`(ModItems.ONEIRITE_CLUSTER.get())
}
