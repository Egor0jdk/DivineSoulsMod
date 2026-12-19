package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.math.Axis
import net.minecraft.client.renderer.LightTexture
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.culling.Frustum
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import org.joml.Matrix4f
import ru.rlyqaz.divinesouls.entity.custom.DreamBeamEntity

/** DreamBeamRenderer — Рендерер — Столп сновидений (атака Сновидца) */
class DreamBeamRenderer(context: EntityRendererProvider.Context) :
    EntityRenderer<DreamBeamEntity>(context) {

    companion object {
        private val TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png")
    }

    override fun shouldRender(entity: DreamBeamEntity, frustum: Frustum, camX: Double, camY: Double, camZ: Double): Boolean = true

    override fun render(
        entity: DreamBeamEntity,
        entityYaw: Float,
        partialTicks: Float,
        poseStack: PoseStack,
        buffer: MultiBufferSource,
        packedLight: Int
    ) {
        val age = entity.tickCount + partialTicks
        val erupted = entity.isErupted()

        val innerR: Float
        val outerR: Float
        val alphaInner: Int
        val alphaOuter: Int
        val height = 96.0f

        if (!erupted) {
            val pulse = 0.14f + Mth.sin(age * 0.45f) * 0.04f
            innerR = pulse
            outerR = pulse * 1.9f
            alphaInner = 190
            alphaOuter = 85
        } else {
            val fade = (entity.getTelegraphTicks() / 10.0f).coerceIn(0.15f, 1.0f)
            innerR = 0.85f * fade
            outerR = 1.45f * fade
            alphaInner = (255 * fade).toInt().coerceIn(0, 255)
            alphaOuter = (135 * fade).toInt().coerceIn(0, 255)
        }

        val vScroll = -(age * (if (erupted) 0.14f else 0.05f))
        val vTop = vScroll
        val vBottom = vScroll + height * 0.35f

        poseStack.pushPose()
        poseStack.mulPose(Axis.YP.rotationDegrees(age * (if (erupted) 9.0f else 3.5f)))

        val consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE))
        val mat = poseStack.last().pose()

        // Яркое фиолетово-лазурное ядро (216, 180, 254) и внешняя аура (126, 34, 206)
        renderPrism(consumer, mat, innerR, height, vTop, vBottom, 216, 180, 254, alphaInner)
        poseStack.mulPose(Axis.YP.rotationDegrees(45.0f))
        renderPrism(consumer, mat, outerR, height, vTop * 0.8f, vBottom * 0.8f, 126, 34, 206, alphaOuter)

        poseStack.popPose()
    }

    private fun renderPrism(
        c: VertexConsumer, m: Matrix4f, r: Float, h: Float,
        vTop: Float, vBot: Float, red: Int, green: Int, blue: Int, alpha: Int
    ) {
        quad(c, m, -r, 0.0f, -r,  r, 0.0f, -r,  r, h, -r, -r, h, -r, vTop, vBot, red, green, blue, alpha)
        quad(c, m,  r, 0.0f,  r, -r, 0.0f,  r, -r, h,  r,  r, h,  r, vTop, vBot, red, green, blue, alpha)
        quad(c, m, -r, 0.0f,  r, -r, 0.0f, -r, -r, h, -r, -r, h,  r, vTop, vBot, red, green, blue, alpha)
        quad(c, m,  r, 0.0f, -r,  r, 0.0f,  r,  r, h,  r,  r, h, -r, vTop, vBot, red, green, blue, alpha)
    }

    private fun quad(
        c: VertexConsumer, m: Matrix4f,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        vTop: Float, vBot: Float, red: Int, green: Int, blue: Int, alpha: Int
    ) {
        vertex(c, m, x1, y1, z1, 0.0f, vBot, red, green, blue, alpha)
        vertex(c, m, x2, y2, z2, 1.0f, vBot, red, green, blue, alpha)
        vertex(c, m, x3, y3, z3, 1.0f, vTop, red, green, blue, alpha)
        vertex(c, m, x4, y4, z4, 0.0f, vTop, red, green, blue, alpha)
    }

    private fun vertex(c: VertexConsumer, m: Matrix4f, x: Float, y: Float, z: Float, u: Float, v: Float, r: Int, g: Int, b: Int, a: Int) {
        c.addVertex(m, x, y, z)
            .setColor(r, g, b, a)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT)
            .setNormal(0.0f, 1.0f, 0.0f)
    }

    override fun getTextureLocation(entity: DreamBeamEntity): ResourceLocation = TEXTURE
}
