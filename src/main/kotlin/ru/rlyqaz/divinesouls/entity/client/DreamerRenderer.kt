package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.core.BlockPos
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.DreamerEntity

/** DreamerRenderer — Рендерер — Сновидец (босс Катакомб Снов) */
class DreamerRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<DreamerEntity, DreamerModel>(
        context,
        DreamerModel(context.bakeLayer(DreamerModel.LAYER_LOCATION)),
        0.95f
    ) {

    override fun scale(entity: DreamerEntity, poseStack: PoseStack, partialTickTime: Float) {
        val s = if (entity.isIllusion()) 1.32f else 1.42f
        poseStack.scale(s, s, s)
    }

    override fun getBlockLightLevel(entity: DreamerEntity, pos: BlockPos): Int = 14

    override fun getRenderType(
        entity: DreamerEntity,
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

    override fun getTextureLocation(entity: DreamerEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/dreamer.png")
    }
}
