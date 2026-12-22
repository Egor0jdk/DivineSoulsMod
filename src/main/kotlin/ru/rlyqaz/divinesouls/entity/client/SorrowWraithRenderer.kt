package ru.rlyqaz.divinesouls.entity.client

import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.SorrowWraithEntity

/** SorrowWraithRenderer — Рендерер — Призрак скорби */
class SorrowWraithRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<SorrowWraithEntity, SorrowWraithModel<SorrowWraithEntity>>(
        context,
        SorrowWraithModel(context.bakeLayer(SorrowWraithModel.LAYER_LOCATION)),
        0.5f
    ) {

    // Включаем альфа-канал (полупрозрачность) из sorrow_wraith.png
    override fun getRenderType(
        entity: SorrowWraithEntity,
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

    // Жестко связываем рендерер с твоей текстурой-разметкой из Blockbench
    override fun getTextureLocation(entity: SorrowWraithEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/sorrow_wraith.png")
    }
}
