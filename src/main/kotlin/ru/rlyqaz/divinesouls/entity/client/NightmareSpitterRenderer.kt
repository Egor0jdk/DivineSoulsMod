package ru.rlyqaz.divinesouls.entity.client

import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.core.BlockPos
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.NightmareSpitterEntity

/** NightmareSpitterRenderer — Рендерер — Кошмарный плевун */
class NightmareSpitterRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<NightmareSpitterEntity, NightmareSpitterModel>(
        context,
        NightmareSpitterModel(context.bakeLayer(NightmareSpitterModel.LAYER_LOCATION)),
        0.55f
    ) {
    override fun getBlockLightLevel(entity: NightmareSpitterEntity, pos: BlockPos): Int = 10

    override fun getTextureLocation(entity: NightmareSpitterEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/nightmare_spitter.png")
    }
}
