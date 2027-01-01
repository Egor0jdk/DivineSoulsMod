package ru.rlyqaz.divinesouls.client.renderer

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.Minecraft
import net.minecraft.client.model.ShieldModel
import net.minecraft.client.model.geom.ModelLayers
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.model.geom.PartPose
import net.minecraft.client.model.geom.builders.CubeListBuilder
import net.minecraft.client.model.geom.builders.LayerDefinition
import net.minecraft.client.model.geom.builders.MeshDefinition
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BannerRenderer
import net.minecraft.client.renderer.entity.ItemRenderer
import net.minecraft.client.resources.model.ModelBakery
import net.minecraft.core.component.DataComponents
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.BannerPatternLayers
import ru.rlyqaz.divinesouls.DivineSoulsMod

/** CrystalShieldRenderer — 3D-рендерер кастомных щитов с наложением узора флага только на переднее полотно */
class CrystalShieldRenderer(
    textureName: String = "end_crystal_shield"
) : BlockEntityWithoutLevelRenderer(
    Minecraft.getInstance().blockEntityRenderDispatcher,
    Minecraft.getInstance().entityModels
) {
    private val texture = ResourceLocation.fromNamespaceAndPath(
        DivineSoulsMod.MOD_ID,
        "textures/entity/$textureName.png"
    )
    private val shieldModel: ShieldModel by lazy {
        ShieldModel(Minecraft.getInstance().entityModels.bakeLayer(ModelLayers.SHIELD))
    }

    private val bannerFacePlate: ModelPart by lazy {
        val mesh = MeshDefinition()
        mesh.root.addOrReplaceChild(
            "banner_face",
            CubeListBuilder.create()
                .texOffs(2, 2)
                .addBox(-5.0f, -10.0f, -2.02f, 10.0f, 20.0f, 0.0f),
            PartPose.ZERO
        )
        LayerDefinition.create(mesh, 64, 64).bakeRoot()
    }

    override fun renderByItem(
        stack: ItemStack,
        displayContext: ItemDisplayContext,
        poseStack: PoseStack,
        buffer: MultiBufferSource,
        packedLight: Int,
        packedOverlay: Int
    ) {
        val baseColor: DyeColor? = stack.get(DataComponents.BASE_COLOR)
        val patterns: BannerPatternLayers = stack.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY)
        val hasBanner = baseColor != null || patterns.layers().isNotEmpty()

        poseStack.pushPose()
        poseStack.scale(1.0f, -1.0f, -1.0f)
        val vertexConsumer = ItemRenderer.getFoilBufferDirect(
            buffer,
            shieldModel.renderType(texture),
            false,
            stack.hasFoil()
        )
        shieldModel.handle().render(poseStack, vertexConsumer, packedLight, packedOverlay)
        shieldModel.plate().render(poseStack, vertexConsumer, packedLight, packedOverlay)

        if (hasBanner) {
            BannerRenderer.renderPatterns(
                poseStack,
                buffer,
                packedLight,
                packedOverlay,
                bannerFacePlate,
                ModelBakery.NO_PATTERN_SHIELD,
                false,
                baseColor ?: DyeColor.WHITE,
                patterns,
                stack.hasFoil()
            )
        }

        poseStack.popPose()
    }
}
