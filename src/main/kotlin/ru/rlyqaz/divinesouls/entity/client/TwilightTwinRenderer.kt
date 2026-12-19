package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.model.ArmedModel
import net.minecraft.client.model.EntityModel
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer
import net.minecraft.core.BlockPos
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.monster.Monster
import ru.rlyqaz.divinesouls.DivineSoulsMod

/** TwilightTwinRenderer — Рендерер — Общий рендерер Сумеречных Близнецов */
class TwilightTwinRenderer<T : Monster, M>(
    context: EntityRendererProvider.Context,
    model: M,
    textureName: String,
    private val scaleFactor: Float = 1.42f
) : MobRenderer<T, M>(context, model, 0.85f) where M : EntityModel<T>, M : ArmedModel {

    private val texture = ResourceLocation.fromNamespaceAndPath(
        DivineSoulsMod.MOD_ID,
        "textures/entity/$textureName.png"
    )

    init {
        addLayer(ItemInHandLayer(this, context.itemInHandRenderer))
    }

    override fun scale(entity: T, poseStack: PoseStack, partialTickTime: Float) {
        poseStack.scale(scaleFactor, scaleFactor, scaleFactor)
    }

    override fun getBlockLightLevel(entity: T, pos: BlockPos): Int = 10

    override fun getTextureLocation(entity: T): ResourceLocation = texture
}
