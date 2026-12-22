package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.math.Axis
import net.minecraft.client.model.EntityModel
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.model.geom.PartPose
import net.minecraft.client.model.geom.builders.CubeDeformation
import net.minecraft.client.model.geom.builders.CubeListBuilder
import net.minecraft.client.model.geom.builders.LayerDefinition
import net.minecraft.client.model.geom.builders.MeshDefinition
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import net.minecraft.util.RandomSource
import org.joml.Quaternionf
import org.joml.Vector3f
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity

/** PrimordialOphanimRenderer — Рендерер — Первозданный Офаним (финальный босс Финальной Аллеи) */
class PrimordialOphanimRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<PrimordialOphanimEntity, PrimordialOphanimRenderer.OphanimModel>(context, OphanimModel(), 1.1f) {

    companion object {
        private val TEXTURE = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/primordial_ophanim.png")
        private val EYE_TEXTURE = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/ophanim_eye.png")
    }

    override fun getTextureLocation(entity: PrimordialOphanimEntity): ResourceLocation = TEXTURE

    // Отключаем ванильное заваливание на бок при смерти!
    override fun getFlipDegrees(entity: PrimordialOphanimEntity): Float = 0.0f

    override fun render(entity: PrimordialOphanimEntity, entityYaw: Float, partialTick: Float, poseStack: PoseStack, buffer: MultiBufferSource, packedLight: Int) {
        val deathProg = if (entity.customDeathTicks != 0) ((entity.customDeathTicks + partialTick) / 100.0f).coerceIn(0.0f, 1.0f) else 0.0f
        val bob = if (deathProg > 0.0f) (deathProg * 1.4f) else (Mth.sin((entity.tickCount + partialTick) * 0.11f) * 0.14f)

        super.render(entity, entityYaw, partialTick, poseStack, buffer, 0xF000F0)

        // Лучи вознесения в стиле Эндер-дракона во время смерти
        if (deathProg > 0.0f) {
            renderAscensionRays(poseStack, buffer, deathProg)
        }

        // Всевидящее Око строго в центре колец (схлопывается в точку при смерти)
        val eyeScale = (0.78f * (1.0f - deathProg * 0.94f)).coerceAtLeast(0.04f)
        poseStack.pushPose()
        poseStack.translate(0.0, 1.75 + bob, 0.0)
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation())
        val consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(EYE_TEXTURE))
        val entry = poseStack.last()
        consumer.addVertex(entry, -eyeScale, -eyeScale, 0.0f).setColor(255, 255, 255, 255).setUv(0.0f, 1.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 0.0f, 1.0f)
        consumer.addVertex(entry, eyeScale, -eyeScale, 0.0f).setColor(255, 255, 255, 255).setUv(1.0f, 1.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 0.0f, 1.0f)
        consumer.addVertex(entry, eyeScale, eyeScale, 0.0f).setColor(255, 255, 255, 255).setUv(1.0f, 0.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 0.0f, 1.0f)
        consumer.addVertex(entry, -eyeScale, eyeScale, 0.0f).setColor(255, 255, 255, 255).setUv(0.0f, 0.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 0.0f, 1.0f)
        poseStack.popPose()
    }

    private fun renderAscensionRays(poseStack: PoseStack, buffer: MultiBufferSource, progress: Float) {
        val fade = if (progress > 0.8f) ((progress - 0.8f) / 0.2f) else 0.0f
        val alpha = ((1.0f - fade) * 235.0f).toInt().coerceIn(0, 255)
        val rayCount = ((progress + progress * progress) * 0.5f * 45.0f).toInt().coerceIn(4, 45)
        val rand = RandomSource.create(777L)
        val rayConsumer = buffer.getBuffer(RenderType.lightning())

        poseStack.pushPose()
        poseStack.translate(0.0, 1.75 + progress * 1.4, 0.0)
        val q = Quaternionf()
        val v0 = Vector3f()
        val v1 = Vector3f()
        val v2 = Vector3f()
        val v3 = Vector3f()
        for (i in 0 until rayCount) {
            q.rotationXYZ(
                rand.nextFloat() * 6.283f,
                rand.nextFloat() * 6.283f,
                rand.nextFloat() * 6.283f
            ).rotateXYZ(
                rand.nextFloat() * 6.283f,
                rand.nextFloat() * 6.283f,
                rand.nextFloat() * 6.283f + progress * 4.5f
            )
            poseStack.mulPose(q)
            val len = (rand.nextFloat() * 14.0f + 4.0f + fade * 8.0f) * (0.4f + progress * 0.8f)
            val width = (rand.nextFloat() * 1.6f + 0.8f) * (0.4f + progress * 0.8f)
            v0.set(0.0f, 0.0f, 0.0f)
            v1.set(-0.866f * width, len, -0.5f * width)
            v2.set(0.866f * width, len, -0.5f * width)
            v3.set(0.0f, len, width)
            val entry = poseStack.last()

            rayConsumer.addVertex(entry, v0.x, v0.y, v0.z).setColor(255, 255, 255, alpha)
            rayConsumer.addVertex(entry, v1.x, v1.y, v1.z).setColor(253, 224, 71, 0)
            rayConsumer.addVertex(entry, v2.x, v2.y, v2.z).setColor(253, 224, 71, 0)

            rayConsumer.addVertex(entry, v0.x, v0.y, v0.z).setColor(255, 255, 255, alpha)
            rayConsumer.addVertex(entry, v2.x, v2.y, v2.z).setColor(56, 189, 248, 0)
            rayConsumer.addVertex(entry, v3.x, v3.y, v3.z).setColor(56, 189, 248, 0)

            rayConsumer.addVertex(entry, v0.x, v0.y, v0.z).setColor(255, 255, 255, alpha)
            rayConsumer.addVertex(entry, v3.x, v3.y, v3.z).setColor(253, 224, 71, 0)
            rayConsumer.addVertex(entry, v1.x, v1.y, v1.z).setColor(253, 224, 71, 0)
        }
        poseStack.popPose()
    }

    class OphanimModel : EntityModel<PrimordialOphanimEntity>() {
        private val root: ModelPart
        private val wheelA: ModelPart
        private val wheelB: ModelPart
        private val wheelC: ModelPart
        private val wings: List<ModelPart>

        init {
            val mesh = MeshDefinition()
            val part = mesh.root

            fun addRing(name: String, r: Int, thick: Int, u: Int, v: Int) {
                val rf = r.toFloat()
                val tf = thick.toFloat()
                val full = (r * 2).toFloat()
                val inner = ((r - thick) * 2).toFloat()
                val halfZ = -(thick / 2).toFloat()
                part.addOrReplaceChild(
                    name,
                    CubeListBuilder.create()
                        .texOffs(u, v).addBox(-rf, -rf, halfZ, full, tf, tf, CubeDeformation(0.0f))
                        .texOffs(u, v).addBox(-rf, (r - thick).toFloat(), halfZ, full, tf, tf, CubeDeformation(0.0f))
                        .texOffs(u, v + 6).addBox(-rf, (-r + thick).toFloat(), halfZ, tf, inner, tf, CubeDeformation(0.0f))
                        .texOffs(u, v + 6).addBox((r - thick).toFloat(), (-r + thick).toFloat(), halfZ, tf, inner, tf, CubeDeformation(0.0f)),
                    PartPose.offset(0.0f, -4.0f, 0.0f)
                )
            }

            addRing("wheel_a", 24, 3, 0, 0)
            addRing("wheel_b", 21, 2, 0, 36)
            addRing("wheel_c", 18, 2, 48, 0)

            val wingFaces = java.util.EnumSet.complementOf(java.util.EnumSet.of(net.minecraft.core.Direction.UP))
            for (i in 0 until 6) {
                val isLeft = i % 2 == 0
                val yOff = (-10 + (i / 2) * 6).toFloat()
                val wLen = 26 - (i / 2) * 3
                part.addOrReplaceChild(
                    "wing_$i",
                    CubeListBuilder.create().texOffs(48, 36).also { b -> if (!isLeft) b.mirror() }
                        .addBox(if (isLeft) (-wLen).toFloat() else 0.0f, -4.0f, -1.0f, wLen.toFloat(), 9.0f, 2.0f, wingFaces),
                    PartPose.offset(if (isLeft) -9.0f else 9.0f, yOff, 2.0f)
                )
            }

            root = LayerDefinition.create(mesh, 128, 128).bakeRoot()
            wheelA = root.getChild("wheel_a")
            wheelB = root.getChild("wheel_b")
            wheelC = root.getChild("wheel_c")
            wings = (0 until 6).map { root.getChild("wing_$it") }
        }

        override fun setupAnim(entity: PrimordialOphanimEntity, limbSwing: Float, limbSwingAmount: Float, ageInTicks: Float, netHeadYaw: Float, headPitch: Float) {
            val isDying = entity.customDeathTicks != 0
            val deathProg = if (isDying) (entity.customDeathTicks / 100.0f).coerceIn(0.0f, 1.0f) else 0.0f
            val bob = if (isDying) 0.0f else (Mth.sin(ageInTicks * 0.11f) * 2.2f)
            val spd = if (isDying) 0.34f else if (entity.phase == 3) 0.095f else 0.055f

            val wheelScale = 1.0f + deathProg * 1.35f
            val wingScale = (1.0f - deathProg * 0.94f).coerceAtLeast(0.05f)

            for (wh in listOf(wheelA, wheelB, wheelC)) {
                wh.xScale = wheelScale
                wh.yScale = wheelScale
                wh.zScale = wheelScale
            }

            wheelA.y = -4.0f + bob
            wheelA.zRot = ageInTicks * spd
            wheelA.yRot = Mth.sin(ageInTicks * 0.04f) * 0.35f

            wheelB.y = -4.0f + bob
            wheelB.xRot = (Math.PI.toFloat() * 0.5f) + Mth.cos(ageInTicks * 0.045f) * 0.3f
            wheelB.yRot = -ageInTicks * (spd * 1.2f)

            wheelC.y = -4.0f + bob
            wheelC.yRot = (Math.PI.toFloat() * 0.35f) + ageInTicks * (spd * 0.85f)
            wheelC.xRot = ageInTicks * (spd * 1.1f)

            for (i in wings.indices) {
                val w = wings[i]
                val isLeft = i % 2 == 0
                val tier = i / 2
                w.xScale = wingScale
                w.yScale = wingScale
                w.zScale = wingScale
                w.x = (if (isLeft) -9.0f else 9.0f) * wingScale
                w.y = (-4.0f + (-6.0f + tier * 6.0f) * wingScale) + bob
                val flap = Mth.sin(ageInTicks * (if (isDying) 0.32f else 0.13f) + tier * 0.7f) * 0.26f
                w.yRot = if (isLeft) (0.48f + flap) else (-0.48f - flap)
                val fanZ = (1 - tier) * 0.42f
                w.zRot = if (isLeft) fanZ else -fanZ
            }
        }

        override fun renderToBuffer(poseStack: PoseStack, buffer: VertexConsumer, packedLight: Int, packedOverlay: Int, color: Int) {
            root.render(poseStack, buffer, packedLight, packedOverlay, color)
        }
    }
}
