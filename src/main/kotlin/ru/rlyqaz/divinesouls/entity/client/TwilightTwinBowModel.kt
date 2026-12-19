package ru.rlyqaz.divinesouls.entity.client

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.animation.AnimationChannel
import net.minecraft.client.animation.AnimationDefinition
import net.minecraft.client.animation.Keyframe
import net.minecraft.client.animation.KeyframeAnimations
import net.minecraft.client.model.ArmedModel
import net.minecraft.client.model.HierarchicalModel
import net.minecraft.client.model.geom.ModelLayerLocation
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.model.geom.PartPose
import net.minecraft.client.model.geom.builders.CubeDeformation
import net.minecraft.client.model.geom.builders.CubeListBuilder
import net.minecraft.client.model.geom.builders.LayerDefinition
import net.minecraft.client.model.geom.builders.MeshDefinition
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import net.minecraft.world.entity.HumanoidArm
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.TwilightTwinBowEntity

/** TwilightTwinBowModel — 3D-модель и анимации — Лазурный Близнец с великим луком (босс Сумеречной аллеи) */
class TwilightTwinBowModel(private val rootPart: ModelPart) :
    HierarchicalModel<TwilightTwinBowEntity>(), ArmedModel {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "twilight_twin_bow"),
            "main"
        )

        val WALK_ANIM: AnimationDefinition = AnimationDefinition.Builder.withLength(1.1f).looping()
            .addAnimation(
                "body",
                AnimationChannel(
                    AnimationChannel.Targets.ROTATION,
                    Keyframe(0.0f, KeyframeAnimations.degreeVec(1.5f, -2.5f, -1.5f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.275f, KeyframeAnimations.degreeVec(3.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.55f, KeyframeAnimations.degreeVec(1.5f, 2.5f, 1.5f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.825f, KeyframeAnimations.degreeVec(3.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(1.1f, KeyframeAnimations.degreeVec(1.5f, -2.5f, -1.5f), AnimationChannel.Interpolations.CATMULLROM)
                )
            )
            .addAnimation(
                "cape",
                AnimationChannel(
                    AnimationChannel.Targets.ROTATION,
                    Keyframe(0.0f, KeyframeAnimations.degreeVec(16.0f, 0.0f, -3.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.55f, KeyframeAnimations.degreeVec(24.0f, 0.0f, 3.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(1.1f, KeyframeAnimations.degreeVec(16.0f, 0.0f, -3.0f), AnimationChannel.Interpolations.CATMULLROM)
                )
            )
            .addAnimation(
                "right_leg",
                AnimationChannel(
                    AnimationChannel.Targets.ROTATION,
                    Keyframe(0.0f, KeyframeAnimations.degreeVec(-26.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.55f, KeyframeAnimations.degreeVec(26.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(1.1f, KeyframeAnimations.degreeVec(-26.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM)
                )
            )
            .addAnimation(
                "left_leg",
                AnimationChannel(
                    AnimationChannel.Targets.ROTATION,
                    Keyframe(0.0f, KeyframeAnimations.degreeVec(26.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.55f, KeyframeAnimations.degreeVec(-26.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(1.1f, KeyframeAnimations.degreeVec(26.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM)
                )
            )
            .build()

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            // Широкий мощный торс 12x15x6, как у брата!
            val body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 18)
                    .addBox(-6.0f, -15.0f, -3.0f, 12.0f, 15.0f, 6.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 12.0f, 0.0f)
            )

            body.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, CubeDeformation(0.0f))
                    .texOffs(36, 0)
                    .addBox(-1.0f, -13.0f, -4.0f, 2.0f, 5.0f, 9.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, -15.0f, 0.0f)
            )

            body.addOrReplaceChild(
                "cape",
                CubeListBuilder.create()
                    .texOffs(24, 42)
                    .addBox(-5.0f, 0.0f, 0.0f, 10.0f, 17.0f, 1.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(0.0f, -14.0f, 4.0f, 0.16f, 0.0f, 0.0f)
            )

            // Широкие руки 5x14x4 + наплечники 6x5x6 без Z-fighting
            body.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create()
                    .texOffs(40, 18)
                    .addBox(-5.0f, -2.0f, -2.0f, 5.0f, 14.0f, 4.0f, CubeDeformation(0.0f))
                    .texOffs(62, 18)
                    .addBox(-6.0f, -3.0f, -3.0f, 6.0f, 5.0f, 6.0f, CubeDeformation(0.0f)),
                PartPose.offset(-6.0f, -13.0f, 0.0f)
            )

            body.addOrReplaceChild(
                "left_arm",
                CubeListBuilder.create()
                    .texOffs(40, 18).mirror()
                    .addBox(0.0f, -2.0f, -2.0f, 5.0f, 14.0f, 4.0f, CubeDeformation(0.0f))
                    .texOffs(62, 18).mirror()
                    .addBox(0.0f, -3.0f, -3.0f, 6.0f, 5.0f, 6.0f, CubeDeformation(0.0f)),
                PartPose.offset(6.0f, -13.0f, 0.0f)
            )

            root.addOrReplaceChild(
                "right_leg",
                CubeListBuilder.create()
                    .texOffs(0, 42)
                    .addBox(-3.0f, 0.0f, -2.0f, 5.0f, 12.0f, 5.0f, CubeDeformation(0.0f)),
                PartPose.offset(-3.0f, 12.0f, 0.0f)
            )
            root.addOrReplaceChild(
                "left_leg",
                CubeListBuilder.create()
                    .texOffs(0, 42).mirror()
                    .addBox(-2.0f, 0.0f, -2.0f, 5.0f, 12.0f, 5.0f, CubeDeformation(0.0f)),
                PartPose.offset(3.0f, 12.0f, 0.0f)
            )

            return LayerDefinition.create(mesh, 128, 128)
        }
    }

    private val body: ModelPart = rootPart.getChild("body")
    private val head: ModelPart = body.getChild("head")
    private val cape: ModelPart = body.getChild("cape")
    private val rightArm: ModelPart = body.getChild("right_arm")
    private val leftArm: ModelPart = body.getChild("left_arm")
    private var aimBlend = 0.0f

    override fun root(): ModelPart = rootPart

    override fun setupAnim(
        entity: TwilightTwinBowEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        root().allParts.forEach { it.resetPose() }

        head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.9f
        head.xRot = headPitch * (Math.PI.toFloat() / 180.0f) * 0.85f

        animateWalk(WALK_ANIM, limbSwing, limbSwingAmount, 1.8f, 2.2f)

        val targetBlend = if (entity.isDrawingBow()) 1.0f else if (entity.isAggressive) 0.45f else 0.0f
        aimBlend += (targetBlend - aimBlend) * 0.14f
        val easedAim = aimBlend * aimBlend * (3.0f - 2.0f * aimBlend)

        val breath = Mth.sin(ageInTicks * 0.08f) * 0.03f
        val walkArm = Mth.cos(limbSwing * 0.60f) * 0.50f * limbSwingAmount

        cape.xRot += 0.12f + Mth.sin(ageInTicks * 0.11f) * 0.05f + easedAim * 0.10f
        body.yRot += -0.24f * easedAim

        val aimRightX = -(Math.PI.toFloat() * 0.48f) + head.xRot
        val aimLeftX = -(Math.PI.toFloat() * 0.48f) + head.xRot
        val aimRightY = -0.10f + head.yRot
        val aimLeftY = 0.52f + head.yRot

        rightArm.xRot = Mth.lerp(easedAim, -walkArm, aimRightX)
        leftArm.xRot = Mth.lerp(easedAim, walkArm, aimLeftX)
        rightArm.yRot = Mth.lerp(easedAim, 0.0f, aimRightY)
        leftArm.yRot = Mth.lerp(easedAim, 0.0f, aimLeftY)
        rightArm.zRot = Mth.lerp(easedAim, 0.06f + breath, 0.0f)
        leftArm.zRot = Mth.lerp(easedAim, -0.06f - breath, 0.0f)
    }

    override fun translateToHand(side: HumanoidArm, poseStack: PoseStack) {
        body.translateAndRotate(poseStack)
        val arm = if (side == HumanoidArm.RIGHT) rightArm else leftArm
        arm.translateAndRotate(poseStack)
        poseStack.translate(if (side == HumanoidArm.RIGHT) -0.15 else 0.15, 0.0, 0.0)
    }
}
