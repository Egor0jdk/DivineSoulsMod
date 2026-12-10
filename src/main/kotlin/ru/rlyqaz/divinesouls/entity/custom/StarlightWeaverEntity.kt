package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.AttributeSupplier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.ai.goal.FloatGoal
import net.minecraft.world.entity.ai.goal.Goal
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import java.util.EnumSet

class StarlightWeaverEntity(type: EntityType<out Monster>, level: Level) : Monster(type, level) {

    companion object {
        fun createAttributes(): AttributeSupplier.Builder = createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 46.0)
            .add(Attributes.MOVEMENT_SPEED, 0.28)
            .add(Attributes.ATTACK_DAMAGE, 8.0)
            .add(Attributes.ARMOR, 4.0)
            .add(Attributes.FOLLOW_RANGE, 40.0)
    }

    override fun registerGoals() {
        goalSelector.addGoal(0, FloatGoal(this))
        goalSelector.addGoal(1, WeaverCastGoal(this))
        goalSelector.addGoal(2, WaterAvoidingRandomStrollGoal(this, 0.8))
        goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 20.0f))
        goalSelector.addGoal(4, RandomLookAroundGoal(this))
        targetSelector.addGoal(1, HurtByTargetGoal(this))
        targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    override fun aiStep() {
        super.aiStep()
        fallDistance = 0.0f
        if (deltaMovement.y.compareTo(-0.08) == -1) deltaMovement = Vec3(deltaMovement.x, -0.08, deltaMovement.z)
        if (level().isClientSide && random.nextInt(2) == 0) level().addParticle(ParticleTypes.END_ROD, getRandomX(0.7), randomY, getRandomZ(0.7), 0.0, 0.03, 0.0)
    }

    fun castStarlightVolley(prey: LivingEntity) {
        val serverLevel = level() as? ServerLevel ?: return
        val start = eyePosition.add(0.0, 0.2, 0.0)
        val toPrey = prey.getEyePosition(0.5f).subtract(start).normalize()
        val right = toPrey.cross(Vec3(0.0, 1.0, 0.0)).let { if (it.lengthSqr().compareTo(0.001) == 1) it.normalize() else Vec3(1.0, 0.0, 0.0) }
        for (side in floatArrayOf(-1.0f, 1.0f)) {
            val bolt = OneiriteBoltEntity(serverLevel, this, 8.5f, false)
            val spawnPos = start.add(right.scale(side * 0.45))
            bolt.setPos(spawnPos.x, spawnPos.y, spawnPos.z)
            bolt.deltaMovement = toPrey.add(right.scale(side * 0.16)).normalize().scale(1.35)
            serverLevel.addFreshEntity(bolt)
        }
        playSound(SoundEvents.BEACON_POWER_SELECT, 0.95f, 1.55f)
    }

    private class WeaverCastGoal(private val weaver: StarlightWeaverEntity) : Goal() {
        private var cooldown = 30
        init { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)) }
        override fun canUse(): Boolean = weaver.target?.isAlive == true
        override fun tick() {
            val prey = weaver.target ?: return
            weaver.lookControl.setLookAt(prey, 30.0f, 30.0f)
            val distSq = weaver.distanceToSqr(prey)
            val canSee = weaver.hasLineOfSight(prey)
            if (distSq.compareTo(64.0) == -1 && canSee) {
                val away = weaver.position().subtract(prey.position()).normalize().scale(0.28)
                weaver.navigation.stop()
                weaver.deltaMovement = Vec3(away.x, weaver.deltaMovement.y, away.z)
            } else if (distSq.compareTo(289.0) == 1 || !canSee) weaver.navigation.moveTo(prey, 1.1)
            else weaver.navigation.stop()
            if (cooldown.compareTo(0) == 1) cooldown--
            if (cooldown == 0 && canSee && distSq.compareTo(484.0) != 1) { cooldown = 44; weaver.castStarlightVolley(prey) }
        }
    }

    override fun getAmbientSound(): SoundEvent = SoundEvents.BEACON_AMBIENT
    override fun getHurtSound(source: DamageSource): SoundEvent = SoundEvents.AMETHYST_BLOCK_RESONATE
    override fun getDeathSound(): SoundEvent = SoundEvents.BEACON_DEACTIVATE
}
