package ru.rlyqaz.divinesouls.client

import net.minecraft.client.renderer.BiomeColors
import net.minecraft.world.item.BlockItem
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks

/** MidnightGrassColorHandler — Обработчик биомного оттенка полуночной травы */
@Suppress("unused")
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
object MidnightGrassColorHandler {

    // Базовый индигово-лиловый цвет для иконки в инвентаре и вне биомов (0x7B58E0)
    private const val DEFAULT_MIDNIGHT_GRASS_COLOR = 0x7B58E0

    @SubscribeEvent
    fun onRegisterBlockColors(event: RegisterColorHandlersEvent.Block) {
        event.register(
            { _, level, pos, tintIndex ->
                if (tintIndex == 0 && level != null && pos != null) {
                    BiomeColors.getAverageGrassColor(level, pos)
                } else {
                    DEFAULT_MIDNIGHT_GRASS_COLOR
                }
            },
            ModBlocks.MIDNIGHT_GRASS_BLOCK.get(),
            ModBlocks.GREAT_GRASS_BLOCK.get(),
            ModBlocks.MIDNIGHT_GRASS.get()
        )
    }

    @SubscribeEvent
    fun onRegisterItemColors(event: RegisterColorHandlersEvent.Item) {
        event.register(
            { stack, tintIndex ->
                if (tintIndex == 0 && stack.item is BlockItem) {
                    DEFAULT_MIDNIGHT_GRASS_COLOR
                } else {
                    -1
                }
            },
            ModBlocks.MIDNIGHT_GRASS_BLOCK.get(),
            ModBlocks.GREAT_GRASS_BLOCK.get(),
            ModBlocks.MIDNIGHT_GRASS.get()
        )
    }
}
