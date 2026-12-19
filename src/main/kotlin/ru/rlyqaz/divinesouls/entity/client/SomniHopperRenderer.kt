package ru.rlyqaz.divinesouls.entity.client

import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.core.BlockPos
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.SomniHopperEntity

/** SomniHopperRenderer — Рендерер — Сомни-прыгун (планирующий тушканчик Инсомнии) */
class SomniHopperRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<SomniHopperEntity, SomniHopperModel>(
        context,
        SomniHopperModel(context.bakeLayer(SomniHopperModel.LAYER_LOCATION)),
        0.4f
    ) {
    override fun getBlockLightLevel(entity: SomniHopperEntity, pos: BlockPos): Int = 9

    override fun getTextureLocation(entity: SomniHopperEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/somni_hopper.png")
    }
}
