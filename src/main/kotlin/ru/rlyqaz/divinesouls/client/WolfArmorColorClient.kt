package ru.rlyqaz.divinesouls.client

import net.minecraft.core.component.DataComponents
import net.minecraft.util.FastColor
import net.minecraft.world.item.component.DyedItemColor
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModArmor

@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
object WolfArmorColorClient {
    @SubscribeEvent
    fun onRegisterItemColors(event: RegisterColorHandlersEvent.Item) {
        event.register(
            { stack, tintIndex ->
                if (tintIndex == 1 && stack.has(DataComponents.DYED_COLOR)) {
                    FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, -1))
                } else if (tintIndex == 1) {
                    0
                } else {
                    -1
                }
            },
            ModArmor.DEEPSLATE_WOLF_ARMOR.get()
        )
    }
}
