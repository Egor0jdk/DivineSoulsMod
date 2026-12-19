package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.culling.Frustum
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.entity.custom.CelestialPillarEntity

/** CelestialPillarRenderer — Рендерер — Небесный луч (атака Первозданного Офанима) */
class CelestialPillarRenderer(context: EntityRendererProvider.Context) : EntityRenderer<CelestialPillarEntity>(context) {
    companion object {
        private val BEAM_TEX = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png")
    }

    override fun getTextureLocation(entity: CelestialPillarEntity): ResourceLocation = BEAM_TEX

    override fun shouldRender(entity: CelestialPillarEntity, frustum: Frustum, camX: Double, camY: Double, camZ: Double): Boolean = true

    override fun render(entity: CelestialPillarEntity, entityYaw: Float, partialTick: Float, poseStack: PoseStack, buffer: MultiBufferSource, packedLight: Int) {
        val age = entity.pillarAge + partialTick
        val isStrike = age >= 18.0f

        val radius = if (!isStrike) {
            0.12f + (age / 18.0f) * 0.14f
        } else {
            val strikeT = ((age - 18.0f) / 9.0f).coerceIn(0.0f, 1.0f)
            1.35f * (1.0f - strikeT * 0.65f)
        }
        val alpha = if (!isStrike) {
            130 + ((age / 18.0f) * 80.0f).toInt()
        } else {
            val strikeT = ((age - 18.0f) / 9.0f).coerceIn(0.0f, 1.0f)
            (250.0f * (1.0f - strikeT)).toInt().coerceIn(0, 255)
        }

        val rCol = if (isStrike) 255 else 253
        val gCol = if (isStrike) 255 else 224
        val bCol = if (isStrike) 255 else 71
        val height = 36.0f
        val vScroll = -age * 0.22f

        poseStack.pushPose()
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 14.0f))

        val consumer = buffer.getBuffer(RenderType.beaconBeam(BEAM_TEX, true))
        val entry = poseStack.last()

        fun side(x1: Float, z1: Float, x2: Float, z2: Float) {
            consumer.addVertex(entry, x1, -18.0f, z1).setColor(rCol, gCol, bCol, alpha).setUv(0.0f, vScroll).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 1.0f, 0.0f)
            consumer.addVertex(entry, x1, height, z1).setColor(rCol, gCol, bCol, 0).setUv(0.0f, vScroll + 12.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 1.0f, 0.0f)
            consumer.addVertex(entry, x2, height, z2).setColor(rCol, gCol, bCol, 0).setUv(1.0f, vScroll + 12.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 1.0f, 0.0f)
            consumer.addVertex(entry, x2, -18.0f, z2).setColor(rCol, gCol, bCol, alpha).setUv(1.0f, vScroll).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 1.0f, 0.0f)
        }

        side(-radius, -radius, radius, -radius)
        side(radius, -radius, radius, radius)
        side(radius, radius, -radius, radius)
        side(-radius, radius, -radius, -radius)
        poseStack.popPose()
    }
}
