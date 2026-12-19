package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.model.ArmedModel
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
import net.minecraft.world.entity.HumanoidArm
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.SpectralKnightEntity

/** SpectralKnightModel — 3D-модель и анимации — Призрачный рыцарь (дух воина Инсомнии) */
class SpectralKnightModel(root: ModelPart) :
    EntityModel<SpectralKnightEntity>(RenderType::entityTranslucent), ArmedModel {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "spectral_knight"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            root.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, CubeDeformation(0.0f))
                    .texOffs(32, 0)
                    .addBox(-1.0f, -12.0f, -4.0f, 2.0f, 4.0f, 8.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 1.0f, 0.0f)
            )

            val body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 16)
                    .addBox(-4.0f, 0.0f, -2.0f, 8.0f, 12.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 1.0f, 0.0f)
            )
            body.addOrReplaceChild(
                "ghost_tail",
                CubeListBuilder.create()
                    .texOffs(24, 16)
                    .addBox(-4.0f, 0.0f, -2.0f, 8.0f, 7.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 12.0f, 0.0f)
            )

            root.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create()
                    .texOffs(0, 34)
                    .addBox(-4.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f, CubeDeformation(0.0f))
                    .texOffs(16, 34)
                    .addBox(-5.0f, -3.0f, -3.0f, 5.0f, 4.0f, 5.0f, CubeDeformation(0.0f)),
                PartPose.offset(-4.0f, 3.0f, 0.0f)
            )

            root.addOrReplaceChild(
                "left_arm",
                CubeListBuilder.create()
                    .texOffs(0, 34).mirror()
                    .addBox(0.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f, CubeDeformation(0.0f))
                    .texOffs(16, 34).mirror()
                    .addBox(0.0f, -3.0f, -3.0f, 5.0f, 4.0f, 5.0f, CubeDeformation(0.0f)),
                PartPose.offset(4.0f, 3.0f, 0.0f)
            )

            return LayerDefinition.create(mesh, 64, 64)
        }
    }

    private val head: ModelPart = root.getChild("head")
    private val body: ModelPart = root.getChild("body")
    private val ghostTail: ModelPart = body.getChild("ghost_tail")
    private val rightArm: ModelPart = root.getChild("right_arm")
    private val leftArm: ModelPart = root.getChild("left_arm")

    override fun setupAnim(
        entity: SpectralKnightEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        val hover = Mth.sin(ageInTicks * 0.14f) * 1.1f
        head.y = 1.0f + hover
        body.y = 1.0f + hover
        rightArm.y = 3.0f + hover
        leftArm.y = 3.0f + hover

        head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.85f
        head.xRot = headPitch * (Math.PI.toFloat() / 180.0f) * 0.75f

        body.xRot = 0.08f + limbSwingAmount * 0.22f
        ghostTail.xRot = 0.18f + limbSwingAmount * 0.35f + Mth.sin(ageInTicks * 0.18f) * 0.10f

        val slash = Mth.sin(attackTime * Math.PI.toFloat()) * 1.65f
        val idleSway = Mth.sin(ageInTicks * 0.09f) * 0.05f
        rightArm.xRot = (if (entity.isAggressive) -0.55f else -0.20f) - slash + idleSway
        rightArm.zRot = 0.08f + idleSway
        leftArm.xRot = -0.18f - idleSway
        leftArm.zRot = -0.12f - idleSway
    }

    override fun translateToHand(side: HumanoidArm, poseStack: PoseStack) {
        val arm = if (side == HumanoidArm.RIGHT) rightArm else leftArm
        arm.translateAndRotate(poseStack)
        poseStack.translate(if (side == HumanoidArm.RIGHT) -0.10 else 0.10, 0.0, 0.0)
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
        rightArm.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        leftArm.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
    }
}
