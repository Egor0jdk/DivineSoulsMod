package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.math.Axis
import net.minecraft.client.model.EntityModel
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.model.geom.PartPose
import net.minecraft.client.model.geom.builders.CubeDeformation
import net.minecraft.client.model.geom.builders.CubeListBuilder
import net.minecraft.client.model.geom.builders.LayerDefinition
import net.minecraft.client.model.geom.builders.MeshDefinition
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.EnderDragonRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.MobRenderer
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.CreationCrystalEntity
import ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity
import kotlin.math.atan2
import kotlin.math.sqrt

/** CreationCrystalRenderer — Рендерер — Кристалл Мироздания (связанный кристалл Офанима) */
class CreationCrystalRenderer(context: EntityRendererProvider.Context) :
    MobRenderer<CreationCrystalEntity, CreationCrystalRenderer.CrystalModel>(context, CrystalModel(), 0.9f) {

    companion object {
        private val TEXTURE = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/entity/creation_crystal.png")
        private val BEAM_TEX = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png")
    }

    override fun getTextureLocation(entity: CreationCrystalEntity): ResourceLocation = TEXTURE

    override fun scale(entity: CreationCrystalEntity, poseStack: PoseStack, partialTick: Float) {
        poseStack.scale(1.55f, 1.55f, 1.55f)
    }

    override fun render(entity: CreationCrystalEntity, entityYaw: Float, partialTick: Float, poseStack: PoseStack, buffer: MultiBufferSource, packedLight: Int) {
        super.render(entity, entityYaw, partialTick, poseStack, buffer, 0xF000F0)

        val cx = Mth.lerp(partialTick.toDouble(), entity.xo, entity.x)
        val cy = Mth.lerp(partialTick.toDouble(), entity.yo, entity.y) + 0.95
        val cz = Mth.lerp(partialTick.toDouble(), entity.zo, entity.z)

        // 1. Постоянный 3D-луч от каждого живого кристалла к Первозданному Офаниму (1-в-1 как у Эндер-дракона!)
        val boss = entity.level().getEntity(entity.syncedBossEntityId) as? PrimordialOphanimEntity
        if (boss != null && boss.isAlive) {
            val bx = Mth.lerp(partialTick.toDouble(), boss.xo, boss.x)
            val by = Mth.lerp(partialTick.toDouble(), boss.yo, boss.y) + 1.75
            val bz = Mth.lerp(partialTick.toDouble(), boss.zo, boss.z)
            poseStack.pushPose()
            poseStack.translate(0.0, -0.55, 0.0)
            EnderDragonRenderer.renderCrystalBeams(
                (bx - cx).toFloat(),
                (by - cy - 0.5).toFloat(),
                (bz - cz).toFloat(),
                partialTick,
                entity.tickCount,
                poseStack,
                buffer,
                0xF000F0
            )
            poseStack.popPose()
        }

        // 2. Тонкий 3D-луч маяка при прицеливании (beamState == 1) и выстреле в игрока (beamState == 2)
        val aim = entity.getAimVec()
        val state = entity.beamState
        if (aim != null && state != 0) {
            renderThinBeaconLaser(poseStack, buffer, Vec3(cx, cy, cz), aim, state == 2, entity.tickCount + partialTick)
        }
    }

    private fun renderThinBeaconLaser(poseStack: PoseStack, buffer: MultiBufferSource, from: Vec3, to: Vec3, isFiring: Boolean, time: Float) {
        val diff = to.subtract(from)
        val dist = diff.length().toFloat()
        if (dist <= 0.2f) return
        val horiz = sqrt(diff.x * diff.x + diff.z * diff.z)
        val yaw = (atan2(diff.x, diff.z) * (180.0 / Math.PI)).toFloat()
        val pitch = (atan2(diff.y, horiz) * (180.0 / Math.PI)).toFloat()

        poseStack.pushPose()
        poseStack.translate(0.0, 1.1, 0.0)
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw - 90.0f))
        poseStack.mulPose(Axis.ZP.rotationDegrees(pitch))
        poseStack.mulPose(Axis.XP.rotationDegrees(time * 9.0f))

        val r = if (isFiring) 0.14f else 0.045f
        val red = if (isFiring) 255 else 56
        val green = if (isFiring) 255 else 189
        val blue = if (isFiring) 255 else 248
        val alpha = if (isFiring) 245 else 155
        val vScroll = -time * 0.18f

        val consumer = buffer.getBuffer(RenderType.beaconBeam(BEAM_TEX, true))
        val entry = poseStack.last()

        fun quad(y1: Float, z1: Float, y2: Float, z2: Float) {
            consumer.addVertex(entry, 0.0f, y1, z1).setColor(red, green, blue, alpha).setUv(0.0f, vScroll).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 1.0f, 0.0f)
            consumer.addVertex(entry, dist, y1, z1).setColor(red, green, blue, alpha).setUv(0.0f, vScroll + dist * 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 1.0f, 0.0f)
            consumer.addVertex(entry, dist, y2, z2).setColor(red, green, blue, alpha).setUv(1.0f, vScroll + dist * 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 1.0f, 0.0f)
            consumer.addVertex(entry, 0.0f, y2, z2).setColor(red, green, blue, alpha).setUv(1.0f, vScroll).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(entry, 0.0f, 1.0f, 0.0f)
        }

        quad(-r, -r, -r, r)
        quad(-r, r, r, r)
        quad(r, r, r, -r)
        quad(r, -r, -r, -r)
        poseStack.popPose()
    }

    class CrystalModel : EntityModel<CreationCrystalEntity>() {
        private val root: ModelPart
        private val innerCore: ModelPart
        private val outerShell: ModelPart
        private val flatRingOuter: ModelPart
        private val flatRingInner: ModelPart

        init {
            val mesh = MeshDefinition()
            val part = mesh.root
            part.addOrReplaceChild(
                "inner_core",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -4.0f, -4.0f, 8.0f, 8.0f, 8.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 10.0f, 0.0f)
            )
            part.addOrReplaceChild(
                "outer_shell",
                CubeListBuilder.create().texOffs(0, 20).addBox(-6.0f, -6.0f, -6.0f, 12.0f, 12.0f, 12.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 10.0f, 0.0f)
            )
            part.addOrReplaceChild(
                "flat_ring_outer",
                CubeListBuilder.create()
                    .texOffs(0, 46).addBox(-13.0f, -1.0f, -13.0f, 26.0f, 1.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(0, 46).addBox(-13.0f, -1.0f, 11.0f, 26.0f, 1.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(0, 50).addBox(-13.0f, -1.0f, -11.0f, 2.0f, 1.0f, 22.0f, CubeDeformation(0.0f))
                    .texOffs(0, 50).addBox(11.0f, -1.0f, -11.0f, 2.0f, 1.0f, 22.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 10.0f, 0.0f)
            )
            part.addOrReplaceChild(
                "flat_ring_inner",
                CubeListBuilder.create()
                    .texOffs(26, 46).addBox(-9.0f, -1.0f, -9.0f, 18.0f, 1.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(26, 46).addBox(-9.0f, -1.0f, 7.0f, 18.0f, 1.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(26, 50).addBox(-9.0f, -1.0f, -7.0f, 2.0f, 1.0f, 14.0f, CubeDeformation(0.0f))
                    .texOffs(26, 50).addBox(7.0f, -1.0f, -7.0f, 2.0f, 1.0f, 14.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 10.0f, 0.0f)
            )
            root = LayerDefinition.create(mesh, 64, 64).bakeRoot()
            innerCore = root.getChild("inner_core")
            outerShell = root.getChild("outer_shell")
            flatRingOuter = root.getChild("flat_ring_outer")
            flatRingInner = root.getChild("flat_ring_inner")
        }

        override fun setupAnim(entity: CreationCrystalEntity, limbSwing: Float, limbSwingAmount: Float, ageInTicks: Float, netHeadYaw: Float, headPitch: Float) {
            val speed = if (entity.isChargingBeam) 0.22f else 0.075f
            val bob = Mth.sin(ageInTicks * 0.12f) * 1.4f
            for (part in listOf(innerCore, outerShell, flatRingOuter, flatRingInner)) part.y = 10.0f + bob

            innerCore.yRot = ageInTicks * (speed * 1.4f)
            innerCore.xRot = ageInTicks * speed
            outerShell.yRot = -ageInTicks * speed
            outerShell.zRot = 0.7854f

            flatRingOuter.yRot = ageInTicks * (speed * 1.1f)
            flatRingOuter.zRot = 0.35f
            flatRingInner.yRot = -ageInTicks * (speed * 1.5f)
            flatRingInner.xRot = -0.55f
        }

        override fun renderToBuffer(poseStack: PoseStack, buffer: VertexConsumer, packedLight: Int, packedOverlay: Int, color: Int) {
            root.render(poseStack, buffer, 0xF000F0, packedOverlay, color)
        }
    }
}
