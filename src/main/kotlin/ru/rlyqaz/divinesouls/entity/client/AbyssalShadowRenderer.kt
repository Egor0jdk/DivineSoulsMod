package ru.rlyqaz.divinesouls.entity.client

import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.core.BlockPos
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.AbyssalShadowEntity

/** AbyssalShadowRenderer — Рендерер — Тень Бездны (призрак нижних глубин) */
class AbyssalShadowRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<AbyssalShadowEntity, SorrowWraithModel<AbyssalShadowEntity>>(
        context,
        SorrowWraithModel(context.bakeLayer(SorrowWraithModel.LAYER_LOCATION)),
        0.55f
    ) {

    override fun getBlockLightLevel(entity: AbyssalShadowEntity, pos: BlockPos): Int = 11

    override fun getRenderType(
        entity: AbyssalShadowEntity,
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

    override fun getTextureLocation(entity: AbyssalShadowEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/abyssal_shadow.png")
    }
}
