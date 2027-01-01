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
import ru.rlyqaz.divinesouls.entity.custom.MimicEntity

class MimicModel(root: ModelPart) : EntityModel<MimicEntity>(RenderType::entityCutoutNoCull) {
    private val base: ModelPart = root.getChild("base")
    private val lid: ModelPart = root.getChild("lid")
    private val tongueBase: ModelPart = base.getChild("tongue_base")
    private val tongueMid: ModelPart = tongueBase.getChild("tongue_mid")
    private val tongueTip: ModelPart = tongueMid.getChild("tongue_tip")

    companion object {
        val LAYER_LOCATION = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "mimic"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            val base = root.addOrReplaceChild(
                "base",
                CubeListBuilder.create()
                    // Корпус нижнего сундука
                    .texOffs(0, 19).addBox(-7.0f, -10.0f, -7.0f, 14.0f, 10.0f, 14.0f, CubeDeformation.NONE)
                    // Мясистое дно пасти
                    .texOffs(24, 44).addBox(-6.0f, -10.05f, -6.0f, 12.0f, 0.2f, 12.0f, CubeDeformation.NONE)
                    // Нижние плоские зубы (толщина 0.0f!) — отдельная полоса UV (36, 44..52)
                    .texOffs(0, 44).addBox(-6.0f, -12.0f, -6.85f, 12.0f, 2.0f, 0.0f, CubeDeformation.NONE)
                    .texOffs(0, 34).addBox(-6.85f, -12.0f, -6.0f, 0.0f, 2.0f, 10.0f, CubeDeformation.NONE)
                    .texOffs(0, 34).addBox(6.85f, -12.0f, -6.0f, 0.0f, 2.0f, 10.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 24.0f, 0.0f)
            )

            // Язык растёт из глубины пасти (Y = -10.6f) и тянется вперёд поверх передней губы, сужаясь (6 -> 4 -> 2)
            val tongueBase = base.addOrReplaceChild(
                "tongue_base",
                CubeListBuilder.create()
                    .texOffs(0, 57).addBox(-3.0f, -0.4f, -4.5f, 6.0f, 0.8f, 4.5f, CubeDeformation.NONE),
                PartPose.offset(0.0f, -10.65f, 0.5f)
            )

            val tongueMid = tongueBase.addOrReplaceChild(
                "tongue_mid",
                CubeListBuilder.create()
                    .texOffs(22, 57).addBox(-2.0f, -0.35f, -4.2f, 4.0f, 0.7f, 4.2f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 0.0f, -4.3f)
            )

            tongueMid.addOrReplaceChild(
                "tongue_tip",
                CubeListBuilder.create()
                    .texOffs(40, 57).addBox(-1.0f, -0.3f, -3.2f, 2.0f, 0.6f, 3.2f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 0.0f, -4.0f)
            )

            root.addOrReplaceChild(
                "lid",
                CubeListBuilder.create()
                    // Верхняя крышка сундука
                    .texOffs(0, 0).addBox(-7.0f, -5.0f, -14.0f, 14.0f, 5.0f, 14.0f, CubeDeformation.NONE)
                    // Замок
                    .texOffs(0, 0).addBox(-1.0f, -2.0f, -15.0f, 2.0f, 4.0f, 1.0f, CubeDeformation.NONE)
                    // Верхнее нёбо пасти
                    .texOffs(24, 44).addBox(-6.0f, -0.05f, -13.0f, 12.0f, 0.2f, 12.0f, CubeDeformation.NONE)
                    // Верхние плоские зубы (толщина 0.0f!) — отдельная полоса UV (36, 48..52)
                    .texOffs(0, 48).addBox(-6.0f, 0.0f, -13.85f, 12.0f, 2.0f, 0.0f, CubeDeformation.NONE)
                    .texOffs(0, 38).addBox(-6.85f, 0.0f, -13.0f, 0.0f, 2.0f, 10.0f, CubeDeformation.NONE)
                    .texOffs(0, 38).addBox(6.85f, 0.0f, -13.0f, 0.0f, 2.0f, 10.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 14.0f, 7.0f)
            )

            return LayerDefinition.create(mesh, 64, 64)
        }
    }

    override fun setupAnim(
        entity: MimicEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        val openProgress = entity.getJawOpenProgress(ageInTicks - entity.tickCount)
        val chomp = if (openProgress > 0.05f) Mth.sin(ageInTicks * 0.65f) * 0.14f * openProgress else 0.0f
        lid.xRot = -(openProgress * 0.92f + chomp).coerceAtLeast(0.0f)

        val tongueVisible = openProgress > 0.15f
        tongueBase.visible = tongueVisible
        tongueMid.visible = tongueVisible
        tongueTip.visible = tongueVisible
        if (tongueVisible) {
            // Отрицательный xRot поднимает язык ВВЕРХ поверх передней стенки сундука!
            tongueBase.xRot = -0.32f + Mth.sin(ageInTicks * 0.50f) * 0.08f
            tongueBase.yRot = Mth.cos(ageInTicks * 0.35f) * 0.14f
            tongueMid.xRot = 0.24f + Mth.sin(ageInTicks * 0.50f - 0.7f) * 0.14f
            tongueTip.xRot = 0.28f + Mth.sin(ageInTicks * 0.50f - 1.4f) * 0.22f
        }
    }

    override fun renderToBuffer(
        poseStack: PoseStack,
        vertexConsumer: VertexConsumer,
        packedLight: Int,
        packedOverlay: Int,
        color: Int
    ) {
        base.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        lid.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
    }
}
