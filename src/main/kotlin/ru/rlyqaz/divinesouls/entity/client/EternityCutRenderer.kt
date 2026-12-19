package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.EternityCutEntity

/** EternityCutRenderer — Рендерер — Пространственный разрез Двуручного меча Вечности */
class EternityCutRenderer(context: EntityRendererProvider.Context) : EntityRenderer<EternityCutEntity>(context) {
    companion object {
        private val TEXTURE = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/eternity_cut.png")
    }

    override fun getTextureLocation(entity: EternityCutEntity): ResourceLocation = TEXTURE

    override fun render(entity: EternityCutEntity, entityYaw: Float, partialTick: Float, poseStack: PoseStack, buffer: MultiBufferSource, packedLight: Int) {
        val progress = ((entity.tickCount + partialTick) / EternityCutEntity.MAX_LIFE.toFloat()).coerceIn(0.0f, 1.0f)
        val alpha = ((1.0f - progress * progress) * 255.0f).toInt().coerceIn(0, 255)
        if (alpha < 5) return

        poseStack.pushPose()
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation())
        poseStack.translate(0.0, 0.0, 0.18)
        poseStack.mulPose(Axis.ZP.rotationDegrees(entity.cutAngle))

        val scale = 0.85f + progress * 0.45f
        val consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE))
        val entry = poseStack.last()

        consumer.addVertex(entry, -scale, -scale, 0.0f).setColor(255, 255, 255, alpha).setUv(0.0f, 1.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 0.0f, 1.0f)
        consumer.addVertex(entry, scale, -scale, 0.0f).setColor(255, 255, 255, alpha).setUv(1.0f, 1.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 0.0f, 1.0f)
        consumer.addVertex(entry, scale, scale, 0.0f).setColor(255, 255, 255, alpha).setUv(1.0f, 0.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 0.0f, 1.0f)
        consumer.addVertex(entry, -scale, scale, 0.0f).setColor(255, 255, 255, alpha).setUv(0.0f, 0.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 0.0f, 1.0f)

        poseStack.popPose()
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight)
    }
}
