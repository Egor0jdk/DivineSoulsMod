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
import ru.rlyqaz.divinesouls.entity.custom.DeepslateArmadilloEntity

/** DeepslateArmadilloCurledModel — Отдельная 3D-модель скрученного в чешуйчатый шар Глубинного панголина */
class DeepslateArmadilloCurledModel(root: ModelPart) : EntityModel<DeepslateArmadilloEntity>() {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "deepslate_armadillo_curled"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            val curledShell = root.addOrReplaceChild(
                "curled_shell",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-5.0f, -10.0f, -5.0f, 10.0f, 10.0f, 10.0f, CubeDeformation(0.0f))
                    .texOffs(0, 20)
                    .addBox(-6.0f, -9.0f, -4.0f, 12.0f, 8.0f, 8.0f, CubeDeformation(0.0f))
                    .texOffs(0, 36)
                    .addBox(-4.0f, -11.0f, -6.0f, 8.0f, 10.0f, 12.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 24.0f, 0.0f)
            )

            curledShell.addOrReplaceChild(
                "wrapped_tail",
                CubeListBuilder.create()
                    .texOffs(40, 0)
                    .addBox(4.5f, -7.5f, -3.5f, 2.0f, 5.0f, 7.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f)
            )

            return LayerDefinition.create(mesh, 64, 64)
        }
    }

    private val curledShell: ModelPart = root.getChild("curled_shell")

    override fun setupAnim(
        entity: DeepslateArmadilloEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        val hurtShake = if (entity.hurtTime != 0) Mth.sin(ageInTicks * 2.4f) * 0.08f else 0.0f
        curledShell.zRot = hurtShake
        curledShell.xRot = Mth.sin(ageInTicks * 0.1f) * 0.025f
    }

    override fun renderToBuffer(
        poseStack: PoseStack,
        vertexConsumer: VertexConsumer,
        packedLight: Int,
        packedOverlay: Int,
        color: Int
    ) {
        curledShell.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
    }
}
