package ru.rlyqaz.divinesouls.event

import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Difficulty
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.ai.goal.FloatGoal
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal
import net.minecraft.world.entity.monster.Giant
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.levelgen.Heightmap
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.EventHooks
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.worldgen.SculkInfectionManager
import kotlin.math.cos
import kotlin.math.sin

/** GiantTitanHandler — ИИ, характеристики и ночной спавн Гигантов в Хардмоде */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object GiantTitanHandler {

    // 1. Возвращаем ванильному Гиганту ИИ и статы обычного хардмодного моба (под сет Самоцвета Энда)
    @SubscribeEvent
    fun onGiantJoin(event: EntityJoinLevelEvent) {
        val giant = event.entity as? Giant ?: return
        if (event.level.isClientSide) return

        giant.getAttribute(Attributes.MAX_HEALTH)?.baseValue = 85.0
        if (giant.health > 85.0f || giant.health == 100.0f) {
            giant.health = 85.0f
        }
        giant.getAttribute(Attributes.ATTACK_DAMAGE)?.baseValue = 15.0
        giant.getAttribute(Attributes.MOVEMENT_SPEED)?.baseValue = 0.28
        giant.getAttribute(Attributes.ARMOR)?.baseValue = 6.0
        giant.getAttribute(Attributes.KNOCKBACK_RESISTANCE)?.baseValue = 0.85
        giant.getAttribute(Attributes.STEP_HEIGHT)?.baseValue = 2.1
        giant.getAttribute(Attributes.FOLLOW_RANGE)?.baseValue = 36.0

        // Косметическая часть кольчужной брони (без бонусов к защите и без выпадения в лут)
        val hasAnyArmor = net.minecraft.world.entity.EquipmentSlot.entries
            .filter { it.isArmor }
            .any { !giant.getItemBySlot(it).isEmpty }

        if (!hasAnyArmor) {
            val chainmailPieces = listOf(
                net.minecraft.world.entity.EquipmentSlot.HEAD to net.minecraft.world.item.Items.CHAINMAIL_HELMET,
                net.minecraft.world.entity.EquipmentSlot.CHEST to net.minecraft.world.item.Items.CHAINMAIL_CHESTPLATE,
                net.minecraft.world.entity.EquipmentSlot.LEGS to net.minecraft.world.item.Items.CHAINMAIL_LEGGINGS,
                net.minecraft.world.entity.EquipmentSlot.FEET to net.minecraft.world.item.Items.CHAINMAIL_BOOTS
            )
            val (slot, armorItem) = chainmailPieces[giant.random.nextInt(chainmailPieces.size)]
            val cosmeticStack = net.minecraft.world.item.ItemStack(armorItem)
            cosmeticStack.set(
                net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
                net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY
            )
            giant.setItemSlot(slot, cosmeticStack)
            giant.setDropChance(slot, 0.0f)
        }

        giant.goalSelector.removeAllGoals { true }
        giant.targetSelector.removeAllGoals { true }

        giant.goalSelector.addGoal(0, FloatGoal(giant))
        giant.goalSelector.addGoal(1, MeleeAttackGoal(giant, 1.15, true))
        giant.goalSelector.addGoal(2, WaterAvoidingRandomStrollGoal(giant, 0.85))
        giant.goalSelector.addGoal(3, LookAtPlayerGoal(giant, Player::class.java, 20.0f))
        giant.goalSelector.addGoal(4, RandomLookAroundGoal(giant))

        giant.targetSelector.addGoal(1, HurtByTargetGoal(giant))
        giant.targetSelector.addGoal(2, NearestAttackableTargetGoal(giant, Player::class.java, true))
    }

    // 2. Естественный спавн Гиганта ночью в Хардмоде (после победы над Эндер-драконом)
    @SubscribeEvent
    fun onHardmodeNightGiantSpawn(event: PlayerTickEvent.Post) {
        val player = event.entity
        val level = player.level() as? ServerLevel ?: return
        if (level.dimension() != Level.OVERWORLD) return
        if (level.difficulty == Difficulty.PEACEFUL || player.isSpectator) return
        if (player.tickCount % 320 != 0) return

        if (level.isDay) return

        val endLevel = level.server.getLevel(Level.END)
        if (endLevel?.dragonFight?.hasPreviouslyKilledDragon() != true) return

        // Не спавним рядом с точкой спавна мира (дальше 220 блоков)
        val spawn = level.sharedSpawnPos
        val dxSpawn = player.x - spawn.x
        val dzSpawn = player.z - spawn.z
        if (dxSpawn * dxSpawn + dzSpawn * dzSpawn < 220.0 * 220.0) return

        if (!level.canSeeSky(player.blockPosition())) return
        if (SculkInfectionManager.isSculkBiomeAt(level, player.blockX, player.blockZ)) return

        // Не больше 1 Гиганта в радиусе 80 блоков
        val existing = level.getEntitiesOfClass(Giant::class.java, player.boundingBox.inflate(80.0))
        if (existing.isNotEmpty() || level.random.nextFloat() >= 0.30f) return

        val rand = level.random
        val angle = rand.nextDouble() * Math.PI * 2.0
        val dist = 32.0 + rand.nextDouble() * 16.0
        val sx = (player.x + cos(angle) * dist).toInt()
        val sz = (player.z + sin(angle) * dist).toInt()
        val sy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz)
        if (sy <= level.seaLevel) return

        val spawnPos = BlockPos(sx, sy, sz)
        if (!level.getBlockState(spawnPos.below()).isSolidRender(level, spawnPos.below())) return

        val biome = level.getBiome(spawnPos)
        if (biome.`is`(net.minecraft.tags.BiomeTags.IS_FOREST) ||
            biome.`is`(net.minecraft.tags.BiomeTags.IS_JUNGLE) ||
            biome.`is`(net.minecraft.tags.BiomeTags.IS_TAIGA)
        ) return

        // Проверяем свободное пространство 9x12x9 без деревьев, листвы и стен, чтобы Гигант мог свободно ходить
        for (ox in -4..4) {
            for (oz in -4..4) {
                for (oy in 0..11) {
                    val st = level.getBlockState(spawnPos.offset(ox, oy, oz))
                    if (st.`is`(net.minecraft.tags.BlockTags.LOGS) ||
                        st.`is`(net.minecraft.tags.BlockTags.LEAVES) ||
                        (oy >= 2 && st.blocksMotion())
                    ) return
                }
            }
        }

        val giant = EntityType.GIANT.create(level) ?: return
        giant.moveTo(sx + 0.5, sy.toDouble(), sz + 0.5, rand.nextFloat() * 360.0f, 0.0f)
        EventHooks.finalizeMobSpawn(giant, level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.NATURAL, null)
        level.addFreshEntity(giant)
    }
}
