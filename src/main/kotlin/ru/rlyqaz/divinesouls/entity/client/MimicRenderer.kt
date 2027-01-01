package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.MimicEntity

class MimicRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<MimicEntity, MimicModel>(context, MimicModel(context.bakeLayer(MimicModel.LAYER_LOCATION)), 0.55f) {

    companion object {
        private val TEX_T1 = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/mimic/mimic_t1.png")
        private val TEX_T2 = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/mimic/mimic_t2.png")
        private val TEX_T3 = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/mimic/mimic_t3.png")
    }

    override fun getTextureLocation(entity: MimicEntity): ResourceLocation {
        return when (entity.mimicTier) {
            2 -> TEX_T2
            3 -> TEX_T3
            else -> TEX_T1
        }
    }

    override fun setupRotations(
        entity: MimicEntity,
        poseStack: PoseStack,
        bob: Float,
        yBodyRot: Float,
        partialTick: Float,
        scale: Float
    ) {
        super.setupRotations(entity, poseStack, bob, yBodyRot, partialTick, scale)
        if (!entity.isDisguised && entity.walkAnimation.speed() > 0.05f) {
            val tilt = Mth.sin(entity.walkAnimation.position(partialTick) * 1.4f) * 6.0f * entity.walkAnimation.speed()
            poseStack.mulPose(Axis.ZP.rotationDegrees(tilt))
        }
    }
}
