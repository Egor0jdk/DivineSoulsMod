package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.EternitySlashEntity

/** EternitySlashRenderer — Рендерер — Пронзающий энергетический серп Двуручного меча Вечности */
class EternitySlashRenderer(context: EntityRendererProvider.Context) : EntityRenderer<EternitySlashEntity>(context) {
    companion object {
        private val TEXTURE = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/eternity_slash.png")
    }

    override fun getTextureLocation(entity: EternitySlashEntity): ResourceLocation = TEXTURE

    override fun render(entity: EternitySlashEntity, entityYaw: Float, partialTick: Float, poseStack: PoseStack, buffer: MultiBufferSource, packedLight: Int) {
        poseStack.pushPose()
        poseStack.translate(0.0, 0.25, 0.0)
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, entity.yRotO, entity.yRot) - 90.0f))
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, entity.xRotO, entity.xRot)))

        val consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE))
        val entry = poseStack.last()
        val halfLen = 0.85f
        val halfWidth = 1.25f

        consumer.addVertex(entry, -halfLen, 0.0f, -halfWidth).setColor(255, 255, 255, 240).setUv(0.0f, 0.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 1.0f, 0.0f)
        consumer.addVertex(entry, -halfLen, 0.0f, halfWidth).setColor(255, 255, 255, 240).setUv(0.0f, 1.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 1.0f, 0.0f)
        consumer.addVertex(entry, halfLen, 0.0f, halfWidth).setColor(255, 255, 255, 240).setUv(1.0f, 1.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 1.0f, 0.0f)
        consumer.addVertex(entry, halfLen, 0.0f, -halfWidth).setColor(255, 255, 255, 240).setUv(1.0f, 0.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 1.0f, 0.0f)

        poseStack.popPose()
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight)
    }
}
