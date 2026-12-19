package ru.rlyqaz.divinesouls.entity.client

import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.AbyssalLurkerEntity

/** AbyssalLurkerRenderer — Рендерер — Глубинный соглядатай (пещерный охотник пост-Серафима) */
class AbyssalLurkerRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<AbyssalLurkerEntity, AbyssalLurkerModel>(
        context,
        AbyssalLurkerModel(context.bakeLayer(AbyssalLurkerModel.LAYER_LOCATION)),
        0.55f
    ) {

    override fun getTextureLocation(entity: AbyssalLurkerEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/abyssal_lurker.png")
    }
}
