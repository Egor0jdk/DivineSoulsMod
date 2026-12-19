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
import ru.rlyqaz.divinesouls.entity.custom.FiendEntity

/** FiendModel — 3D-модель и анимации — Изверг (хищник Выветренных пустошей Инсомнии) */
class FiendModel(root: ModelPart) : EntityModel<FiendEntity>() {
    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "fiend"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            // Сутулый торс Изверга (10 x 13 x 6) + один плоский гребень вдоль хребта (2 x 11 x 3)
            val body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-5.0f, -13.0f, -3.0f, 10.0f, 13.0f, 6.0f, CubeDeformation(0.0f))
                    .texOffs(0, 36)
                    .addBox(0.0f, -12.0f, 3.0f, 0.0f, 11.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(0.0f, 10.0f, 0.0f, 0.22f, 0.0f, 0.0f)
            )

            // Голова (7 x 7 x 7) + челюсть (5 x 3 x 3) + рога (2 x 5 x 2 и 2 x 4 x 2)
            body.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(0, 19)
                    .addBox(-3.5f, -7.0f, -5.0f, 7.0f, 7.0f, 7.0f, CubeDeformation(0.0f))
                    .texOffs(28, 19)
                    .addBox(-2.5f, -3.0f, -6.5f, 5.0f, 3.0f, 3.0f, CubeDeformation(0.0f))
                    .texOffs(12, 36)
                    .addBox(2.5f, -11.0f, -2.0f, 2.0f, 5.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(20, 36)
                    .addBox(2.5f, -14.0f, 0.0f, 2.0f, 4.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(12, 36).mirror()
                    .addBox(-4.5f, -11.0f, -2.0f, 2.0f, 5.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(20, 36).mirror()
                    .addBox(-4.5f, -14.0f, 0.0f, 2.0f, 4.0f, 2.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(0.0f, -12.5f, -1.5f, -0.18f, 0.0f, 0.0f)
            )

            // Цельные длинные руки (4 x 18 x 4) без лишних накладных кубов
            body.addOrReplaceChild(
                "left_arm",
                CubeListBuilder.create()
                    .texOffs(32, 0)
                    .addBox(0.0f, -1.5f, -2.0f, 4.0f, 18.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(5.0f, -11.5f, -0.5f, -0.25f, 0.0f, -0.08f)
            )
            body.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create()
                    .texOffs(32, 0).mirror()
                    .addBox(-4.0f, -1.5f, -2.0f, 4.0f, 18.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(-5.0f, -11.5f, -0.5f, -0.25f, 0.0f, 0.08f)
            )

            // Ноги (4 x 14 x 4)
            root.addOrReplaceChild(
                "left_leg",
                CubeListBuilder.create()
                    .texOffs(48, 0)
                    .addBox(-2.0f, 0.0f, -2.0f, 4.0f, 14.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(2.6f, 10.0f, 0.5f)
            )
            root.addOrReplaceChild(
                "right_leg",
                CubeListBuilder.create()
                    .texOffs(48, 0).mirror()
                    .addBox(-2.0f, 0.0f, -2.0f, 4.0f, 14.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(-2.6f, 10.0f, 0.5f)
            )

            return LayerDefinition.create(mesh, 64, 64)
        }
    }

    private val body: ModelPart = root.getChild("body")
    private val head: ModelPart = body.getChild("head")
    private val leftArm: ModelPart = body.getChild("left_arm")
    private val rightArm: ModelPart = body.getChild("right_arm")
    private val leftLeg: ModelPart = root.getChild("left_leg")
    private val rightLeg: ModelPart = root.getChild("right_leg")

    override fun setupAnim(
        entity: FiendEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.75f
        head.xRot = -0.18f + headPitch * (Math.PI.toFloat() / 180.0f) * 0.65f

        val walk = Mth.cos(limbSwing * 0.6662f) * 1.15f * limbSwingAmount
        leftLeg.xRot = walk
        rightLeg.xRot = -walk

        val swingProgress = this.attackTime
        if (swingProgress > 0.0f) {
            val slash = Mth.sin(swingProgress * Math.PI.toFloat()) * 1.65f
            rightArm.xRot = -0.45f - slash
            leftArm.xRot = -0.45f - slash * 0.7f
        } else {
            rightArm.xRot = -0.25f + walk * 0.85f
            leftArm.xRot = -0.25f - walk * 0.85f
        }
    }

    override fun renderToBuffer(
        poseStack: PoseStack,
        vertexConsumer: VertexConsumer,
        packedLight: Int,
        packedOverlay: Int,
        color: Int
    ) {
        body.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        leftLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        rightLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
    }
}
