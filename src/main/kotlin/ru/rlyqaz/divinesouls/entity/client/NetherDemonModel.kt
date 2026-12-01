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
import ru.rlyqaz.divinesouls.entity.custom.NetherDemonEntity

class NetherDemonModel(root: ModelPart) :
    EntityModel<NetherDemonEntity>(RenderType::entityCutoutNoCull) {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "nether_demon"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            // Голова демона (8 x 8 x 8) + два изогнутых рога (2 x 6 x 2)
            root.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, CubeDeformation(0.0f))
                    .texOffs(32, 0)
                    .addBox(3.0f, -13.0f, -2.0f, 2.0f, 6.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(32, 0).mirror()
                    .addBox(-5.0f, -13.0f, -2.0f, 2.0f, 6.0f, 2.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f)
            )

            // Мускулистый торс (8 x 12 x 4)
            val body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 16)
                    .addBox(-4.0f, 0.0f, -2.0f, 8.0f, 12.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f)
            )

            // Левое крыло демона (14 x 12 x 0)
            body.addOrReplaceChild(
                "left_wing",
                CubeListBuilder.create()
                    .texOffs(24, 16)
                    .addBox(0.0f, -4.0f, 0.0f, 14.0f, 12.0f, 0.0f, CubeDeformation(0.0f)),
                PartPose.offset(2.0f, 3.0f, 2.0f)
            )

            // Правое крыло демона (зеркальное)
            body.addOrReplaceChild(
                "right_wing",
                CubeListBuilder.create()
                    .texOffs(24, 16).mirror()
                    .addBox(-14.0f, -4.0f, 0.0f, 14.0f, 12.0f, 0.0f, CubeDeformation(0.0f)),
                PartPose.offset(-2.0f, 3.0f, 2.0f)
            )

            // Демонический хвост-пика
            val tailBase = body.addOrReplaceChild(
                "tail_base",
                CubeListBuilder.create()
                    .texOffs(40, 0)
                    .addBox(-1.0f, -1.0f, 0.0f, 2.0f, 2.0f, 9.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 10.0f, 2.0f)
            )
            tailBase.addOrReplaceChild(
                "tail_tip",
                CubeListBuilder.create()
                    .texOffs(40, 11)
                    .addBox(-2.0f, 0.0f, 0.0f, 4.0f, 0.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 9.0f)
            )

            // Руки (3 x 12 x 4)
            root.addOrReplaceChild(
                "left_arm",
                CubeListBuilder.create()
                    .texOffs(0, 32)
                    .addBox(0.0f, -2.0f, -2.0f, 3.0f, 12.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(4.0f, 2.0f, 0.0f)
            )
            root.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create()
                    .texOffs(0, 32).mirror()
                    .addBox(-3.0f, -2.0f, -2.0f, 3.0f, 12.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(-4.0f, 2.0f, 0.0f)
            )

            // Ноги (4 x 12 x 4)
            root.addOrReplaceChild(
                "left_leg",
                CubeListBuilder.create()
                    .texOffs(16, 32)
                    .addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(2.0f, 12.0f, 0.0f)
            )
            root.addOrReplaceChild(
                "right_leg",
                CubeListBuilder.create()
                    .texOffs(16, 32).mirror()
                    .addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(-2.0f, 12.0f, 0.0f)
            )

            return LayerDefinition.create(mesh, 64, 64)
        }
    }

    private val head: ModelPart = root.getChild("head")
    private val body: ModelPart = root.getChild("body")
    private val leftWing: ModelPart = body.getChild("left_wing")
    private val rightWing: ModelPart = body.getChild("right_wing")
    private val tailBase: ModelPart = body.getChild("tail_base")
    private val leftArm: ModelPart = root.getChild("left_arm")
    private val rightArm: ModelPart = root.getChild("right_arm")
    private val leftLeg: ModelPart = root.getChild("left_leg")
    private val rightLeg: ModelPart = root.getChild("right_leg")

    override fun setupAnim(
        entity: NetherDemonEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f)
        head.xRot = headPitch * (Math.PI.toFloat() / 180.0f)

        val flap = Mth.sin(ageInTicks * 0.45f) * 0.55f
        leftWing.yRot = -0.35f + flap
        rightWing.yRot = 0.35f - flap

        body.xRot = 0.14f
        leftLeg.xRot = 0.25f + Mth.sin(ageInTicks * 0.15f) * 0.1f
        rightLeg.xRot = 0.42f - Mth.sin(ageInTicks * 0.15f) * 0.1f

        val slash = Mth.sin(attackTime * Math.PI.toFloat()) * 1.4f
        rightArm.xRot = -0.35f - slash
        leftArm.xRot = -0.35f - slash * 0.6f

        tailBase.xRot = -0.45f + Mth.sin(ageInTicks * 0.18f) * 0.15f
        tailBase.yRot = Mth.cos(ageInTicks * 0.14f) * 0.2f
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
        leftLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        rightLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
    }
}
