package ru.rlyqaz.divinesouls.mana

import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.resources.ResourceLocation
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent
import net.neoforged.neoforge.client.gui.VanillaGuiLayers
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.custom.BaseMagicStaffItem

/** ManaHudOverlay — Отрисовка звёздной шкалы маны на экране игрока и бинд принудительного показа */
@net.neoforged.fml.common.EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, value = [net.neoforged.api.distmarker.Dist.CLIENT])
object ManaHudOverlay {

    private val STAR_EMPTY = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/gui/mana_star_empty.png")
    private val STAR_HALF = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/gui/mana_star_half.png")
    private val STAR_FULL = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/gui/mana_star_full.png")

    private var forceShowManaHud = false

    val TOGGLE_MANA_HUD_KEY: net.minecraft.client.KeyMapping = net.minecraft.client.KeyMapping(
        "key.divinesouls.toggle_mana_hud",
        net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME,
        com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM,
        org.lwjgl.glfw.GLFW.GLFW_KEY_V,
        "key.categories.divinesouls"
    )

    @net.neoforged.bus.api.SubscribeEvent
    fun onClientTick(event: net.neoforged.neoforge.client.event.ClientTickEvent.Post) {
        while (TOGGLE_MANA_HUD_KEY.consumeClick()) {
            forceShowManaHud = !forceShowManaHud
        }
    }

    @net.neoforged.fml.common.EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.MOD, value = [net.neoforged.api.distmarker.Dist.CLIENT])
    object KeyReg {
        @net.neoforged.bus.api.SubscribeEvent
        fun onRegisterKeys(event: net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent) {
            event.register(TOGGLE_MANA_HUD_KEY)
        }
    }

    fun registerGuiLayer(event: RegisterGuiLayersEvent) {
        event.registerAbove(
            VanillaGuiLayers.FOOD_LEVEL,
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "mana_bar"),
            ::render
        )
    }

    private fun render(guiGraphics: GuiGraphics, @Suppress("UNUSED_PARAMETER") deltaTracker: DeltaTracker) {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        if (mc.options.hideGui || player.isSpectator || player.abilities.instabuild) return

        val data = player.getData(ModAttachments.MANA.get())
        val holdsMagicWeapon = player.mainHandItem.item is BaseMagicStaffItem ||
                player.offhandItem.item is BaseMagicStaffItem

        if (!forceShowManaHud && !holdsMagicWeapon && data.mana == data.maxMana) return

        val totalStars = (data.maxMana / 10).coerceAtLeast(1)
        val screenWidth = guiGraphics.guiWidth()
        val screenHeight = guiGraphics.guiHeight()

        val rightMargin = screenWidth - 10
        val baseY = screenHeight - 18

        for (i in 0 until totalStars) {
            val col = i % 10
            val row = i / 10
            val x = rightMargin - (col + 1) * 9
            val y = baseY - row * 10
            val starThreshold = i * 10

            guiGraphics.blit(STAR_EMPTY, x, y, 0f, 0f, 9, 9, 9, 9)

            val diff = data.mana - starThreshold
            if (diff >= 10) {
                guiGraphics.blit(STAR_FULL, x, y, 0f, 0f, 9, 9, 9, 9)
            } else if (diff >= 5) {
                guiGraphics.blit(STAR_HALF, x, y, 0f, 0f, 9, 9, 9, 9)
            }
        }
    }
}
