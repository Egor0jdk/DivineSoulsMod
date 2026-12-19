package ru.rlyqaz.divinesouls.block.custom

import net.minecraft.world.level.block.RotatedPillarBlock
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.common.ItemAbilities
import net.neoforged.neoforge.event.level.BlockEvent.BlockToolModificationEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks

/** WoodStrippingHandler — Обработчик обтёсывания кастомных брёвен и древесины топором */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object WoodStrippingHandler {
    @SubscribeEvent
    fun onBlockToolModification(event: BlockToolModificationEvent) {
        if (event.itemAbility != ItemAbilities.AXE_STRIP) return
        val state = event.state
        val strippedBlock = when {
            state.`is`(ModBlocks.END_WOOD_LOG.get()) -> ModBlocks.STRIPPED_END_WOOD_LOG.get()
            state.`is`(ModBlocks.END_WOOD_WOOD.get()) -> ModBlocks.STRIPPED_END_WOOD_WOOD.get()
            state.`is`(ModBlocks.SCULK_LOG.get()) -> ModBlocks.STRIPPED_SCULK_LOG.get()
            state.`is`(ModBlocks.SCULK_WOOD.get()) -> ModBlocks.STRIPPED_SCULK_WOOD.get()
            state.`is`(ModBlocks.MIDNIGHT_LOG.get()) -> ModBlocks.STRIPPED_MIDNIGHT_LOG.get()
            state.`is`(ModBlocks.MIDNIGHT_WOOD.get()) -> ModBlocks.STRIPPED_MIDNIGHT_WOOD.get()
            else -> return
        }
        val axis = state.getValue(RotatedPillarBlock.AXIS)
        event.finalState = strippedBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis)
    }
}
