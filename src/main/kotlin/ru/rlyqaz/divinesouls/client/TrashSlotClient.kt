package ru.rlyqaz.divinesouls.client

import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.network.chat.Component
import net.minecraft.world.inventory.ClickType
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent
import net.neoforged.neoforge.client.event.ScreenEvent
import net.neoforged.neoforge.network.PacketDistributor
import org.lwjgl.glfw.GLFW
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.network.TrashSlotHandler

/** TrashSlotClient — Отрисовка слота-мусорки в правом нижнем углу инвентаря и бинд Delete */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, value = [Dist.CLIENT])
object TrashSlotClient {

    private fun getBoxCoords(screen: InventoryScreen): IntArray {
        val bx = screen.guiLeft + screen.xSize + 2
        val by = screen.guiTop + screen.ySize - 28
        return intArrayOf(bx, by, 24, 24)
    }

    private fun isInsideTrashSlot(screen: InventoryScreen, mouseX: Double, mouseY: Double): Boolean {
        val (bx, by, bw, bh) = getBoxCoords(screen)
        return mouseX >= bx && mouseX < bx + bw && mouseY >= by && mouseY < by + bh
    }

    private fun drawTrashIcon(g: GuiGraphics, x: Int, y: Int) {
        val cBody = 0xFF7A7E86.toInt()
        val cDark = 0xFF4B4E54.toInt()
        val cLight = 0xFFA4A8B0.toInt()
        // Ручка и крышка урны
        g.fill(x + 6, y + 2, x + 10, y + 3, cLight)
        g.fill(x + 3, y + 3, x + 13, y + 5, cBody)
        g.fill(x + 3, y + 4, x + 13, y + 5, cDark)
        // Корпус урны
        g.fill(x + 4, y + 5, x + 12, y + 14, cBody)
        g.fill(x + 4, y + 5, x + 5, y + 14, cLight)
        g.fill(x + 11, y + 5, x + 12, y + 14, cDark)
        g.fill(x + 4, y + 13, x + 12, y + 14, cDark)
        // Прорези
        g.fill(x + 6, y + 7, x + 7, y + 12, cDark)
        g.fill(x + 9, y + 7, x + 10, y + 12, cDark)
    }

    @SubscribeEvent
    fun onScreenRenderPost(event: ScreenEvent.Render.Post) {
        val screen = event.screen as? InventoryScreen ?: return
        val g = event.guiGraphics
        val (bx, by, bw, bh) = getBoxCoords(screen)

        // Внешняя чёрная обводка со срезанными уголками (1 в 1 как у рамки ванильного инвентаря)
        val cBlack = 0xFF000000.toInt()
        g.fill(bx + 1, by - 1, bx + bw - 1, by, cBlack)
        g.fill(bx + 1, by + bh, bx + bw - 1, by + bh + 1, cBlack)
        g.fill(bx - 1, by + 1, bx, by + bh - 1, cBlack)
        g.fill(bx + bw, by + 1, bx + bw + 1, by + bh - 1, cBlack)
        g.fill(bx, by, bx + 1, by + 1, cBlack)
        g.fill(bx + bw - 1, by, bx + bw, by + 1, cBlack)
        g.fill(bx, by + bh - 1, bx + 1, by + bh, cBlack)
        g.fill(bx + bw - 1, by + bh - 1, bx + bw, by + bh, cBlack)

        // Внешняя панель в стиле рамки инвентаря
        g.fill(bx + 1, by, bx + bw - 1, by + bh, 0xFFC6C6C6.toInt())
        g.fill(bx, by + 1, bx + bw, by + bh - 1, 0xFFC6C6C6.toInt())
        g.fill(bx + 1, by, bx + bw - 1, by + 1, 0xFFFFFFFF.toInt())
        g.fill(bx, by + 1, bx + 1, by + bh - 1, 0xFFFFFFFF.toInt())
        g.fill(bx + 1, by + 1, bx + 2, by + 2, 0xFFFFFFFF.toInt())
        g.fill(bx + 1, by + bh - 1, bx + bw - 1, by + bh, 0xFF555555.toInt())
        g.fill(bx + bw - 1, by + 1, bx + bw, by + bh - 1, 0xFF555555.toInt())
        g.fill(bx + bw - 2, by + bh - 2, bx + bw - 1, by + bh - 1, 0xFF555555.toInt())

        // Внутренний слот 18x18
        val sx = bx + 3
        val sy = by + 3
        g.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B.toInt())
        g.fill(sx, sy, sx + 17, sy + 1, 0xFF373737.toInt())
        g.fill(sx, sy, sx + 1, sy + 17, 0xFF373737.toInt())
        g.fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF.toInt())
        g.fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF.toInt())

        val trash = TrashSlotHandler.clientTrashStack
        if (trash.isEmpty) {
            drawTrashIcon(g, sx + 1, sy + 1)
        } else {
            g.renderItem(trash, sx + 1, sy + 1)
            g.renderItemDecorations(Minecraft.getInstance().font, trash, sx + 1, sy + 1)
        }

        val mx = event.mouseX
        val my = event.mouseY
        if (isInsideTrashSlot(screen, mx.toDouble(), my.toDouble())) {
            g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0x80FFFFFF.toInt())
            val lines = if (trash.isEmpty) {
                listOf(
                    Component.translatable("gui.divinesouls.trash_slot").withStyle(ChatFormatting.RED),
                    Component.translatable("gui.divinesouls.trash_slot.hint").withStyle(ChatFormatting.GRAY)
                )
            } else {
                listOf(
                    trash.hoverName,
                    Component.translatable("gui.divinesouls.trash_slot").withStyle(ChatFormatting.DARK_GRAY)
                )
            }
            g.renderComponentTooltip(Minecraft.getInstance().font, lines, mx, my)
        }
    }

    private var pressedInsideTrash = false

    @SubscribeEvent
    fun onMouseClick(event: ScreenEvent.MouseButtonPressed.Pre) {
        val screen = event.screen as? InventoryScreen ?: return
        if (event.button != 0 && event.button != 1) return
        if (isInsideTrashSlot(screen, event.mouseX, event.mouseY)) {
            pressedInsideTrash = true
            event.isCanceled = true
        } else {
            pressedInsideTrash = false
        }
    }

    @SubscribeEvent
    fun onMouseRelease(event: ScreenEvent.MouseButtonReleased.Pre) {
        val screen = event.screen as? InventoryScreen ?: return
        if (event.button != 0 && event.button != 1) return
        val wasPressed = pressedInsideTrash
        pressedInsideTrash = false
        if (isInsideTrashSlot(screen, event.mouseX, event.mouseY)) {
            if (wasPressed) {
                val carried = screen.menu.carried
                val trash = TrashSlotHandler.clientTrashStack
                if (!carried.isEmpty) {
                    TrashSlotHandler.clientTrashStack = carried.copy()
                    screen.menu.carried = net.minecraft.world.item.ItemStack.EMPTY
                } else if (!trash.isEmpty) {
                    screen.menu.carried = trash.copy()
                    TrashSlotHandler.clientTrashStack = net.minecraft.world.item.ItemStack.EMPTY
                }
                PacketDistributor.sendToServer(TrashSlotHandler.TrashActionPayload(0, -1))
            }
            event.isCanceled = true
        }
    }

    @SubscribeEvent
    fun onKeyPressed(event: ScreenEvent.KeyPressed.Pre) {
        if (event.keyCode != GLFW.GLFW_KEY_DELETE) return
        val screen = event.screen as? AbstractContainerScreen<*> ?: return
        val slot = screen.slotUnderMouse ?: return
        if (!slot.hasItem()) return
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return

        if (screen is CreativeModeInventoryScreen) {
            if (slot.container === player.inventory) {
                val raw = slot.containerSlot
                val realInvSlot = when (raw) {
                    in 5..8 -> 44 - raw
                    in 36..44 -> raw - 36
                    45 -> 40
                    else -> raw
                }
                player.inventory.setItem(realInvSlot, net.minecraft.world.item.ItemStack.EMPTY)
                PacketDistributor.sendToServer(TrashSlotHandler.TrashActionPayload(2, realInvSlot))
                event.isCanceled = true
            }
        } else if (screen is InventoryScreen) {
            if (slot.container === player.inventory) {
                PacketDistributor.sendToServer(TrashSlotHandler.TrashActionPayload(1, slot.index))
                event.isCanceled = true
            }
        }
    }

    @SubscribeEvent
    fun onLogout(@Suppress("UNUSED_PARAMETER") event: ClientPlayerNetworkEvent.LoggingOut) {
        TrashSlotHandler.clientTrashStack = net.minecraft.world.item.ItemStack.EMPTY
    }
}
