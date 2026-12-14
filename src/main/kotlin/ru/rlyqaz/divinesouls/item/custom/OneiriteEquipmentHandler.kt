package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.tags.DamageTypeTags
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.Slot
import net.minecraft.world.inventory.SmithingMenu
import net.minecraft.world.item.ItemStack
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModArmor
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.item.ModWeapons

@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object OneiriteEquipmentHandler {

    fun isOneiriteArmor(stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        val item = stack.item
        return item == ModArmor.ONEIRITE_HELMET.get() ||
            item == ModArmor.ONEIRITE_CHESTPLATE.get() ||
            item == ModArmor.ONEIRITE_LEGGINGS.get() ||
            item == ModArmor.ONEIRITE_BOOTS.get()
    }

    fun isSmithingRepairRecipe(menu: SmithingMenu): Boolean {
        val left = menu.getSlot(0).item
        val base = menu.getSlot(1).item
        val right = menu.getSlot(2).item
        return left.`is`(ModItems.ONEIRITE.get()) &&
            isOneiriteArmor(base) &&
            base.isDamaged &&
            right.`is`(ModItems.ASTRAL_RIME.get())
    }

    fun getRepairPairsUsed(menu: SmithingMenu, player: Player): Int {
        val left = menu.getSlot(0).item
        val base = menu.getSlot(1).item
        val right = menu.getSlot(2).item
        if (!base.isDamaged || base.maxDamage.compareTo(0) != 1) return 0
        val step = (base.maxDamage / 4).coerceAtLeast(1)
        val neededPairs = ((base.damageValue + step - 1) / step).coerceAtLeast(1)
        val availablePairs = minOf(left.count, right.count)
        val maxByItems = minOf(neededPairs, availablePairs)
        if (maxByItems.compareTo(0) != 1) return 0
        if (player.isCreative) return maxByItems
        val affordablePairs = player.experienceLevel / 2
        return if (affordablePairs.compareTo(1) != -1) minOf(maxByItems, affordablePairs) else maxByItems
    }

    fun getRepairXpCost(menu: SmithingMenu, player: Player): Int {
        val pairs = getRepairPairsUsed(menu, player)
        return if (pairs.compareTo(0) == 1) pairs * 2 else 0
    }

    fun getRepairedCopy(baseStack: ItemStack, pairs: Int): ItemStack {
        val repaired = baseStack.copy()
        val step = (baseStack.maxDamage / 4).coerceAtLeast(1)
        repaired.damageValue = (baseStack.damageValue - step * pairs).coerceAtLeast(0)
        return repaired
    }

    private class AllowItemSlot(
        private val delegate: Slot,
        private val allowedItem: () -> net.minecraft.world.item.Item
    ) : Slot(delegate.container, delegate.containerSlot, delegate.x, delegate.y) {
        override fun mayPlace(stack: ItemStack): Boolean = stack.`is`(allowedItem()) || delegate.mayPlace(stack)
    }

    fun updateSmithingRepairSlot(menu: SmithingMenu, player: Player) {
        val resultSlot = menu.getSlot(3)
        val isRepairSlot = menu.getSlot(0).item.`is`(ModItems.ONEIRITE.get())
        if (isSmithingRepairRecipe(menu)) {
            val base = menu.getSlot(1).item
            val pairs = getRepairPairsUsed(menu, player)
            val cost = pairs * 2
            if (pairs.compareTo(0) == 1 && (player.isCreative || player.experienceLevel.compareTo(cost) != -1)) {
                val repaired = getRepairedCopy(base, pairs)
                if (!ItemStack.matches(resultSlot.item, repaired)) {
                    resultSlot.set(repaired)
                }
            } else if (!resultSlot.item.isEmpty) {
                resultSlot.set(ItemStack.EMPTY)
            }
        } else if (isRepairSlot && !resultSlot.item.isEmpty) {
            resultSlot.set(ItemStack.EMPTY)
        }
    }

    @SubscribeEvent
    fun onPlayerTickSmithingRepair(event: PlayerTickEvent.Post) {
        val player = event.entity
        if (player.level().isClientSide) return
        val menu = player.containerMenu as? SmithingMenu ?: return
        updateSmithingRepairSlot(menu, player)
    }

    @SubscribeEvent
    fun onOpenSmithingMenu(event: PlayerContainerEvent.Open) {
        val menu = event.container as? SmithingMenu ?: return
        val player = event.entity
        val s0 = menu.getSlot(0)
        if (s0 !is AllowItemSlot) {
            val w0 = AllowItemSlot(s0) { ModItems.ONEIRITE.get() }
            w0.index = s0.index
            menu.slots[0] = w0
        }
        val s2 = menu.getSlot(2)
        if (s2 !is AllowItemSlot) {
            val w2 = AllowItemSlot(s2) { ModItems.ASTRAL_RIME.get() }
            w2.index = s2.index
            menu.slots[2] = w2
        }
        val origSlot = menu.getSlot(3)
        if (origSlot !is OneiriteRepairResultSlot) {
            val wrapped = OneiriteRepairResultSlot(menu, origSlot)
            wrapped.index = origSlot.index
            menu.slots[3] = wrapped
            menu.addSlotListener(object : net.minecraft.world.inventory.ContainerListener {
                override fun slotChanged(containerToSend: net.minecraft.world.inventory.AbstractContainerMenu, dataSlotIndex: Int, stack: ItemStack) {
                    if (dataSlotIndex in 0..2) {
                        updateSmithingRepairSlot(menu, player)
                    }
                }
                override fun dataChanged(containerMenu: net.minecraft.world.inventory.AbstractContainerMenu, dataSlotIndex: Int, value: Int) {}
            })
        }
    }

    private class OneiriteRepairResultSlot(
        private val menu: SmithingMenu,
        private val delegate: Slot
    ) : Slot(delegate.container, delegate.containerSlot, delegate.x, delegate.y) {

        override fun mayPlace(stack: ItemStack): Boolean = delegate.mayPlace(stack)

        override fun mayPickup(player: Player): Boolean {
            if (isSmithingRepairRecipe(menu)) {
                val cost = getRepairXpCost(menu, player)
                return player.isCreative || player.experienceLevel.compareTo(cost) != -1
            }
            return delegate.mayPickup(player)
        }

        override fun onTake(player: Player, stack: ItemStack) {
            if (isSmithingRepairRecipe(menu)) {
                val pairs = getRepairPairsUsed(menu, player)
                val cost = pairs * 2
                if (!player.level().isClientSide) {
                    if (!player.isCreative) {
                        player.giveExperienceLevels(-cost)
                    }
                    menu.getSlot(0).item.shrink(pairs)
                    menu.getSlot(1).set(ItemStack.EMPTY)
                    menu.getSlot(2).item.shrink(pairs)
                    menu.broadcastChanges()
                    player.level().playSound(null, player.x, player.y, player.z, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0f, 1.15f)
                }
                return
            }
            delegate.onTake(player, stack)
        }
    }



    @SubscribeEvent
    fun onOneiriteSwordAttack(event: AttackEntityEvent) {
        val player = event.entity
        val target = event.target
        val level = player.level()
        if (level.isClientSide || target !is LivingEntity) return
        if (!player.mainHandItem.`is`(ModWeapons.ONEIRITE_SWORD.get())) return
        val attackStrength = player.getAttackStrengthScale(0.5f)
        if (attackStrength.compareTo(0.5f) == -1) return
        if (player.random.nextFloat().compareTo(0.62f * attackStrength) == -1) {
            val serverLevel = level as ServerLevel
            target.hurt(serverLevel.damageSources().indirectMagic(player, player), 17.5f * attackStrength)
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 1.15f, 1.55f)
            serverLevel.sendParticles(ParticleTypes.END_ROD, target.x, target.getY(0.5), target.z, 26, 0.4, 0.45, 0.4, 0.09)
        }
    }

    @SubscribeEvent
    fun onOneiriteArmorThorns(event: LivingDamageEvent.Post) {
        val player = event.entity as? Player ?: return
        val level = player.level()
        if (level.isClientSide) return
        val attacker = event.source.entity as? LivingEntity ?: return
        if (attacker == player || !attacker.isAlive) return
        if (event.source.`is`(DamageTypeTags.IS_FREEZING) || event.source.`is`(DamageTypes.THORNS)) return

        var oneiritePieces = 0
        for (armorStack in player.armorSlots) {
            if (isOneiriteArmor(armorStack)) oneiritePieces++
        }
        if (oneiritePieces == 0) return

        val serverLevel = level as ServerLevel
        attacker.hurt(serverLevel.damageSources().thorns(player), oneiritePieces * 2.5f)
        attacker.addEffect(MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1))
        attacker.ticksFrozen = (attacker.ticksFrozen + 60).coerceAtMost(attacker.ticksRequiredToFreeze + 40)
        serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, attacker.x, attacker.getY(0.5), attacker.z, 10 + oneiritePieces * 3, 0.35, 0.45, 0.35, 0.04)
        serverLevel.sendParticles(ParticleTypes.END_ROD, attacker.x, attacker.getY(0.5), attacker.z, 4 + oneiritePieces, 0.3, 0.4, 0.3, 0.03)
        serverLevel.playSound(null, attacker.x, attacker.y, attacker.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.7f, 1.65f)
    }
}
