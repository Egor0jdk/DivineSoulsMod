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
import ru.rlyqaz.divinesouls.block.custom.InsomniaPortalBlock

/** InsomniaClientEffects — Клиентский туман и визуальные эффекты портала Инсомнии */
object InsomniaClientEffects {
    private val PORTAL_TEXTURE = ResourceLocation.fromNamespaceAndPath(
        DivineSoulsMod.MOD_ID,
        "textures/block/insomnia_portal.png"
    )

    private val DEAD_GLOOM_KEY: ResourceKey<Biome> = ResourceKey.create(
        Registries.BIOME,
        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "dead_gloom")
    )
    private val TWILIGHT_ALLEY_KEY: ResourceKey<Biome> = ResourceKey.create(
        Registries.BIOME,
        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "twilight_alley")
    )

    @Volatile private var curR = 0.24f
    @Volatile private var curG = 0.16f
    @Volatile private var curB = 0.34f
    @Volatile private var curNear = 42.0f
    @Volatile private var curFar = 175.0f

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
                    return Vec3(curR.toDouble(), curG.toDouble(), curB.toDouble())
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
        private var portalIntensity = 0.0f

        @SubscribeEvent
        fun onClientLogout(@Suppress("UNUSED_PARAMETER") event: ClientPlayerNetworkEvent.LoggingOut) {
            insomniaTransitionActive = false
            curR = 0.24f
            curG = 0.16f
            curB = 0.34f
            curNear = 42.0f
            curFar = 175.0f
        }

        @SubscribeEvent
        fun onClientTick(@Suppress("UNUSED_PARAMETER") event: ClientTickEvent.Post) {
            val mc = Minecraft.getInstance()
            val player = mc.player
            val level = mc.level
            if (player != null && level != null) {
                val inInsomnia = level.dimension() == InsomniaPortalBlock.INSOMNIA_KEY
                val insidePortal = net.minecraft.core.BlockPos.betweenClosedStream(player.boundingBox.deflate(0.001)).anyMatch { level.getBlockState(it).`is`(ModBlocks.INSOMNIA_PORTAL.get()) }
                if (insidePortal && mc.screen != null && mc.screen !is net.minecraft.client.gui.screens.PauseScreen && mc.screen !is ReceivingLevelScreen) {
                    mc.setScreen(null)
                }
                if (inInsomnia || insidePortal) {
                    insomniaTransitionActive = true
                } else if (mc.screen == null) {
                    insomniaTransitionActive = false
                }
                portalIntensity = if (insidePortal) (portalIntensity + 0.0125f).coerceAtMost(1.0f) else (portalIntensity - 0.05f).coerceAtLeast(0.0f)

                if (inInsomnia) {
                    val biome = level.getBiome(player.blockPosition())
                    val targetR: Float
                    val targetG: Float
                    val targetB: Float
                    val targetNear: Float
                    val targetFar: Float

                    when {
                        biome.`is`(DEAD_GLOOM_KEY) -> {
                            targetR = 0.08f
                            targetG = 0.07f
                            targetB = 0.11f
                            targetNear = 22.0f
                            targetFar = 102.0f
                        }
                        biome.`is`(TWILIGHT_ALLEY_KEY) -> {
                            targetR = 0.29f
                            targetG = 0.10f
                            targetB = 0.18f
                            targetNear = 48.0f
                            targetFar = 185.0f
                        }
                        else -> {
                            targetR = 0.24f
                            targetG = 0.16f
                            targetB = 0.34f
                            targetNear = 42.0f
                            targetFar = 175.0f
                        }
                    }

                    val blend = 0.06f
                    curR += (targetR - curR) * blend
                    curG += (targetG - curG) * blend
                    curB += (targetB - curB) * blend
                    curNear += (targetNear - curNear) * blend
                    curFar += (targetFar - curFar) * blend
                }
            }
        }

        @SubscribeEvent
        fun onRenderFog(event: ViewportEvent.RenderFog) {
            val level = Minecraft.getInstance().level ?: return
            if (level.dimension() != InsomniaPortalBlock.INSOMNIA_KEY) return
            if (event.mode != FogRenderer.FogMode.FOG_TERRAIN && event.mode != FogRenderer.FogMode.FOG_SKY) return
            event.nearPlaneDistance = curNear
            event.farPlaneDistance = curFar
            event.isCanceled = true
        }

        @SubscribeEvent
        fun onComputeFogColor(event: ViewportEvent.ComputeFogColor) {
            val level = Minecraft.getInstance().level ?: return
            if (level.dimension() != InsomniaPortalBlock.INSOMNIA_KEY) return
            event.red = curR
            event.green = curG
            event.blue = curB
        }

        @SubscribeEvent
        fun onScreenOpeningInInsomniaPortal(event: ScreenEvent.Opening) {
            val screen = event.newScreen ?: return
            if (screen is net.minecraft.client.gui.screens.PauseScreen || screen is ReceivingLevelScreen) return
            val mc = Minecraft.getInstance()
            val player = mc.player ?: return
            val level = mc.level ?: return
            val insidePortal = net.minecraft.core.BlockPos.betweenClosedStream(player.boundingBox.deflate(0.001)).anyMatch { level.getBlockState(it).`is`(ModBlocks.INSOMNIA_PORTAL.get()) }
            if (insidePortal) {
                event.isCanceled = true
            }
        }

        @SubscribeEvent
        fun onRenderGuiPost(event: RenderGuiEvent.Post) {
            val mc = Minecraft.getInstance()
            val player = mc.player ?: return
            val level = mc.level ?: return
            if (portalIntensity <= 0.005f) return
            val alpha = (portalIntensity * portalIntensity * 0.64f + 0.28f).coerceIn(0.0f, 0.92f)
            val guiGraphics = event.guiGraphics
            val width = guiGraphics.guiWidth()
            val height = guiGraphics.guiHeight()
            RenderSystem.disableDepthTest()
            RenderSystem.depthMask(false)
            RenderSystem.enableBlend()
            RenderSystem.defaultBlendFunc()
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha)
            val sprite = mc.blockRenderer.blockModelShaper.getParticleIcon(ModBlocks.INSOMNIA_PORTAL.get().defaultBlockState())
            guiGraphics.blit(0, 0, 0, width, height, sprite)
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f)
            RenderSystem.disableBlend()
            RenderSystem.depthMask(true)
            RenderSystem.enableDepthTest()
        }

        @SubscribeEvent
        fun onReceivingLevelRenderPost(event: ScreenEvent.Render.Post) {
            if (event.screen !is ReceivingLevelScreen) return
            val mc = Minecraft.getInstance()
            val level = mc.level
            if (AlleyClientEffects.alleyTransitionActive || level?.dimension() == ru.rlyqaz.divinesouls.block.custom.AlleyPortalBlock.THE_ALLEY_KEY) return
            val isInsomniaScreen = insomniaTransitionActive || level?.dimension() == InsomniaPortalBlock.INSOMNIA_KEY
            if (!isInsomniaScreen) return
            val gui = event.guiGraphics
            val width = gui.guiWidth()
            val height = gui.guiHeight()
            RenderSystem.disableDepthTest()
            RenderSystem.depthMask(false)
            gui.setColor(0.75f, 0.55f, 0.95f, 1.0f)
            val sprite = mc.blockRenderer.blockModelShaper.getParticleIcon(ModBlocks.INSOMNIA_PORTAL.get().defaultBlockState())
            gui.blit(0, 0, 0, width, height, sprite)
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
