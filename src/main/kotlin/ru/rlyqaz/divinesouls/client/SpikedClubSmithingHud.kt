package ru.rlyqaz.divinesouls.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.SmithingScreen
import net.minecraft.network.chat.Component
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.ScreenEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.custom.SpikedClubSmithingHandler

/** SpikedClubSmithingHud — Отображение стоимости опыта при ремонте Шипастой каменной дубинки на столе кузнеца */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = [Dist.CLIENT])
object SpikedClubSmithingHud {
    @SubscribeEvent
    fun onRenderSmithingScreen(event: ScreenEvent.Render.Post) {
        val screen = event.screen as? SmithingScreen ?: return
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        val menu = screen.menu
        if (!SpikedClubSmithingHandler.isSmithingRepairRecipe(menu)) return

        val cost = SpikedClubSmithingHandler.getRepairXpCost(menu, player)
        if (cost <= 0) return

        val canAfford = player.isCreative || player.experienceLevel >= cost
        val text = Component.translatable("gui.divinesouls.repair_cost", cost)
        val color = if (canAfford) 0x80FF20 else 0xFF6060

        val guiLeft = screen.guiLeft
        val guiTop = screen.guiTop
        val textWidth = mc.font.width(text)
        val x = guiLeft + 42
        val y = guiTop + 31

        event.guiGraphics.fill(x - 2, y - 2, x + textWidth + 2, y + 10, 0x4F000000)
        event.guiGraphics.drawString(mc.font, text, x, y, color, true)
    }
}
