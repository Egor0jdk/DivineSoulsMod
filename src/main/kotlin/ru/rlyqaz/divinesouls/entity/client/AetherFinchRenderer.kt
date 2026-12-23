package ru.rlyqaz.divinesouls.entity.client

import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.AetherFinchEntity

/** AetherFinchRenderer — Рендерер Эфирной пичуги Финальной Аллеи */
class AetherFinchRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<AetherFinchEntity, AetherFinchModel>(
        context,
        AetherFinchModel(context.bakeLayer(AetherFinchModel.LAYER_LOCATION)),
        0.25f
    ) {
    override fun getTextureLocation(entity: AetherFinchEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/aether_finch.png")
    }
}
