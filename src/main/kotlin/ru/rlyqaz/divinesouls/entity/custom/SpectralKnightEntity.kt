package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.util.RandomSource
import net.minecraft.world.Difficulty
import net.minecraft.world.DifficultyInstance
import net.minecraft.world.InteractionHand
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.SpawnGroupData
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
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.item.ModWeapons
import ru.rlyqaz.divinesouls.worldgen.TwinsDefeatedSavedData
import java.util.EnumSet
import kotlin.math.cos
import kotlin.math.sin

/** SpectralKnightEntity — Призрачный рыцарь (дух воина пост-Близнецов в Инсомнии) */
class SpectralKnightEntity(
    entityType: EntityType<out Monster>,
    level: Level
) : Monster(entityType, level) {

    private var blinkCooldown = 0
    private var postBlinkGraceTicks = 0
    private var pendingPostBlinkDash = false

    init {
        this.xpReward = 24
    }

    companion object {
        fun createAttributes(): AttributeSupplier.Builder {
            return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 76.0)
                .add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.ATTACK_DAMAGE, 0.5)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.55)
                .add(Attributes.STEP_HEIGHT, 1.3)
                .add(Attributes.FOLLOW_RANGE, 32.0)
        }

        fun checkSpectralKnightSpawnRules(
            type: EntityType<SpectralKnightEntity>,
            level: ServerLevelAccessor,
            spawnType: MobSpawnType,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            if (level.difficulty == Difficulty.PEACEFUL) return false
            val serverLevel = level.level
            // Спавнится в Insomnia только после победы над Сумеречными Близнецами!
            if (!TwinsDefeatedSavedData.get(serverLevel).isTwinsDefeated) return false
            if (pos.y < 60 || !level.getBlockState(pos).isAir) return false
            val below = level.getBlockState(pos.below())
            if (!below.`is`(ModBlocks.MIDNIGHT_GRASS_BLOCK.get()) &&
                !below.`is`(ModBlocks.MIDNIGHT_STONE.get()) &&
                !below.`is`(ModBlocks.MIDNIGHT_SLATE.get())
            ) {
                return false
            }
            if (random.nextInt(3) != 0) return false
            val nearby = level.getEntitiesOfClass(
                SpectralKnightEntity::class.java,
                AABB(pos).inflate(48.0)
            )
            return nearby.isEmpty()
        }
    }

    override fun registerGoals() {
        goalSelector.addGoal(0, FloatGoal(this))
        goalSelector.addGoal(1, SpectralDashCombatGoal(this))
        goalSelector.addGoal(2, WaterAvoidingRandomStrollGoal(this, 0.9))
        goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 16.0f))
        goalSelector.addGoal(4, RandomLookAroundGoal(this))
        targetSelector.addGoal(1, HurtByTargetGoal(this))
        targetSelector.addGoal(2, NearestAttackableTargetGoal(this, Player::class.java, true))
    }

    override fun populateDefaultEquipmentSlots(random: RandomSource, difficulty: DifficultyInstance) {
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack(ModWeapons.ENRICHED_ABYSSALITE_SWORD.get()))
        setDropChance(EquipmentSlot.MAINHAND, 0.0f)
    }

    @Suppress("DEPRECATION")
    override fun finalizeSpawn(
        level: ServerLevelAccessor,
        difficulty: DifficultyInstance,
        spawnType: MobSpawnType,
        spawnGroupData: SpawnGroupData?
    ): SpawnGroupData? {
        val data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData)
        populateDefaultEquipmentSlots(level.random, difficulty)
        return data
    }

    override fun customServerAiStep() {
        super.customServerAiStep()
        if (blinkCooldown != 0) blinkCooldown--
        if (postBlinkGraceTicks != 0) postBlinkGraceTicks--
    }

    override fun aiStep() {
        super.aiStep()
        if (level().isClientSide && random.nextInt(2) == 0) {
            level().addParticle(
                ParticleTypes.SOUL_FIRE_FLAME,
                x + (random.nextDouble() - 0.5) * 0.7,
                y + 0.3 + random.nextDouble() * 1.5,
                z + (random.nextDouble() - 0.5) * 0.7,
                0.0, 0.02, 0.0
            )
        }
    }

    override fun hurt(source: DamageSource, amount: Float): Boolean {
        val ok = super.hurt(source, amount)
        if (ok && !level().isClientSide && isAlive && blinkCooldown == 0 && random.nextFloat() < 0.45f) {
            val attacker = source.entity as? LivingEntity ?: target
            if (attacker != null) {
                blinkToFlank(level() as ServerLevel, attacker)
            }
        }
        return ok
    }

    private fun blinkToFlank(level: ServerLevel, attacker: LivingEntity) {
        val angle = random.nextDouble() * Math.PI * 2.0
        val dist = 3.5 + random.nextDouble() * 2.5
        val destX = attacker.x + cos(angle) * dist
        val destZ = attacker.z + sin(angle) * dist
        val destPos = BlockPos.containing(destX, attacker.y, destZ)
        if (!level.isEmptyBlock(destPos) || !level.isEmptyBlock(destPos.above())) return
        if (level.isEmptyBlock(destPos.below()) && level.isEmptyBlock(destPos.below(2))) return

        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1.0, z, 18, 0.35, 0.6, 0.35, 0.06)
        level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.9f, 1.3f)
        teleportTo(destX, attacker.y, destZ)
        blinkCooldown = 55
        postBlinkGraceTicks = 8
        pendingPostBlinkDash = true
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1.0, z, 18, 0.35, 0.6, 0.35, 0.06)
    }

    override fun doHurtTarget(entity: Entity): Boolean {
        val hit = super.doHurtTarget(entity)
        if (hit && entity is LivingEntity) {
            entity.addEffect(MobEffectInstance(MobEffects.DARKNESS, 50, 0), this)
            entity.addEffect(MobEffectInstance(MobEffects.WEAKNESS, 60, 0), this)
        }
        return hit
    }

    override fun causeFallDamage(fallDistance: Float, multiplier: Float, source: DamageSource): Boolean = false
    override fun getAmbientSound(): SoundEvent = ru.rlyqaz.divinesouls.sound.ModSounds.SPECTRAL_KNIGHT_AMBIENT.get()
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = ru.rlyqaz.divinesouls.sound.ModSounds.SPECTRAL_KNIGHT_HURT.get()
    override fun getDeathSound(): SoundEvent = ru.rlyqaz.divinesouls.sound.ModSounds.SPECTRAL_KNIGHT_DEATH.get()
    override fun getVoicePitch(): Float = 1.0f

    private class SpectralDashCombatGoal(private val knight: SpectralKnightEntity) : Goal() {
        private var dashCooldown = 50
        private var dashTicks = 0
        private var dashDir = Vec3.ZERO
        private var hitInDash = false
        private var meleeCooldown = 0
        private var swingWindup = 0

        init {
            flags = EnumSet.of(Flag.MOVE, Flag.LOOK)
        }

        override fun canUse(): Boolean = knight.target?.isAlive == true

        override fun tick() {
            val target = knight.target ?: return
            val level = knight.level() as? ServerLevel ?: return
            if (dashCooldown != 0) dashCooldown--
            if (meleeCooldown != 0) meleeCooldown--

            if (dashTicks != 0) {
                dashTicks--
                knight.deltaMovement = Vec3(dashDir.x * 1.15, knight.deltaMovement.y, dashDir.z * 1.15)
                val yaw = (Mth.atan2(dashDir.z, dashDir.x) * (180.0 / Math.PI)).toFloat() - 90.0f
                knight.yRot = yaw
                knight.yBodyRot = yaw
                knight.yHeadRot = yaw
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, knight.x, knight.y + 1.0, knight.z, 5, 0.3, 0.4, 0.3, 0.03)
                if (!hitInDash && knight.boundingBox.inflate(0.35).intersects(target.boundingBox)) {
                    hitInDash = true
                    meleeCooldown = 16
                    knight.swing(InteractionHand.MAIN_HAND, true)
                    val wasBlocking = target.isBlocking
                    knight.doHurtTarget(target)
                    if (wasBlocking) {
                        target.hurt(level.damageSources().indirectMagic(knight, knight), 3.5f)
                        target.addEffect(MobEffectInstance(MobEffects.DARKNESS, 40, 0), knight)
                    }
                    target.push(dashDir.x * 0.6, 0.22, dashDir.z * 0.6)
                    target.hurtMarked = true
                }
                if (knight.horizontalCollision || dashTicks == 0) {
                    dashTicks = 0
                    knight.deltaMovement = knight.deltaMovement.scale(0.2)
                }
                return
            }

            knight.lookControl.setLookAt(target, 35.0f, 35.0f)
            val distSq = knight.distanceToSqr(target)

            if (swingWindup > 0) {
                knight.navigation.stop()
                swingWindup--
                if (swingWindup == 0 && distSq <= 6.25) {
                    meleeCooldown = 13
                    knight.doHurtTarget(target)
                }
                return
            }

            if (distSq <= 5.76) {
                knight.navigation.stop()
                if (meleeCooldown == 0 && knight.postBlinkGraceTicks == 0) {
                    knight.swing(InteractionHand.MAIN_HAND, true)
                    swingWindup = 2
                }
            } else {
                knight.navigation.moveTo(target, 1.20)
            }

            val postBlinkTrigger = knight.pendingPostBlinkDash && knight.postBlinkGraceTicks == 0
            if (postBlinkTrigger) {
                knight.pendingPostBlinkDash = false
            }

            if ((postBlinkTrigger || (dashCooldown == 0 && distSq >= 12.0)) && distSq <= 225.0 && knight.sensing.hasLineOfSight(target)) {
                val toTarget = Vec3(target.x - knight.x, 0.0, target.z - knight.z)
                if (toTarget.lengthSqr() > 0.01) {
                    dashDir = toTarget.normalize()
                    dashTicks = 8
                    hitInDash = false
                    dashCooldown = 65
                    swingWindup = 0
                    knight.playSound(SoundEvents.PHANTOM_SWOOP, 1.15f, 0.85f)
                }
            }
        }
    }
}
