package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.JungleBasiliskEntity

/** JungleBasiliskRenderer — Рендерер — Древний василиск (окаменяющий ящер джунглей) */
class JungleBasiliskRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<JungleBasiliskEntity, JungleBasiliskModel>(
        context,
        JungleBasiliskModel(context.bakeLayer(JungleBasiliskModel.LAYER_LOCATION)),
        0.85f
    ) {

    override fun scale(entity: JungleBasiliskEntity, poseStack: PoseStack, partialTickTime: Float) {
        poseStack.scale(1.2f, 1.2f, 1.2f)
    }

    override fun getTextureLocation(entity: JungleBasiliskEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/jungle_basilisk.png")
    }
}
