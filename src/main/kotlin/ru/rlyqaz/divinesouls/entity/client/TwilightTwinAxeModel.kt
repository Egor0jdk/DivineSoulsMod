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
import net.minecraft.world.entity.AnimationState
import net.minecraft.world.entity.HumanoidArm
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.TwilightTwinAxeEntity

/** TwilightTwinAxeModel — 3D-модель и анимации — Багряный Близнец с секирой (босс Сумеречной аллеи) */
class TwilightTwinAxeModel(private val rootPart: ModelPart) :
    HierarchicalModel<TwilightTwinAxeEntity>(), ArmedModel {

    companion object {
        val LAYER_LOCATION: ModelLayerLocation = ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "twilight_twin_axe"),
            "main"
        )

        val WALK_ANIM: AnimationDefinition = AnimationDefinition.Builder.withLength(1.2f).looping()
            .addAnimation(
                "body",
                AnimationChannel(
                    AnimationChannel.Targets.ROTATION,
                    Keyframe(0.0f, KeyframeAnimations.degreeVec(2.0f, -3.0f, -2.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.3f, KeyframeAnimations.degreeVec(4.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.6f, KeyframeAnimations.degreeVec(2.0f, 3.0f, 2.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.9f, KeyframeAnimations.degreeVec(4.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(1.2f, KeyframeAnimations.degreeVec(2.0f, -3.0f, -2.0f), AnimationChannel.Interpolations.CATMULLROM)
                )
            )
            .addAnimation(
                "body",
                AnimationChannel(
                    AnimationChannel.Targets.POSITION,
                    Keyframe(0.0f, KeyframeAnimations.posVec(0.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.3f, KeyframeAnimations.posVec(0.0f, -0.5f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.6f, KeyframeAnimations.posVec(0.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.9f, KeyframeAnimations.posVec(0.0f, -0.5f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(1.2f, KeyframeAnimations.posVec(0.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM)
                )
            )
            .addAnimation(
                "right_leg",
                AnimationChannel(
                    AnimationChannel.Targets.ROTATION,
                    Keyframe(0.0f, KeyframeAnimations.degreeVec(-24.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.6f, KeyframeAnimations.degreeVec(24.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(1.2f, KeyframeAnimations.degreeVec(-24.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM)
                )
            )
            .addAnimation(
                "left_leg",
                AnimationChannel(
                    AnimationChannel.Targets.ROTATION,
                    Keyframe(0.0f, KeyframeAnimations.degreeVec(24.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.6f, KeyframeAnimations.degreeVec(-24.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(1.2f, KeyframeAnimations.degreeVec(24.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM)
                )
            )
            .build()

        val ATTACK_ANIM: AnimationDefinition = AnimationDefinition.Builder.withLength(0.75f)
            .addAnimation(
                "body",
                AnimationChannel(
                    AnimationChannel.Targets.ROTATION,
                    Keyframe(0.0f, KeyframeAnimations.degreeVec(0.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.22f, KeyframeAnimations.degreeVec(-14.0f, -14.0f, -3.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.45f, KeyframeAnimations.degreeVec(20.0f, 18.0f, 4.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.75f, KeyframeAnimations.degreeVec(0.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM)
                )
            )
            .addAnimation(
                "right_arm",
                AnimationChannel(
                    AnimationChannel.Targets.ROTATION,
                    Keyframe(0.0f, KeyframeAnimations.degreeVec(0.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.22f, KeyframeAnimations.degreeVec(-90.0f, 10.0f, -12.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.45f, KeyframeAnimations.degreeVec(14.0f, -14.0f, 10.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.75f, KeyframeAnimations.degreeVec(0.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM)
                )
            )
            .addAnimation(
                "left_arm",
                AnimationChannel(
                    AnimationChannel.Targets.ROTATION,
                    Keyframe(0.0f, KeyframeAnimations.degreeVec(0.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.22f, KeyframeAnimations.degreeVec(-90.0f, 10.0f, -12.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.45f, KeyframeAnimations.degreeVec(14.0f, -14.0f, 10.0f), AnimationChannel.Interpolations.CATMULLROM),
                    Keyframe(0.75f, KeyframeAnimations.degreeVec(0.0f, 0.0f, 0.0f), AnimationChannel.Interpolations.CATMULLROM)
                )
            )
            .build()

        fun createBodyLayer(): LayerDefinition {
            val mesh = MeshDefinition()
            val root = mesh.root

            val body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 18)
                    .addBox(-6.0f, -15.0f, -3.0f, 12.0f, 15.0f, 6.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 12.0f, 0.0f)
            )

            val head = body.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, -15.0f, 0.0f)
            )
            val rightHornBase = head.addOrReplaceChild(
                "right_horn_base",
                CubeListBuilder.create()
                    .texOffs(36, 0)
                    .addBox(-3.0f, -4.0f, -1.0f, 3.0f, 4.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(-4.0f, -6.0f, 0.0f, 0.15f, 0.0f, -0.55f)
            )
            rightHornBase.addOrReplaceChild(
                "right_horn_tip",
                CubeListBuilder.create()
                    .texOffs(50, 0)
                    .addBox(-1.0f, -5.0f, -1.0f, 2.0f, 5.0f, 2.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(-2.0f, -4.0f, 0.0f, 0.72f, 0.0f, 0.35f)
            )

            val leftHornBase = head.addOrReplaceChild(
                "left_horn_base",
                CubeListBuilder.create()
                    .texOffs(36, 0).mirror()
                    .addBox(0.0f, -4.0f, -1.0f, 3.0f, 4.0f, 3.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(4.0f, -6.0f, 0.0f, 0.15f, 0.0f, 0.55f)
            )
            leftHornBase.addOrReplaceChild(
                "left_horn_tip",
                CubeListBuilder.create()
                    .texOffs(50, 0).mirror()
                    .addBox(-1.0f, -5.0f, -1.0f, 2.0f, 5.0f, 2.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(2.0f, -4.0f, 0.0f, 0.72f, 0.0f, -0.35f)
            )

            val rightArm = body.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create()
                    .texOffs(40, 18)
                    .addBox(-5.0f, -2.0f, -2.0f, 5.0f, 14.0f, 4.0f, CubeDeformation(0.0f))
                    .texOffs(62, 18)
                    .addBox(-6.0f, -3.0f, -3.0f, 6.0f, 5.0f, 6.0f, CubeDeformation(0.0f)),
                PartPose.offset(-6.0f, -13.0f, 0.0f)
            )

            // Объёмная 3D-секира из целых пикселей: древко + перекрестие + двусторонние лезвия-полумесяцы
            rightArm.addOrReplaceChild(
                "greataxe",
                CubeListBuilder.create()
                    .texOffs(88, 0)
                    .addBox(-1.0f, -17.0f, -1.0f, 2.0f, 25.0f, 2.0f, CubeDeformation(0.0f))
                    .texOffs(98, 0)
                    .addBox(-2.0f, -16.0f, -2.0f, 4.0f, 5.0f, 4.0f, CubeDeformation(0.0f))
                    .texOffs(88, 32)
                    .addBox(-7.0f, -18.0f, 0.0f, 5.0f, 10.0f, 1.0f, CubeDeformation(0.0f))
                    .texOffs(102, 32)
                    .addBox(-9.0f, -19.0f, 0.0f, 2.0f, 12.0f, 1.0f, CubeDeformation(0.0f))
                    .texOffs(88, 32).mirror()
                    .addBox(2.0f, -18.0f, 0.0f, 5.0f, 10.0f, 1.0f, CubeDeformation(0.0f))
                    .texOffs(102, 32).mirror()
                    .addBox(7.0f, -19.0f, 0.0f, 2.0f, 12.0f, 1.0f, CubeDeformation(0.0f)),
                PartPose.offsetAndRotation(-2.0f, 10.0f, -2.0f, 0.48f, -0.24f, 1.30f)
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
    private val rightArm: ModelPart = body.getChild("right_arm")
    private val leftArm: ModelPart = body.getChild("left_arm")
    private val attackState = AnimationState()
    private var wasSwinging = false
    override fun root(): ModelPart = rootPart
    override fun setupAnim(
        entity: TwilightTwinAxeEntity,
        limbSwing: Float,
        limbSwingAmount: Float,
        ageInTicks: Float,
        netHeadYaw: Float,
        headPitch: Float
    ) {
        root().allParts.forEach { it.resetPose() }
        head.yRot = netHeadYaw * (Math.PI.toFloat() / 180.0f) * 0.85f
        head.xRot = headPitch * (Math.PI.toFloat() / 180.0f) * 0.75f
        val idleBreath = Mth.sin(ageInTicks * 0.08f) * 0.025f
        rightArm.xRot = -0.58f + idleBreath
        rightArm.yRot = -0.18f
        rightArm.zRot = 0.05f
        leftArm.xRot = -1.04f + idleBreath
        leftArm.yRot = 0.72f
        leftArm.zRot = -0.35f
        animateWalk(WALK_ANIM, limbSwing, limbSwingAmount, 1.8f, 2.2f)
        val isSwingingNow = attackTime > 0.0f
        if (isSwingingNow && !wasSwinging) {
            attackState.start(entity.tickCount)
        }
        wasSwinging = isSwingingNow
        animate(attackState, ATTACK_ANIM, ageInTicks)
        val windup = entity.getSlamWindup()
        if (windup != 0) {
            val raw = ((14 - windup).coerceIn(0, 14)) / 14.0f
            val ease = Mth.sin(raw * (Math.PI.toFloat() * 0.5f))
            body.xRot -= 0.24f * ease
            rightArm.xRot -= 1.80f * ease
            rightArm.yRot += 0.25f * ease
            leftArm.xRot -= 1.80f * ease
            leftArm.yRot += 0.25f * ease
        }
    }
    override fun translateToHand(side: HumanoidArm, poseStack: PoseStack) {
        body.translateAndRotate(poseStack)
        val arm = if (side == HumanoidArm.RIGHT) rightArm else leftArm
        arm.translateAndRotate(poseStack)
        poseStack.translate(if (side == HumanoidArm.RIGHT) -0.15 else 0.15, 0.0, 0.0)
    }
}
