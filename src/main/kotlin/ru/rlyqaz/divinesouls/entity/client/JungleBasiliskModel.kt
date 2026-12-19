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
import ru.rlyqaz.divinesouls.entity.custom.JungleBasiliskEntity

/** JungleBasiliskModel — 3D-модель и анимации — Древний василиск (окаменяющий ящер джунглей) */
class JungleBasiliskModel(root: ModelPart) :
    EntityModel<JungleBasiliskEntity>(net.minecraft.client.renderer.RenderType::entityCutoutNoCull) {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "jungle_basilisk"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            // Массивный корпус ящера (10 x 6 x 16) + плоский спинной гребень (0 x 4 x 12)
            val body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-5.0f, -3.0f, -8.0f, 10.0f, 6.0f, 16.0f, CubeDeformation(0.0f))
                    .texOffs(0, 22)
                    .addBox(0.0f, -7.0f, -6.0f, 0.0f, 4.0f, 12.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 18.0f, 0.0f)
            )

            // Голова рептилии (8 x 5 x 7) + вытянутая морда-пасть (6 x 4 x 5) + воротник-гребень
            body.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(28, 22)
                    .addBox(-4.0f, -3.0f, -7.0f, 8.0f, 5.0f, 7.0f, CubeDeformation(0.0f))
                    .texOffs(36, 0)
                    .addBox(-3.0f, -2.0f, -12.0f, 6.0f, 4.0f, 5.0f, CubeDeformation(0.0f))
                    .texOffs(28, 34)
                    .addBox(-6.0f, -5.0f, -2.0f, 12.0f, 7.0f, 1.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, -1.0f, -8.0f)
            )

            // Двухсегментный хвост ящера
            val tailBase = body.addOrReplaceChild(
                "tail_base",
                CubeListBuilder.create()
                    .texOffs(0, 37)
                    .addBox(-3.0f, -2.0f, 0.0f, 6.0f, 4.0f, 9.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 8.0f)
            )
            tailBase.addOrReplaceChild(
                "tail_tip",
                CubeListBuilder.create()
                    .texOffs(30, 42)
                    .addBox(-1.5f, -1.5f, 0.0f, 3.0f, 3.0f, 9.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.5f, 9.0f)
            )

            // 4 растопыренные лапы рептилии (3 x 6 x 3)
            val leftLeg = CubeListBuilder.create()
                .texOffs(0, 50)
                .addBox(0.0f, 0.0f, -1.5f, 3.0f, 6.0f, 3.0f, CubeDeformation(0.0f))
            val rightLeg = CubeListBuilder.create()
                .texOffs(0, 50).mirror()
                .addBox(-3.0f, 0.0f, -1.5f, 3.0f, 6.0f, 3.0f, CubeDeformation(0.0f))

            root.addOrReplaceChild("front_left_leg", leftLeg, PartPose.offset(5.0f, 18.0f, -5.0f))
            root.addOrReplaceChild("front_right_leg", rightLeg, PartPose.offset(-5.0f, 18.0f, -5.0f))
            root.addOrReplaceChild("back_left_leg", leftLeg, PartPose.offset(5.0f, 18.0f, 5.0f))
            root.addOrReplaceChild("back_right_leg", rightLeg, PartPose.offset(-5.0f, 18.0f, 5.0f))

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
        entity: JungleBasiliskEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.65f
        head.xRot = headPitch * (Math.PI.toFloat() / 180.0f) * 0.55f

        val walk = Mth.cos(limbSwing * 0.75f) * 1.15f * limbSwingAmount
        frontLeftLeg.xRot = walk
        backRightLeg.xRot = walk
        frontRightLeg.xRot = -walk
        backLeftLeg.xRot = -walk

        val tailSwing = Mth.sin(ageInTicks * 0.14f + limbSwing * 0.5f) * 0.22f
        tailBase.yRot = tailSwing
        tailTip.yRot = tailSwing * 1.35f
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
