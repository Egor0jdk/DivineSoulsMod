package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.LightTexture
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.core.BlockPos
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.AbyssalWalkerEntity

/** AbyssalWalkerRenderer — Рендерер — Грибной скиталец (мицелиевый моб Бездны) */
class AbyssalWalkerRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<AbyssalWalkerEntity, AbyssalWalkerModel>(
        context,
        AbyssalWalkerModel(context.bakeLayer(AbyssalWalkerModel.LAYER_LOCATION)),
        0.55f
    ) {

    companion object {
        private val TENDRIL_TEXTURE: ResourceLocation =
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/mycelium_tendril.png")
    }

    override fun getBlockLightLevel(entity: AbyssalWalkerEntity, pos: BlockPos): Int = 8

    override fun getTextureLocation(entity: AbyssalWalkerEntity): ResourceLocation {
        return ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/abyssal_walker.png")
    }

    override fun render(
        entity: AbyssalWalkerEntity,
        entityYaw: Float,
        partialTicks: Float,
        poseStack: PoseStack,
        buffer: MultiBufferSource,
        packedLight: Int
    ) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight)

        if (entity.getTendrilTicks() <= 0) return
        val targetId = entity.getTendrilTargetId()
        if (targetId < 0) return
        val target = entity.level().getEntity(targetId) ?: return
        if (!target.isAlive) return

        val ex = Mth.lerp(partialTicks.toDouble(), entity.xo, entity.x)
        val ey = Mth.lerp(partialTicks.toDouble(), entity.yo, entity.y)
        val ez = Mth.lerp(partialTicks.toDouble(), entity.zo, entity.z)

        val tx = Mth.lerp(partialTicks.toDouble(), target.xo, target.x)
        val ty = Mth.lerp(partialTicks.toDouble(), target.yo, target.y)
        val tz = Mth.lerp(partialTicks.toDouble(), target.zo, target.z)

        val startRel = Vec3(0.0, entity.bbHeight * 0.55, 0.0)
        val endRel = Vec3(tx - ex, (ty + target.bbHeight * 0.5) - ey, tz - ez)
        val diff = endRel.subtract(startRel)
        val length = diff.length().toFloat()
        if (length < 0.05f || length > 16.0f) return

        val dir = diff.normalize()
        val worldUp = if (kotlin.math.abs(dir.y) > 0.95) Vec3(1.0, 0.0, 0.0) else Vec3(0.0, 1.0, 0.0)
        val side1 = dir.cross(worldUp).normalize().scale(0.18)
        val side2 = dir.cross(side1).normalize().scale(0.18)

        poseStack.pushPose()
        val pose = poseStack.last()
        val vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TENDRIL_TEXTURE))
        val vRepeat = (length * 0.45f).coerceAtLeast(1.0f)

        drawRibbon(vc, pose, startRel, endRel, side1, vRepeat)
        drawRibbon(vc, pose, startRel, endRel, side2, vRepeat)

        poseStack.popPose()
    }

    private fun drawRibbon(
        vc: VertexConsumer,
        pose: PoseStack.Pose,
        start: Vec3,
        end: Vec3,
        halfWidth: Vec3,
        vMax: Float
    ) {
        val p1 = start.subtract(halfWidth)
        val p2 = start.add(halfWidth)
        val p3 = end.add(halfWidth)
        val p4 = end.subtract(halfWidth)

        vertex(vc, pose, p1, 0.0f, 0.0f)
        vertex(vc, pose, p2, 1.0f, 0.0f)
        vertex(vc, pose, p3, 1.0f, vMax)
        vertex(vc, pose, p4, 0.0f, vMax)
    }

    private fun vertex(vc: VertexConsumer, pose: PoseStack.Pose, pos: Vec3, u: Float, v: Float) {
        vc.addVertex(pose.pose(), pos.x.toFloat(), pos.y.toFloat(), pos.z.toFloat())
            .setColor(255, 255, 255, 255)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT)
            .setNormal(pose, 0.0f, 1.0f, 0.0f)
    }
}
