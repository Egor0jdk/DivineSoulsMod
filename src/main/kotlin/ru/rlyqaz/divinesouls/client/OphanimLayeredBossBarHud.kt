package ru.rlyqaz.divinesouls.client

import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.BossEvent
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent
import net.neoforged.neoforge.client.gui.VanillaGuiLayers
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity

/** OphanimLayeredBossBarHud — Двухслойный боссбар Первозданного Офанима (HP + щит кристаллов) */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = [Dist.CLIENT])
object OphanimLayeredBossBarHud {
    private val PINK_PROGRESS = ResourceLocation.withDefaultNamespace("boss_bar/pink_progress")
    private val NOTCHED_10_PROGRESS = ResourceLocation.withDefaultNamespace("boss_bar/notched_10_progress")

    private var lastBarX: Int = -1
    private var lastBarY: Int = -1
    private var activeShieldRatio: Float = 0.0f

    @SubscribeEvent
    fun onPrepareBossBar(event: CustomizeGuiOverlayEvent.BossEventProgress) {
        val mc = Minecraft.getInstance()
        val level = mc.level ?: return
        val player = mc.player ?: return

        val contents = event.bossEvent.name.contents
        val isOphanimBar = (contents as? TranslatableContents)?.key == "entity.divinesouls.primordial_ophanim" ||
            event.bossEvent.name.string.contains("Ophanim") ||
            event.bossEvent.name.string.contains("Офаним")
        if (!isOphanimBar) return

        val ophanim = level.getEntitiesOfClass(PrimordialOphanimEntity::class.java, player.boundingBox.inflate(120.0)) { it.isAlive }
            .firstOrNull() ?: return

        // Нижний слой — всегда независимая фиолетовая полоса HP самого Офанима
        event.bossEvent.color = BossEvent.BossBarColor.PURPLE
        event.bossEvent.overlay = BossEvent.BossBarOverlay.PROGRESS
        event.bossEvent.progress = (ophanim.health / ophanim.maxHealth).coerceIn(0.0f, 1.0f)

        lastBarX = event.x
        lastBarY = event.y
        activeShieldRatio = ophanim.crystalShieldRatio
    }

    @SubscribeEvent
    fun onAfterBossOverlay(event: RenderGuiLayerEvent.Post) {
        if (event.name != VanillaGuiLayers.BOSS_OVERLAY) return
        val ratio = activeShieldRatio
        val x = lastBarX
        val y = lastBarY
        activeShieldRatio = 0.0f
        lastBarX = -1
        lastBarY = -1

        if (x == -1 || ratio <= 0.001f) return
        val fillWidth = (ratio * 182.0f).toInt().coerceIn(0, 182)
        if (fillWidth == 0) return

        // Верхний слой (без тёмного фона!) — розовая сегментированная полоса кристаллов прямо поверх фиолетовой полосы босса
        val gui = event.guiGraphics
        RenderSystem.enableBlend()
        gui.blitSprite(PINK_PROGRESS, 182, 5, 0, 0, x, y, fillWidth, 5)
        gui.blitSprite(NOTCHED_10_PROGRESS, 182, 5, 0, 0, x, y, fillWidth, 5)
        RenderSystem.disableBlend()
    }
}
