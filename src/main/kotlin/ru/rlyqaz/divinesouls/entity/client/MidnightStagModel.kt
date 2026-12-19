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
import ru.rlyqaz.divinesouls.entity.custom.MidnightStagEntity

/** MidnightStagModel — 3D-модель и анимации — Полуночный олень (мирный обитатель Инсомнии) */
class MidnightStagModel(root: ModelPart) : EntityModel<MidnightStagEntity>() {
    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "midnight_stag"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            // Стройный корпус оленя (8 x 9 x 18) + короткий пушистый хвост (3 x 4 x 3)
            val body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-4.0f, -8.0f, -9.0f, 8.0f, 9.0f, 18.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 11.0f, 0.0f)
            )
            body.addOrReplaceChild(
                "tail",
                CubeListBuilder.create()
                    .texOffs(34, 0)
                    .addBox(-1.5f, -1.0f, 0.0f, 3.0f, 4.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(0.0f, -7.0f, 9.0f, 0.45f, 0.0f, 0.0f)
            )

            // Шея (4 x 10 x 5)
            val neck = root.addOrReplaceChild(
                "neck",
                CubeListBuilder.create()
                    .texOffs(0, 27)
                    .addBox(-2.0f, -9.0f, -2.5f, 4.0f, 10.0f, 5.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(0.0f, 7.0f, -7.5f, 0.35f, 0.0f, 0.0f)
            )

            // Голова (6 x 5 x 6) + морда (4 x 4 x 4) + уши
            val head = neck.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(18, 27)
                    .addBox(-3.0f, -14.0f, -3.5f, 6.0f, 5.0f, 6.0f, CubeDeformation(0.0f))
                    .texOffs(42, 27)
                    .addBox(-2.0f, -13.0f, -7.5f, 4.0f, 4.0f, 4.0f, CubeDeformation(0.0f))
                    .texOffs(46, 0)
                    .addBox(2.5f, -16.5f, 0.5f, 2.0f, 3.0f, 1.0f, CubeDeformation(0.0f))
                    .texOffs(46, 0).mirror()
                    .addBox(-4.5f, -16.5f, 0.5f, 2.0f, 3.0f, 1.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f)
            )

            // Ветвистые полуночные рога (скрываются у детёнышей!)
            val antlers = head.addOrReplaceChild(
                "antlers",
                CubeListBuilder.create()
                    // Левый основной ствол рога + ответвления
                    .texOffs(0, 42)
                    .addBox(1.5f, -23.0f, -1.0f, 2.0f, 9.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(8, 42)
                    .addBox(2.5f, -21.0f, -3.5f, 2.0f, 2.0f, 4.0f, CubeDeformation(0.0f))
                    .texOffs(8, 48)
                    .addBox(2.5f, -24.5f, 0.0f, 2.0f, 4.0f, 2.0f, CubeDeformation(0.0f))
                    // Правый основной ствол рога + ответвления
                    .texOffs(0, 42).mirror()
                    .addBox(-3.0f, -23.0f, -1.0f, 2.0f, 9.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(8, 42).mirror()
                    .addBox(-4.0f, -21.0f, -3.5f, 2.0f, 2.0f, 4.0f, CubeDeformation(0.0f))
                    .texOffs(8, 48).mirror()
                    .addBox(-4.0f, -24.5f, 0.0f, 2.0f, 4.0f, 2.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f)
            )

            // 4 стройные ноги с копытами (3 x 12 x 3)
            val legBuilder = CubeListBuilder.create()
                .texOffs(22, 42)
                .addBox(-1.5f, 0.0f, -1.5f, 3.0f, 12.0f, 3.0f, CubeDeformation(0.0f))
            root.addOrReplaceChild("front_left_leg", legBuilder, PartPose.offset(2.4f, 12.0f, -6.5f))
            root.addOrReplaceChild("front_right_leg", legBuilder, PartPose.offset(-2.4f, 12.0f, -6.5f))
            root.addOrReplaceChild("back_left_leg", legBuilder, PartPose.offset(2.4f, 12.0f, 6.5f))
            root.addOrReplaceChild("back_right_leg", legBuilder, PartPose.offset(-2.4f, 12.0f, 6.5f))

            return LayerDefinition.create(mesh, 64, 64)
        }
    }

    private val body: ModelPart = root.getChild("body")
    private val neck: ModelPart = root.getChild("neck")
    private val head: ModelPart = neck.getChild("head")
    private val antlers: ModelPart = head.getChild("antlers")
    private val frontLeftLeg: ModelPart = root.getChild("front_left_leg")
    private val frontRightLeg: ModelPart = root.getChild("front_right_leg")
    private val backLeftLeg: ModelPart = root.getChild("back_left_leg")
    private val backRightLeg: ModelPart = root.getChild("back_right_leg")

    override fun setupAnim(
        entity: MidnightStagEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        antlers.visible = !entity.isBaby
        neck.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.6f
        neck.xRot = 0.35f + headPitch * (Math.PI.toFloat() / 180.0f) * 0.45f
        val walk = Mth.cos(limbSwing * 0.6662f) * 1.25f * limbSwingAmount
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
        poseStack.pushPose()
        if (young) {
            poseStack.scale(0.55f, 0.55f, 0.55f)
            poseStack.translate(0.0, 1.22, 0.0)
        }
        body.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        neck.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        frontLeftLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        frontRightLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        backLeftLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        backRightLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        poseStack.popPose()
    }
}
