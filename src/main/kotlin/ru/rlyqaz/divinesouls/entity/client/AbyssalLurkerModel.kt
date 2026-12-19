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
import ru.rlyqaz.divinesouls.entity.custom.AbyssalLurkerEntity

/** AbyssalLurkerModel — 3D-модель и анимации — Глубинный соглядатай (пещерный охотник пост-Серафима) */
class AbyssalLurkerModel(root: ModelPart) : EntityModel<AbyssalLurkerEntity>() {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "abyssal_lurker"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            // Вытянутый назад ком-голова Clump (14 x 13 x 18) + нарост только на задней стороне (10 x 9 x 3)
            val clump = root.addOrReplaceChild(
                "clump_core",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-7.0f, -7.0f, -7.0f, 14.0f, 13.0f, 18.0f, CubeDeformation(0.0f))
                    .texOffs(0, 31)
                    .addBox(-5.0f, -5.0f, 11.0f, 10.0f, 9.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 10.0f, 0.0f)
            )

            // 10 корявых рук, торчащих из кома вверх, вперёд и по бокам (все берут текстуру с 3 разных UV-слотов рук)
            val armUp = CubeListBuilder.create().texOffs(0, 46).addBox(-1.5f, -11.0f, -1.5f, 3.0f, 11.0f, 3.0f, CubeDeformation(0.0f))
            val armFwd = CubeListBuilder.create().texOffs(12, 46).addBox(-1.5f, -1.5f, -11.0f, 3.0f, 3.0f, 11.0f, CubeDeformation(0.0f))
            val armSide = CubeListBuilder.create().texOffs(40, 46).addBox(0.0f, -1.5f, -1.5f, 11.0f, 3.0f, 3.0f, CubeDeformation(0.0f))

            // Верхние руки, нависающие над многоглазой мордой
            clump.addOrReplaceChild("arm_top_1", armUp, PartPose.offsetAndRotation(-2.5f, -6.0f, -2.0f, 0.55f, 0.2f, -0.35f))
            clump.addOrReplaceChild("arm_top_2", armUp, PartPose.offsetAndRotation(3.0f, -6.5f, 1.0f, 0.42f, -0.3f, 0.45f))
            clump.addOrReplaceChild("arm_top_3", armUp, PartPose.offsetAndRotation(0.0f, -7.0f, 3.5f, -0.35f, 0.15f, -0.18f))

            // Передние тянущиеся руки вокруг многоглазого центра
            clump.addOrReplaceChild("arm_front_1", armFwd, PartPose.offsetAndRotation(-6.5f, -2.0f, -4.0f, -0.15f, -0.38f, -0.25f))
            clump.addOrReplaceChild("arm_front_2", armFwd, PartPose.offsetAndRotation(6.5f, 1.5f, -4.5f, 0.22f, 0.42f, 0.3f))
            clump.addOrReplaceChild("arm_front_3", armFwd, PartPose.offsetAndRotation(-4.5f, 4.5f, -5.0f, 0.35f, -0.25f, 0.2f))

            // Боковые и задние выпирающие руки
            clump.addOrReplaceChild("arm_left_1", armSide, PartPose.offsetAndRotation(6.5f, -3.5f, 0.0f, 0.2f, -0.25f, -0.45f))
            clump.addOrReplaceChild("arm_left_2", armSide, PartPose.offsetAndRotation(6.0f, 2.5f, 3.5f, -0.3f, -0.45f, 0.35f))
            clump.addOrReplaceChild("arm_right_1", armSide, PartPose.offsetAndRotation(-6.5f, -3.0f, -1.0f, -0.2f, 2.85f, 0.45f))
            clump.addOrReplaceChild("arm_right_2", armSide, PartPose.offsetAndRotation(-6.0f, 2.0f, 3.0f, 0.25f, 2.65f, -0.35f))

            // 4 опорные кривые ноги снизу (3 x 10 x 3)
            val legBuilder = CubeListBuilder.create().texOffs(0, 62).addBox(-1.5f, 0.0f, -1.5f, 3.0f, 10.0f, 3.0f, CubeDeformation(0.0f))
            root.addOrReplaceChild("leg_fl", legBuilder, PartPose.offsetAndRotation(4.0f, 14.0f, -3.5f, -0.12f, 0.0f, -0.15f))
            root.addOrReplaceChild("leg_fr", legBuilder, PartPose.offsetAndRotation(-4.0f, 14.0f, -3.5f, -0.12f, 0.0f, 0.15f))
            root.addOrReplaceChild("leg_bl", legBuilder, PartPose.offsetAndRotation(4.5f, 14.0f, 4.0f, 0.15f, 0.0f, -0.18f))
            root.addOrReplaceChild("leg_br", legBuilder, PartPose.offsetAndRotation(-4.5f, 14.0f, 4.0f, 0.15f, 0.0f, 0.18f))

            return LayerDefinition.create(mesh, 128, 128)
        }
    }

    private val clump: ModelPart = root.getChild("clump_core")
    private val armTop1: ModelPart = clump.getChild("arm_top_1")
    private val armTop2: ModelPart = clump.getChild("arm_top_2")
    private val armTop3: ModelPart = clump.getChild("arm_top_3")
    private val armFront1: ModelPart = clump.getChild("arm_front_1")
    private val armFront2: ModelPart = clump.getChild("arm_front_2")
    private val armFront3: ModelPart = clump.getChild("arm_front_3")
    private val armLeft1: ModelPart = clump.getChild("arm_left_1")
    private val armLeft2: ModelPart = clump.getChild("arm_left_2")
    private val armRight1: ModelPart = clump.getChild("arm_right_1")
    private val armRight2: ModelPart = clump.getChild("arm_right_2")

    private val legFl: ModelPart = root.getChild("leg_fl")
    private val legFr: ModelPart = root.getChild("leg_fr")
    private val legBl: ModelPart = root.getChild("leg_bl")
    private val legBr: ModelPart = root.getChild("leg_br")

    override fun setupAnim(
        entity: AbyssalLurkerEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        val waddle = Mth.sin(limbSwing * 0.8f) * 0.14f * limbSwingAmount
        clump.y = 10.0f + Mth.sin(ageInTicks * 0.18f) * 0.45f
        clump.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.45f
        clump.zRot = waddle

        // Хаотичное шевеление и тянущиеся движения всего клубка рук
        val t = ageInTicks * 0.16f
        val slash = Mth.sin(attackTime * Math.PI.toFloat()) * 0.9f
        armTop1.xRot = 0.55f + Mth.sin(t) * 0.22f + slash
        armTop2.xRot = 0.42f + Mth.cos(t * 1.1f) * 0.22f + slash
        armTop3.zRot = -0.18f + Mth.sin(t * 0.9f) * 0.2f

        armFront1.yRot = -0.38f + Mth.sin(t * 1.2f) * 0.25f + slash
        armFront2.yRot = 0.42f + Mth.cos(t * 1.15f) * 0.25f - slash
        armFront3.xRot = 0.35f + Mth.sin(t * 1.3f) * 0.22f - slash

        armLeft1.zRot = -0.45f + Mth.sin(t) * 0.25f
        armLeft2.zRot = 0.35f + Mth.cos(t * 1.2f) * 0.25f
        armRight1.zRot = 0.45f - Mth.sin(t * 1.1f) * 0.25f
        armRight2.zRot = -0.35f - Mth.cos(t) * 0.25f

        val walk = Mth.cos(limbSwing * 0.8f) * 0.95f * limbSwingAmount
        legFl.xRot = -0.12f + walk
        legBr.xRot = 0.15f + walk
        legFr.xRot = -0.12f - walk
        legBl.xRot = 0.15f - walk
    }

    override fun renderToBuffer(
        poseStack: PoseStack,
        vertexConsumer: VertexConsumer,
        packedLight: Int,
        packedOverlay: Int,
        color: Int
    ) {
        clump.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        legFl.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        legFr.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        legBl.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        legBr.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
    }
}
