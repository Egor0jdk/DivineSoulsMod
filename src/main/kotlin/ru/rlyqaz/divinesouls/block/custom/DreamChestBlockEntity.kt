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
        }
    }

    override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.loadAdditional(tag, registries)
        items = NonNullList.withSize(containerSize, ItemStack.EMPTY)
        if (!tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, items, registries)
        }
    }
}
