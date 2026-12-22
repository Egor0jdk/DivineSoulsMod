package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.LightTexture
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.culling.Frustum
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import ru.rlyqaz.divinesouls.entity.custom.OneiriteBoltEntity

/** OneiriteBoltRenderer — Рендерер — Самонаводящийся астральный луч Посоха Онейрита */
class OneiriteBoltRenderer(context: EntityRendererProvider.Context) :
    EntityRenderer<OneiriteBoltEntity>(context) {

    companion object {
        private val TEXTURE = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/oneirite_bolt.png")
    }

    override fun shouldRender(entity: OneiriteBoltEntity, frustum: Frustum, camX: Double, camY: Double, camZ: Double): Boolean = true

    override fun render(
        entity: OneiriteBoltEntity,
        entityYaw: Float,
        partialTicks: Float,
        poseStack: PoseStack,
        buffer: MultiBufferSource,
        packedLight: Int
    ) {
        val headPos = Vec3(
            Mth.lerp(partialTicks.toDouble(), entity.xo, entity.x),
            Mth.lerp(partialTicks.toDouble(), entity.yo, entity.y),
            Mth.lerp(partialTicks.toDouble(), entity.zo, entity.z)
        )
        val explosive = entity.isExplosiveBolt()
        val rCol = if (explosive) 232 else 186
        val gCol = if (explosive) 121 else 230
        val bCol = 255

        val consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE))
        val mat = poseStack.last().pose()

        // 1. Яркая светящаяся голова снаряда (видна с самого первого тика!)
        poseStack.pushPose()
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation())
        val headMat = poseStack.last().pose()
        val hr = if (explosive) 0.28f else 0.21f
        vtx(consumer, headMat, Vec3((-hr).toDouble(), (-hr).toDouble(), 0.0), 0.0f, 1.0f, 255, 255, 255, 255)
        vtx(consumer, headMat, Vec3(hr.toDouble(), (-hr).toDouble(), 0.0), 1.0f, 1.0f, 255, 255, 255, 255)
        vtx(consumer, headMat, Vec3(hr.toDouble(), hr.toDouble(), 0.0), 1.0f, 0.0f, 255, 255, 255, 255)
        vtx(consumer, headMat, Vec3((-hr).toDouble(), hr.toDouble(), 0.0), 0.0f, 0.0f, 255, 255, 255, 255)
        poseStack.popPose()

        // 2. Плавный градиентный шлейф за снарядом
        val points = ArrayList<Vec3>(entity.trailHistory.size + 1)
        points.add(headPos)
        points.addAll(entity.trailHistory)
        if (points.size < 2) return

        val camPos = Minecraft.getInstance().gameRenderer.mainCamera.position
        val total = (points.size - 1).toFloat()

        for (i in 0 until points.size - 1) {
            val t0 = i.toFloat() / total
            val t1 = (i + 1).toFloat() / total
            val alpha0 = ((1.0f - t0) * (1.0f - t0) * 245.0f).toInt().coerceIn(0, 255)
            val alpha1 = ((1.0f - t1) * (1.0f - t1) * 245.0f).toInt().coerceIn(0, 255)
            if (alpha0 <= 2 && alpha1 <= 2) break

            val w0 = (if (explosive) 0.24f else 0.17f) * (1.0f - t0 * 0.85f)
            val w1 = (if (explosive) 0.24f else 0.17f) * (1.0f - t1 * 0.85f)

            val p0 = points[i].subtract(headPos)
            val p1 = points[i + 1].subtract(headPos)
            val seg = p1.subtract(p0)
            if (seg.lengthSqr() < 1e-6) continue

            val toCam = camPos.subtract(points[i])
            val side = seg.cross(toCam).let {
                if (it.lengthSqr() > 1e-6) it.normalize() else Vec3(0.0, 1.0, 0.0)
            }

            val a0 = p0.add(side.scale(w0.toDouble()))
            val b0 = p0.subtract(side.scale(w0.toDouble()))
            val a1 = p1.add(side.scale(w1.toDouble()))
            val b1 = p1.subtract(side.scale(w1.toDouble()))

            vtx(consumer, mat, a0, 0.0f, t0, rCol, gCol, bCol, alpha0)
            vtx(consumer, mat, b0, 1.0f, t0, rCol, gCol, bCol, alpha0)
            vtx(consumer, mat, b1, 1.0f, t1, rCol, gCol, bCol, alpha1)
            vtx(consumer, mat, a1, 0.0f, t1, rCol, gCol, bCol, alpha1)
        }
    }

    private fun vtx(c: VertexConsumer, m: Matrix4f, p: Vec3, u: Float, v: Float, r: Int, g: Int, b: Int, a: Int) {
        c.addVertex(m, p.x.toFloat(), p.y.toFloat(), p.z.toFloat())
            .setColor(r, g, b, a)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT)
            .setNormal(0.0f, 1.0f, 0.0f)
    }

    override fun getTextureLocation(entity: OneiriteBoltEntity): ResourceLocation = TEXTURE
}
