package ru.rlyqaz.divinesouls.client

import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent
import net.neoforged.neoforge.client.gui.VanillaGuiLayers
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity
import kotlin.math.abs
import kotlin.math.sin

/** OphanimAuraOverlay — Холодное приглушение цветов мира, давящая виньетка и мягкие помехи рядом с Первозданным Офанимом */
@net.neoforged.fml.common.EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.GAME, value = [net.neoforged.api.distmarker.Dist.CLIENT])
object OphanimAuraOverlay {

    private const val TEX_W = 256
    private const val TEX_H = 144

    private var smoothIntensity: Float = 0.0f
    private var cachedTargetIntensity: Float = 0.0f
    private var lastScanTick: Long = -1L
    private var lastBakedTick: Long = -1L

    private var dynamicTex: DynamicTexture? = null
    private var dynamicTexLoc: ResourceLocation? = null
    private var activeHumSound: OphanimHumSoundInstance? = null

    @net.neoforged.bus.api.SubscribeEvent
    fun onClientLogout(@Suppress("UNUSED_PARAMETER") event: net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut) {
        smoothIntensity = 0.0f
        cachedTargetIntensity = 0.0f
        lastScanTick = -1L
        activeHumSound?.let { net.minecraft.client.Minecraft.getInstance().soundManager.stop(it) }
        activeHumSound = null
    }

    fun registerGuiLayer(event: RegisterGuiLayersEvent) {
        event.registerAbove(
            VanillaGuiLayers.CAMERA_OVERLAYS,
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "ophanim_interference"),
            ::render
        )
    }

    private fun hash32(seed: Int): Int {
        var x = seed
        x = x xor (x ushr 16)
        x *= -2048144789
        x = x xor (x ushr 13)
        x *= -1028477387
        x = x xor (x ushr 16)
        return x
    }

    private fun ensureTexture(): ResourceLocation {
        val existing = dynamicTexLoc
        if (existing != null && dynamicTex != null) return existing
        val tex = DynamicTexture(NativeImage(TEX_W, TEX_H, false))
        val loc = Minecraft.getInstance().textureManager.register("divinesouls_ophanim_noise", tex)
        dynamicTex = tex
        dynamicTexLoc = loc
        return loc
    }

    private fun bakeNoiseFrame(gt: Long, intensity: Float) {
        val texLoc = ensureTexture()
        val tex = dynamicTex ?: return
        val img = tex.pixels ?: return
        if (gt == lastBakedTick) return
        lastBakedTick = gt

        val tickSeed = hash32((gt * 977L).toInt())
        val scanPhase = (gt % 2L).toInt()
        // Базовое холодное приглушение и углубление теней мира по всему экрану
        val baseTintAlpha = (48.0f * intensity).toInt().coerceIn(0, 68)

        for (y in 0 until TEX_H) {
            val ny = (y.toFloat() / (TEX_H - 1).toFloat()) * 2.0f - 1.0f
            val absY = abs(ny)
            val isScanline = (y and 1) == scanPhase

            val rowHash = hash32(tickSeed xor (y * 374761393))
            val isGlitchRow = ((rowHash and 63) == 0)
            val glitchStart = ((rowHash ushr 8) and 0xFF)
            val glitchLen = 28 + ((rowHash ushr 16) and 0x7F)
            val glitchLight = ((rowHash ushr 24) and 1) == 0

            for (x in 0 until TEX_W) {
                val nx = (x.toFloat() / (TEX_W - 1).toFloat()) * 2.0f - 1.0f
                val absX = abs(nx)

                val radial = kotlin.math.sqrt((nx * nx * 0.65f + ny * ny * 0.85f).coerceAtMost(2.0f))
                val vigRaw = ((radial - 0.50f) / 0.70f).coerceIn(0.0f, 1.0f)
                val vigAlpha = (baseTintAlpha + vigRaw * vigRaw * 175.0f * intensity).toInt().coerceIn(0, 215)

                val pHash = hash32(tickSeed xor (x * 73856093) xor (y * 19349663))
                val roll = (pHash ushr 8) and 0xFF
                val noiseThreshold = (46 + intensity * 62).toInt()

                var r = 10
                var g = 9
                var b = 16
                var a = vigAlpha

                if (isGlitchRow && x in glitchStart..(glitchStart + glitchLen)) {
                    val gAlpha = (46.0f * intensity).toInt().coerceIn(0, 68)
                    if (gAlpha > a) a = gAlpha
                    if (glitchLight) {
                        r = 228; g = 228; b = 231
                    } else {
                        r = 9; g = 9; b = 11
                    }
                } else if (roll < (noiseThreshold * (0.35f + radial * 0.65f)).toInt()) {
                    val isLightNoise = ((pHash and 1) == 0)
                    val centerFade = (radial * radial).coerceIn(0.14f, 1.0f)
                    val nAlpha = ((16.0f + ((pHash ushr 16) and 0x3F) * 0.75f) * centerFade * intensity).toInt().coerceIn(0, 82)
                    if (nAlpha > a) a = nAlpha
                    if (isLightNoise) {
                        r = 228; g = 228; b = 231
                    } else {
                        r = 9; g = 9; b = 11
                    }
                } else if (isScanline && intensity > 0.25f) {
                    val sAlpha = (baseTintAlpha + 14.0f * intensity).toInt().coerceIn(0, 82)
                    if (sAlpha > a) a = sAlpha
                    r = 6; g = 5; b = 10
                }

                val abgr = (a shl 24) or (b shl 16) or (g shl 8) or r
                img.setPixelRGBA(x, y, abgr)
            }
        }
        tex.upload()
        RenderSystem.setShaderTexture(0, texLoc)
    }

    private fun render(guiGraphics: GuiGraphics, @Suppress("UNUSED_PARAMETER") deltaTracker: DeltaTracker) {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        val level = mc.level ?: return
        if (mc.options.hideGui) return

        val gt = level.gameTime
        if (gt != lastScanTick && gt % 5L == 0L) {
            lastScanTick = gt
            val nearby = level.getEntitiesOfClass(
                PrimordialOphanimEntity::class.java,
                player.boundingBox.inflate(60.0)
            ) { it.isAlive && it.customDeathTicks == 0 }

            val nearest = nearby.minByOrNull { it.distanceToSqr(player) }
            if (nearest != null) {
                val dist = kotlin.math.sqrt(nearest.distanceToSqr(player)).toFloat()
                val distFactor = (1.0f - (dist / 60.0f)).coerceIn(0.25f, 1.0f)
                val phaseBoost = when (nearest.phase) {
                    3 -> 1.25f
                    2 -> 1.10f
                    else -> 0.95f
                }
                cachedTargetIntensity = (distFactor * phaseBoost).coerceIn(0.0f, 1.0f)
            } else {
                cachedTargetIntensity = 0.0f
            }
        }

        smoothIntensity = Mth.lerp(0.08f, smoothIntensity, cachedTargetIntensity)
        updateHumSound(mc, smoothIntensity)
        if (smoothIntensity < 0.01f) return

        val pulse = 0.92f + 0.08f * sin((gt + deltaTracker.getGameTimeDeltaPartialTick(true)) * 0.25f)
        val effectiveIntensity = (smoothIntensity * pulse).coerceIn(0.0f, 1.0f)

        bakeNoiseFrame(gt, effectiveIntensity)
        val texLoc = dynamicTexLoc ?: return

        val w = guiGraphics.guiWidth()
        val h = guiGraphics.guiHeight()
        RenderSystem.enableBlend()
        guiGraphics.blit(texLoc, 0, 0, w, h, 0.0f, 0.0f, TEX_W, TEX_H, TEX_W, TEX_H)
        RenderSystem.disableBlend()
    }

    private fun updateHumSound(mc: Minecraft, intensity: Float) {
        val current = activeHumSound
        if (intensity > 0.015f) {
            if (current == null || current.isStopped) {
                val inst = OphanimHumSoundInstance()
                inst.targetVolume = (intensity * 0.45f).coerceIn(0.01f, 0.45f)
                mc.soundManager.play(inst)
                activeHumSound = inst
            } else {
                current.targetVolume = (intensity * 0.45f).coerceIn(0.01f, 0.45f)
            }
        } else if (current != null) {
            current.targetVolume = 0.0f
            if (current.isStopped) {
                activeHumSound = null
            }
        }
    }

    private class OphanimHumSoundInstance :
        net.minecraft.client.resources.sounds.AbstractTickableSoundInstance(
            ru.rlyqaz.divinesouls.sound.ModSounds.OPHANIM_HUM.get(),
            net.minecraft.sounds.SoundSource.HOSTILE,
            net.minecraft.client.resources.sounds.SoundInstance.createUnseededRandom()
        ) {
        var targetVolume: Float = 0.0f

        init {
            this.looping = true
            this.delay = 0
            this.volume = 0.02f
            this.pitch = 1.0f
            this.relative = true
            this.attenuation = net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE
        }

        override fun tick() {
            val mc = Minecraft.getInstance()
            if (mc.level == null || mc.player == null) {
                stop()
                return
            }
            volume += (targetVolume - volume) * 0.12f
            if (targetVolume <= 0.005f && volume < 0.015f) {
                stop()
            }
        }
    }
}
