package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.stats.Stats
import net.minecraft.tags.TagKey
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import net.minecraft.world.level.biome.Biome
import net.minecraft.world.level.gameevent.GameEvent
import net.minecraft.world.level.levelgen.structure.Structure

/** SingleUseLocatorItem — Одноразовые поисковые локаторы биомов и структур */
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
                    if (structureTag.location().toString() == "divinesouls:end_city_locator") {
                        findNearestEndCityWithShip(level, startPos) ?: level.findNearestMapStructure(structureTag, startPos, 120, false)
                    } else {
                        level.findNearestMapStructure(structureTag, startPos, 120, false)
                    }
                }
                biomeTag != null -> {
                    val result = level.findClosestBiome3d(
                        { holder -> holder.`is`(biomeTag) },
                        startPos,
                        3200,
                        32,
                        64
                    )
                    result?.first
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

    private fun findNearestEndCityWithShip(level: ServerLevel, origin: BlockPos): BlockPos? {
        val structReg = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
        val endCity = structReg.get(net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY) ?: return null
        val setReg = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET)
        val endCitiesSet = setReg.getHolder(net.minecraft.world.level.levelgen.structure.BuiltinStructureSets.END_CITIES).orElse(null) ?: return null
        val placement = endCitiesSet.value().placement() as? net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement ?: return null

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
                val checkPos = BlockPos(candidateChunk.middleBlockX, 64, candidateChunk.middleBlockZ)
                val distSq = checkPos.distSqr(origin)
                if (distSq >= bestDistSq) continue

                val chunkAccess = level.getChunk(candidateChunk.x, candidateChunk.z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS)
                val start = level.structureManager().getStartForStructure(
                    net.minecraft.core.SectionPos.bottomOf(chunkAccess),
                    endCity,
                    chunkAccess
                )
                if (start != null && start.isValid) {
                    val shipPiece = start.pieces.firstOrNull { piece ->
                        val tpl = if (piece is net.minecraft.world.level.levelgen.structure.TemplateStructurePiece) piece.createTag(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(level)).getString("Template") else ""
                        tpl.contains("ship", ignoreCase = true) || piece.toString().contains("ship", ignoreCase = true)
                    }
                    if (shipPiece != null) {
                        val shipCenter = shipPiece.boundingBox.center
                        val scx = shipCenter.x shr 4
                        val scz = shipCenter.z shr 4
                        val elytraTaken = if (level.hasChunk(scx, scz)) {
                            val box = net.minecraft.world.phys.AABB.of(shipPiece.boundingBox).inflate(4.0)
                            level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame::class.java, box) {
                                it.item.`is`(net.minecraft.world.item.Items.ELYTRA)
                            }.isEmpty()
                        } else {
                            false
                        }
                        if (!elytraTaken) {
                            bestDistSq = distSq
                            bestPos = shipCenter
                        }
                    }
                }
            }
        }
        return bestPos
    }
}
