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
import ru.rlyqaz.divinesouls.entity.custom.CreationCrystalEntity

class CreationCrystalRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<CreationCrystalEntity, CreationCrystalRenderer.CrystalModel>(context, CrystalModel(), 0.9f) {

    companion object {
        private val TEXTURE = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/creation_crystal.png")
    }

    override fun getTextureLocation(entity: CreationCrystalEntity): ResourceLocation = TEXTURE

    override fun scale(entity: CreationCrystalEntity, poseStack: PoseStack, partialTick: Float) {
        poseStack.scale(1.55f, 1.55f, 1.55f)
    }

    class CrystalModel : EntityModel<CreationCrystalEntity>() {
        private val root: ModelPart
        private val innerCore: ModelPart
        private val outerShell: ModelPart
        private val flatRingOuter: ModelPart
        private val flatRingInner: ModelPart

        init {
            val mesh = MeshDefinition()
            val part = mesh.root
            part.addOrReplaceChild(
                "inner_core",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -4.0f, -4.0f, 8.0f, 8.0f, 8.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 10.0f, 0.0f)
            )
            part.addOrReplaceChild(
                "outer_shell",
                CubeListBuilder.create().texOffs(0, 20).addBox(-6.0f, -6.0f, -6.0f, 12.0f, 12.0f, 12.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 10.0f, 0.0f)
            )
            part.addOrReplaceChild(
                "flat_ring_outer",
                CubeListBuilder.create()
                    .texOffs(0, 46).addBox(-13.0f, -1.0f, -13.0f, 26.0f, 1.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(0, 46).addBox(-13.0f, -1.0f, 11.0f, 26.0f, 1.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(0, 50).addBox(-13.0f, -1.0f, -11.0f, 2.0f, 1.0f, 22.0f, CubeDeformation(0.0f))
                    .texOffs(0, 50).addBox(11.0f, -1.0f, -11.0f, 2.0f, 1.0f, 22.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 10.0f, 0.0f)
            )
            part.addOrReplaceChild(
                "flat_ring_inner",
                CubeListBuilder.create()
                    .texOffs(26, 46).addBox(-9.0f, -1.0f, -9.0f, 18.0f, 1.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(26, 46).addBox(-9.0f, -1.0f, 7.0f, 18.0f, 1.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(26, 50).addBox(-9.0f, -1.0f, -7.0f, 2.0f, 1.0f, 14.0f, CubeDeformation(0.0f))
                    .texOffs(26, 50).addBox(7.0f, -1.0f, -7.0f, 2.0f, 1.0f, 14.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 10.0f, 0.0f)
            )
            root = LayerDefinition.create(mesh, 64, 64).bakeRoot()
            innerCore = root.getChild("inner_core")
            outerShell = root.getChild("outer_shell")
            flatRingOuter = root.getChild("flat_ring_outer")
            flatRingInner = root.getChild("flat_ring_inner")
        }

        override fun setupAnim(entity: CreationCrystalEntity, limbSwing: Float, limbSwingAmount: Float, ageInTicks: Float, netHeadYaw: Float, headPitch: Float) {
            val speed = if (entity.isChargingBeam) 0.22f else 0.075f
            val bob = Mth.sin(ageInTicks * 0.12f) * 1.4f
            for (part in listOf(innerCore, outerShell, flatRingOuter, flatRingInner)) part.y = 10.0f + bob

            innerCore.yRot = ageInTicks * (speed * 1.4f)
            innerCore.xRot = ageInTicks * speed
            outerShell.yRot = -ageInTicks * speed
            outerShell.zRot = 0.7854f

            flatRingOuter.yRot = ageInTicks * (speed * 1.1f)
            flatRingOuter.zRot = 0.35f
            flatRingInner.yRot = -ageInTicks * (speed * 1.5f)
            flatRingInner.xRot = -0.55f
        }

        override fun renderToBuffer(poseStack: PoseStack, buffer: VertexConsumer, packedLight: Int, packedOverlay: Int, color: Int) {
            root.render(poseStack, buffer, 0xF000F0, packedOverlay, color)
        }
    }
}
