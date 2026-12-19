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
import ru.rlyqaz.divinesouls.entity.custom.NightmareSpitterEntity

/** NightmareSpitterModel — 3D-модель и анимации — Кошмарный плевун */
class NightmareSpitterModel(root: ModelPart) : EntityModel<NightmareSpitterEntity>() {
    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "nightmare_spitter"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            // Вытянутая трёхглазая маска-голова в капюшоне (8 x 9 x 8)
            root.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-4.0f, -9.0f, -4.0f, 8.0f, 9.0f, 8.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 3.0f, 0.0f)
            )

            // Худой вытянутый торс-саван (8 x 14 x 4)
            val body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 17)
                    .addBox(-4.0f, 0.0f, -2.0f, 8.0f, 14.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 3.0f, 0.0f)
            )

            // Развевающийся шлейф савана снизу (6 x 7 x 3)
            body.addOrReplaceChild(
                "robe_tail",
                CubeListBuilder.create()
                    .texOffs(24, 17)
                    .addBox(-3.0f, 0.0f, -1.5f, 6.0f, 7.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 14.0f, 0.0f)
            )

            // Костлявые длинные руки (3 x 14 x 3)
            root.addOrReplaceChild(
                "left_arm",
                CubeListBuilder.create()
                    .texOffs(32, 0)
                    .addBox(0.0f, -1.0f, -1.5f, 3.0f, 14.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offset(4.0f, 4.0f, 0.0f)
            )
            root.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create()
                    .texOffs(32, 0).mirror()
                    .addBox(-3.0f, -1.0f, -1.5f, 3.0f, 14.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offset(-4.0f, 4.0f, 0.0f)
            )

            return LayerDefinition.create(mesh, 64, 64)
        }
    }

    private val head: ModelPart = root.getChild("head")
    private val body: ModelPart = root.getChild("body")
    private val robeTail: ModelPart = body.getChild("robe_tail")
    private val leftArm: ModelPart = root.getChild("left_arm")
    private val rightArm: ModelPart = root.getChild("right_arm")

    override fun setupAnim(
        entity: NightmareSpitterEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        val hover = Mth.sin(ageInTicks * 0.14f) * 1.1f
        head.y = 3.0f + hover
        body.y = 3.0f + hover
        leftArm.y = 4.0f + hover
        rightArm.y = 4.0f + hover

        head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.85f
        head.xRot = headPitch * (Math.PI.toFloat() / 180.0f) * 0.7f

        val sway = Mth.sin(ageInTicks * 0.16f) * 0.14f
        leftArm.zRot = -0.16f - sway
        rightArm.zRot = 0.16f + sway
        leftArm.xRot = -0.22f + Mth.cos(ageInTicks * 0.11f) * 0.1f
        rightArm.xRot = -0.22f + Mth.cos(ageInTicks * 0.11f) * 0.1f
        robeTail.xRot = 0.22f + Mth.sin(ageInTicks * 0.2f) * 0.15f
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
