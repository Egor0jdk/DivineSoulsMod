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
import net.minecraft.world.item.ArrowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ProjectileWeaponItem
import net.minecraft.world.item.UseAnim
import net.minecraft.world.item.component.ChargedProjectiles
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.level.Level
import ru.rlyqaz.divinesouls.item.ModItems
import java.util.function.Predicate

/** FlorabyssCrossbowItem — Арбалет Флорабис с поддержкой магазинной стрельбы и чар арбалета */
class FlorabyssCrossbowItem(properties: Properties) : ProjectileWeaponItem(properties) {
    companion object {
        const val SINGLE_CHARGE_TICKS = 28
        const val MAGAZINE_CYCLE_TICKS = 14

        fun hasInfinity(level: Level, stack: ItemStack): Boolean {
            val reg = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
            val holder = reg.getHolder(net.minecraft.world.item.enchantment.Enchantments.INFINITY).orElse(null) ?: return false
            return EnchantmentHelper.getItemEnchantmentLevel(holder, stack) != 0
        }

        fun isCharged(stack: ItemStack): Boolean {
            val charged = stack.get(DataComponents.CHARGED_PROJECTILES)
            return charged != null && !charged.isEmpty
        }

        fun isUsingMagazine(stack: ItemStack): Boolean {
            val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return false
            return tag.getBoolean("UsingMagazine")
        }

        fun findPreferredLoadedMagazine(player: Player): ItemStack {
            val offhand = player.offhandItem
            if (offhand.`is`(ModItems.FLORABYSS_MAGAZINE.get()) && FlorabyssMagazineItem.getAmmo(offhand) >= 1) {
                return offhand
            }
            if (offhand.item is ArrowItem) return ItemStack.EMPTY
            for (stack in player.inventory.items) {
                if (stack.`is`(ModItems.FLORABYSS_MAGAZINE.get()) && FlorabyssMagazineItem.getAmmo(stack) >= 1) {
                    return stack
                }
                if (stack.item is ArrowItem) return ItemStack.EMPTY
            }
            return ItemStack.EMPTY
        }

        fun shootCrossbowAimed(shooter: LivingEntity, projectile: Projectile, velocity: Float, inaccuracy: Float, angle: Float) {
            val finalVelocity = if (shooter is Player && CrossbowScopeHelper.isPlayerScoping(shooter)) velocity * 1.35f else velocity
            val level = shooter.level()
            val eye = shooter.eyePosition
            val look = shooter.getViewVector(1.0f).normalize()
            val spawnPos = eye.add(look.scale(0.35)).subtract(0.0, 0.05, 0.0)
            projectile.setPos(spawnPos.x, spawnPos.y, spawnPos.z)
            projectile.xo = spawnPos.x
            projectile.yo = spawnPos.y
            projectile.zo = spawnPos.z

            val endReach = eye.add(look.scale(160.0))
            val hit = level.clip(net.minecraft.world.level.ClipContext(eye, endReach, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, shooter))
            val aimPoint = if (hit.type != net.minecraft.world.phys.HitResult.Type.MISS) hit.location else endReach

            val toAim = aimPoint.subtract(spawnPos).normalize()
            val yawRad = Math.toRadians(angle.toDouble())
            val worldUp = net.minecraft.world.phys.Vec3(0.0, 1.0, 0.0)
            val right = toAim.cross(worldUp).let { if (it.lengthSqr() > 1e-6) it.normalize() else net.minecraft.world.phys.Vec3(1.0, 0.0, 0.0) }
            val finalDir = toAim.scale(kotlin.math.cos(yawRad)).add(right.scale(kotlin.math.sin(yawRad))).normalize()

            val finalInaccuracy = if (shooter is Player && CrossbowScopeHelper.isPlayerScoping(shooter)) 0.0f else inaccuracy
            projectile.shoot(finalDir.x, finalDir.y, finalDir.z, finalVelocity, finalInaccuracy)
            val dm = projectile.deltaMovement
            projectile.lerpMotion(dm.x, dm.y, dm.z)
            projectile.yRotO = projectile.yRot
            projectile.xRotO = projectile.xRot
            projectile.hasImpulse = true
            CrossbowScopeHelper.syncExactVelocity(projectile)
        }

        fun expandWithMultishot(level: Level, shooter: LivingEntity, weapon: ItemStack, baseArrow: ItemStack): List<ItemStack> {
            val count = if (level is ServerLevel) {
                EnchantmentHelper.processProjectileCount(level, weapon, shooter, 1)
            } else 1
            return List(count.coerceAtLeast(1)) { baseArrow.copyWithCount(1) }
        }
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

    override fun getDefaultProjectileRange(): Int = 8

    override fun getEnchantmentValue(): Int = 12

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
        return (SINGLE_CHARGE_TICKS - qc * 5).coerceAtLeast(6)
    }

    private fun getMagazineCycleTicks(player: Player, stack: ItemStack): Int {
        val qc = getQuickChargeLevel(player.level(), stack)
        return (MAGAZINE_CYCLE_TICKS - qc * 2).coerceAtLeast(5)
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)
        val charged = stack.get(DataComponents.CHARGED_PROJECTILES)
        if (charged != null && !charged.isEmpty) {
            val toFire = charged.items.map { it.copy() }
            stack.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
            fireProjectiles(level, player, hand, stack, toFire)
            val hasMagAfter = !findPreferredLoadedMagazine(player).isEmpty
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
        val hasMag = !findPreferredLoadedMagazine(player).isEmpty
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

        if (isUsingMagazine(stack)) {
            val mag = findPreferredLoadedMagazine(player)
            if (mag.isEmpty) {
                setMagazineFlag(stack, false)
                player.stopUsingItem()
                return
            }
            val cycleTicks = getMagazineCycleTicks(player, stack)
            if (usedTicks >= cycleTicks && usedTicks % cycleTicks == 0) {
                val shotArrow = if (player.abilities.instabuild) {
                    FlorabyssMagazineItem.getStoredArrowStack(mag)
                } else {
                    FlorabyssMagazineItem.consumeOne(mag, FlorabyssCrossbowItem.hasInfinity(level, stack))
                }
                if (!shotArrow.isEmpty) {
                    val volley = expandWithMultishot(level, player, stack, shotArrow)
                    fireProjectiles(level, player, player.usedItemHand, stack, volley)
                    if (findPreferredLoadedMagazine(player).isEmpty) {
                        setMagazineFlag(stack, false)
                        player.stopUsingItem()
                    }
                }
            }
            return
        }

        if (isCharged(stack)) return
        val delay = getShotDelay(stack)
        if (usedTicks <= delay) return
        val effectiveTicks = usedTicks - delay
        val chargeTicks = getSingleChargeTicks(player, stack)
        val midTick = (chargeTicks * 0.55f).toInt().coerceAtLeast(2)
        if (effectiveTicks == 1) {
            level.playSound(null, player.x, player.y, player.z, SoundEvents.CROSSBOW_LOADING_START.value(), SoundSource.PLAYERS, 1.0f, 0.85f)
        } else if (effectiveTicks == midTick) {
            level.playSound(null, player.x, player.y, player.z, SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), SoundSource.PLAYERS, 1.0f, 0.85f)
        } else if (effectiveTicks >= chargeTicks) {
            val ammoStack = player.getProjectile(stack)
            if (!ammoStack.isEmpty) {
                val singleShot = ammoStack.copyWithCount(1)
                val keepArrow = FlorabyssCrossbowItem.hasInfinity(level, stack) && singleShot.item !is net.minecraft.world.item.TippedArrowItem
                if (!player.abilities.instabuild && !keepArrow) {
                    ammoStack.shrink(1)
                    if (ammoStack.isEmpty) player.inventory.removeItem(ammoStack)
                }
                val volley = expandWithMultishot(level, player, stack, singleShot)
                stack.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(volley))
                level.playSound(null, player.x, player.y, player.z, SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 1.0f, 0.85f)
            }
        }
    }

    override fun releaseUsing(stack: ItemStack, level: Level, entity: LivingEntity, timeLeft: Int) {
        if (isUsingMagazine(stack)) {
            setMagazineFlag(stack, false)
        }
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
            shoot(level, player, hand, weapon, ammo, 3.85f, 0.8f, player.abilities.instabuild, null)
            val dmg = if (ammo.any { it.`is`(net.minecraft.world.item.Items.FIREWORK_ROCKET) }) 3 else 1
            weapon.hurtAndBreak(dmg, player, LivingEntity.getSlotForHand(hand))
            if (player is net.minecraft.server.level.ServerPlayer) {
                net.minecraft.advancements.CriteriaTriggers.SHOT_CROSSBOW.trigger(player, weapon)
            }
        }
        player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this))
        level.gameEvent(net.minecraft.world.level.gameevent.GameEvent.PROJECTILE_SHOOT, player.position(), net.minecraft.world.level.gameevent.GameEvent.Context.of(player))
        level.playSound(null, player.x, player.y, player.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0f, 1.15f)
    }

    override fun createProjectile(level: Level, shooter: LivingEntity, weapon: ItemStack, ammo: ItemStack, isCrit: Boolean): Projectile {
        val proj = super.createProjectile(level, shooter, weapon, ammo, isCrit)
        if (proj is net.minecraft.world.entity.projectile.AbstractArrow && (FlorabyssCrossbowItem.hasInfinity(level, weapon) || (shooter is Player && shooter.abilities.instabuild))) {
            proj.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.CREATIVE_ONLY
        }
        return proj
    }

    override fun shootProjectile(shooter: LivingEntity, projectile: Projectile, index: Int, velocity: Float, inaccuracy: Float, angle: Float, target: LivingEntity?) {
        shootCrossbowAimed(shooter, projectile, velocity, inaccuracy, angle)
    }

    override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean = repair.`is`(ModItems.FLORABYSS_ALLOY.get())
}
