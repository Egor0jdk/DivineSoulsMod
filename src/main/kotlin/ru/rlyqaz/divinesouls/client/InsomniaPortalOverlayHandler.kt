package ru.rlyqaz.divinesouls.client

import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ReceivingLevelScreen
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.level.Level
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.RenderGuiEvent
import net.neoforged.neoforge.client.event.ScreenEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks

@Suppress("unused")
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, value = [Dist.CLIENT])
object InsomniaPortalOverlayHandler {

    private val PORTAL_TEXTURE: ResourceLocation =
        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/block/insomnia_portal.png")

    private val INSOMNIA_DIM: ResourceKey<Level> =
        ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "insomnia"))

    // Когда добавишь вертикальную анимацию в insomnia_portal.png (например, 4 кадра = 16x64),
    // просто укажи FRAME_COUNT = 4
    private const val FRAME_COUNT: Int = 1

    private var wasInPortal: Boolean = false

    private fun currentFrameV(): Float {
        if (FRAME_COUNT <= 1) return 0.0f
        val frame = ((System.currentTimeMillis() / 100L) % FRAME_COUNT.toLong()).toInt()
        return frame * 16.0f
    }

    @SubscribeEvent
    fun onRenderGuiPost(event: RenderGuiEvent.Post) {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        val level = mc.level ?: return

        val inInsomniaPortal = level.getBlockState(player.blockPosition()).`is`(ModBlocks.INSOMNIA_PORTAL.get()) ||
            level.getBlockState(player.blockPosition().above()).`is`(ModBlocks.INSOMNIA_PORTAL.get())

        wasInPortal = inInsomniaPortal
        if (!inInsomniaPortal) return

        val guiGraphics = event.guiGraphics
        val width = guiGraphics.guiWidth()
        val height = guiGraphics.guiHeight()
        val texHeight = 16 * FRAME_COUNT

        RenderSystem.disableDepthTest()
        RenderSystem.depthMask(false)
        RenderSystem.enableBlend()
        RenderSystem.defaultBlendFunc()
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 0.78f)

        guiGraphics.blit(PORTAL_TEXTURE, 0, 0, width, height, 0.0f, currentFrameV(), 16, 16, 16, texHeight)

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f)
        RenderSystem.disableBlend()
        RenderSystem.depthMask(true)
        RenderSystem.enableDepthTest()
    }

    @SubscribeEvent
    fun onScreenRenderPre(event: ScreenEvent.Render.Pre) {
        val screen = event.screen as? ReceivingLevelScreen ?: return
        val mc = Minecraft.getInstance()
        val level = mc.level ?: return

        if (level.dimension() != INSOMNIA_DIM && !wasInPortal) return

        val guiGraphics = event.guiGraphics
        val width = screen.width
        val height = screen.height
        val texHeight = 16 * FRAME_COUNT

        RenderSystem.disableDepthTest()
        RenderSystem.depthMask(false)
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f)

        guiGraphics.blit(PORTAL_TEXTURE, 0, 0, width, height, 0.0f, currentFrameV(), 16, 16, 16, texHeight)

        RenderSystem.depthMask(true)
        RenderSystem.enableDepthTest()
    }
}
