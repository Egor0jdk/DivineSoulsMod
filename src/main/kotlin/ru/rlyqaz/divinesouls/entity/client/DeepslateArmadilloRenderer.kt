package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.DeepslateArmadilloEntity

/** DeepslateArmadilloRenderer — Рендерер — Глубинносланцевый броненосец (таранный моб Хардмода) */
class DeepslateArmadilloRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<DeepslateArmadilloEntity, DeepslateArmadilloModel>(
        context,
        DeepslateArmadilloModel(context.bakeLayer(DeepslateArmadilloModel.LAYER_LOCATION)),
        0.65f
    ) {

    override fun scale(entity: DeepslateArmadilloEntity, poseStack: PoseStack, partialTickTime: Float) {
        poseStack.scale(1.15f, 1.15f, 1.15f)
    }

    override fun getTextureLocation(entity: DeepslateArmadilloEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/deepslate_armadillo.png")
    }
}
