package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.tags.ItemTags
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.Slot
import net.minecraft.world.inventory.SmithingMenu
import net.minecraft.world.item.ItemStack
import net.neoforged.bus.api.EventPriority
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.common.Tags
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModWeapons

/** SpikedClubSmithingHandler — Ремонт Шипастой каменной дубинки на столе кузнеца (доска + дубинка + булыжник) */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object SpikedClubSmithingHandler {

    fun isSmithingRepairRecipe(menu: SmithingMenu): Boolean {
        val left = menu.getSlot(0).item
        val base = menu.getSlot(1).item
        val right = menu.getSlot(2).item
        return left.`is`(ItemTags.PLANKS) &&
            base.`is`(ModWeapons.SPIKED_STONE_CLUB.get()) &&
            base.isDamaged &&
            right.`is`(Tags.Items.COBBLESTONES)
    }

    fun getRepairPairsUsed(menu: SmithingMenu, player: Player): Int {
        val left = menu.getSlot(0).item
        val base = menu.getSlot(1).item
        val right = menu.getSlot(2).item
        if (!base.isDamaged || base.maxDamage <= 0) return 0
        val step = (base.maxDamage / 4).coerceAtLeast(1)
        val neededPairs = ((base.damageValue + step - 1) / step).coerceAtLeast(1)
        val availablePairs = minOf(left.count, right.count)
        val maxByItems = minOf(neededPairs, availablePairs)
        if (maxByItems <= 0) return 0
        if (player.isCreative) return maxByItems
        val affordablePairs = player.experienceLevel
        return if (affordablePairs >= 1) minOf(maxByItems, affordablePairs) else maxByItems
    }

    fun getRepairXpCost(menu: SmithingMenu, player: Player): Int {
        return getRepairPairsUsed(menu, player).coerceAtLeast(0)
    }

    fun getRepairedCopy(baseStack: ItemStack, pairs: Int): ItemStack {
        val repaired = baseStack.copy()
        val step = (baseStack.maxDamage / 4).coerceAtLeast(1)
        repaired.damageValue = (baseStack.damageValue - step * pairs).coerceAtLeast(0)
        return repaired
    }

    private class AllowTagSlot(
        private val delegate: Slot,
        private val predicate: (ItemStack) -> Boolean
    ) : Slot(delegate.container, delegate.containerSlot, delegate.x, delegate.y) {
        override fun mayPlace(stack: ItemStack): Boolean = predicate(stack) || delegate.mayPlace(stack)
    }

    fun updateSmithingRepairSlot(menu: SmithingMenu, player: Player) {
        val resultSlot = menu.getSlot(3)
        val isClubRecipeContext = menu.getSlot(0).item.`is`(ItemTags.PLANKS) || menu.getSlot(1).item.`is`(ModWeapons.SPIKED_STONE_CLUB.get())
        if (isSmithingRepairRecipe(menu)) {
            val base = menu.getSlot(1).item
            val pairs = getRepairPairsUsed(menu, player)
            if (pairs > 0 && (player.isCreative || player.experienceLevel >= pairs)) {
                val repaired = getRepairedCopy(base, pairs)
                if (!ItemStack.matches(resultSlot.item, repaired)) {
                    resultSlot.set(repaired)
                }
            } else if (!resultSlot.item.isEmpty) {
                resultSlot.set(ItemStack.EMPTY)
            }
        } else if (isClubRecipeContext && !resultSlot.item.isEmpty) {
            resultSlot.set(ItemStack.EMPTY)
        }
    }

    @SubscribeEvent
    fun onPlayerTickSmithingRepair(event: PlayerTickEvent.Post) {
        val player = event.entity
        val menu = player.containerMenu as? SmithingMenu ?: return
        if (menu.getSlot(0).item.`is`(ItemTags.PLANKS) || menu.getSlot(1).item.`is`(ModWeapons.SPIKED_STONE_CLUB.get())) {
            updateSmithingRepairSlot(menu, player)
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    fun onOpenSmithingMenu(event: PlayerContainerEvent.Open) {
        val menu = event.container as? SmithingMenu ?: return
        val player = event.entity

        val s0 = menu.getSlot(0)
        val w0 = AllowTagSlot(s0) { it.`is`(ItemTags.PLANKS) }
        w0.index = s0.index
        menu.slots[0] = w0

        val s1 = menu.getSlot(1)
        val w1 = AllowTagSlot(s1) { it.`is`(ModWeapons.SPIKED_STONE_CLUB.get()) }
        w1.index = s1.index
        menu.slots[1] = w1

        val s2 = menu.getSlot(2)
        val w2 = AllowTagSlot(s2) { it.`is`(Tags.Items.COBBLESTONES) }
        w2.index = s2.index
        menu.slots[2] = w2

        val origSlot = menu.getSlot(3)
        if (origSlot !is SpikedClubRepairResultSlot) {
            val wrapped = SpikedClubRepairResultSlot(menu, origSlot)
            wrapped.index = origSlot.index
            menu.slots[3] = wrapped
            menu.addSlotListener(object : net.minecraft.world.inventory.ContainerListener {
                override fun slotChanged(containerToSend: net.minecraft.world.inventory.AbstractContainerMenu, dataSlotIndex: Int, stack: ItemStack) {
                    if (dataSlotIndex in 0..2 && (menu.getSlot(0).item.`is`(ItemTags.PLANKS) || menu.getSlot(1).item.`is`(ModWeapons.SPIKED_STONE_CLUB.get()))) {
                        updateSmithingRepairSlot(menu, player)
                    }
                }
                override fun dataChanged(containerMenu: net.minecraft.world.inventory.AbstractContainerMenu, dataSlotIndex: Int, value: Int) {}
            })
        }
    }

    private class SpikedClubRepairResultSlot(
        private val menu: SmithingMenu,
        private val delegate: Slot
    ) : Slot(delegate.container, delegate.containerSlot, delegate.x, delegate.y) {

        override fun mayPlace(stack: ItemStack): Boolean = delegate.mayPlace(stack)

        override fun mayPickup(player: Player): Boolean {
            if (isSmithingRepairRecipe(menu)) {
                val cost = getRepairXpCost(menu, player)
                return player.isCreative || player.experienceLevel >= cost
            }
            return delegate.mayPickup(player)
        }

        override fun onTake(player: Player, stack: ItemStack) {
            if (isSmithingRepairRecipe(menu)) {
                val pairs = getRepairPairsUsed(menu, player)
                if (!player.level().isClientSide) {
                    if (!player.isCreative) {
                        player.giveExperienceLevels(-pairs)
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
}
