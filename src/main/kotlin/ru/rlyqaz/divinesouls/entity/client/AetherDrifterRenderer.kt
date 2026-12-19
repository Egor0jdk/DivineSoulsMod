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
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.AetherDrifterEntity

/** AetherDrifterRenderer — Рендерер — Эфирный скиталец (крылатый мечник Финальной Аллеи) */
class AetherDrifterRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<AetherDrifterEntity, AetherDrifterRenderer.DrifterModel>(context, DrifterModel(), 0.5f) {

    companion object {
        private val TEXTURE = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/aether_drifter.png")
    }

    override fun getTextureLocation(entity: AetherDrifterEntity): ResourceLocation = TEXTURE

    class DrifterModel : EntityModel<AetherDrifterEntity>(RenderType::entityCutoutNoCull) {
        private val root: ModelPart
        private val body: ModelPart
        private val head: ModelPart
        private val rightArm: ModelPart
        private val leftArm: ModelPart
        private val tail: ModelPart

        init {
            val mesh = MeshDefinition()
            val part = mesh.root
            val bodyPart = part.addOrReplaceChild(
                "body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.0f, 0.0f, -2.0f, 8.0f, 12.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f)
            )
            bodyPart.addOrReplaceChild(
                "head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f)
            )
            bodyPart.addOrReplaceChild(
                "tail",
                CubeListBuilder.create().texOffs(24, 16).addBox(-4.0f, 0.0f, -2.0f, 8.0f, 7.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 12.0f, 0.0f)
            )
            bodyPart.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create()
                    .texOffs(0, 32).addBox(-4.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f, CubeDeformation(0.0f))
                    .texOffs(32, 0).addBox(-2.0f, 8.0f, -14.0f, 0.0f, 3.0f, 13.0f, CubeDeformation(0.0f)),
                PartPose.offset(-4.0f, 2.0f, 0.0f)
            )
            bodyPart.addOrReplaceChild(
                "left_arm",
                CubeListBuilder.create()
                    .texOffs(0, 32).mirror().addBox(0.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f, CubeDeformation(0.0f))
                    .texOffs(32, 0).mirror().addBox(2.0f, 8.0f, -14.0f, 0.0f, 3.0f, 13.0f, CubeDeformation(0.0f)),
                PartPose.offset(4.0f, 2.0f, 0.0f)
            )
            root = LayerDefinition.create(mesh, 64, 64).bakeRoot()
            body = root.getChild("body"); head = body.getChild("head"); tail = body.getChild("tail")
            rightArm = body.getChild("right_arm"); leftArm = body.getChild("left_arm")
        }

        override fun setupAnim(entity: AetherDrifterEntity, limbSwing: Float, limbSwingAmount: Float, ageInTicks: Float, netHeadYaw: Float, headPitch: Float) {
            val pi = Math.PI.toFloat()
            body.y = Mth.sin(ageInTicks * 0.14f) * 1.2f
            head.yRot = netHeadYaw * (pi / 180.0f) * 0.85f
            head.xRot = headPitch * (pi / 180.0f) * 0.75f
            body.xRot = 0.08f + limbSwingAmount * 0.25f
            tail.xRot = 0.18f + limbSwingAmount * 0.35f + Mth.sin(ageInTicks * 0.18f) * 0.10f
            tail.zRot = Mth.sin(limbSwing * 0.5f) * 0.08f * limbSwingAmount

            val idleSway = Mth.sin(ageInTicks * 0.10f) * 0.06f
            val moveSwing = Mth.cos(limbSwing * 0.6662f) * 0.45f * limbSwingAmount

            var rightSlash = 0.0f
            var leftSlash = 0.0f
            var torsoTwist = Mth.sin(limbSwing * 0.6662f) * 0.08f * limbSwingAmount

            if (attackTime > 0.0f) {
                if (attackTime < 0.5f) {
                    val t1 = attackTime * 2.0f
                    rightSlash = Mth.sin(t1 * pi) * 1.85f
                    leftSlash = -Mth.sin(t1 * pi) * 0.25f
                    torsoTwist += Mth.sin(t1 * pi) * 0.28f
                } else {
                    val t2 = (attackTime - 0.5f) * 2.0f
                    leftSlash = Mth.sin(t2 * pi) * 1.85f
                    rightSlash = -Mth.sin(t2 * pi) * 0.25f
                    torsoTwist -= Mth.sin(t2 * pi) * 0.28f
                }
            }

            body.yRot = torsoTwist
            head.yRot -= torsoTwist * 0.6f

            rightArm.xRot = -0.35f + moveSwing - rightSlash + idleSway
            leftArm.xRot = -0.35f - moveSwing - leftSlash - idleSway
            rightArm.yRot = -rightSlash * 0.18f
            leftArm.yRot = leftSlash * 0.18f
            rightArm.zRot = 0.08f + idleSway + rightSlash * 0.12f
            leftArm.zRot = -0.08f - idleSway - leftSlash * 0.12f
        }

        override fun renderToBuffer(poseStack: PoseStack, buffer: VertexConsumer, packedLight: Int, packedOverlay: Int, color: Int) {
            root.render(poseStack, buffer, packedLight, packedOverlay, color)
        }
    }
}
