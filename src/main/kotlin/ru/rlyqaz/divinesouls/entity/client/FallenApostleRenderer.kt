package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.core.BlockPos
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.FallenApostleEntity

/** FallenApostleRenderer — Рендерер — Падший апостол (огненный серафим Бездны пост-Серафима) */
class FallenApostleRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<FallenApostleEntity, FallenApostleModel>(
        context,
        FallenApostleModel(context.bakeLayer(FallenApostleModel.LAYER_LOCATION)),
        0.65f
    ) {

    override fun scale(entity: FallenApostleEntity, poseStack: PoseStack, partialTickTime: Float) {
        poseStack.scale(1.12f, 1.12f, 1.12f)
    }

    override fun getBlockLightLevel(entity: FallenApostleEntity, pos: BlockPos): Int = 11

    override fun getTextureLocation(entity: FallenApostleEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/fallen_apostle.png")
    }
}
