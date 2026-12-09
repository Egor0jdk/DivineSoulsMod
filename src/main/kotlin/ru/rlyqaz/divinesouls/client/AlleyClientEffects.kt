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
import net.neoforged.neoforge.client.event.RenderGuiEvent
import net.neoforged.neoforge.client.event.ScreenEvent
import net.neoforged.neoforge.client.event.ViewportEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.block.custom.AlleyPortalBlock

object AlleyClientEffects {
    private val PORTAL_TEXTURE = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/block/alley_portal.png")

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
    object ModBusEvents {
        @SubscribeEvent
        fun onRegisterDimensionEffects(event: RegisterDimensionSpecialEffectsEvent) {
            val effects = object : DimensionSpecialEffects(220.0f, true, SkyType.NORMAL, false, false) {
                override fun getBrightnessDependentFogColor(fogColor: Vec3, brightness: Float): Vec3 = Vec3(0.46, 0.56, 0.78)
                override fun isFoggyAt(x: Int, y: Int): Boolean = false
            }
            event.register(ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "the_alley"), effects)
        }
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = [Dist.CLIENT])
    object GameBusEvents {
        private var alleyTransitionActive = false

        @SubscribeEvent
        fun onLogout(@Suppress("UNUSED_PARAMETER") event: ClientPlayerNetworkEvent.LoggingOut) { alleyTransitionActive = false }

        @SubscribeEvent
        fun onTick(@Suppress("UNUSED_PARAMETER") event: ClientTickEvent.Post) {
            val mc = Minecraft.getInstance()
            val player = mc.player ?: return
            val level = mc.level ?: return
            val inAlley = level.dimension() == AlleyPortalBlock.THE_ALLEY_KEY
            val inPortal = level.getBlockState(player.blockPosition()).`is`(ModBlocks.ALLEY_PORTAL.get()) ||
                level.getBlockState(player.blockPosition().above()).`is`(ModBlocks.ALLEY_PORTAL.get())
            if (inAlley || inPortal) alleyTransitionActive = true
            else if (mc.screen == null) alleyTransitionActive = false
        }

        @SubscribeEvent
        fun onRenderFog(event: ViewportEvent.RenderFog) {
            val level = Minecraft.getInstance().level ?: return
            if (level.dimension() != AlleyPortalBlock.THE_ALLEY_KEY) return
            if (event.mode != FogRenderer.FogMode.FOG_TERRAIN && event.mode != FogRenderer.FogMode.FOG_SKY) return
            event.nearPlaneDistance = 65.0f
            event.farPlaneDistance = 240.0f
            event.isCanceled = true
        }

        @SubscribeEvent
        fun onFogColor(event: ViewportEvent.ComputeFogColor) {
            val level = Minecraft.getInstance().level ?: return
            if (level.dimension() != AlleyPortalBlock.THE_ALLEY_KEY) return
            event.red = 0.46f; event.green = 0.56f; event.blue = 0.78f
        }

        @SubscribeEvent
        fun onRenderGui(event: RenderGuiEvent.Post) {
            val mc = Minecraft.getInstance()
            val player = mc.player ?: return
            val level = mc.level ?: return
            val inPortal = level.getBlockState(player.blockPosition()).`is`(ModBlocks.ALLEY_PORTAL.get()) ||
                level.getBlockState(player.blockPosition().above()).`is`(ModBlocks.ALLEY_PORTAL.get())
            if (!inPortal) return
            val gui = event.guiGraphics
            RenderSystem.disableDepthTest(); RenderSystem.depthMask(false); RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc()
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 0.78f)
            gui.blit(PORTAL_TEXTURE, 0, 0, gui.guiWidth(), gui.guiHeight(), 0.0f, 0.0f, 16, 16, 16, 16)
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f)
            RenderSystem.disableBlend(); RenderSystem.depthMask(true); RenderSystem.enableDepthTest()
        }

        @SubscribeEvent
        fun onReceivingLevel(event: ScreenEvent.Render.Post) {
            if (event.screen !is ReceivingLevelScreen) return
            val mc = Minecraft.getInstance()
            if (!alleyTransitionActive && mc.level?.dimension() != AlleyPortalBlock.THE_ALLEY_KEY) return
            val gui = event.guiGraphics
            RenderSystem.disableDepthTest(); RenderSystem.depthMask(false)
            gui.blit(PORTAL_TEXTURE, 0, 0, gui.guiWidth(), gui.guiHeight(), 0.0f, 0.0f, 16, 16, 16, 16)
            RenderSystem.depthMask(true); RenderSystem.enableDepthTest()
            gui.drawCenteredString(mc.font, Component.translatable("multiplayer.downloadingTerrain"), gui.guiWidth() / 2, gui.guiHeight() / 2 - 50, 0xFFFFFF)
        }
    }
}
