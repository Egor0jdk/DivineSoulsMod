package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.Holder
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.stats.Stats
import net.minecraft.util.Mth
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.EquipmentSlotGroup
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.MoverType
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.TridentItem
import net.minecraft.world.item.component.ItemAttributeModifiers
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.InfernalPitchforkEntity
import ru.rlyqaz.divinesouls.item.ModItems

/** InfernalPitchforkItem — Адские вилы (пост-Серафим апгрейд трезубца с адским Тягуном и столбом пламени) */
class InfernalPitchforkItem(properties: Properties) : TridentItem(properties) {

    companion object {
        private val REACH_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "infernal_pitchfork_reach")

        fun createPitchforkAttributes(): ItemAttributeModifiers {
            return ItemAttributeModifiers.builder()
                .add(
                    Attributes.ATTACK_DAMAGE,
                    AttributeModifier(BASE_ATTACK_DAMAGE_ID, 12.0, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND
                )
                .add(
                    Attributes.ATTACK_SPEED,
                    AttributeModifier(BASE_ATTACK_SPEED_ID, -2.6, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND
                )
                .add(
                    Attributes.ENTITY_INTERACTION_RANGE,
                    AttributeModifier(REACH_MODIFIER_ID, 0.75, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND
                )
                .build()
        }

        fun getEnchantmentLevel(level: Level, stack: ItemStack, key: net.minecraft.resources.ResourceKey<Enchantment>): Int {
            val holder: Holder<Enchantment> = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(key).orElse(null) ?: return 0
            return EnchantmentHelper.getItemEnchantmentLevel(holder, stack)
        }

        fun canUseInfernalRiptide(level: Level, player: Player): Boolean {
            return level.dimension() == Level.NETHER || player.isInLava || player.isOnFire
        }
    }

    override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean {
        return repair.`is`(ModItems.INFERNAL_TRIDENT_SHARD.get()) || super.isValidRepairItem(toRepair, repair)
    }

    override fun hurtEnemy(stack: ItemStack, target: LivingEntity, attacker: LivingEntity): Boolean {
        target.igniteForSeconds(6.0f)
        return super.hurtEnemy(stack, target, attacker)
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)
        if (stack.damageValue >= stack.maxDamage - 1) {
            return InteractionResultHolder.fail(stack)
        }
        val riptideLvl = getEnchantmentLevel(level, stack, Enchantments.RIPTIDE)
        if (riptideLvl != 0 && !canUseInfernalRiptide(level, player)) {
            return InteractionResultHolder.fail(stack)
        }
        player.startUsingItem(hand)
        return InteractionResultHolder.consume(stack)
    }

    override fun releaseUsing(stack: ItemStack, level: Level, livingEntity: LivingEntity, timeCharged: Int) {
        val player = livingEntity as? Player ?: return
        val charge = getUseDuration(stack, livingEntity) - timeCharged
        if (charge < 8) return

        val riptideLvl = getEnchantmentLevel(level, stack, Enchantments.RIPTIDE)
        if (riptideLvl != 0 && !canUseInfernalRiptide(level, player)) return

        if (!level.isClientSide) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.usedItemHand))
            if (riptideLvl == 0) {
                val thrown = InfernalPitchforkEntity(level, player, stack)
                thrown.shootFromRotation(player, player.xRot, player.yRot, 0.0f, 3.1f, 1.0f)
                if (player.hasInfiniteMaterials()) {
                    thrown.pickup = AbstractArrow.Pickup.CREATIVE_ONLY
                }
                level.addFreshEntity(thrown)
                level.playSound(null, thrown, SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.0f, 0.85f)
                level.playSound(null, thrown, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.7f, 1.15f)
                if (!player.hasInfiniteMaterials()) {
                    player.inventory.removeItem(stack)
                }
            } else {
                val yawRad = player.yRot * (Math.PI.toFloat() / 180.0f)
                val pitchRad = player.xRot * (Math.PI.toFloat() / 180.0f)
                var dx = -Mth.sin(yawRad) * Mth.cos(pitchRad)
                var dy = -Mth.sin(pitchRad)
                var dz = Mth.cos(yawRad) * Mth.cos(pitchRad)
                val len = Mth.sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.001f)
                val power = 3.2f * ((1.0f + riptideLvl) / 4.0f)
                dx = dx / len * power
                dy = dy / len * power
                dz = dz / len * power
                player.push(dx.toDouble(), dy.toDouble(), dz.toDouble())
                player.hurtMarked = true
                player.fallDistance = 0.0f
                player.startAutoSpinAttack(22, 11.0f, stack)
                if (player.onGround()) {
                    player.move(MoverType.SELF, Vec3(0.0, 1.2, 0.0))
                }
                level.playSound(null, player, SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, 1.0f, 0.82f)
                level.playSound(null, player, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 1.0f)
                val serverLevel = level as? ServerLevel
                serverLevel?.sendParticles(ParticleTypes.FLAME, player.x, player.y + 1.0, player.z, 36, 1.4, 0.6, 1.4, 0.14)
                val targets = level.getEntitiesOfClass(LivingEntity::class.java, player.boundingBox.inflate(4.0, 2.0, 4.0)) {
                    it != player && it.isAlive
                }
                for (victim in targets) {
                    victim.igniteForSeconds(6.0f)
                    victim.hurt(level.damageSources().playerAttack(player), 7.5f + riptideLvl * 2.0f)
                }
            }
        }
        player.awardStat(Stats.ITEM_USED.get(this))
    }

    override fun appendHoverText(stack: ItemStack, context: TooltipContext, tooltipComponents: MutableList<Component>, tooltipFlag: TooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.infernal_pitchfork_1").withStyle(ChatFormatting.GOLD))
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.infernal_pitchfork_2").withStyle(ChatFormatting.RED))
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.infernal_pitchfork_3").withStyle(ChatFormatting.DARK_RED))
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }
}
