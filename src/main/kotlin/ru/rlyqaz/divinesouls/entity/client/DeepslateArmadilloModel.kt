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

/** DeepslateArmadilloModel — 3D-модель и анимации — Глубинносланцевый броненосец (таранный моб Хардмода) */
class DeepslateArmadilloModel(root: ModelPart) : EntityModel<DeepslateArmadilloEntity>() {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "deepslate_armadillo"),
            "main"
        )

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            // Основной сегментированный панцирь (10 x 8 x 14) + центральный купол-щиток (12 x 7 x 8)
            val shell = root.addOrReplaceChild(
                "shell",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-5.0f, -8.0f, -7.0f, 10.0f, 8.0f, 14.0f, CubeDeformation(0.0f))
                    .texOffs(0, 22)
                    .addBox(-6.0f, -9.0f, -4.0f, 12.0f, 7.0f, 8.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 19.0f, 0.0f)
            )

            // Голова с щитком на лбу (6 x 5 x 6) + ушки (2 x 3 x 1)
            shell.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(34, 0)
                    .addBox(-3.0f, -3.0f, -6.0f, 6.0f, 5.0f, 6.0f, CubeDeformation(0.0f))
                    .texOffs(48, 11)
                    .addBox(2.0f, -5.0f, -2.0f, 2.0f, 3.0f, 1.0f, CubeDeformation(0.0f))
                    .texOffs(48, 11).mirror()
                    .addBox(-4.0f, -5.0f, -2.0f, 2.0f, 3.0f, 1.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, -2.0f, -7.0f)
            )

            // Бронированный хвост (4 x 3 x 7)
            shell.addOrReplaceChild(
                "tail",
                CubeListBuilder.create()
                    .texOffs(36, 22)
                    .addBox(-2.0f, -1.5f, 0.0f, 4.0f, 3.0f, 7.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(0.0f, -2.0f, 7.0f, -0.35f, 0.0f, 0.0f)
            )

            // Мелкие передние лапки (2 x 4 x 2)
            val frontLeft = CubeListBuilder.create().texOffs(0, 38).addBox(0.0f, -1.0f, -1.0f, 2.0f, 5.0f, 2.0f, CubeDeformation(0.0f))
            val frontRight = CubeListBuilder.create().texOffs(0, 38).mirror().addBox(-2.0f, -1.0f, -1.0f, 2.0f, 5.0f, 2.0f, CubeDeformation(0.0f))
            root.addOrReplaceChild("front_left_leg", frontLeft, PartPose.offset(3.5f, 20.0f, -5.0f))
            root.addOrReplaceChild("front_right_leg", frontRight, PartPose.offset(-3.5f, 20.0f, -5.0f))

            // Чуть более крупные мощные задние лапы (3 x 6 x 3)
            val backLeft = CubeListBuilder.create().texOffs(10, 38).addBox(0.0f, 0.0f, -1.5f, 3.0f, 6.0f, 3.0f, CubeDeformation(0.0f))
            val backRight = CubeListBuilder.create().texOffs(10, 38).mirror().addBox(-3.0f, 0.0f, -1.5f, 3.0f, 6.0f, 3.0f, CubeDeformation(0.0f))
            root.addOrReplaceChild("back_left_leg", backLeft, PartPose.offset(4.0f, 18.0f, 4.0f))
            root.addOrReplaceChild("back_right_leg", backRight, PartPose.offset(-4.0f, 18.0f, 4.0f))

            return LayerDefinition.create(mesh, 64, 64)
        }
    }

    private val shell: ModelPart = root.getChild("shell")
    private val head: ModelPart = shell.getChild("head")
    private val tail: ModelPart = shell.getChild("tail")
    private val frontLeftLeg: ModelPart = root.getChild("front_left_leg")
    private val frontRightLeg: ModelPart = root.getChild("front_right_leg")
    private val backLeftLeg: ModelPart = root.getChild("back_left_leg")
    private val backRightLeg: ModelPart = root.getChild("back_right_leg")

    override fun setupAnim(
        entity: DeepslateArmadilloEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        val curled = entity.isCurled
        head.visible = !curled
        tail.visible = !curled
        frontLeftLeg.visible = !curled
        frontRightLeg.visible = !curled
        backLeftLeg.visible = !curled
        backRightLeg.visible = !curled

        if (curled) {
            // При сворачивании панцирь опускается плотно на землю
            shell.y = 24.0f
            shell.xRot = 0.08f
            return
        }

        shell.y = if (entity.isCharging) 20.0f else 19.0f
        shell.xRot = if (entity.isCharging) 0.14f else 0.0f

        head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.65f
        head.xRot = (if (entity.isCharging) 0.25f else 0.0f) + headPitch * (Math.PI.toFloat() / 180.0f) * 0.55f

        val speedMult = if (entity.isCharging) 1.45f else 0.85f
        val walk = Mth.cos(limbSwing * speedMult) * 1.15f * limbSwingAmount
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
        shell.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        frontLeftLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        frontRightLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        backLeftLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
        backRightLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color)
    }
}
