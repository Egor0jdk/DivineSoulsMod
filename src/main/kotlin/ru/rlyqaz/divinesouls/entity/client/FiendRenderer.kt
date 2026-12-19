package ru.rlyqaz.divinesouls.entity.client

import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.core.BlockPos
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.FiendEntity

/** FiendRenderer — Рендерер — Изверг (хищник Выветренных пустошей Инсомнии) */
class FiendRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<FiendEntity, FiendModel>(
        context,
        FiendModel(context.bakeLayer(FiendModel.LAYER_LOCATION)),
        0.65f
    ) {
    override fun getBlockLightLevel(entity: FiendEntity, pos: BlockPos): Int = 8

    override fun getRenderType(
        entity: FiendEntity,
        bodyVisible: Boolean,
        translucent: Boolean,
        glowing: Boolean
    ): RenderType? {
        val tex = getTextureLocation(entity)
        return when {
            translucent -> RenderType.itemEntityTranslucentCull(tex)
            bodyVisible -> RenderType.entityCutoutNoCull(tex)
            else -> null
        }
    }

    override fun getTextureLocation(entity: FiendEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/fiend.png")
    }
}
