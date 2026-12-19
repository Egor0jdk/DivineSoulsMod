package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.LightTexture
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import org.joml.Matrix4f
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.NightmareOrbEntity

/** NightmareOrbRenderer — Рендерер — Самонаводящаяся сфера кошмара */
class NightmareOrbRenderer(context: EntityRendererProvider.Context) :
    EntityRenderer<NightmareOrbEntity>(context) {

    companion object {
        private val TEXTURE = ResourceLocation.fromNamespaceAndPath(
            DivineSoulsMod.MOD_ID,
            "textures/entity/nightmare_orb.png"
        )
    }

    override fun render(
        entity: NightmareOrbEntity,
        entityYaw: Float,
        partialTicks: Float,
        poseStack: PoseStack,
        buffer: MultiBufferSource,
        packedLight: Int
    ) {
        poseStack.pushPose()
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation())
        poseStack.scale(0.6f, 0.6f, 0.6f)
        val consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE))
        val matrix = poseStack.last().pose()
        addVertex(consumer, matrix, -0.5f, -0.5f, 0.0f, 1.0f)
        addVertex(consumer, matrix, 0.5f, -0.5f, 1.0f, 1.0f)
        addVertex(consumer, matrix, 0.5f, 0.5f, 1.0f, 0.0f)
        addVertex(consumer, matrix, -0.5f, 0.5f, 0.0f, 0.0f)
        poseStack.popPose()
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight)
    }

    private fun addVertex(c: VertexConsumer, m: Matrix4f, x: Float, y: Float, u: Float, v: Float) {
        c.addVertex(m, x, y, 0.0f)
            .setColor(255, 255, 255, 255)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT)
            .setNormal(0.0f, 1.0f, 0.0f)
    }

    override fun getTextureLocation(entity: NightmareOrbEntity): ResourceLocation = TEXTURE
}
