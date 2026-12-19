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
import ru.rlyqaz.divinesouls.entity.custom.FallenSeraphEntity

/** FallenSeraphModel — 3D-модель и анимации — Падший Серафим (босс Усопших земель) */
class FallenSeraphModel(root: ModelPart) :
    EntityModel<FallenSeraphEntity>(RenderType::entityCutoutNoCull) {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "fallen_seraph"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            // Центральное всевидящее Око Серафима (10 x 10 x 10) + сияющий нимб над ним (14 x 2 x 14)
            val core = root.addOrReplaceChild(
                "core_eye",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-5.0f, -5.0f, -5.0f, 10.0f, 10.0f, 10.0f, CubeDeformation(0.0f))
                    .texOffs(40, 0)
                    .addBox(-7.0f, -11.0f, -7.0f, 14.0f, 2.0f, 14.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 4.0f, 0.0f)
            )

            // Внешнее кольцо Офанима с глазами (4 сегмента 26 x 3 x 3 по периметру квадрата 26x26)
            core.addOrReplaceChild(
                "outer_ring",
                CubeListBuilder.create()
                    .texOffs(0, 20).addBox(-13.0f, -1.5f, -14.5f, 26.0f, 3.0f, 3.0f, CubeDeformation(0.0f))
                    .texOffs(0, 20).addBox(-13.0f, -1.5f, 11.5f, 26.0f, 3.0f, 3.0f, CubeDeformation(0.0f))
                    .texOffs(0, 26).addBox(-14.5f, -1.5f, -11.5f, 3.0f, 3.0f, 23.0f, CubeDeformation(0.0f))
                    .texOffs(0, 26).addBox(11.5f, -1.5f, -11.5f, 3.0f, 3.0f, 23.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(0.0f, 0.0f, 0.0f, 0.35f, 0.0f, 0.25f)
            )

            // Внутреннее пересекающееся кольцо Офанима с глазами (20 x 2.5 x 20)
            core.addOrReplaceChild(
                "inner_ring",
                CubeListBuilder.create()
                    .texOffs(52, 20).addBox(-10.0f, -1.0f, -11.0f, 20.0f, 2.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(52, 20).addBox(-10.0f, -1.0f, 9.0f, 20.0f, 2.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(52, 25).addBox(-11.0f, -1.0f, -9.0f, 2.0f, 2.0f, 18.0f, CubeDeformation(0.0f))
                    .texOffs(52, 25).addBox(9.0f, -1.0f, -9.0f, 2.0f, 2.0f, 18.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(0.0f, 0.0f, 0.0f, -0.45f, 0.4f, -0.35f)
            )

            // 6 крыльев Серафима (верхняя пара 22x14, средняя 26x14, нижняя 20x12)
            val upperWingLeft = CubeListBuilder.create()
                .texOffs(0, 52).addBox(0.0f, -10.0f, 0.0f, 22.0f, 14.0f, 0.0f, CubeDeformation(0.0f))
            val upperWingRight = CubeListBuilder.create()
                .texOffs(0, 52).mirror().addBox(-22.0f, -10.0f, 0.0f, 22.0f, 14.0f, 0.0f, CubeDeformation(0.0f))

            val midWingLeft = CubeListBuilder.create()
                .texOffs(0, 66).addBox(0.0f, -7.0f, 0.0f, 26.0f, 14.0f, 0.0f, CubeDeformation(0.0f))
            val midWingRight = CubeListBuilder.create()
                .texOffs(0, 66).mirror().addBox(-26.0f, -7.0f, 0.0f, 26.0f, 14.0f, 0.0f, CubeDeformation(0.0f))

            val lowerWingLeft = CubeListBuilder.create()
                .texOffs(0, 80).addBox(0.0f, -2.0f, 0.0f, 20.0f, 12.0f, 0.0f, CubeDeformation(0.0f))
            val lowerWingRight = CubeListBuilder.create()
                .texOffs(0, 80).mirror().addBox(-20.0f, -2.0f, 0.0f, 20.0f, 12.0f, 0.0f, CubeDeformation(0.0f))

            core.addOrReplaceChild("upper_left_wing", upperWingLeft, PartPose.offsetAndRotation(4.0f, -4.0f, 2.0f, 0.0f, -0.25f, -0.55f))
            core.addOrReplaceChild("upper_right_wing", upperWingRight, PartPose.offsetAndRotation(-4.0f, -4.0f, 2.0f, 0.0f, 0.25f, 0.55f))

            core.addOrReplaceChild("mid_left_wing", midWingLeft, PartPose.offsetAndRotation(5.0f, 0.0f, 3.0f, 0.0f, -0.35f, 0.0f))
            core.addOrReplaceChild("mid_right_wing", midWingRight, PartPose.offsetAndRotation(-5.0f, 0.0f, 3.0f, 0.0f, 0.35f, 0.0f))

            core.addOrReplaceChild("lower_left_wing", lowerWingLeft, PartPose.offsetAndRotation(4.0f, 4.0f, 2.0f, 0.0f, -0.25f, 0.6f))
            core.addOrReplaceChild("lower_right_wing", lowerWingRight, PartPose.offsetAndRotation(-4.0f, 4.0f, 2.0f, 0.0f, 0.25f, -0.6f))

            return LayerDefinition.create(mesh, 128, 128)
        }
    }

    private val core: ModelPart = root.getChild("core_eye")
    private val outerRing: ModelPart = core.getChild("outer_ring")
    private val innerRing: ModelPart = core.getChild("inner_ring")
    private val upperLeftWing: ModelPart = core.getChild("upper_left_wing")
    private val upperRightWing: ModelPart = core.getChild("upper_right_wing")
    private val midLeftWing: ModelPart = core.getChild("mid_left_wing")
    private val midRightWing: ModelPart = core.getChild("mid_right_wing")
    private val lowerLeftWing: ModelPart = core.getChild("lower_left_wing")
    private val lowerRightWing: ModelPart = core.getChild("lower_right_wing")

    override fun setupAnim(
        entity: FallenSeraphEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        val p2 = entity.isPhaseTwo()
        val ringSpeed = if (p2) 0.14f else 0.055f

        core.y = 4.0f + Mth.sin(ageInTicks * 0.12f) * 1.4f
        core.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.45f

        // Пересекающиеся кольца Офанима вращаются в противофазе
        outerRing.yRot = ageInTicks * ringSpeed
        outerRing.xRot = 0.35f + Mth.sin(ageInTicks * ringSpeed * 0.7f) * 0.25f

        innerRing.yRot = -ageInTicks * ringSpeed * 1.35f
        innerRing.zRot = -0.35f + Mth.cos(ageInTicks * ringSpeed * 0.85f) * 0.3f

        // 6 крыльев машут величественной волной со сдвигом фазы между парами
        val flapSpeed = if (p2) 0.34f else 0.22f
        val flap1 = Mth.sin(ageInTicks * flapSpeed) * 0.38f
        val flap2 = Mth.sin(ageInTicks * flapSpeed - 0.7f) * 0.42f
        val flap3 = Mth.sin(ageInTicks * flapSpeed - 1.4f) * 0.35f

        upperLeftWing.yRot = -0.25f + flap1
        upperRightWing.yRot = 0.25f - flap1

        midLeftWing.yRot = -0.35f + flap2
        midRightWing.yRot = 0.35f - flap2

        lowerLeftWing.yRot = -0.25f + flap3
        lowerRightWing.yRot = 0.25f - flap3
    }

    override fun renderToBuffer(
        poseStack: PoseStack,
        vertexConsumer: VertexConsumer,
        packedLight: Int,
        packedOverlay: Int,
        color: Int
    ) {
        core.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
    }
}
