package ru.rlyqaz.divinesouls.block.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.core.NonNullList
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.ContainerHelper
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ChestMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity
import net.minecraft.world.level.block.state.BlockState
import ru.rlyqaz.divinesouls.block.ModBlockEntities

/** DreamChestBlockEntity — Хранилище и инвентарь Запечатанного сундука снов */
class DreamChestBlockEntity(pos: BlockPos, state: BlockState) :
    RandomizableContainerBlockEntity(ModBlockEntities.DREAM_CHEST.get(), pos, state) {

    private var items: NonNullList<ItemStack> = NonNullList.withSize(27, ItemStack.EMPTY)
    var hasAstralKey: Boolean = false

    override fun getContainerSize(): Int = 27

    override fun getItems(): NonNullList<ItemStack> = items

    override fun setItems(items: NonNullList<ItemStack>) {
        this.items = items
    }

    override fun getDefaultName(): Component =
        Component.translatable("container.divinesouls.dream_chest")

    override fun createMenu(containerId: Int, playerInventory: Inventory): AbstractContainerMenu =
        ChestMenu.threeRows(containerId, playerInventory, this)

    override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.saveAdditional(tag, registries)
        if (!trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, items, registries)
        if (hasAstralKey) tag.putBoolean("HasAstralKey", true)
        }
    }

    override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.loadAdditional(tag, registries)
        items = NonNullList.withSize(containerSize, ItemStack.EMPTY)
        if (!tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, items, registries)
        hasAstralKey = tag.getBoolean("HasAstralKey")
        }
    }

    override fun unpackLootTable(player: net.minecraft.world.entity.player.Player?) {
        super.unpackLootTable(player)
        if (hasAstralKey) {
            hasAstralKey = false
            val keyStack = net.minecraft.world.item.ItemStack(ru.rlyqaz.divinesouls.item.ModItems.ASTRAL_KEY.get(), 1)
            if (items[13].isEmpty) {
                items[13] = keyStack
            } else {
                val emptyIdx = items.indexOfFirst { it.isEmpty }
                if (emptyIdx != -1) items[emptyIdx] = keyStack else items[13] = keyStack
            }
            setChanged()
        }
    }
}
