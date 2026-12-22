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
import ru.rlyqaz.divinesouls.entity.custom.DeepslateArmadilloEntity

/** DeepslateArmadilloModel — Ванильно-стилизованная модель развёрнутого Глубинного панголина (целые пиксели) */
class DeepslateArmadilloModel(root: ModelPart) : EntityModel<DeepslateArmadilloEntity>() {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "deepslate_armadillo"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            val body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-4.0f, -7.0f, -7.0f, 8.0f, 7.0f, 14.0f, CubeDeformation(0.0f))
                    .texOffs(0, 21)
                    .addBox(-5.0f, -8.0f, -6.0f, 10.0f, 6.0f, 12.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 19.0f, 0.0f)
            )

            body.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(30, 0)
                    .addBox(-2.0f, -2.0f, -5.0f, 4.0f, 4.0f, 5.0f, CubeDeformation(0.0f))
                    .texOffs(48, 0)
                    .addBox(-1.0f, -1.0f, -8.0f, 2.0f, 3.0f, 3.0f, CubeDeformation(0.0f))
                    .texOffs(48, 6)
                    .addBox(2.0f, -3.0f, -2.0f, 0.0f, 2.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(48, 6).mirror()
                    .addBox(-2.0f, -3.0f, -2.0f, 0.0f, 2.0f, 2.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, -2.0f, -7.0f)
            )

            val tailBase = body.addOrReplaceChild(
                "tail_base",
                CubeListBuilder.create()
                    .texOffs(32, 21)
                    .addBox(-2.0f, -2.0f, 0.0f, 4.0f, 4.0f, 7.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(0.0f, -2.0f, 7.0f, -0.22f, 0.0f, 0.0f)
            )
            tailBase.addOrReplaceChild(
                "tail_tip",
                CubeListBuilder.create()
                    .texOffs(32, 32)
                    .addBox(-1.0f, -1.0f, 0.0f, 2.0f, 3.0f, 7.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(0.0f, 0.0f, 6.0f, -0.14f, 0.0f, 0.0f)
            )

            val frontLeft = CubeListBuilder.create()
                .texOffs(0, 40).addBox(0.0f, -1.0f, -1.0f, 2.0f, 5.0f, 3.0f, CubeDeformation(0.0f))
                .texOffs(10, 40).addBox(0.0f, 4.0f, -3.0f, 2.0f, 0.0f, 2.0f, CubeDeformation(0.0f))
            val frontRight = CubeListBuilder.create()
                .texOffs(0, 40).mirror().addBox(-2.0f, -1.0f, -1.0f, 2.0f, 5.0f, 3.0f, CubeDeformation(0.0f))
                .texOffs(10, 40).mirror().addBox(-2.0f, 4.0f, -3.0f, 2.0f, 0.0f, 2.0f, CubeDeformation(0.0f))
            root.addOrReplaceChild("front_left_leg", frontLeft, PartPose.offset(3.0f, 20.0f, -4.0f))
            root.addOrReplaceChild("front_right_leg", frontRight, PartPose.offset(-3.0f, 20.0f, -4.0f))

            val backLeft = CubeListBuilder.create().texOffs(18, 40).addBox(0.0f, 0.0f, -1.0f, 3.0f, 6.0f, 3.0f, CubeDeformation(0.0f))
            val backRight = CubeListBuilder.create().texOffs(18, 40).mirror().addBox(-3.0f, 0.0f, -1.0f, 3.0f, 6.0f, 3.0f, CubeDeformation(0.0f))
            root.addOrReplaceChild("back_left_leg", backLeft, PartPose.offset(3.0f, 18.0f, 4.0f))
            root.addOrReplaceChild("back_right_leg", backRight, PartPose.offset(-3.0f, 18.0f, 4.0f))

            return LayerDefinition.create(mesh, 64, 64)
        }
    }

    private val body: ModelPart = root.getChild("body")
    private val head: ModelPart = body.getChild("head")
    private val tailBase: ModelPart = body.getChild("tail_base")
    private val tailTip: ModelPart = tailBase.getChild("tail_tip")
    private val frontLeftLeg: ModelPart = root.getChild("front_left_leg")
    private val frontRightLeg: ModelPart = root.getChild("front_right_leg")
    private val backLeftLeg: ModelPart = root.getChild("back_left_leg")
    private val backRightLeg: ModelPart = root.getChild("back_right_leg")

    override fun setupAnim(
        entity: DeepslateArmadilloEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        body.y = if (entity.isCharging) 20.0f else 19.0f
        body.xRot = if (entity.isCharging) 0.14f else 0.0f
        head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.65f
        head.xRot = (if (entity.isCharging) 0.24f else 0.05f) + headPitch * (Math.PI.toFloat() / 180.0f) * 0.55f
        val tailSway = Mth.cos(ageInTicks * 0.12f) * 0.08f
        tailBase.yRot = tailSway
        tailTip.yRot = tailSway * 1.4f
        tailBase.xRot = if (entity.isCharging) -0.05f else -0.22f
        val speedMult = if (entity.isCharging) 1.45f else 0.85f
        val walk = Mth.cos(limbSwing * speedMult) * 1.15f * limbSwingAmount
        frontLeftLeg.xRot = walk
        backRightLeg.xRot = walk
        frontRightLeg.xRot = -walk
        backLeftLeg.xRot = -walk
    }

    override fun renderToBuffer(
        poseStack: PoseStack,
        vertexConsumer: VertexConsumer,
        packedLight: Int,
        packedOverlay: Int,
        color: Int
    ) {
        body.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        frontLeftLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        frontRightLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        backLeftLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        backRightLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
    }
}
