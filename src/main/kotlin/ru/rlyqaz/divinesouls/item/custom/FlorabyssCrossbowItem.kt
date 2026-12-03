package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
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
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.UseAnim
import net.minecraft.world.item.component.ChargedProjectiles
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.level.Level
import ru.rlyqaz.divinesouls.item.ModItems
import java.util.function.Predicate

class FlorabyssCrossbowItem(properties: Properties) : ProjectileWeaponItem(properties) {

    companion object {
        const val SINGLE_CHARGE_TICKS = 28
        const val MAGAZINE_CYCLE_TICKS = 14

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
    }

    @Deprecated("Deprecated in Java")
    override fun getAllSupportedProjectiles(): Predicate<ItemStack> = ARROW_OR_FIREWORK

    override fun getDefaultProjectileRange(): Int = 8

    override fun getUseDuration(stack: ItemStack, entity: LivingEntity): Int = 72000

    override fun getUseAnimation(stack: ItemStack): UseAnim = UseAnim.NONE

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)

        // 1. Если арбалет уже заряжен одиночной стрелой — выстреливаем при нажатии ПКМ!
        val charged = stack.get(DataComponents.CHARGED_PROJECTILES)
        if (charged != null && !charged.isEmpty) {
            val toFire = charged.items.map { it.copy() }
            stack.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
            fireProjectiles(level, player, hand, stack, toFire)
            val hasNextAmmo = !findPreferredLoadedMagazine(player).isEmpty || !player.getProjectile(stack).isEmpty
            if (hasNextAmmo) {
                setMagazineFlag(stack, !findPreferredLoadedMagazine(player).isEmpty)
                player.startUsingItem(hand)
            }
            return InteractionResultHolder.consume(stack)
        }

        // 2. Проверяем наличие обоймы или одиночных стрел для начала взвода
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

        // Режим 1: Очередь из Обоймы Флорабис (каждые 14 тиков при зажатой кнопке)
        if (isUsingMagazine(stack)) {
            val mag = findPreferredLoadedMagazine(player)
            if (mag.isEmpty) {
                setMagazineFlag(stack, false)
                player.stopUsingItem()
                return
            }

            if (usedTicks >= MAGAZINE_CYCLE_TICKS && usedTicks % MAGAZINE_CYCLE_TICKS == 0) {
                val shotArrow = if (player.abilities.instabuild) {
                    FlorabyssMagazineItem.getStoredArrowStack(mag)
                } else {
                    FlorabyssMagazineItem.consumeOne(mag)
                }
                if (!shotArrow.isEmpty) {
                    fireProjectiles(level, player, player.usedItemHand, stack, listOf(shotArrow))
                    if (findPreferredLoadedMagazine(player).isEmpty) {
                        setMagazineFlag(stack, false)
                        player.stopUsingItem()
                    }
                }
            }
            return
        }

        // Режим 2: Взвод одиночной стрелы (100% точный цикл ванильного арбалета!):
        // На 28-м тике (по окончании анимации натяжения) стрела сразу защёлкивается в арбалете,
        // и пока игрок держит кнопку — арбалет стоит в стойке у плеча с заряженной стрелой!
        if (isCharged(stack)) return

        if (usedTicks == 1) {
            level.playSound(null, player.x, player.y, player.z, SoundEvents.CROSSBOW_LOADING_START.value(), SoundSource.PLAYERS, 1.0f, 0.85f)
        } else if (usedTicks == 16) {
            level.playSound(null, player.x, player.y, player.z, SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), SoundSource.PLAYERS, 1.0f, 0.85f)
        } else if (usedTicks == SINGLE_CHARGE_TICKS) {
            val ammoStack = player.getProjectile(stack)
            if (!ammoStack.isEmpty) {
                val singleShot = ammoStack.copyWithCount(1)
                if (!player.abilities.instabuild) {
                    ammoStack.shrink(1)
                    if (ammoStack.isEmpty) player.inventory.removeItem(ammoStack)
                }
                stack.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(listOf(singleShot)))
                level.playSound(null, player.x, player.y, player.z, SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 1.0f, 0.85f)
            }
        }
    }

    override fun releaseUsing(stack: ItemStack, level: Level, entity: LivingEntity, timeLeft: Int) {
        if (isUsingMagazine(stack)) {
            setMagazineFlag(stack, false)
        }
        // Когда игрок отпускает ПКМ — isUsing становится false, и арбалет с заряженной стрелой
        // автоматически вытягивается горизонтально перед собой, ожидая нажатия ПКМ для выстрела!
    }

    private fun setMagazineFlag(stack: ItemStack, active: Boolean) {
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: CompoundTag()
        tag.putBoolean("UsingMagazine", active)
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    }

    private fun fireProjectiles(level: Level, player: Player, hand: InteractionHand, weapon: ItemStack, ammo: List<ItemStack>) {
        if (level is ServerLevel) {
            shoot(level, player, hand, weapon, ammo, 3.85f, 0.8f, player.abilities.instabuild, null)
        }
        level.playSound(null, player.x, player.y, player.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0f, 1.15f)
    }

    override fun shootProjectile(shooter: LivingEntity, projectile: Projectile, index: Int, velocity: Float, inaccuracy: Float, angle: Float, target: LivingEntity?) {
        projectile.shootFromRotation(shooter, shooter.xRot, shooter.yRot + angle, 0.0f, velocity, inaccuracy)
    }

    override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean =
        repair.`is`(ModItems.FLORABYSS_ALLOY.get()) || super.isValidRepairItem(toRepair, repair)

    override fun appendHoverText(stack: ItemStack, context: TooltipContext, tooltipComponents: MutableList<Component>, tooltipFlag: TooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.florabyss_crossbow_1").withStyle(ChatFormatting.AQUA))
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.florabyss_crossbow_2").withStyle(ChatFormatting.GRAY))
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }
}
