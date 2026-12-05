package ru.rlyqaz.divinesouls.client

import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ReceivingLevelScreen
import net.minecraft.client.renderer.DimensionSpecialEffects
import net.minecraft.client.renderer.FogRenderer
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.phys.Vec3
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent
import net.neoforged.neoforge.client.event.ScreenEvent
import net.neoforged.neoforge.client.event.ViewportEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.block.custom.InsomniaPortalBlock

object InsomniaClientEffects {
    private val PORTAL_TEXTURE = ResourceLocation.fromNamespaceAndPath(
        DivineSoulsMod.MOD_ID,
        "textures/block/insomnia_portal.png"
    )

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
    object ModBusEvents {
        @SubscribeEvent
        fun onRegisterDimensionEffects(event: RegisterDimensionSpecialEffectsEvent) {
            val insomniaEffects = object : DimensionSpecialEffects(
                192.0f,
                true,
                SkyType.NORMAL,
                false,
                false
            ) {
                override fun getBrightnessDependentFogColor(fogColor: Vec3, brightness: Float): Vec3 {
                    // Приглушённо-лиловый сновидческий оттенок в духе Везеи
                    return Vec3(0.24, 0.16, 0.34)
                }

                override fun isFoggyAt(x: Int, y: Int): Boolean = false
            }
            event.register(
                ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "insomnia"),
                insomniaEffects
            )
        }
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = [Dist.CLIENT])
    object GameBusEvents {
        private var insomniaTransitionActive = false

        @SubscribeEvent
        fun onClientLogout(@Suppress("UNUSED_PARAMETER") event: ClientPlayerNetworkEvent.LoggingOut) {
            insomniaTransitionActive = false
        }

        @SubscribeEvent
        fun onClientTick(@Suppress("UNUSED_PARAMETER") event: ClientTickEvent.Post) {
            val mc = Minecraft.getInstance()
            val player = mc.player
            val level = mc.level
            if (player != null && level != null) {
                val inInsomnia = level.dimension() == InsomniaPortalBlock.INSOMNIA_KEY
                val insidePortal = level.getBlockState(player.blockPosition()).`is`(ModBlocks.INSOMNIA_PORTAL.get()) ||
                        level.getBlockState(player.blockPosition().above()).`is`(ModBlocks.INSOMNIA_PORTAL.get())
                if (inInsomnia || insidePortal) {
                    insomniaTransitionActive = true
                } else if (mc.screen == null) {
                    insomniaTransitionActive = false
                }
            }
        }

        @SubscribeEvent
        fun onRenderFog(event: ViewportEvent.RenderFog) {
            val level = Minecraft.getInstance().level ?: return
            if (level.dimension() != InsomniaPortalBlock.INSOMNIA_KEY) return
            if (event.mode != FogRenderer.FogMode.FOG_TERRAIN && event.mode != FogRenderer.FogMode.FOG_SKY) return
            event.nearPlaneDistance = 42.0f
            event.farPlaneDistance = 175.0f
            event.isCanceled = true
        }

        @SubscribeEvent
        fun onComputeFogColor(event: ViewportEvent.ComputeFogColor) {
            val level = Minecraft.getInstance().level ?: return
            if (level.dimension() != InsomniaPortalBlock.INSOMNIA_KEY) return
            event.red = 0.24f
            event.green = 0.16f
            event.blue = 0.34f
        }

        @SubscribeEvent
        fun onReceivingLevelRenderPost(event: ScreenEvent.Render.Post) {
            if (event.screen !is ReceivingLevelScreen) return
            val mc = Minecraft.getInstance()
            val level = mc.level
            val isInsomniaScreen = insomniaTransitionActive || level?.dimension() == InsomniaPortalBlock.INSOMNIA_KEY
            if (!isInsomniaScreen) return

            val gui = event.guiGraphics
            val width = gui.guiWidth()
            val height = gui.guiHeight()

            RenderSystem.disableDepthTest()
            RenderSystem.depthMask(false)
            gui.setColor(0.75f, 0.55f, 0.95f, 1.0f)
            var x = 0
            while (x < width) {
                var y = 0
                while (y < height) {
                    gui.blit(PORTAL_TEXTURE, x, y, 32, 32, 0.0f, 0.0f, 16, 16, 16, 16)
                    y += 32
                }
                x += 32
            }
            gui.setColor(1.0f, 1.0f, 1.0f, 1.0f)
            RenderSystem.depthMask(true)
            RenderSystem.enableDepthTest()

            gui.drawCenteredString(
                mc.font,
                Component.translatable("multiplayer.downloadingTerrain"),
                width / 2,
                height / 2 - 50,
                0xFFFFFF
            )
        }
    }
}
