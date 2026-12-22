package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.model.Model
import net.minecraft.client.model.geom.ModelLayerLocation
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.model.geom.PartPose
import net.minecraft.client.model.geom.builders.CubeDeformation
import net.minecraft.client.model.geom.builders.CubeListBuilder
import net.minecraft.client.model.geom.builders.LayerDefinition
import net.minecraft.client.model.geom.builders.MeshDefinition
import net.minecraft.client.renderer.RenderType
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod

/** InfernalPitchforkModel — 3D-модель Адских вил с точным пивотом из trident.jem (остриё в блоке на 5px, гарда и древко снаружи) */
class InfernalPitchforkModel(root: ModelPart) : Model(RenderType::entitySolid) {

    companion object {
        @JvmField
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "infernal_pitchfork"),
            "main"
        )

        fun createLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            root.addOrReplaceChild(
                "pitchfork",
                CubeListBuilder.create()
                    // Навершие рукояти (Y: +24..+27)
                    .texOffs(0, 0).addBox(-2.0f, 24.0f, -2.0f, 4.0f, 3.0f, 4.0f, CubeDeformation(0.0f))
                    // Древко (Y: +6..+24)
                    .texOffs(16, 0).addBox(-1.0f, 6.0f, -1.0f, 2.0f, 18.0f, 2.0f, CubeDeformation(0.0f))
                    // Широкая адская гарда вил (Y: +3..+6 — полностью снаружи блока!)
                    .texOffs(0, 20).addBox(-5.0f, 3.0f, -2.0f, 10.0f, 3.0f, 4.0f, CubeDeformation(0.0f))
                    // Центральный длинный зубец (Y: -5..+3 — вонзается в блок ровно на 5px!)
                    .texOffs(24, 0).addBox(-1.0f, -5.0f, -1.0f, 2.0f, 8.0f, 2.0f, CubeDeformation(0.0f))
                    // Левый зубец (Y: -4..+3)
                    .texOffs(28, 0).addBox(-5.0f, -4.0f, -1.0f, 2.0f, 7.0f, 2.0f, CubeDeformation(0.0f))
                    // Правый зубец (Y: -4..+3)
                    .texOffs(28, 0).mirror().addBox(3.0f, -4.0f, -1.0f, 2.0f, 7.0f, 2.0f, CubeDeformation(0.0f)),
                PartPose.ZERO
            )

            return LayerDefinition.create(mesh, 32, 32)
        }
    }

    private val pitchfork: ModelPart = root.getChild("pitchfork")

    override fun renderToBuffer(poseStack: PoseStack, buffer: VertexConsumer, packedLight: Int, packedOverlay: Int, color: Int) {
        pitchfork.render(poseStack, buffer, packedLight, packedOverlay, color)
    }
}
