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
import ru.rlyqaz.divinesouls.entity.custom.FallenApostleEntity

/** FallenApostleModel — 3D-модель и анимации — Падший апостол (огненный серафим Бездны пост-Серафима) */
class FallenApostleModel(root: ModelPart) :
    EntityModel<FallenApostleEntity>(RenderType::entityCutoutNoCull) {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "fallen_apostle"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            // Голова в капюшоне (8 x 8 x 8) + наклонённый нимб (10 x 1 x 10)
            root.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, CubeDeformation(0.0f))
                    .texOffs(24, 0)
                    .addBox(-5.0f, -11.0f, -5.0f, 10.0f, 1.0f, 10.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 1.0f, 0.0f)
            )

            // Парящее одеяние-торс (8 x 14 x 4) + рваный шлейф (6 x 6 x 4)
            val body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 16)
                    .addBox(-4.0f, 0.0f, -2.0f, 8.0f, 14.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 1.0f, 0.0f)
            )
            body.addOrReplaceChild(
                "robe_tail",
                CubeListBuilder.create()
                    .texOffs(24, 16)
                    .addBox(-4.0f, 0.0f, -2.0f, 8.0f, 6.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 14.0f, 0.0f)
            )

            // Руки (3 x 12 x 3)
            root.addOrReplaceChild(
                "left_arm",
                CubeListBuilder.create()
                    .texOffs(44, 16)
                    .addBox(0.0f, -2.0f, -1.5f, 3.0f, 12.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offset(4.0f, 3.0f, 0.0f)
            )
            root.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create()
                    .texOffs(44, 16).mirror()
                    .addBox(-3.0f, -2.0f, -1.5f, 3.0f, 12.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offset(-4.0f, 3.0f, 0.0f)
            )

            // 4 крыла Падшего апостола (верхняя пара 16x10 и нижняя пара 14x9)
            body.addOrReplaceChild(
                "upper_left_wing",
                CubeListBuilder.create().texOffs(0, 34).addBox(0.0f, -7.0f, 0.0f, 16.0f, 10.0f, 0.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(2.0f, 3.0f, 2.0f, 0.0f, -0.3f, -0.35f)
            )
            body.addOrReplaceChild(
                "upper_right_wing",
                CubeListBuilder.create().texOffs(0, 34).mirror().addBox(-16.0f, -7.0f, 0.0f, 16.0f, 10.0f, 0.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(-2.0f, 3.0f, 2.0f, 0.0f, 0.3f, 0.35f)
            )
            body.addOrReplaceChild(
                "lower_left_wing",
                CubeListBuilder.create().texOffs(0, 44).addBox(0.0f, -2.0f, 0.0f, 14.0f, 9.0f, 0.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(2.0f, 7.0f, 2.0f, 0.0f, -0.25f, 0.45f)
            )
            body.addOrReplaceChild(
                "lower_right_wing",
                CubeListBuilder.create().texOffs(0, 44).mirror().addBox(-14.0f, -2.0f, 0.0f, 14.0f, 9.0f, 0.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(-2.0f, 7.0f, 2.0f, 0.0f, 0.25f, -0.45f)
            )

            return LayerDefinition.create(mesh, 64, 64)
        }
    }

    private val head: ModelPart = root.getChild("head")
    private val body: ModelPart = root.getChild("body")
    private val robeTail: ModelPart = body.getChild("robe_tail")
    private val leftArm: ModelPart = root.getChild("left_arm")
    private val rightArm: ModelPart = root.getChild("right_arm")
    private val upperLeftWing: ModelPart = body.getChild("upper_left_wing")
    private val upperRightWing: ModelPart = body.getChild("upper_right_wing")
    private val lowerLeftWing: ModelPart = body.getChild("lower_left_wing")
    private val lowerRightWing: ModelPart = body.getChild("lower_right_wing")

    override fun setupAnim(
        entity: FallenApostleEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        val hover = Mth.sin(ageInTicks * 0.13f) * 1.1f
        head.y = 1.0f + hover
        body.y = 1.0f + hover
        leftArm.y = 3.0f + hover
        rightArm.y = 3.0f + hover

        head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.7f
        head.xRot = headPitch * (Math.PI.toFloat() / 180.0f) * 0.5f

        val flap1 = Mth.sin(ageInTicks * 0.28f) * 0.42f
        val flap2 = Mth.sin(ageInTicks * 0.28f - 0.75f) * 0.38f
        upperLeftWing.yRot = -0.3f + flap1
        upperRightWing.yRot = 0.3f - flap1
        lowerLeftWing.yRot = -0.25f + flap2
        lowerRightWing.yRot = 0.25f - flap2

        val slash = Mth.sin(attackTime * Math.PI.toFloat()) * 1.4f
        rightArm.xRot = -0.25f - slash
        leftArm.xRot = -0.25f - slash * 0.5f
        robeTail.xRot = 0.18f + Mth.sin(ageInTicks * 0.16f) * 0.12f
    }

    override fun renderToBuffer(
        poseStack: PoseStack,
        vertexConsumer: VertexConsumer,
        packedLight: Int,
        packedOverlay: Int,
        color: Int
    ) {
        head.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        body.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        leftArm.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        rightArm.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
    }
}
