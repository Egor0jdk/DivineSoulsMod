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
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.SomniHopperEntity

/** SomniHopperModel — 3D-модель и анимации — Сомни-прыгун (планирующий тушканчик Инсомнии) */
class SomniHopperModel(root: ModelPart) : EntityModel<SomniHopperEntity>() {
    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "somni_hopper"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            // Пушистое компактное тело тушканчика (6 x 6 x 8)
            val body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-3.0f, -3.0f, -4.0f, 6.0f, 6.0f, 8.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 17.0f, 0.0f)
            )

            // Голова с крупными ушами-крыльями
            val head = body.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(0, 14)
                    .addBox(-2.5f, -3.5f, -5.0f, 5.0f, 5.0f, 5.0f, CubeDeformation(0.0f))
                    .texOffs(20, 14)
                    .addBox(-1.5f, -1.5f, -6.5f, 3.0f, 3.0f, 2.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, -1.0f, -4.0f)
            )

            // Длинные уши-крылья (раскрываются в стороны при планировании!)
            head.addOrReplaceChild(
                "left_ear",
                CubeListBuilder.create()
                    .texOffs(0, 32)
                    .addBox(0.0f, -8.0f, -1.5f, 2.0f, 8.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(1.5f, -3.0f, -1.5f, -0.2f, 0.0f, 0.25f)
            )
            head.addOrReplaceChild(
                "right_ear",
                CubeListBuilder.create()
                    .texOffs(0, 32).mirror()
                    .addBox(-2.0f, -8.0f, -1.5f, 2.0f, 8.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(-1.5f, -3.0f, -1.5f, -0.2f, 0.0f, -0.25f)
            )

            // Длинный двухсегментный хвост со светящейся кисточкой на конце
            val tailBase = body.addOrReplaceChild(
                "tail_base",
                CubeListBuilder.create()
                    .texOffs(28, 0)
                    .addBox(-1.0f, -1.0f, 0.0f, 2.0f, 2.0f, 8.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(0.0f, 0.5f, 4.0f, 0.35f, 0.0f, 0.0f)
            )
            tailBase.addOrReplaceChild(
                "tail_tuft",
                CubeListBuilder.create()
                    .texOffs(12, 32)
                    .addBox(-2.0f, -2.0f, 0.0f, 4.0f, 4.0f, 5.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 8.0f)
            )

            // Маленькие передние лапки у груди
            val frontArm = CubeListBuilder.create()
                .texOffs(0, 24)
                .addBox(-1.0f, 0.0f, -1.0f, 2.0f, 3.0f, 2.0f, CubeDeformation(0.0f))
            body.addOrReplaceChild("front_left_arm", frontArm, PartPose.offset(2.0f, 2.0f, -3.0f))
            body.addOrReplaceChild("front_right_arm", frontArm, PartPose.offset(-2.0f, 2.0f, -3.0f))

            // Мощные задние прыжковые лапы с длинными ступнями
            val backLeft = CubeListBuilder.create()
                .texOffs(10, 24)
                .addBox(-1.0f, 0.0f, -1.5f, 2.0f, 4.0f, 3.0f, CubeDeformation(0.0f))
                .texOffs(20, 24)
                .addBox(-1.0f, 3.0f, -4.5f, 2.0f, 2.0f, 5.0f, CubeDeformation(0.0f))
            val backRight = CubeListBuilder.create()
                .texOffs(10, 24).mirror()
                .addBox(-1.0f, 0.0f, -1.5f, 2.0f, 4.0f, 3.0f, CubeDeformation(0.0f))
                .texOffs(20, 24).mirror()
                .addBox(-1.0f, 3.0f, -4.5f, 2.0f, 2.0f, 5.0f, CubeDeformation(0.0f))
            root.addOrReplaceChild("back_left_leg", backLeft, PartPose.offset(2.8f, 19.5f, 1.5f))
            root.addOrReplaceChild("back_right_leg", backRight, PartPose.offset(-2.8f, 19.5f, 1.5f))

            return LayerDefinition.create(mesh, 64, 64)
        }
    }

    private val body: ModelPart = root.getChild("body")
    private val head: ModelPart = body.getChild("head")
    private val leftEar: ModelPart = head.getChild("left_ear")
    private val rightEar: ModelPart = head.getChild("right_ear")
    private val tailBase: ModelPart = body.getChild("tail_base")
    private val backLeftLeg: ModelPart = root.getChild("back_left_leg")
    private val backRightLeg: ModelPart = root.getChild("back_right_leg")

    override fun setupAnim(
        entity: SomniHopperEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.7f
        head.xRot = headPitch * (Math.PI.toFloat() / 180.0f) * 0.6f

        if (entity.isGliding) {
            // Раскрываем длинные уши в стороны как крылья-парашют при планировании!
            leftEar.zRot = 1.35f + Mth.sin(ageInTicks * 0.5f) * 0.08f
            rightEar.zRot = -1.35f - Mth.sin(ageInTicks * 0.5f) * 0.08f
            leftEar.xRot = 0.15f
            rightEar.xRot = 0.15f
        } else {
            val earTwitch = Mth.sin(ageInTicks * 0.18f) * 0.08f
            leftEar.zRot = 0.25f + earTwitch
            rightEar.zRot = -0.25f - earTwitch
            leftEar.xRot = -0.2f
            rightEar.xRot = -0.2f
        }

        val hop = Mth.sin(limbSwing * 0.9f) * 1.15f * limbSwingAmount
        backLeftLeg.xRot = hop
        backRightLeg.xRot = hop
        body.y = 17.0f - kotlin.math.abs(Mth.sin(limbSwing * 0.9f)) * 1.4f * limbSwingAmount
        tailBase.xRot = 0.35f + Mth.sin(ageInTicks * 0.15f) * 0.14f
    }

    override fun renderToBuffer(
        poseStack: PoseStack,
        vertexConsumer: VertexConsumer,
        packedLight: Int,
        packedOverlay: Int,
        color: Int
    ) {
        body.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        backLeftLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        backRightLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
    }
}
