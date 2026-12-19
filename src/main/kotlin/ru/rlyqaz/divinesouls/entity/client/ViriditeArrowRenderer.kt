package ru.rlyqaz.divinesouls.entity.client

import net.minecraft.client.renderer.entity.ArrowRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.ViriditeArrowEntity

/** ViriditeArrowRenderer — Рендерер — Виридитовая стрела */
class ViriditeArrowRenderer(context: EntityRendererProvider.Context) :
    ArrowRenderer<ViriditeArrowEntity>(context) {

    companion object {
        private val TEXTURE = ResourceLocation.fromNamespaceAndPath(
            DivineSoulsMod.MOD_ID,
            "textures/entity/projectiles/viridite_arrow.png"
        )
    }

    override fun getTextureLocation(entity: ViriditeArrowEntity): ResourceLocation = TEXTURE
}
