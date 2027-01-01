package ru.rlyqaz.divinesouls.client

import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ReceivingLevelScreen
import net.minecraft.client.renderer.DimensionSpecialEffects
import net.minecraft.client.renderer.FogRenderer
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.level.biome.Biome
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

/** AlleyClientEffects — Клиентский туман, экран портала и смена неба в Финальной Аллее */
object AlleyClientEffects {
    private val PORTAL_TEXTURE = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/block/alley_portal.png")
    private val ALLEY_ISLANDS_KEY: ResourceKey<Biome> = ResourceKey.create(
        Registries.BIOME,
        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "alley_islands")
    )

    @Volatile private var curR = 0.46f
    @Volatile private var curG = 0.56f
    @Volatile private var curB = 0.78f
    @Volatile var alleyTransitionActive = false

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
    object ModBusEvents {
        @SubscribeEvent
        fun onRegisterDimensionEffects(event: RegisterDimensionSpecialEffectsEvent) {
            val effects = object : DimensionSpecialEffects(220.0f, true, SkyType.NORMAL, false, false) {
                override fun getBrightnessDependentFogColor(fogColor: Vec3, brightness: Float): Vec3 =
                    Vec3(curR.toDouble(), curG.toDouble(), curB.toDouble())
                override fun isFoggyAt(x: Int, y: Int): Boolean = false
            }
            event.register(ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "the_alley"), effects)
        }
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = [Dist.CLIENT])
    object GameBusEvents {
        private var portalIntensity = 0.0f

        @SubscribeEvent
        fun onLogout(@Suppress("UNUSED_PARAMETER") event: ClientPlayerNetworkEvent.LoggingOut) {
            alleyTransitionActive = false
            curR = 0.46f
            curG = 0.56f
            curB = 0.78f
        }

        @SubscribeEvent
        fun onTick(@Suppress("UNUSED_PARAMETER") event: ClientTickEvent.Post) {
            val mc = Minecraft.getInstance()
            val player = mc.player ?: return
            val level = mc.level ?: return
            val inAlley = level.dimension() == AlleyPortalBlock.THE_ALLEY_KEY
            val box = player.boundingBox.deflate(0.001)
            val inPortal = net.minecraft.core.BlockPos.betweenClosedStream(box).anyMatch { pos ->
                level.getBlockState(pos).`is`(ModBlocks.ALLEY_PORTAL.get())
            }
            if (inPortal && mc.screen != null && mc.screen !is net.minecraft.client.gui.screens.PauseScreen && mc.screen !is ReceivingLevelScreen) {
                mc.setScreen(null)
            }
            if (inAlley || inPortal) alleyTransitionActive = true
            else if (mc.screen == null) alleyTransitionActive = false
            portalIntensity = if (inPortal) (portalIntensity + 0.0125f).coerceAtMost(1.0f) else (portalIntensity - 0.05f).coerceAtLeast(0.0f)

            if (inAlley) {
                val biome = level.getBiome(player.blockPosition())
                val isOuterIslands = biome.`is`(ALLEY_ISLANDS_KEY)
                val targetR = if (isOuterIslands) 0.05f else 0.46f
                val targetG = if (isOuterIslands) 0.04f else 0.56f
                val targetB = if (isOuterIslands) 0.11f else 0.78f
                curR += (targetR - curR) * 0.06f
                curG += (targetG - curG) * 0.06f
                curB += (targetB - curB) * 0.06f
            }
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
            event.red = curR
            event.green = curG
            event.blue = curB
        }

        @SubscribeEvent
        fun onScreenOpeningInAlleyPortal(event: ScreenEvent.Opening) {
            val screen = event.newScreen ?: return
            if (screen is net.minecraft.client.gui.screens.PauseScreen || screen is ReceivingLevelScreen) return
            val mc = Minecraft.getInstance()
            val player = mc.player ?: return
            val level = mc.level ?: return
            val inPortal = net.minecraft.core.BlockPos.betweenClosedStream(player.boundingBox.deflate(0.001)).anyMatch { pos ->
                level.getBlockState(pos).`is`(ModBlocks.ALLEY_PORTAL.get())
            }
            if (inPortal) {
                event.isCanceled = true
            }
        }

        @SubscribeEvent
        fun onRenderGui(event: RenderGuiEvent.Post) {
            val mc = Minecraft.getInstance()
            val player = mc.player ?: return
            val level = mc.level ?: return
            if (portalIntensity <= 0.005f) return
            val alpha = (portalIntensity * portalIntensity * 0.64f + 0.28f).coerceIn(0.0f, 0.92f)
            val gui = event.guiGraphics
            RenderSystem.disableDepthTest(); RenderSystem.depthMask(false); RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc()
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha)
            val sprite = mc.blockRenderer.blockModelShaper.getParticleIcon(ModBlocks.ALLEY_PORTAL.get().defaultBlockState())
            gui.blit(0, 0, 0, gui.guiWidth(), gui.guiHeight(), sprite)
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
            val sprite = mc.blockRenderer.blockModelShaper.getParticleIcon(ModBlocks.ALLEY_PORTAL.get().defaultBlockState())
            gui.blit(0, 0, 0, gui.guiWidth(), gui.guiHeight(), sprite)
            RenderSystem.depthMask(true); RenderSystem.enableDepthTest()
            gui.drawCenteredString(mc.font, Component.translatable("multiplayer.downloadingTerrain"), gui.guiWidth() / 2, gui.guiHeight() / 2 - 50, 0xFFFFFF)
        }
    }
}
