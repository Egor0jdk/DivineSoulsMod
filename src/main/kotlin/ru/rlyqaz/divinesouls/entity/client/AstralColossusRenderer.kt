package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.model.EntityModel
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.model.geom.PartPose
import net.minecraft.client.model.geom.builders.CubeDeformation
import net.minecraft.client.model.geom.builders.CubeListBuilder
import net.minecraft.client.model.geom.builders.LayerDefinition
import net.minecraft.client.model.geom.builders.MeshDefinition
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.AstralColossusEntity

/** AstralColossusRenderer — Рендерер Астрального колосса с анимацией сокрушительного удара двумя руками о землю */
class AstralColossusRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<AstralColossusEntity, AstralColossusRenderer.ColossusModel>(context, ColossusModel(), 0.95f) {

    companion object {
        private val TEXTURE = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/astral_colossus.png")
    }

    override fun getTextureLocation(entity: AstralColossusEntity): ResourceLocation = TEXTURE

    class ColossusModel : EntityModel<AstralColossusEntity>() {
        private val root: ModelPart
        private val body: ModelPart
        private val head: ModelPart
        private val rightArm: ModelPart
        private val leftArm: ModelPart
        private val rightLeg: ModelPart
        private val leftLeg: ModelPart

        init {
            val mesh = MeshDefinition()
            val part = mesh.root
            part.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-8.0f, -12.0f, -5.0f, 16.0f, 12.0f, 10.0f, CubeDeformation(0.0f))
                    .texOffs(0, 42).addBox(-5.0f, 0.0f, -3.5f, 10.0f, 5.0f, 7.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 7.0f, 0.0f)
            )
            part.addOrReplaceChild(
                "head",
                CubeListBuilder.create().texOffs(34, 22).addBox(-4.0f, -5.0f, -6.5f, 8.0f, 8.0f, 8.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, -6.0f, -2.5f)
            )
            part.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create().texOffs(0, 22).addBox(-5.0f, -2.0f, -3.0f, 5.0f, 20.0f, 6.0f, CubeDeformation(0.0f)),
                PartPose.offset(-8.0f, -3.0f, 0.0f)
            )
            part.addOrReplaceChild(
                "left_arm",
                CubeListBuilder.create().texOffs(0, 22).mirror().addBox(0.0f, -2.0f, -3.0f, 5.0f, 20.0f, 6.0f, CubeDeformation(0.0f)),
                PartPose.offset(8.0f, -3.0f, 0.0f)
            )
            part.addOrReplaceChild(
                "right_leg",
                CubeListBuilder.create().texOffs(34, 38).addBox(-3.0f, 0.0f, -3.0f, 6.0f, 12.0f, 6.0f, CubeDeformation(0.0f)),
                PartPose.offset(-4.2f, 12.0f, 0.0f)
            )
            part.addOrReplaceChild(
                "left_leg",
                CubeListBuilder.create().texOffs(34, 38).mirror().addBox(-3.0f, 0.0f, -3.0f, 6.0f, 12.0f, 6.0f, CubeDeformation(0.0f)),
                PartPose.offset(4.2f, 12.0f, 0.0f)
            )
            root = LayerDefinition.create(mesh, 64, 64).bakeRoot()
            body = root.getChild("body"); head = root.getChild("head")
            rightArm = root.getChild("right_arm"); leftArm = root.getChild("left_arm")
            rightLeg = root.getChild("right_leg"); leftLeg = root.getChild("left_leg")
        }

        override fun setupAnim(entity: AstralColossusEntity, limbSwing: Float, limbSwingAmount: Float, ageInTicks: Float, netHeadYaw: Float, headPitch: Float) {
            head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.65f
            head.xRot = headPitch * (Math.PI.toFloat() / 180.0f) * 0.55f
            val walk = Mth.cos(limbSwing * 0.60f) * 1.0f * limbSwingAmount
            rightLeg.xRot = -walk
            leftLeg.xRot = walk

            val slam = entity.slamAnimTicks
            if (slam != 0) {
                when (slam) {
                    12, 11, 10, 9 -> {
                        val up = (13 - slam) / 4.0f
                        rightArm.xRot = -2.55f * up
                        leftArm.xRot = -2.55f * up
                        rightArm.zRot = 0.22f * up
                        leftArm.zRot = -0.22f * up
                        body.xRot = -0.10f * up
                        body.y = 7.0f
                        rightArm.y = -3.0f
                        leftArm.y = -3.0f
                    }
                    8, 7, 6, 5 -> {
                        val down = (9 - slam) / 4.0f
                        val armAngle = Mth.lerp(down, -2.55f, 0.52f)
                        rightArm.xRot = armAngle
                        leftArm.xRot = armAngle
                        rightArm.zRot = 0.06f
                        leftArm.zRot = -0.06f
                        body.xRot = 0.16f * down
                        body.y = 7.0f + 1.2f * down
                        rightArm.y = -3.0f + 1.2f * down
                        leftArm.y = -3.0f + 1.2f * down
                    }
                    else -> {
                        val recover = slam / 4.0f
                        rightArm.xRot = 0.52f * recover
                        leftArm.xRot = 0.52f * recover
                        rightArm.zRot = 0.0f
                        leftArm.zRot = 0.0f
                        body.xRot = 0.16f * recover
                        body.y = 7.0f + 1.2f * recover
                        rightArm.y = -3.0f + 1.2f * recover
                        leftArm.y = -3.0f + 1.2f * recover
                    }
                }
                return
            }

            body.xRot = 0.0f
            body.y = 7.0f
            rightArm.y = -3.0f
            leftArm.y = -3.0f
            rightArm.zRot = 0.0f
            leftArm.zRot = 0.0f

            val smash = Mth.sin(attackTime * Math.PI.toFloat())
            if (smash != 0.0f && attackTime != 0.0f) {
                rightArm.xRot = -2.1f * smash
                leftArm.xRot = -2.1f * smash
            } else {
                rightArm.xRot = walk * 0.75f
                leftArm.xRot = -walk * 0.75f
            }
        }

        override fun renderToBuffer(poseStack: PoseStack, buffer: VertexConsumer, packedLight: Int, packedOverlay: Int, color: Int) {
            root.render(poseStack, buffer, packedLight, packedOverlay, color)
        }
    }
}
