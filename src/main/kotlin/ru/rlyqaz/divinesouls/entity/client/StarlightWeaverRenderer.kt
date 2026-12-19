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
import ru.rlyqaz.divinesouls.entity.custom.StarlightWeaverEntity

/** StarlightWeaverRenderer — Рендерер — Звёздный ткач (маг Зала испытаний Финальной Аллеи) */
class StarlightWeaverRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<StarlightWeaverEntity, StarlightWeaverRenderer.WeaverModel>(context, WeaverModel(), 0.5f) {

    companion object {
        private val TEXTURE = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/starlight_weaver.png")
    }

    override fun getTextureLocation(entity: StarlightWeaverEntity): ResourceLocation = TEXTURE

    class WeaverModel : EntityModel<StarlightWeaverEntity>() {
        private val root: ModelPart
        private val body: ModelPart
        private val head: ModelPart
        private val hem: ModelPart
        private val rightArm: ModelPart
        private val leftArm: ModelPart
        private val orbitRing: ModelPart

        init {
            val mesh = MeshDefinition()
            val part = mesh.root
            val bodyPart = part.addOrReplaceChild(
                "body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.0f, 0.0f, -2.0f, 8.0f, 13.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f)
            )
            bodyPart.addOrReplaceChild(
                "head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f)
            )
            bodyPart.addOrReplaceChild(
                "hem",
                CubeListBuilder.create().texOffs(24, 16).addBox(-4.0f, 0.0f, -2.0f, 8.0f, 6.0f, 4.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 13.0f, 0.0f)
            )
            bodyPart.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create().texOffs(32, 0).addBox(-3.0f, -1.0f, -1.5f, 3.0f, 12.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offset(-4.0f, 2.0f, 0.0f)
            )
            bodyPart.addOrReplaceChild(
                "left_arm",
                CubeListBuilder.create().texOffs(32, 0).mirror().addBox(0.0f, -1.0f, -1.5f, 3.0f, 12.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offset(4.0f, 2.0f, 0.0f)
            )
            bodyPart.addOrReplaceChild(
                "orbit_ring",
                CubeListBuilder.create()
                    .texOffs(44, 0).addBox(-11.0f, -2.5f, -1.5f, 3.0f, 5.0f, 3.0f, CubeDeformation(0.0f))
                    .texOffs(44, 0).addBox(8.0f, -2.5f, -1.5f, 3.0f, 5.0f, 3.0f, CubeDeformation(0.0f))
                    .texOffs(44, 0).addBox(-1.5f, -2.5f, -11.0f, 3.0f, 5.0f, 3.0f, CubeDeformation(0.0f))
                    .texOffs(44, 0).addBox(-1.5f, -2.5f, 8.0f, 3.0f, 5.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(0.0f, 7.0f, 0.0f, 0.25f, 0.0f, 0.20f)
            )
            root = LayerDefinition.create(mesh, 64, 64).bakeRoot()
            body = root.getChild("body"); head = body.getChild("head"); hem = body.getChild("hem")
            rightArm = body.getChild("right_arm"); leftArm = body.getChild("left_arm"); orbitRing = body.getChild("orbit_ring")
        }

        override fun setupAnim(entity: StarlightWeaverEntity, limbSwing: Float, limbSwingAmount: Float, ageInTicks: Float, netHeadYaw: Float, headPitch: Float) {
            body.y = Mth.sin(ageInTicks * 0.12f) * 1.4f
            head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.85f
            head.xRot = headPitch * (Math.PI.toFloat() / 180.0f) * 0.75f
            orbitRing.yRot = ageInTicks * 0.10f
            val wave = Mth.sin(ageInTicks * 0.14f)
            rightArm.xRot = -0.55f + wave * 0.15f
            leftArm.xRot = -0.55f - wave * 0.15f
            rightArm.zRot = 0.14f; leftArm.zRot = -0.14f
            hem.xRot = 0.15f + wave * 0.12f
        }

        override fun renderToBuffer(poseStack: PoseStack, buffer: VertexConsumer, packedLight: Int, packedOverlay: Int, color: Int) {
            root.render(poseStack, buffer, packedLight, packedOverlay, color)
        }
    }
}
