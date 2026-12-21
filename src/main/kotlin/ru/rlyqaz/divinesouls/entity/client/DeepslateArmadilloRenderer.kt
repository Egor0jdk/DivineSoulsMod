package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.model.EntityModel
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.DeepslateArmadilloEntity

/** DeepslateArmadilloRenderer — Рендерер Глубинного панголина (переключает модель и текстуру при скручивании в шар) */
class DeepslateArmadilloRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<DeepslateArmadilloEntity, EntityModel<DeepslateArmadilloEntity>>(
        context,
        DeepslateArmadilloModel(context.bakeLayer(DeepslateArmadilloModel.LAYER_LOCATION)),
        0.65f
    ) {

    companion object {
        private val NORMAL_TEX = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/deepslate_armadillo.png")
        private val CURLED_TEX = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/deepslate_armadillo_curled.png")
    }

    private val normalModel = DeepslateArmadilloModel(context.bakeLayer(DeepslateArmadilloModel.LAYER_LOCATION))
    private val curledModel = DeepslateArmadilloCurledModel(context.bakeLayer(DeepslateArmadilloCurledModel.LAYER_LOCATION))

    override fun render(
        entity: DeepslateArmadilloEntity,
        entityYaw: Float,
        partialTicks: Float,
        poseStack: PoseStack,
        buffer: MultiBufferSource,
        packedLight: Int
    ) {
        this.model = if (entity.isCurled) curledModel else normalModel
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight)
    }

    override fun scale(entity: DeepslateArmadilloEntity, poseStack: PoseStack, partialTickTime: Float) {
        poseStack.scale(1.15f, 1.15f, 1.15f)
    }

    override fun getTextureLocation(entity: DeepslateArmadilloEntity): ResourceLocation {
        return if (entity.isCurled) CURLED_TEX else NORMAL_TEX
    }
}
