package ru.rlyqaz.divinesouls.entity.custom

import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.util.RandomSource
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.AgeableMob
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.ai.attributes.AttributeSupplier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.ai.goal.BreedGoal
import net.minecraft.world.entity.ai.goal.FloatGoal
import net.minecraft.world.entity.ai.goal.FollowParentGoal
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal
import net.minecraft.world.entity.ai.goal.PanicGoal
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal
import net.minecraft.world.entity.ai.goal.TemptGoal
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal
import net.minecraft.world.entity.animal.Animal
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.ServerLevelAccessor
import net.minecraft.world.phys.AABB
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.entity.ModEntities
import ru.rlyqaz.divinesouls.item.ModItems

/** MidnightStagEntity — Логика и ИИ сущности — Полуночный олень (мирный обитатель Инсомнии) */
class MidnightStagEntity(
    entityType: EntityType<out Animal>,
    level: Level
) : Animal(entityType, level) {

    init {
        this.xpReward = 5
    }

    companion object {
        fun createAttributes(): AttributeSupplier.Builder {
            return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 44.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 20.0)
        }

        fun checkMidnightStagSpawnRules(
            type: EntityType<MidnightStagEntity>,
            level: ServerLevelAccessor,
            spawnType: MobSpawnType,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            if (pos.y < 60 || !level.getBlockState(pos).isAir) return false
            if (!level.getBlockState(pos.below()).`is`(ModBlocks.MIDNIGHT_GRASS_BLOCK.get())) return false
            val nearby = level.getEntitiesOfClass(
                MidnightStagEntity::class.java,
                AABB(pos).inflate(48.0)
            )
            return nearby.size < 6
        }
    }

    override fun registerGoals() {
        this.goalSelector.addGoal(0, FloatGoal(this))
        this.goalSelector.addGoal(1, PanicGoal(this, 1.65))
        this.goalSelector.addGoal(2, BreedGoal(this, 1.0))
        this.goalSelector.addGoal(3, TemptGoal(this, 1.15, { stack -> stack.`is`(ModItems.LIFE_FRUIT.get()) }, false))
        this.goalSelector.addGoal(4, FollowParentGoal(this, 1.1))
        this.goalSelector.addGoal(5, WaterAvoidingRandomStrollGoal(this, 0.9))
        this.goalSelector.addGoal(6, LookAtPlayerGoal(this, Player::class.java, 8.0f))
        this.goalSelector.addGoal(7, RandomLookAroundGoal(this))
    }

    override fun isFood(stack: ItemStack): Boolean = stack.`is`(ModItems.LIFE_FRUIT.get())

    override fun getBreedOffspring(level: ServerLevel, otherParent: AgeableMob): AgeableMob? {
        return ModEntities.MIDNIGHT_STAG.get().create(level)
    }

    override fun getWalkTargetValue(pos: BlockPos, level: LevelReader): Float {
        return if (level.getBlockState(pos.below()).`is`(ModBlocks.MIDNIGHT_GRASS_BLOCK.get())) 10.0f else 1.0f
    }

    override fun getAmbientSound(): SoundEvent = SoundEvents.HORSE_BREATHE
    override fun getHurtSound(damageSource: DamageSource): SoundEvent = SoundEvents.HORSE_HURT
    override fun getDeathSound(): SoundEvent = SoundEvents.HORSE_DEATH
    override fun getVoicePitch(): Float = 1.25f
}
