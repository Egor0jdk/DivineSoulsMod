package ru.rlyqaz.divinesouls.worldgen

import net.minecraft.ChatFormatting
import net.minecraft.commands.Commands
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.tags.BlockTags
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.Level
import net.minecraft.world.level.biome.Biomes
import net.minecraft.world.level.chunk.LevelChunk
import net.minecraft.world.level.saveddata.SavedData
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.AnvilUpdateEvent
import net.neoforged.neoforge.event.RegisterCommandsEvent
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent
import net.neoforged.neoforge.event.level.ChunkEvent
import net.neoforged.neoforge.event.tick.LevelTickEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.entity.custom.LavaGolemEntity
import ru.rlyqaz.divinesouls.entity.custom.MechaWitherEntity
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.mana.ModAttachments

/** MechaWitherProgress — Прогрессия пост-Мех-Визера, генерация виридита в джунглях и ковка сплавов */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object MechaWitherProgress {

    private val pendingJungleChunks = ArrayDeque<ChunkPos>()

    fun isMechaWitherDefeated(level: ServerLevel): Boolean {
        val overworld = level.server.overworld()
        return MechaSavedData.get(overworld).defeated
    }

    fun markMechaWitherDefeated(level: ServerLevel) {
        val overworld = level.server.overworld()
        val data = MechaSavedData.get(overworld)
        if (!data.defeated) {
            data.defeated = true
            data.setDirty()

            val msg = Component.translatable("message.divinesouls.post_mech_unlocked")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
            overworld.server.playerList.broadcastSystemMessage(msg, false)

            for (player in overworld.server.playerList.players) {
                player.level().playSound(
                    null, player.x, player.y, player.z,
                    SoundEvents.ENDER_DRAGON_GROWL, SoundSource.MASTER,
                    0.85f, 0.8f
                )
            }
        }
        seedLoadedJungleChunks(overworld)
    }

    private fun seedLoadedJungleChunks(level: ServerLevel) {
        val attachment = ModAttachments.VIRIDITE_CHECKED.get()
        for (player in level.players()) {
            val center = player.chunkPosition()
            for (dx in -6..6) {
                for (dz in -6..6) {
                    val cx = center.x + dx
                    val cz = center.z + dz
                    if (level.hasChunk(cx, cz)) {
                        val chunk = level.getChunk(cx, cz)
                        if (!chunk.getData(attachment)) {
                            chunk.setData(attachment, true)
                            chunk.isUnsaved = true
                            pendingJungleChunks.addLast(chunk.pos)
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    fun onChunkLoad(event: ChunkEvent.Load) {
        val level = event.level as? ServerLevel ?: return
        if (level.dimension() != Level.OVERWORLD) return
        if (!isMechaWitherDefeated(level)) return

        val chunk = event.chunk as? LevelChunk ?: return
        val attachment = ModAttachments.VIRIDITE_CHECKED.get()
        if (chunk.getData(attachment)) return

        chunk.setData(attachment, true)
        chunk.isUnsaved = true
        pendingJungleChunks.addLast(chunk.pos)
    }

    @SubscribeEvent
    fun onLevelTick(event: LevelTickEvent.Post) {
        val level = event.level as? ServerLevel ?: return
        if (level.dimension() != Level.OVERWORLD) return
        if (pendingJungleChunks.isEmpty()) return

        var processed = 0
        while (pendingJungleChunks.isNotEmpty() && processed < 4) {
            val pos = pendingJungleChunks.removeFirst()
            if (level.hasChunk(pos.x, pos.z)) {
                val chunk = level.getChunk(pos.x, pos.z)
                generateViriditeInJungleChunk(level, chunk)
                processed++
            }
        }
    }

    private fun generateViriditeInJungleChunk(level: ServerLevel, chunk: LevelChunk) {
        val chunkPos = chunk.pos
        val centerCheck = BlockPos(chunkPos.middleBlockX, 64, chunkPos.middleBlockZ)
        val biome = level.getBiome(centerCheck)
        val isJungle = biome.`is`(Biomes.JUNGLE) ||
                biome.`is`(Biomes.SPARSE_JUNGLE) ||
                biome.`is`(Biomes.BAMBOO_JUNGLE)
        if (!isJungle) return

        val random = level.random
        val stoneOre = ModBlocks.VIRIDITE_ORE.get().defaultBlockState()
        val deepslateOre = ModBlocks.DEEPSLATE_VIRIDITE_ORE.get().defaultBlockState()
        var changedAny = false

        // 8 жил по 5 блоков на чанк в диапазоне Y = -36..48
        repeat(8) {
            var ox = chunkPos.minBlockX + 2 + random.nextInt(12)
            var oy = -36 + random.nextInt(85)
            var oz = chunkPos.minBlockZ + 2 + random.nextInt(12)

            repeat(5) {
                val pos = BlockPos(ox, oy, oz)
                val current = chunk.getBlockState(pos)
                if (current.`is`(BlockTags.DEEPSLATE_ORE_REPLACEABLES)) {
                    chunk.setBlockState(pos, deepslateOre, false)
                    level.chunkSource.blockChanged(pos)
                    changedAny = true
                } else if (current.`is`(BlockTags.STONE_ORE_REPLACEABLES)) {
                    chunk.setBlockState(pos, stoneOre, false)
                    level.chunkSource.blockChanged(pos)
                    changedAny = true
                }
                ox += random.nextInt(3) - 1
                oy += random.nextInt(3) - 1
                oz += random.nextInt(3) - 1
            }
        }

        if (changedAny) {
            chunk.isUnsaved = true
        }
    }

    @SubscribeEvent
    fun onMechaWitherDeath(event: LivingDeathEvent) {
        val entity = event.entity
        val serverLevel = entity.level() as? ServerLevel ?: return
        if (entity is MechaWitherEntity) {
            markMechaWitherDefeated(serverLevel)
        }
    }

    // Дроп Расплавленного сердца с Лавового голема строго после победы над Мех-Визером
    @SubscribeEvent
    fun onLavaGolemDrops(event: LivingDropsEvent) {
        val golem = event.entity as? LavaGolemEntity ?: return
        val serverLevel = golem.level() as? ServerLevel ?: return
        if (event.source.entity !is Player) return
        if (!isMechaWitherDefeated(serverLevel)) return

        if (golem.random.nextFloat() < 0.45f) {
            event.drops.add(
                ItemEntity(
                    serverLevel,
                    golem.x, golem.y, golem.z,
                    ItemStack(ModItems.MOLTEN_HEART.get(), 1)
                )
            )
        }
    }

    // Ковка Сплава Флорабис на наковальне: 1-й слот = Слиток абиссалита, 2-й слот = Слиток виридита
    @SubscribeEvent
    fun onAnvilCraftFlorabyssAlloy(event: AnvilUpdateEvent) {
        val left = event.left
        val right = event.right

        if (left.`is`(ModItems.ABYSSAL_INGOT.get()) && right.`is`(ModItems.VIRIDITE_INGOT.get())) {
            val craftCount = minOf(left.count, right.count)
            event.output = ItemStack(ModItems.FLORABYSS_ALLOY.get(), craftCount)
            event.cost = 3L * craftCount
            event.materialCost = craftCount
            return
        }
        if (left.`is`(ModItems.ONEIRITE_UPGRADE_SMITHING_TEMPLATE.get()) && right.`is`(ModItems.ENRICHED_ABYSSALITE_INGOT.get())) {
            event.output = ItemStack(ModItems.ONEIRITE_UPGRADE_SMITHING_TEMPLATE.get(), 2)
            event.cost = 6L
            event.materialCost = 1
            return
        }
        if (left.`is`(ru.rlyqaz.divinesouls.item.ModWeapons.FLORABYSS_CROSSBOW.get()) && right.`is`(ModItems.ONEIRITE_CLUSTER.get())) {
            event.output = left.transmuteCopy(ru.rlyqaz.divinesouls.item.ModWeapons.ONEIRITE_CROSSBOW.get(), 1)
            event.cost = 8L
            event.materialCost = 1
        }
    }

    @SubscribeEvent
    fun onRegisterPostMechCommand(event: RegisterCommandsEvent) {
        event.dispatcher.register(
            Commands.literal("postmech")
                .requires { it.hasPermission(2) }
                .executes { ctx ->
                    val level = ctx.source.level
                    markMechaWitherDefeated(level)
                    ctx.source.sendSuccess(
                        { Component.literal("Post-Mecha-Wither stage activated!").withStyle(ChatFormatting.GREEN) },
                        true
                    )
                    1
                }
        )
    }

    private class MechaSavedData : SavedData() {
        var defeated: Boolean = false

        override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
            tag.putBoolean("MechaWitherDefeated", defeated)
            return tag
        }

        companion object {
            private const val DATA_NAME = "divinesouls_mecha_wither_progress"

            fun get(level: ServerLevel): MechaSavedData {
                return level.dataStorage.computeIfAbsent(
                    Factory(::MechaSavedData, ::load),
                    DATA_NAME
                )
            }

            private fun load(tag: CompoundTag, @Suppress("UNUSED_PARAMETER") registries: HolderLookup.Provider): MechaSavedData {
                val data = MechaSavedData()
                data.defeated = tag.getBoolean("MechaWitherDefeated")
                return data
            }
        }
    }

    // Сбалансированный одиночный спавн Древнего василиска в пробуждённых джунглях (не больше 1 в радиусе 64 блоков)
    @SubscribeEvent
    fun onJungleBasiliskAmbientSpawn(event: net.neoforged.neoforge.event.tick.PlayerTickEvent.Post) {
        val player = event.entity
        val level = player.level() as? ServerLevel ?: return
        if (level.dimension() != Level.OVERWORLD) return
        if (player.tickCount % 360 != 0 || player.isSpectator) return
        if (!isMechaWitherDefeated(level)) return

        val biome = level.getBiome(player.blockPosition())
        val isJungle = biome.`is`(Biomes.JUNGLE) ||
                biome.`is`(Biomes.SPARSE_JUNGLE) ||
                biome.`is`(Biomes.BAMBOO_JUNGLE)
        if (!isJungle) return

        val nearby = level.getEntitiesOfClass(
            ru.rlyqaz.divinesouls.entity.custom.JungleBasiliskEntity::class.java,
            player.boundingBox.inflate(64.0)
        )
        if (nearby.isNotEmpty()) return

        val rand = level.random
        for (attempt in 0 until 8) {
            val angle = rand.nextDouble() * Math.PI * 2.0
            val dist = 22.0 + rand.nextDouble() * 14.0
            val sx = (player.x + kotlin.math.cos(angle) * dist).toInt()
            val sz = (player.z + kotlin.math.sin(angle) * dist).toInt()
            val sy = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz)
            if (sy < 60) continue

            val spawnPos = BlockPos(sx, sy, sz)
            val below = level.getBlockState(spawnPos.below())
            if (!below.`is`(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) &&
                !below.`is`(net.minecraft.world.level.block.Blocks.PODZOL) &&
                !below.`is`(net.minecraft.world.level.block.Blocks.MOSS_BLOCK)
            ) continue
            if (level.getBlockState(spawnPos).blocksMotion() || level.getBlockState(spawnPos.above()).blocksMotion()) continue

            val basilisk = ru.rlyqaz.divinesouls.entity.ModEntities.JUNGLE_BASILISK.get().create(level) ?: return
            basilisk.moveTo(sx + 0.5, sy.toDouble(), sz + 0.5, rand.nextFloat() * 360.0f, 0.0f)
            net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(
                basilisk,
                level,
                level.getCurrentDifficultyAt(spawnPos),
                net.minecraft.world.entity.MobSpawnType.NATURAL,
                null
            )
            level.addFreshEntity(basilisk)
            break
        }
    }
}
