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
import ru.rlyqaz.divinesouls.entity.custom.AetherFinchEntity

/** AetherFinchModel — 3D-модель Эфирной пичуги с 2 состояниями: посадка и полёт */
class AetherFinchModel(root: ModelPart) : EntityModel<AetherFinchEntity>() {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "aether_finch"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            val body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-2.0f, -2.0f, -3.0f, 4.0f, 4.0f, 6.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 20.0f, 0.0f)
            )

            body.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(0, 10).addBox(-1.5f, -3.0f, -2.5f, 3.0f, 3.0f, 3.0f, CubeDeformation(0.0f))
                    .texOffs(12, 10).addBox(-0.5f, -2.0f, -4.0f, 1.0f, 1.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(18, 10).addBox(0.0f, -5.0f, -1.5f, 0.0f, 2.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, -1.5f, -2.0f)
            )

            body.addOrReplaceChild(
                "tail",
                CubeListBuilder.create()
                    .texOffs(14, 0).addBox(-1.0f, -0.5f, 0.0f, 2.0f, 1.0f, 5.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(0.0f, -0.5f, 3.0f, -0.18f, 0.0f, 0.0f)
            )

            body.addOrReplaceChild(
                "left_wing",
                CubeListBuilder.create()
                    .texOffs(0, 16).addBox(0.0f, 0.0f, -2.0f, 1.0f, 3.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(2.0f, -1.5f, 0.0f)
            )
            body.addOrReplaceChild(
                "right_wing",
                CubeListBuilder.create()
                    .texOffs(0, 16).mirror().addBox(-1.0f, 0.0f, -2.0f, 1.0f, 3.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(-2.0f, -1.5f, 0.0f)
            )

            val legBuilder = CubeListBuilder.create().texOffs(10, 16).addBox(-0.5f, 0.0f, -0.5f, 1.0f, 2.0f, 1.0f, CubeDeformation(0.0f))
            body.addOrReplaceChild("left_leg", legBuilder, PartPose.offset(1.0f, 2.0f, 0.0f))
            body.addOrReplaceChild("right_leg", legBuilder, PartPose.offset(-1.0f, 2.0f, 0.0f))

            return LayerDefinition.create(mesh, 32, 32)
        }
    }

    private val body: ModelPart = root.getChild("body")
    private val head: ModelPart = body.getChild("head")
    private val tail: ModelPart = body.getChild("tail")
    private val leftWing: ModelPart = body.getChild("left_wing")
    private val rightWing: ModelPart = body.getChild("right_wing")
    private val leftLeg: ModelPart = body.getChild("left_leg")
    private val rightLeg: ModelPart = body.getChild("right_leg")

    override fun setupAnim(
        entity: AetherFinchEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.85f
        head.xRot = headPitch * (Math.PI.toFloat() / 180.0f) * 0.75f

        if (entity.isPerched) {
            body.y = 20.0f
            body.xRot = -0.06f
            leftWing.zRot = 0.04f
            rightWing.zRot = -0.04f
            tail.xRot = -0.10f + Mth.sin(ageInTicks * 0.14f) * 0.07f
            leftLeg.xRot = 0.06f
            rightLeg.xRot = 0.06f
        } else {
            val bob = Mth.sin(ageInTicks * 0.35f) * 0.75f
            val flap = Mth.sin(ageInTicks * 1.45f) * 0.95f
            body.y = 19.2f + bob
            body.xRot = 0.22f
            leftWing.zRot = -0.85f + flap
            rightWing.zRot = 0.85f - flap
            tail.xRot = -0.25f + Mth.sin(ageInTicks * 0.35f) * 0.14f
            leftLeg.xRot = 0.85f
            rightLeg.xRot = 0.85f
        }
    }

    override fun renderToBuffer(poseStack: PoseStack, buffer: VertexConsumer, packedLight: Int, packedOverlay: Int, color: Int) {
        body.render(poseStack, buffer, packedLight, packedOverlay, color)
    }
}
