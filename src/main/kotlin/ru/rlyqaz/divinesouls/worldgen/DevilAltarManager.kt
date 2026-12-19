package ru.rlyqaz.divinesouls.worldgen

import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.HolderLookup
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.LongTag
import net.minecraft.nbt.Tag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.decoration.GlowItemFrame
import net.minecraft.world.level.Level
import net.minecraft.world.level.biome.Biome
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.ChainBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.phys.AABB
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.block.custom.AbyssPortalBlock
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.network.CompassSyncPayload
import kotlin.math.abs

/** DevilAltarManager — Возведение Алтаря Дьявола и ритуал призыва Падшего Серафима */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object DevilAltarManager {

    val ASHEN_LANDS_KEY: ResourceKey<Biome> = ResourceKey.create(
        Registries.BIOME,
        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "ashen_lands")
    )

    init {
        // Подключаем поиск ближайшего Алтаря Дьявола к Пепельному компасу!
        CompassSyncPayload.ServerCompassUpdater.altarFinder = { level, playerPos ->
            findOrPredictNearestAltar(level, playerPos)
        }
    }

    private fun findOrPredictNearestAltar(level: ServerLevel, origin: BlockPos): BlockPos? {
        if (level.dimension() != AbyssPortalBlock.THE_ABYSS_KEY) return null

        val saved = AltarSavedData.get(level)

        // 1. Если в мире уже есть построенный активный алтарь — всегда ведём строго к ближайшему из них!
        val existing = saved.getNearestAltar(origin)
        if (existing != null) {
            return existing
        }

        // 2. Ищем новый биом Усопших земель строго дальше 480 блоков от любого взорванного алтаря
        val directions = listOf(
            0 to 0,
            520 to 0, -520 to 0, 0 to 520, 0 to -520,
            380 to 380, -380 to 380, 380 to -380, -380 to -380
        )

        var bestBiomePos: BlockPos? = null
        var bestDistSq = Double.MAX_VALUE

        for ((ox, oz) in directions) {
            val probe = origin.offset(ox, 0, oz)
            val found = level.findClosestBiome3d(
                { holder -> holder.`is`(ASHEN_LANDS_KEY) },
                probe,
                1600,
                32,
                64
            )?.first ?: continue

            // Игнорируем тот же самый биом, где уже взорвали алтарь (ближе 480 блоков)
            if (saved.isNearUsedAltar(found, 480.0)) continue

            val dSq = found.distSqr(origin)
            if (dSq < bestDistSq) {
                bestDistSq = dSq
                bestBiomePos = found
            }
        }

        val targetBiomePos = bestBiomePos ?: return null

        // Сразу закрепляем цель как активную точку призыва, чтобы компас НИКОГДА не дёргался в полёте!
        saved.setPendingTarget(targetBiomePos)
        return targetBiomePos
    }

    // 1. Когда игрок подлетает к закреплённой цели (или входит в новый биом Усопших земель) — проявляем Алтарь Дьявола!
    @SubscribeEvent
    fun onPlayerInAshenLands(event: PlayerTickEvent.Post) {
        val player = event.entity
        val level = player.level() as? ServerLevel ?: return
        if (level.dimension() != AbyssPortalBlock.THE_ABYSS_KEY) return
        if (player.tickCount % 20 != 0 || player.isSpectator) return

        val playerPos = player.blockPosition()
        val saved = AltarSavedData.get(level)

        // Если игрок подлетел ближе 64 блоков к закреплённой цели компаса — воздвигаем алтарь прямо там!
        val pending = saved.getPendingTarget()
        if (pending != null && pending.distSqr(playerPos) <= 64.0 * 64.0) {
            val altarPos = findSuitableAltarGround(level, pending) ?: findSuitableAltarGround(level, playerPos) ?: return
            saved.clearPendingTarget()
            buildDevilAltar(level, altarPos)
            saved.addAltar(altarPos)
            CompassSyncPayload.ServerCompassUpdater.invalidateAndSyncAll(level)
            return
        }

        if (!level.getBiome(playerPos).`is`(ASHEN_LANDS_KEY)) return
        if (saved.isNearAnyAltar(playerPos, 480.0)) return

        val altarPos = findSuitableAltarGround(level, playerPos) ?: return
        saved.clearPendingTarget()
        buildDevilAltar(level, altarPos)
        saved.addAltar(altarPos)
        CompassSyncPayload.ServerCompassUpdater.invalidateAndSyncAll(level)
    }

    private fun findSuitableAltarGround(level: ServerLevel, center: BlockPos): BlockPos? {
        for (radius in 8..36 step 4) {
            for (dx in listOf(-radius, 0, radius)) {
                for (dz in listOf(-radius, 0, radius)) {
                    if (dx == 0 && dz == 0) continue
                    val sx = center.x + dx
                    val sz = center.z + dz
                    val checkBiomePos = BlockPos(sx, 100, sz)
                    if (!level.getBiome(checkBiomePos).`is`(ASHEN_LANDS_KEY)) continue

                    for (y in 210 downTo 30) {
                        val ground = BlockPos(sx, y, sz)
                        val state = level.getBlockState(ground)
                        if (state.`is`(ModBlocks.ASHEN_TURF.get()) || state.`is`(ModBlocks.ABYSSAL_STONE.get())) {
                            // Проверяем, что над площадкой есть минимум 7 блоков свободного пространства
                            var clearHeadroom = true
                            for (dy in 1..7) {
                                if (level.getBlockState(ground.above(dy)).blocksMotion()) {
                                    clearHeadroom = false
                                    break
                                }
                            }
                            if (clearHeadroom) return ground
                        }
                    }
                }
            }
        }
        return null
    }

    private fun buildDevilAltar(level: ServerLevel, baseCenter: BlockPos) {
        val polishedBlackstone = Blocks.POLISHED_BLACKSTONE.defaultBlockState()
        val blackstoneBricks = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
        val crackedBricks = Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
        val gildedBlackstone = Blocks.GILDED_BLACKSTONE.defaultBlockState()
        val cryingObsidian = Blocks.CRYING_OBSIDIAN.defaultBlockState()
        val chiseledBlackstone = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState()
        val blackstoneWall = Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState()
        val soulLantern = Blocks.SOUL_LANTERN.defaultBlockState()
        val soulFire = Blocks.SOUL_FIRE.defaultBlockState()
        val chain = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y)

        // 1. Круглый ритуальный подиум радиусом 5 блоков + расчистка воздуха сверху
        for (dx in -5..5) {
            for (dz in -5..5) {
                val distSq = dx * dx + dz * dz
                if (distSq > 27) continue

                val floor = baseCenter.offset(dx, 0, dz)
                val isRim = distSq >= 20
                val blockToPlace: BlockState = when {
                    isRim -> blackstoneBricks
                    (abs(dx) == 2 && abs(dz) == 2) -> cryingObsidian
                    (dx == 0 || dz == 0) -> polishedBlackstone
                    else -> if ((dx + dz) % 2 == 0) blackstoneBricks else crackedBricks
                }
                level.setBlock(floor, blockToPlace, 3)

                // Фундамент вниз, если край алтаря нависает над склоном
                var under = floor.below()
                var depth = 0
                while (depth < 8 && !level.getBlockState(under).isSolidRender(level, under)) {
                    level.setBlock(under, blackstoneBricks, 3)
                    under = under.below()
                    depth++
                }

                for (dy in 1..8) {
                    level.setBlock(floor.above(dy), Blocks.AIR.defaultBlockState(), 3)
                }
            }
        }

        // 2. Внутренняя ступенька 3x3 и центральный жертвенный постамент
        for (dx in -1..1) {
            for (dz in -1..1) {
                val isCenter = (dx == 0 && dz == 0)
                level.setBlock(
                    baseCenter.offset(dx, 1, dz),
                    if (isCenter) cryingObsidian else polishedBlackstone,
                    3
                )
            }
        }
        level.setBlock(baseCenter.above(2), chiseledBlackstone, 3)
        level.setBlock(baseCenter.above(3), gildedBlackstone, 3)

        // 3. Четыре угловых ритуальных обелиска с висящими на цепях Фонарями душ и пламенем душ
        val pillars = listOf(-4 to -4, 4 to -4, -4 to 4, 4 to 4)
        for ((px, pz) in pillars) {
            level.setBlock(baseCenter.offset(px, 1, pz), chiseledBlackstone, 3)
            level.setBlock(baseCenter.offset(px, 2, pz), blackstoneBricks, 3)
            level.setBlock(baseCenter.offset(px, 3, pz), blackstoneWall, 3)
            level.setBlock(baseCenter.offset(px, 4, pz), blackstoneWall, 3)

            // Консоль внутрь алтаря со свисающим на цепи Фонарём душ
            val inwardX = if (px > 0) px - 1 else px + 1
            val inwardZ = if (pz > 0) pz - 1 else pz + 1
            level.setBlock(baseCenter.offset(inwardX, 4, inwardZ), blackstoneWall, 3)
            level.setBlock(baseCenter.offset(inwardX, 3, inwardZ), chain, 3)
            level.setBlock(baseCenter.offset(inwardX, 2, inwardZ), soulLantern, 3)
        }

        // 4. Четыре чаши с синим огнём душ по сторонам света на краю алтаря
        val braziers = listOf(0 to -4, 0 to 4, -4 to 0, 4 to 0)
        for ((bx, bz) in braziers) {
            level.setBlock(baseCenter.offset(bx, 1, bz), Blocks.SOUL_SOIL.defaultBlockState(), 3)
            level.setBlock(baseCenter.offset(bx, 2, bz), soulFire, 3)
        }

        // 5. Светящаяся рамка (GlowItemFrame) на передней грани центрального постамента (Y + 2, Z + 1)
        val framePos = baseCenter.above(2).south()
        val glowFrame = GlowItemFrame(level, framePos, Direction.SOUTH)
        glowFrame.isInvulnerable = true
        level.addFreshEntity(glowFrame)

        // 6. Мистическое проявление алтаря: молния без огня, столб синего пламени душ и ритуальный гул
        val bolt = net.minecraft.world.entity.LightningBolt(net.minecraft.world.entity.EntityType.LIGHTNING_BOLT, level)
        bolt.moveTo(baseCenter.x + 0.5, (baseCenter.y + 4).toDouble(), baseCenter.z + 0.5)
        bolt.setVisualOnly(true)
        level.addFreshEntity(bolt)

        level.sendParticles(
            ParticleTypes.SOUL_FIRE_FLAME,
            baseCenter.x + 0.5, baseCenter.y + 2.5, baseCenter.z + 0.5,
            85, 3.2, 2.0, 3.2, 0.08
        )
        level.sendParticles(
            ParticleTypes.LARGE_SMOKE,
            baseCenter.x + 0.5, baseCenter.y + 2.0, baseCenter.z + 0.5,
            45, 3.5, 1.5, 3.5, 0.05
        )
        level.playSound(
            null, baseCenter.x + 0.5, baseCenter.y + 2.0, baseCenter.z + 0.5,
            SoundEvents.BEACON_ACTIVATE, SoundSource.AMBIENT, 1.6f, 0.5f
        )
        level.playSound(
            null, baseCenter.x + 0.5, baseCenter.y + 2.0, baseCenter.z + 0.5,
            SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.AMBIENT, 1.4f, 0.55f
        )
    }

    // 2. Ритуал призыва: когда игрок поворачивает Осквернённый крест в светящейся рамке на 180° (rotation == 4)
    @SubscribeEvent
    fun onRotateCrossInAltarFrame(event: PlayerInteractEvent.EntityInteract) {
        val frame = event.target as? GlowItemFrame ?: return
        val level = frame.level() as? ServerLevel ?: return
        if (level.dimension() != AbyssPortalBlock.THE_ABYSS_KEY) return

        val framedStack = frame.item
        if (!framedStack.`is`(ModItems.PROFANED_CROSS.get())) return

        val behindPos = frame.pos.relative(frame.direction.opposite)
        if (!level.getBlockState(behindPos).`is`(Blocks.CHISELED_POLISHED_BLACKSTONE)) return

        // Ванильный GlowItemFrame поворачивает предмет на +1 (mod 8) ПОСЛЕ обработки EntityInteract,
        // поэтому если до клика rotation == 3, после этого клика крест встанет строго на 4 (180° — вверх ногами!)
        if (frame.rotation == 3) {
            val altarCenter = behindPos.below(2)

            level.server.execute {
                if (!frame.isAlive) return@execute

                // 1. Убираем рамку с крестом, чтобы крест не выпал предметом при взрыве
                frame.discard()
                AltarSavedData.get(level).markAltarUsed(altarCenter)
                CompassSyncPayload.ServerCompassUpdater.invalidateAndSyncAll(level)

                // 2. Сносим центральный жертвенный постамент (Y+1, Y+2, Y+3), чтобы расчистить центр алтаря для Дьявола
                for (dy in 1..3) {
                    val pillarPos = altarCenter.above(dy)
                    level.destroyBlock(pillarPos, false)
                }

                // 3. Мощный ритуальный взрыв с огнём в центре постамента (разносит центральный кусок алтаря)
                level.explode(
                    null,
                    altarCenter.x + 0.5,
                    altarCenter.y + 2.0,
                    altarCenter.z + 0.5,
                    3.2f,
                    true,
                    Level.ExplosionInteraction.BLOCK
                )

                level.playSound(
                    null, altarCenter.x + 0.5, altarCenter.y + 2.0, altarCenter.z + 0.5,
                    SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.5f, 0.55f
                )
                level.sendParticles(
                    ParticleTypes.SOUL_FIRE_FLAME,
                    altarCenter.x + 0.5, altarCenter.y + 2.5, altarCenter.z + 0.5,
                    70, 1.8, 1.5, 1.8, 0.12
                )

                spawnSeraphArenaPlatform(level, altarCenter)
                val seraph = ru.rlyqaz.divinesouls.entity.ModEntities.FALLEN_SERAPH.get().create(level)
                if (seraph != null) {
                    seraph.altarAnchorPos = altarCenter
                    seraph.moveTo(altarCenter.x + 0.5, altarCenter.y + 2.2, altarCenter.z + 0.5, 0.0f, 0.0f)
                    seraph.setPersistenceRequired()
                    level.addFreshEntity(seraph)
                }
            }
        }
    }

    private fun spawnSeraphArenaPlatform(level: ServerLevel, altarCenter: BlockPos) {
        val barrierState = ModBlocks.SERAPH_BARRIER_BLOCK.get().defaultBlockState()
        val radius = 22
        val radiusSq = radius * radius

        for (dx in -radius..radius) {
            for (dz in -radius..radius) {
                if (dx * dx + dz * dz > radiusSq) continue
                val floorPos = altarCenter.offset(dx, 0, dz)
                val current = level.getBlockState(floorPos)

                // Ставим платформу только вместо воздуха, жидкостей, травы, кустов и сталагмитов — твёрдую землю не ломаем!
                val canReplaceFloor = current.isAir ||
                        !current.fluidState.isEmpty ||
                        current.canBeReplaced() ||
                        current.`is`(ModBlocks.ABYSSAL_STALAGMITE.get()) ||
                        current.`is`(ModBlocks.CHARRED_BUSH.get()) ||
                        current.`is`(Blocks.WITHER_ROSE)

                if (canReplaceFloor) {
                    level.setBlock(floorPos, barrierState, 3)
                }

                // Над самой платформой убираем только мешающие сталагмиты/траву (не трогая подиум алтаря!)
                for (dy in 1..4) {
                    val abovePos = floorPos.above(dy)
                    val aboveState = level.getBlockState(abovePos)
                    if (aboveState.`is`(ModBlocks.ABYSSAL_STALAGMITE.get()) ||
                        aboveState.`is`(ModBlocks.CHARRED_BUSH.get()) ||
                        aboveState.canBeReplaced()
                    ) {
                        level.setBlock(abovePos, Blocks.AIR.defaultBlockState(), 3)
                    }
                }
            }
        }
    }

    private class AltarSavedData : SavedData() {
        private val activeAltars = ArrayList<BlockPos>()
        private val usedAltars = ArrayList<BlockPos>()

        fun addAltar(pos: BlockPos) {
            activeAltars.add(pos)
            setDirty()
        }

        fun markAltarUsed(pos: BlockPos) {
            activeAltars.removeAll { it.distSqr(pos) <= 9.0 }
            usedAltars.add(pos)
            setDirty()
        }

        fun isNearAnyAltar(pos: BlockPos, radius: Double): Boolean {
            val rSq = radius * radius
            return activeAltars.any { it.distSqr(pos) < rSq } || usedAltars.any { it.distSqr(pos) < rSq }
        }

        private var pendingTarget: BlockPos? = null

        fun setPendingTarget(pos: BlockPos) {
            pendingTarget = pos
            setDirty()
        }

        fun getPendingTarget(): BlockPos? = pendingTarget

        fun clearPendingTarget() {
            pendingTarget = null
            setDirty()
        }

        fun isNearUsedAltar(pos: BlockPos, radius: Double): Boolean {
            val rSq = radius * radius
            return usedAltars.any { it.distSqr(pos) < rSq }
        }

        fun getNearestAltar(origin: BlockPos): BlockPos? {
            return activeAltars.minByOrNull { it.distSqr(origin) }
        }

        override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
            val activeList = ListTag()
            for (p in activeAltars) activeList.add(LongTag.valueOf(p.asLong()))
            tag.put("DevilAltars", activeList)

            val usedList = ListTag()
            for (p in usedAltars) usedList.add(LongTag.valueOf(p.asLong()))
            tag.put("UsedDevilAltars", usedList)
            return tag
        }

        companion object {
            private const val DATA_NAME = "divinesouls_devil_altars"

            fun get(level: ServerLevel): AltarSavedData {
                return level.dataStorage.computeIfAbsent(
                    Factory(::AltarSavedData, ::load),
                    DATA_NAME
                )
            }

            private fun load(tag: CompoundTag, @Suppress("UNUSED_PARAMETER") registries: HolderLookup.Provider): AltarSavedData {
                val data = AltarSavedData()
                val activeList = tag.getList("DevilAltars", Tag.TAG_LONG.toInt())
                for (item in activeList) {
                    if (item is LongTag) data.activeAltars.add(BlockPos.of(item.asLong))
                }
                val usedList = tag.getList("UsedDevilAltars", Tag.TAG_LONG.toInt())
                for (item in usedList) {
                    if (item is LongTag) data.usedAltars.add(BlockPos.of(item.asLong))
                }
                return data
            }
        }
    }
}
