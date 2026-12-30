package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.core.SectionPos
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.stats.Stats
import net.minecraft.tags.TagKey
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.decoration.ItemFrame
import net.minecraft.world.entity.monster.ElderGuardian
import net.minecraft.world.entity.monster.piglin.PiglinBrute
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import net.minecraft.world.level.biome.Biome
import net.minecraft.world.level.block.entity.ChestBlockEntity
import net.minecraft.world.level.chunk.status.ChunkStatus
import net.minecraft.world.level.gameevent.GameEvent
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets
import net.minecraft.world.level.levelgen.structure.BuiltinStructures
import net.minecraft.world.level.levelgen.structure.Structure
import net.minecraft.world.level.levelgen.structure.StructureSet
import net.minecraft.world.level.levelgen.structure.StructureStart
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement
import net.minecraft.world.phys.AABB
import ru.rlyqaz.divinesouls.entity.custom.TwinWitherSkeletonEntity
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.worldgen.TwinsArenaSavedData

/** SingleUseLocatorItem — Одноразовые поисковые локаторы биомов и структур с приоритетом незалутанных целей */
class SingleUseLocatorItem(
    properties: Properties,
    private val tooltipKey: String,
    private val structureTag: TagKey<Structure>? = null,
    private val biomeTag: TagKey<Biome>? = null
) : Item(properties) {

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)
        player.startUsingItem(hand)

        if (level is ServerLevel) {
            val startPos = player.blockPosition()
            val targetPos: BlockPos? = when {
                structureTag != null -> {
                    val tagId = structureTag.location().toString()
                    val prioritizedPos = when {
                        tagId == "divinesouls:end_city_locator" -> findNearestEndCityWithShip(level, startPos)
                        tagId.contains("bastion") -> findNearestUnlootedBastion(level, startPos)
                        tagId.contains("fortress") -> findNearestFortressWithTwins(level, startPos)
                        tagId.contains("monument") -> findNearestMonumentWithGuardians(level, startPos)
                        else -> null
                    }
                    prioritizedPos ?: level.findNearestMapStructure(structureTag, startPos, 120, false)
                }
                biomeTag != null -> {
                    val prioritizedBiome = if (biomeTag.location().toString() == "minecraft:is_jungle") {
                        findNearestJungleWithViridite(level, startPos, biomeTag)
                    } else null
                    prioritizedBiome ?: level.findClosestBiome3d(
                        { holder -> holder.`is`(biomeTag) },
                        startPos,
                        3200,
                        32,
                        64
                    )?.first
                }
                else -> null
            }

            if (targetPos == null) {
                player.displayClientMessage(
                    Component.translatable("message.divinesouls.locator_not_found").withStyle(ChatFormatting.RED),
                    true
                )
                return InteractionResultHolder.fail(stack)
            }

            val eyeEntity = ru.rlyqaz.divinesouls.entity.custom.LocatorEyeEntity(level, player.x, player.getY(0.5), player.z)
            eyeEntity.setItem(stack.copyWithCount(1))
            eyeEntity.signalTo(targetPos)

            level.gameEvent(GameEvent.PROJECTILE_SHOOT, eyeEntity.position(), GameEvent.Context.of(player))
            level.addFreshEntity(eyeEntity)

            level.playSound(
                null, player.x, player.y, player.z,
                SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL,
                0.7f, 0.8f / (level.random.nextFloat() * 0.4f + 0.8f)
            )

            if (!player.abilities.instabuild) {
                stack.shrink(1)
            }
            player.awardStat(Stats.ITEM_USED.get(this))
            player.cooldowns.addCooldown(this, 25)
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide())
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        tooltipComponents: MutableList<Component>,
        tooltipFlag: TooltipFlag
    ) {
        tooltipComponents.add(Component.translatable(tooltipKey).withStyle(ChatFormatting.GRAY))
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }

    private fun scanStructureSet(
        level: ServerLevel,
        origin: BlockPos,
        setKey: ResourceKey<StructureSet>,
        targetStructureKey: ResourceKey<Structure>,
        filter: (StructureStart) -> BlockPos?
    ): BlockPos? {
        val structReg = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
        val targetStruct = structReg.get(targetStructureKey) ?: return null
        val setReg = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET)
        val structSet = setReg.getHolder(setKey).orElse(null) ?: return null
        val placement = structSet.value().placement() as? RandomSpreadStructurePlacement ?: return null

        val seed = level.chunkSource.generatorState.levelSeed
        val spacing = placement.spacing()
        val baseCellX = Math.floorDiv(origin.x shr 4, spacing)
        val baseCellZ = Math.floorDiv(origin.z shr 4, spacing)
        val maxCellRadius = (160 / spacing).coerceAtLeast(6)

        var bestPos: BlockPos? = null
        var bestDistSq = Double.MAX_VALUE

        for (gx in -maxCellRadius..maxCellRadius) {
            for (gz in -maxCellRadius..maxCellRadius) {
                val sampleChunkX = (baseCellX + gx) * spacing
                val sampleChunkZ = (baseCellZ + gz) * spacing
                val candidateChunk = placement.getPotentialStructureChunk(seed, sampleChunkX, sampleChunkZ)
                val approxPos = BlockPos(candidateChunk.middleBlockX, 64, candidateChunk.middleBlockZ)
                val approxDistSq = approxPos.distSqr(origin)
                if (approxDistSq >= bestDistSq) continue

                val chunkAccess = level.getChunk(candidateChunk.x, candidateChunk.z, ChunkStatus.STRUCTURE_STARTS)
                val start = level.structureManager().getStartForStructure(
                    SectionPos.bottomOf(chunkAccess),
                    targetStruct,
                    chunkAccess
                )
                if (start != null && start.isValid) {
                    val candidateTarget = filter(start)
                    if (candidateTarget != null) {
                        val realDistSq = candidateTarget.distSqr(origin)
                        if (realDistSq < bestDistSq) {
                            bestDistSq = realDistSq
                            bestPos = candidateTarget
                        }
                    }
                }
            }
        }
        return bestPos
    }

    private fun findNearestEndCityWithShip(level: ServerLevel, origin: BlockPos): BlockPos? {
        return scanStructureSet(level, origin, BuiltinStructureSets.END_CITIES, BuiltinStructures.END_CITY) { start ->
            val shipPiece = start.pieces.firstOrNull { piece ->
                val tpl = if (piece is TemplateStructurePiece) {
                    piece.createTag(StructurePieceSerializationContext.fromLevel(level)).getString("Template")
                } else ""
                tpl.contains("ship", ignoreCase = true) || piece.toString().contains("ship", ignoreCase = true)
            }
            if (shipPiece != null) {
                val shipCenter = shipPiece.boundingBox.center
                val scx = shipCenter.x shr 4
                val scz = shipCenter.z shr 4
                val elytraTaken = if (level.hasChunk(scx, scz)) {
                    val box = AABB.of(shipPiece.boundingBox).inflate(4.0)
                    level.getEntitiesOfClass(ItemFrame::class.java, box) {
                        it.item.`is`(Items.ELYTRA)
                    }.isEmpty()
                } else false
                if (!elytraTaken) shipCenter else null
            } else null
        }
    }

    private fun findNearestUnlootedBastion(level: ServerLevel, origin: BlockPos): BlockPos? {
        return scanStructureSet(level, origin, BuiltinStructureSets.NETHER_COMPLEXES, BuiltinStructures.BASTION_REMNANT) { start ->
            val bb = start.boundingBox
            val center = bb.center
            if (!level.hasChunk(center.x shr 4, center.z shr 4)) return@scanStructureSet center

            val box = AABB.of(bb).inflate(16.0)
            val hasBrutes = level.getEntitiesOfClass(PiglinBrute::class.java, box) { it.isAlive && !it.isRemoved }.isNotEmpty()
            if (hasBrutes) return@scanStructureSet center

            val minCx = (bb.minX() - 8) shr 4
            val maxCx = (bb.maxX() + 8) shr 4
            val minCz = (bb.minZ() - 8) shr 4
            val maxCz = (bb.maxZ() + 8) shr 4
            for (ix in minCx..maxCx) {
                for (iz in minCz..maxCz) {
                    if (!level.hasChunk(ix, iz)) continue
                    for (be in level.getChunk(ix, iz).blockEntities.values) {
                        if (be is ChestBlockEntity && bb.inflatedBy(8).isInside(be.blockPos)) {
                            if (be.lootTable != null) return@scanStructureSet center
                            for (slot in 0 until be.containerSize) {
                                val st = be.getItem(slot)
                                if (st.`is`(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE) || st.`is`(ModItems.NETHERITE_TEMPLATE_SHARD.get())) {
                                    return@scanStructureSet center
                                }
                            }
                        }
                    }
                }
            }
            null
        }
    }

    private fun findNearestFortressWithTwins(level: ServerLevel, origin: BlockPos): BlockPos? {
        val savedData = TwinsArenaSavedData.get(level)
        return scanStructureSet(level, origin, BuiltinStructureSets.NETHER_COMPLEXES, BuiltinStructures.FORTRESS) { start ->
            val bb = start.boundingBox
            val center = bb.center
            if (!savedData.isFortressProcessed(center) || !level.hasChunk(center.x shr 4, center.z shr 4)) return@scanStructureSet center
            val twinsAlive = level.getEntitiesOfClass(TwinWitherSkeletonEntity::class.java, AABB.of(bb).inflate(32.0)) {
                it.isAlive && !it.isRemoved
            }.isNotEmpty()
            if (twinsAlive) center else null
        }
    }

    private fun findNearestMonumentWithGuardians(level: ServerLevel, origin: BlockPos): BlockPos? {
        return scanStructureSet(level, origin, BuiltinStructureSets.OCEAN_MONUMENTS, BuiltinStructures.OCEAN_MONUMENT) { start ->
            val bb = start.boundingBox
            val center = bb.center
            if (!level.hasChunk(center.x shr 4, center.z shr 4)) return@scanStructureSet center
            val eldersAlive = level.getEntitiesOfClass(ElderGuardian::class.java, AABB.of(bb).inflate(16.0)) {
                it.isAlive && !it.isRemoved
            }.isNotEmpty()
            if (eldersAlive) center else null
        }
    }

    private fun findNearestJungleWithViridite(level: ServerLevel, origin: BlockPos, jungleTag: TagKey<Biome>): BlockPos? {
        val step = 64
        val maxSteps = 3200 / step
        val vOre = ModBlocks.VIRIDITE_ORE.get()
        val dvOre = ModBlocks.DEEPSLATE_VIRIDITE_ORE.get()

        for (r in 1..maxSteps) {
            for (dx in -r..r) {
                for (dz in -r..r) {
                    if (kotlin.math.abs(dx) != r && kotlin.math.abs(dz) != r) continue
                    val wx = origin.x + dx * step
                    val wz = origin.z + dz * step
                    val checkPos = BlockPos(wx, level.seaLevel + 8, wz)
                    if (!level.getBiome(checkPos).`is`(jungleTag)) continue

                    val cx = wx shr 4
                    val cz = wz shr 4
                    if (!level.hasChunk(cx, cz)) return checkPos

                    var viriditeCount = 0
                    val offsets = arrayOf(0 to 0, 1 to 0, -1 to 0, 0 to 1, 0 to -1)
                    chunkScan@ for ((ox, oz) in offsets) {
                        if (!level.hasChunk(cx + ox, cz + oz)) {
                            viriditeCount = 4
                            break@chunkScan
                        }
                        val chunk = level.getChunk(cx + ox, cz + oz)
                        val minX = chunk.pos.minBlockX
                        val minZ = chunk.pos.minBlockZ
                        val pos = BlockPos.MutableBlockPos()
                        for (x in 0..15 step 2) {
                            for (z in 0..15 step 2) {
                                for (y in -56..60 step 2) {
                                    pos.set(minX + x, y, minZ + z)
                                    val st = chunk.getBlockState(pos)
                                    if (st.`is`(vOre) || st.`is`(dvOre)) {
                                        viriditeCount++
                                        if (viriditeCount >= 4) break@chunkScan
                                    }
                                }
                            }
                        }
                    }
                    if (viriditeCount >= 4) return checkPos
                }
            }
        }
        return null
    }
}
