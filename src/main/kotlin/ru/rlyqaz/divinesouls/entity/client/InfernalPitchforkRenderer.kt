package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.ItemRenderer
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.InfernalPitchforkEntity

/** InfernalPitchforkRenderer — 3D-рендерер брошенных Адских вил с кастомной моделью */
class InfernalPitchforkRenderer(context: EntityRendererProvider.Context) : EntityRenderer<InfernalPitchforkEntity>(context) {

    companion object {
        private val TEXTURE = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/infernal_pitchfork.png")
    }

    private val model = InfernalPitchforkModel(context.bakeLayer(InfernalPitchforkModel.LAYER_LOCATION))

    override fun render(entity: InfernalPitchforkEntity, entityYaw: Float, partialTicks: Float, poseStack: PoseStack, buffer: MultiBufferSource, packedLight: Int) {
        poseStack.pushPose()
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.yRot) - 90.0f))
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTicks, entity.xRotO, entity.xRot) + 90.0f))
        val consumer = ItemRenderer.getFoilBufferDirect(buffer, model.renderType(getTextureLocation(entity)), false, entity.isFoil())
        model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY)
        poseStack.popPose()
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight)
    }

    override fun getTextureLocation(entity: InfernalPitchforkEntity): ResourceLocation = TEXTURE
}
