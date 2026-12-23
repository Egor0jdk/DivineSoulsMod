package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer
import net.minecraft.core.BlockPos
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.SpectralKnightEntity

/** SpectralKnightRenderer — Рендерер — Призрачный рыцарь (дух воина Инсомнии) */
class SpectralKnightRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<SpectralKnightEntity, SpectralKnightModel>(
        context,
        SpectralKnightModel(context.bakeLayer(SpectralKnightModel.LAYER_LOCATION)),
        0.60f
    ) {

    init {
        addLayer(ItemInHandLayer(this, context.itemInHandRenderer))
    }

    override fun scale(entity: SpectralKnightEntity, poseStack: PoseStack, partialTickTime: Float) {
        poseStack.scale(1.12f, 1.12f, 1.12f)
    }

    override fun getBlockLightLevel(entity: SpectralKnightEntity, pos: BlockPos): Int = 11

    // Включаем полупрозрачность (альфа-канал) из spectral_knight.png
    override fun getRenderType(
        entity: SpectralKnightEntity,
        bodyVisible: Boolean,
        translucent: Boolean,
        glowing: Boolean
    ): RenderType? {
        val texture = getTextureLocation(entity)
        return if (bodyVisible) {
            RenderType.entityTranslucent(texture)
        } else {
            super.getRenderType(entity, bodyVisible, translucent, glowing)
        }
    }

    override fun getTextureLocation(entity: SpectralKnightEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/spectral_knight.png")
    }
}
