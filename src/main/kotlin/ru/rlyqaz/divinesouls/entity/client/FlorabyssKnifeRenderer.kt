package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.ItemRenderer
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.world.item.ItemDisplayContext
import ru.rlyqaz.divinesouls.entity.custom.FlorabyssKnifeEntity

/** FlorabyssKnifeRenderer — Рендерер — Самонаводящийся клинок Флорабис */
class FlorabyssKnifeRenderer(context: EntityRendererProvider.Context) : EntityRenderer<FlorabyssKnifeEntity>(context) {
    private val itemRenderer: ItemRenderer = context.itemRenderer

    override fun render(
        entity: FlorabyssKnifeEntity,
        entityYaw: Float,
        partialTicks: Float,
        poseStack: PoseStack,
        buffer: MultiBufferSource,
        packedLight: Int
    ) {
        poseStack.pushPose()
        val vel = entity.deltaMovement
        val yaw = if (vel.horizontalDistanceSqr() > 1.0E-5) {
            (Mth.atan2(vel.x, vel.z) * (180.0 / Math.PI)).toFloat()
        } else {
            Mth.lerp(partialTicks, entity.yRotO, entity.yRot)
        }
        val pitch = if (vel.lengthSqr() > 1.0E-5) {
            (Mth.atan2(vel.y, vel.horizontalDistance()) * (180.0 / Math.PI)).toFloat()
        } else {
            Mth.lerp(partialTicks, entity.xRotO, entity.xRot)
        }

        poseStack.mulPose(Axis.YP.rotationDegrees(yaw - 90.0f))
        poseStack.mulPose(Axis.ZP.rotationDegrees(pitch - 45.0f))
        poseStack.scale(0.85f, 0.85f, 0.85f)

        itemRenderer.renderStatic(
            entity.item,
            ItemDisplayContext.GROUND,
            packedLight,
            OverlayTexture.NO_OVERLAY,
            poseStack,
            buffer,
            entity.level(),
            entity.id
        )
        poseStack.popPose()
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight)
    }

    override fun getTextureLocation(entity: FlorabyssKnifeEntity): ResourceLocation = InventoryMenu.BLOCK_ATLAS
}
