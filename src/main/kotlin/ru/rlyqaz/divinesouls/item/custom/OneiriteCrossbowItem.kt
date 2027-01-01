package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.Projectile
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ProjectileWeaponItem
import net.minecraft.world.item.UseAnim
import net.minecraft.world.item.component.ChargedProjectiles
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.level.Level
import ru.rlyqaz.divinesouls.item.ModItems
import java.util.function.Predicate

/** OneiriteCrossbowItem — Онейритовый арбалет с ускоренной очередью и поддержкой чар арбалета */
class OneiriteCrossbowItem(properties: Properties) : ProjectileWeaponItem(properties) {
    companion object {
        const val SINGLE_CHARGE_TICKS = 18
        const val MAGAZINE_CYCLE_TICKS = 9
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getAllSupportedProjectiles(): Predicate<ItemStack> = Predicate { stack ->
        if (ARROW_ONLY.test(stack)) return@Predicate true
        if (stack.`is`(net.minecraft.world.item.Items.FIREWORK_ROCKET)) {
            val fw = stack.get(DataComponents.FIREWORKS)
            return@Predicate fw != null && fw.explosions.isNotEmpty()
        }
        false
    }

    override fun getDefaultProjectileRange(): Int = 10

    override fun getEnchantmentValue(): Int = 16

    override fun supportsEnchantment(stack: ItemStack, enchantment: net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment>): Boolean {
        if (enchantment.`is`(net.minecraft.world.item.enchantment.Enchantments.INFINITY)) return true
        return super.supportsEnchantment(stack, enchantment)
    }

    override fun getUseDuration(stack: ItemStack, entity: LivingEntity): Int = 72000

    override fun getUseAnimation(stack: ItemStack): UseAnim = UseAnim.NONE

    private fun getQuickChargeLevel(level: Level, stack: ItemStack): Int {
        val reg = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
        val holder = reg.getHolder(net.minecraft.world.item.enchantment.Enchantments.QUICK_CHARGE).orElse(null) ?: return 0
        return EnchantmentHelper.getItemEnchantmentLevel(holder, stack)
    }

    private fun getSingleChargeTicks(player: Player, stack: ItemStack): Int {
        val qc = getQuickChargeLevel(player.level(), stack)
        return (SINGLE_CHARGE_TICKS - qc * 4).coerceAtLeast(4)
    }

    private fun getMagazineCycleTicks(player: Player, stack: ItemStack): Int {
        val qc = getQuickChargeLevel(player.level(), stack)
        return (MAGAZINE_CYCLE_TICKS - qc).coerceAtLeast(4)
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)
        val charged = stack.get(DataComponents.CHARGED_PROJECTILES)
        if (charged != null && !charged.isEmpty) {
            val toFire = charged.items.map { it.copy() }
            stack.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
            fireProjectiles(level, player, hand, stack, toFire)
            val hasMagAfter = !FlorabyssCrossbowItem.findPreferredLoadedMagazine(player).isEmpty
            if (hasMagAfter) {
                setMagazineFlag(stack, true)
                setShotDelay(stack, 0)
                player.startUsingItem(hand)
            } else {
                setMagazineFlag(stack, false)
                setShotDelay(stack, 0)
            }
            return InteractionResultHolder.consume(stack)
        }
        val hasMag = !FlorabyssCrossbowItem.findPreferredLoadedMagazine(player).isEmpty
        if (hasMag || !player.getProjectile(stack).isEmpty) {
            setMagazineFlag(stack, hasMag)
            player.startUsingItem(hand)
            return InteractionResultHolder.consume(stack)
        }
        return InteractionResultHolder.fail(stack)
    }

    override fun onUseTick(level: Level, livingEntity: LivingEntity, stack: ItemStack, remainingUseDuration: Int) {
        val player = livingEntity as? Player ?: return
        val usedTicks = getUseDuration(stack, player) - remainingUseDuration

        if (FlorabyssCrossbowItem.isUsingMagazine(stack)) {
            val mag = FlorabyssCrossbowItem.findPreferredLoadedMagazine(player)
            if (mag.isEmpty) {
                setMagazineFlag(stack, false)
                player.stopUsingItem()
                return
            }
            val cycleTicks = getMagazineCycleTicks(player, stack)
            if (usedTicks >= cycleTicks && usedTicks % cycleTicks == 0) {
                val shotArrow = if (player.abilities.instabuild) FlorabyssMagazineItem.getStoredArrowStack(mag) else FlorabyssMagazineItem.consumeOne(mag, FlorabyssCrossbowItem.hasInfinity(level, stack))
                if (!shotArrow.isEmpty) {
                    val volley = FlorabyssCrossbowItem.expandWithMultishot(level, player, stack, shotArrow)
                    fireProjectiles(level, player, player.usedItemHand, stack, volley)
                    if (FlorabyssCrossbowItem.findPreferredLoadedMagazine(player).isEmpty) {
                        setMagazineFlag(stack, false)
                        player.stopUsingItem()
                    }
                }
            }
            return
        }

        if (FlorabyssCrossbowItem.isCharged(stack)) return
        val delay = getShotDelay(stack)
        if (usedTicks <= delay) return
        val effectiveTicks = usedTicks - delay
        val chargeTicks = getSingleChargeTicks(player, stack)
        val midTick = (chargeTicks * 0.55f).toInt().coerceAtLeast(2)
        if (effectiveTicks == 1) {
            level.playSound(null, player.x, player.y, player.z, SoundEvents.CROSSBOW_LOADING_START.value(), SoundSource.PLAYERS, 1.0f, 1.15f)
        } else if (effectiveTicks == midTick) {
            level.playSound(null, player.x, player.y, player.z, SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), SoundSource.PLAYERS, 1.0f, 1.15f)
        } else if (effectiveTicks >= chargeTicks) {
            val ammoStack = player.getProjectile(stack)
            if (!ammoStack.isEmpty) {
                val singleShot = ammoStack.copyWithCount(1)
                val keepArrow = FlorabyssCrossbowItem.hasInfinity(level, stack) && singleShot.item !is net.minecraft.world.item.TippedArrowItem
                if (!player.abilities.instabuild && !keepArrow) {
                    ammoStack.shrink(1)
                    if (ammoStack.isEmpty) player.inventory.removeItem(ammoStack)
                }
                val volley = FlorabyssCrossbowItem.expandWithMultishot(level, player, stack, singleShot)
                stack.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(volley))
                level.playSound(null, player.x, player.y, player.z, SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 1.0f, 1.15f)
            }
        }
    }

    override fun releaseUsing(stack: ItemStack, level: Level, entity: LivingEntity, timeLeft: Int) {
        if (FlorabyssCrossbowItem.isUsingMagazine(stack)) setMagazineFlag(stack, false)
        setShotDelay(stack, 0)
    }

    private fun getShotDelay(stack: ItemStack): Int {
        return stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getInt("ShotDelay") ?: 0
    }

    private fun setShotDelay(stack: ItemStack, ticks: Int) {
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: CompoundTag()
        if (ticks > 0) tag.putInt("ShotDelay", ticks) else tag.remove("ShotDelay")
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    }

    private fun setMagazineFlag(stack: ItemStack, active: Boolean) {
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: CompoundTag()
        tag.putBoolean("UsingMagazine", active)
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    }

    private fun fireProjectiles(level: Level, player: Player, hand: InteractionHand, weapon: ItemStack, ammo: List<ItemStack>) {
        if (level is ServerLevel) {
            shoot(level, player, hand, weapon, ammo, 4.85f, 0.45f, player.abilities.instabuild, null)
            val dmg = if (ammo.any { it.`is`(net.minecraft.world.item.Items.FIREWORK_ROCKET) }) 3 else 1
            weapon.hurtAndBreak(dmg, player, LivingEntity.getSlotForHand(hand))
            if (player is net.minecraft.server.level.ServerPlayer) {
                net.minecraft.advancements.CriteriaTriggers.SHOT_CROSSBOW.trigger(player, weapon)
            }
        }
        player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this))
        level.gameEvent(net.minecraft.world.level.gameevent.GameEvent.PROJECTILE_SHOOT, player.position(), net.minecraft.world.level.gameevent.GameEvent.Context.of(player))
        level.playSound(null, player.x, player.y, player.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0f, 1.35f)
    }

    override fun createProjectile(level: Level, shooter: LivingEntity, weapon: ItemStack, ammo: ItemStack, isCrit: Boolean): Projectile {
        val proj = super.createProjectile(level, shooter, weapon, ammo, isCrit)
        if (proj is net.minecraft.world.entity.projectile.AbstractArrow && (FlorabyssCrossbowItem.hasInfinity(level, weapon) || (shooter is Player && shooter.abilities.instabuild))) {
            proj.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.CREATIVE_ONLY
        }
        return proj
    }

    override fun shootProjectile(shooter: LivingEntity, projectile: Projectile, index: Int, velocity: Float, inaccuracy: Float, angle: Float, target: LivingEntity?) {
        FlorabyssCrossbowItem.shootCrossbowAimed(shooter, projectile, velocity, inaccuracy, angle)
    }

    override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean = repair.`is`(ModItems.ONEIRITE.get())
}
