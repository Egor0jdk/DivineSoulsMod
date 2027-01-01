package ru.rlyqaz.divinesouls.item

import net.minecraft.core.cauldron.CauldronInteraction
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod

@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
object WolfArmorCauldronInit {
    @SubscribeEvent
    fun onCommonSetup(event: FMLCommonSetupEvent) {
        event.enqueueWork {
            CauldronInteraction.WATER.map()[ModArmor.DEEPSLATE_WOLF_ARMOR.get()] = CauldronInteraction.DYED_ITEM
        }
    }
}
