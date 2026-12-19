package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.core.BlockPos
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.FallenSeraphEntity

/** FallenSeraphRenderer — Рендерер — Падший Серафим (босс Усопших земель) */
class FallenSeraphRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<FallenSeraphEntity, FallenSeraphModel>(
        context,
        FallenSeraphModel(context.bakeLayer(FallenSeraphModel.LAYER_LOCATION)),
        1.15f
    ) {

    override fun scale(entity: FallenSeraphEntity, poseStack: PoseStack, partialTickTime: Float) {
        poseStack.scale(1.3f, 1.3f, 1.3f)
    }

    override fun getBlockLightLevel(entity: FallenSeraphEntity, pos: BlockPos): Int = 15

    override fun getTextureLocation(entity: FallenSeraphEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/fallen_seraph.png")
    }
}
