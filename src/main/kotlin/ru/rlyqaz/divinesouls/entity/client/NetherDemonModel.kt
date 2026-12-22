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

/** NetherDemonModel — 3D-модель и анимации — Демон Незера (крылатый демон пост-Серафима) */
class NetherDemonModel(root: ModelPart) :
    EntityModel<NetherDemonEntity>(RenderType::entityCutoutNoCull) {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "nether_demon"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val meshdefinition = MeshDefinition()
            val partdefinition = meshdefinition.root

            // Выдвинутая вперёд сгорбленная голова (8 x 8 x 8) + плоские изогнутые рога (14 x 7 x 0)
            partdefinition.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, CubeDeformation(0.0f))
                    .texOffs(32, 0).addBox(-7.0f, -13.0f, 0.0f, 14.0f, 7.0f, 0.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.5f, -1.0f)
            )

            // Торс (8 x 12 x 4)
            val body = partdefinition.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 16).addBox(-4.0f, 0.0f, -2.0f, 8.0f, 12.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f)
            )

            // Левое крыло (UV 24, 16)
            body.addOrReplaceChild(
                "left_wing",
                CubeListBuilder.create()
                    .texOffs(24, 16).addBox(-14.0f, -4.0f, 0.0f, 14.0f, 12.0f, 0.0f, CubeDeformation(0.0f)),
                PartPose.offset(-2.0f, 3.0f, 2.0f)
            )

            // Правое крыло — зеркально берёт ту же текстуру UV (24, 16)!
            body.addOrReplaceChild(
                "right_wing",
                CubeListBuilder.create()
                    .texOffs(24, 16).mirror().addBox(0.0f, -4.0f, 0.0f, 14.0f, 12.0f, 0.0f, CubeDeformation(0.0f)),
                PartPose.offset(2.0f, 3.0f, 2.0f)
            )

            // Хвост (основание UV 0, 32 + наконечник-пика UV 32, 7)
            val tailBase = body.addOrReplaceChild(
                "tail_base",
                CubeListBuilder.create()
                    .texOffs(0, 32).addBox(-1.0f, -1.0f, 0.0f, 2.0f, 2.0f, 9.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 10.0f, 2.0f)
            )

            tailBase.addOrReplaceChild(
                "tail_tip",
                CubeListBuilder.create()
                    .texOffs(32, 7).addBox(-2.0f, 0.0f, 0.0f, 4.0f, 0.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 9.0f)
            )

            // Левая рука (UV 0, 43) и правая рука — отодвинуты от торса на 1 пиксель и зеркальны с того же UV (0, 43)!
            partdefinition.addOrReplaceChild(
                "left_arm",
                CubeListBuilder.create()
                    .texOffs(0, 43).addBox(-3.0f, -2.0f, -2.0f, 3.0f, 12.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(-4.0f, 2.0f, 0.0f)
            )

            partdefinition.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create()
                    .texOffs(0, 43).mirror().addBox(0.0f, -2.0f, -2.0f, 3.0f, 12.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(4.0f, 2.0f, 0.0f)
            )

            // Левая нога (UV 22, 40) и правая нога — зеркально с того же UV (22, 40)!
            partdefinition.addOrReplaceChild(
                "left_leg",
                CubeListBuilder.create()
                    .texOffs(22, 40).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(-2.0f, 12.0f, 1.6f)
            )

            partdefinition.addOrReplaceChild(
                "right_leg",
                CubeListBuilder.create()
                    .texOffs(22, 40).mirror().addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(2.0f, 12.0f, 1.6f)
            )

            return LayerDefinition.create(meshdefinition, 64, 64)
        }
    }

    private val head: ModelPart = root.getChild("head")
    private val body: ModelPart = root.getChild("body")
    private val leftWing: ModelPart = body.getChild("left_wing")
    private val rightWing: ModelPart = body.getChild("right_wing")
    private val tailBase: ModelPart = body.getChild("tail_base")
    private val tailTip: ModelPart = tailBase.getChild("tail_tip")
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
        val speedFactor = limbSwingAmount.coerceIn(0.0f, 1.0f)
        val wingFreq = 0.42f
        val flap = Mth.sin(ageInTicks * wingFreq) * (0.55f + speedFactor * 0.15f)

        // Плавное парение с фиксированной частотой (без скачков фазы при смене скорости)
        val hoverBob = -Mth.cos(ageInTicks * wingFreq) * 0.75f
        val bodyPitch = 0.14f + speedFactor * 0.24f
        val bodyRoll = Mth.sin(ageInTicks * 0.11f) * 0.04f

        body.y = hoverBob
        body.xRot = bodyPitch
        body.zRot = bodyRoll

        head.y = 0.5f + hoverBob
        head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f)
        head.xRot = headPitch * (Math.PI.toFloat() / 180.0f) - speedFactor * 0.12f

        leftWing.yRot = 0.35f - flap
        rightWing.yRot = -0.35f + flap

        // Ноги слегка разведены наружу и плавно качаются в потоке воздуха
        val legDrift = Mth.sin(ageInTicks * 0.16f) * 0.11f
        val baseLegPitch = 0.28f + speedFactor * 0.28f
        leftLeg.y = 12.0f + hoverBob - speedFactor * 0.35f
        rightLeg.y = 12.0f + hoverBob - speedFactor * 0.35f
        leftLeg.xRot = baseLegPitch + legDrift
        rightLeg.xRot = baseLegPitch + 0.15f - legDrift
        leftLeg.zRot = 0.08f + bodyRoll * 0.4f
        rightLeg.zRot = -0.08f + bodyRoll * 0.4f

        // Руки дышат и поддерживают баланс в полёте
        val breathe = Mth.sin(ageInTicks * 0.14f)
        val armSway = Mth.cos(ageInTicks * 0.11f) * 0.08f
        val slash = Mth.sin(attackTime * Math.PI.toFloat()) * 1.45f

        leftArm.y = 2.0f + hoverBob
        rightArm.y = 2.0f + hoverBob
        rightArm.zRot = -0.15f - breathe * 0.05f - speedFactor * 0.08f
        leftArm.zRot = 0.15f + breathe * 0.05f + speedFactor * 0.08f
        rightArm.xRot = -0.28f + armSway - speedFactor * 0.18f - slash
        leftArm.xRot = -0.28f - armSway - speedFactor * 0.18f - slash * 0.65f

        // Волнообразное движение хвоста (основание + пика)
        val tailWave = Mth.sin(ageInTicks * 0.18f)
        tailBase.xRot = -0.45f - speedFactor * 0.18f + tailWave * 0.15f
        tailBase.yRot = Mth.cos(ageInTicks * 0.14f) * 0.22f
        tailTip.xRot = -0.18f + Mth.sin(ageInTicks * 0.18f - 0.9f) * 0.22f
        tailTip.yRot = Mth.cos(ageInTicks * 0.14f - 0.9f) * 0.25f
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
