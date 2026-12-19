package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.core.BlockPos
import net.minecraft.resources.ResourceLocation
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.NetherDemonEntity

/** NetherDemonRenderer — Рендерер — Демон Незера (крылатый демон пост-Серафима) */
class NetherDemonRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<NetherDemonEntity, NetherDemonModel>(
        context,
        NetherDemonModel(context.bakeLayer(NetherDemonModel.LAYER_LOCATION)),
        0.65f
    ) {

    override fun scale(entity: NetherDemonEntity, poseStack: PoseStack, partialTickTime: Float) {
        poseStack.scale(1.1f, 1.1f, 1.1f)
    }

    override fun getBlockLightLevel(entity: NetherDemonEntity, pos: BlockPos): Int = 11

    override fun getTextureLocation(entity: NetherDemonEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/nether_demon.png")
    }
}
