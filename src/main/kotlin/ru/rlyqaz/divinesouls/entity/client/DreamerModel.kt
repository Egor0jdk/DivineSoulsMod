package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.model.EntityModel
import net.minecraft.client.model.geom.ModelLayerLocation
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.model.geom.PartPose
import net.minecraft.client.model.geom.builders.CubeDeformation
import net.minecraft.client.model.geom.builders.CubeListBuilder
import net.minecraft.client.model.geom.builders.LayerDefinition
import net.minecraft.client.model.geom.builders.MeshDefinition
import net.minecraft.client.renderer.RenderType
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.DreamerEntity

/** DreamerModel — 3D-модель и анимации — Сновидец (босс Катакомб Снов) */
class DreamerModel(root: ModelPart) :
    EntityModel<DreamerEntity>(RenderType::entityCutoutNoCull) {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "dreamer"),
            "main"
        )

        private fun buildFloatingHand(mirror: Boolean): CubeListBuilder {
            val builder = CubeListBuilder.create()
            val palm = builder.texOffs(0, 38)
            if (mirror) palm.mirror()
            palm.addBox(-1.0f, -3.0f, -1.0f, 3.0f, 6.0f, 3.0f, CubeDeformation(0.0f))

            for (fx in intArrayOf(-1, 0, 1)) {
                val finger = builder.texOffs(14, 38)
                if (mirror) finger.mirror()
                finger.addBox(fx.toFloat(), -8.0f, -1.0f, 1.0f, 5.0f, 1.0f, CubeDeformation(0.0f))
            }
            return builder
        }

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            // 1. Вытянутая безликая маска-зеркало (8 x 11 x 4) + обод-корона вровень с головой (8 x 2 x 4)
            root.addOrReplaceChild(
                "mask_head",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-4.0f, -11.0f, -2.0f, 8.0f, 11.0f, 4.0f, CubeDeformation(0.0f))
                    .texOffs(26, 0)
                    .addBox(-4.0f, -13.0f, -2.0f, 8.0f, 2.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, -5.0f, 0.0f)
            )

            // 2. Узкий парящий торс-мантия (8 x 11 x 6)
            root.addOrReplaceChild(
                "mantle_body",
                CubeListBuilder.create()
                    .texOffs(0, 18)
                    .addBox(-4.0f, 0.0f, -3.0f, 8.0f, 11.0f, 6.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, -3.0f, 0.0f)
            )

            // 3. Конусообразный вихрь снов снизу (3 яруса, вращающихся в противофазе)
            root.addOrReplaceChild(
                "vortex_top",
                CubeListBuilder.create()
                    .texOffs(30, 18)
                    .addBox(-5.0f, 0.0f, -5.0f, 10.0f, 5.0f, 10.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 9.0f, 0.0f)
            )
            root.addOrReplaceChild(
                "vortex_mid",
                CubeListBuilder.create()
                    .texOffs(72, 18)
                    .addBox(-3.0f, 0.0f, -3.0f, 6.0f, 5.0f, 6.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 15.0f, 0.0f)
            )
            root.addOrReplaceChild(
                "vortex_tip",
                CubeListBuilder.create()
                    .texOffs(98, 18)
                    .addBox(-1.0f, 0.0f, -1.0f, 2.0f, 5.0f, 2.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 21.0f, 0.0f)
            )

            // 4. Четыре парящие отдельно от тела кисти-когти
            root.addOrReplaceChild(
                "upper_left_hand",
                buildFloatingHand(mirror = false),
                PartPose.offset(11.0f, -5.0f, -3.0f)
            )
            root.addOrReplaceChild(
                "upper_right_hand",
                buildFloatingHand(mirror = true),
                PartPose.offset(-11.0f, -5.0f, -3.0f)
            )
            root.addOrReplaceChild(
                "lower_left_hand",
                buildFloatingHand(mirror = false),
                PartPose.offset(9.0f, 4.0f, -4.0f)
            )
            root.addOrReplaceChild(
                "lower_right_hand",
                buildFloatingHand(mirror = true),
                PartPose.offset(-9.0f, 4.0f, -4.0f)
            )

            // 5. Кольцо-астролябия за спиной
            root.addOrReplaceChild(
                "astrolabe",
                CubeListBuilder.create()
                    .texOffs(0, 52)
                    .addBox(-12.0f, -12.0f, -1.0f, 24.0f, 2.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(0, 52)
                    .addBox(-12.0f, 10.0f, -1.0f, 24.0f, 2.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(0, 58)
                    .addBox(-12.0f, -10.0f, -1.0f, 2.0f, 20.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(0, 58)
                    .addBox(10.0f, -10.0f, -1.0f, 2.0f, 20.0f, 2.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 1.0f, 5.0f)
            )

            return LayerDefinition.create(mesh, 128, 128)
        }
    }

    private val maskHead: ModelPart = root.getChild("mask_head")
    private val mantleBody: ModelPart = root.getChild("mantle_body")
    private val vortexTop: ModelPart = root.getChild("vortex_top")
    private val vortexMid: ModelPart = root.getChild("vortex_mid")
    private val vortexTip: ModelPart = root.getChild("vortex_tip")
    private val upperLeftHand: ModelPart = root.getChild("upper_left_hand")
    private val upperRightHand: ModelPart = root.getChild("upper_right_hand")
    private val lowerLeftHand: ModelPart = root.getChild("lower_left_hand")
    private val lowerRightHand: ModelPart = root.getChild("lower_right_hand")
    private val astrolabe: ModelPart = root.getChild("astrolabe")

    override fun setupAnim(
        entity: DreamerEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        val hover = Mth.sin(ageInTicks * 0.11f) * 1.4f
        maskHead.y = -5.0f + hover
        mantleBody.y = -3.0f + hover
        astrolabe.y = 1.0f + hover

        maskHead.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.85f
        maskHead.xRot = headPitch * (Math.PI.toFloat() / 180.0f) * 0.65f

        val p2 = entity.isPhaseTwo()
        val spin = if (p2) 0.085f else 0.042f

        vortexTop.y = 9.0f + hover * 0.85f
        vortexMid.y = 15.0f + hover * 0.70f
        vortexTip.y = 21.0f + hover * 0.55f

        vortexTop.yRot = ageInTicks * spin * 1.4f
        vortexMid.yRot = -ageInTicks * spin * 2.1f
        vortexTip.yRot = ageInTicks * spin * 3.0f
        astrolabe.zRot = ageInTicks * spin

        val wave1 = Mth.sin(ageInTicks * 0.14f)
        val wave2 = Mth.cos(ageInTicks * 0.14f)

        if (entity.isCastingShift()) {
            upperLeftHand.x = 7.0f
            upperLeftHand.y = -11.0f + hover
            upperLeftHand.zRot = -0.35f

            upperRightHand.x = -7.0f
            upperRightHand.y = -11.0f + hover
            upperRightHand.zRot = 0.35f

            lowerLeftHand.x = 8.0f
            lowerLeftHand.y = -2.0f + hover
            lowerLeftHand.zRot = -0.55f

            lowerRightHand.x = -8.0f
            lowerRightHand.y = -2.0f + hover
            lowerRightHand.zRot = 0.55f
        } else {
            upperLeftHand.x = 11.0f + wave1 * 1.1f
            upperLeftHand.y = -5.0f + hover + wave2 * 1.3f
            upperLeftHand.zRot = -0.22f + wave1 * 0.14f
            upperLeftHand.xRot = 0.35f + wave2 * 0.12f

            upperRightHand.x = -11.0f - wave1 * 1.1f
            upperRightHand.y = -5.0f + hover - wave2 * 1.3f
            upperRightHand.zRot = 0.22f - wave1 * 0.14f
            upperRightHand.xRot = 0.35f - wave2 * 0.12f

            lowerLeftHand.x = 9.0f + wave2 * 1.0f
            lowerLeftHand.y = 4.0f + hover - wave1 * 1.2f
            lowerLeftHand.zRot = -0.38f + wave2 * 0.15f
            lowerLeftHand.xRot = 0.45f + wave1 * 0.12f

            lowerRightHand.x = -9.0f - wave2 * 1.0f
            lowerRightHand.y = 4.0f + hover + wave1 * 1.2f
            lowerRightHand.zRot = 0.38f - wave2 * 0.15f
            lowerRightHand.xRot = 0.45f - wave1 * 0.12f
        }
    }

    override fun renderToBuffer(
        poseStack: PoseStack,
        vertexConsumer: VertexConsumer,
        packedLight: Int,
        packedOverlay: Int,
        color: Int
    ) {
        maskHead.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        mantleBody.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        vortexTop.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        vortexMid.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        vortexTip.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        upperLeftHand.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        upperRightHand.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        lowerLeftHand.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        lowerRightHand.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        astrolabe.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
    }
}
