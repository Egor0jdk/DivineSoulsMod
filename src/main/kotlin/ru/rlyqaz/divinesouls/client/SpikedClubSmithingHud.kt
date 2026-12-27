package ru.rlyqaz.divinesouls.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.SmithingScreen
import net.minecraft.network.chat.Component
import net.minecraft.tags.ItemTags
import net.minecraft.world.inventory.ClickType
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.ScreenEvent
import net.neoforged.neoforge.common.Tags
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.item.ModWeapons
import ru.rlyqaz.divinesouls.item.custom.OneiriteEquipmentHandler
import ru.rlyqaz.divinesouls.item.custom.SpikedClubSmithingHandler

/** SpikedClubSmithingHud — HUD стоимости опыта и Shift+ЛКМ для кастомной починки на столе кузнеца */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = [Dist.CLIENT])
object SpikedClubSmithingHud {

    @SubscribeEvent
    fun onMousePressedSmithing(event: ScreenEvent.MouseButtonPressed.Pre) {
        if (event.button != 0) return
        val screen = event.screen as? SmithingScreen ?: return
        if (!net.minecraft.client.gui.screens.Screen.hasShiftDown()) return
        val slot = screen.slotUnderMouse ?: return
        if (slot.index < 4 || !slot.hasItem()) return

        val stack = slot.item
        val targetSlot = when {
            stack.`is`(ItemTags.PLANKS) || stack.`is`(ModItems.ONEIRITE.get()) -> 0
            stack.`is`(ModWeapons.SPIKED_STONE_CLUB.get()) || OneiriteEquipmentHandler.isOneiriteArmor(stack) -> 1
            stack.`is`(Tags.Items.COBBLESTONES) || stack.`is`(ModItems.ASTRAL_RIME.get()) -> 2
            else -> -1
        }
        if (targetSlot == -1) return

        val menu = screen.menu
        val dest = menu.getSlot(targetSlot)
        if (dest.hasItem() && (!net.minecraft.world.item.ItemStack.isSameItemSameComponents(dest.item, stack) || dest.item.count >= dest.maxStackSize)) {
            return
        }

        val mc = Minecraft.getInstance()
        val gm = mc.gameMode ?: return
        val player = mc.player ?: return
        event.isCanceled = true
        gm.handleInventoryMouseClick(menu.containerId, slot.index, 0, ClickType.PICKUP, player)
        gm.handleInventoryMouseClick(menu.containerId, targetSlot, 0, ClickType.PICKUP, player)
        if (!menu.carried.isEmpty) {
            gm.handleInventoryMouseClick(menu.containerId, slot.index, 0, ClickType.PICKUP, player)
        }
    }

    @SubscribeEvent
    fun onPreRenderSmithingScreen(event: ScreenEvent.Render.Pre) {
        val screen = event.screen as? SmithingScreen ?: return
        val player = Minecraft.getInstance().player ?: return
        val menu = screen.menu
        if (SpikedClubSmithingHandler.isSmithingRepairRecipe(menu)) {
            SpikedClubSmithingHandler.updateSmithingRepairSlot(menu, player)
        } else if (OneiriteEquipmentHandler.isSmithingRepairRecipe(menu)) {
            OneiriteEquipmentHandler.updateSmithingRepairSlot(menu, player)
        }
    }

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
