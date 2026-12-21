package ru.rlyqaz.divinesouls.event

import net.minecraft.ChatFormatting
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LightningBolt
import net.minecraft.world.entity.MobSpawnType
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.entity.ModEntities
import ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.worldgen.FinalAlleyFeature

/** OphanimSummonHandler — Ритуал призыва Первозданного Офанима на Алтаре Мироздания */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object OphanimSummonHandler {
    @SubscribeEvent
    fun onInteractCreationAltar(event: PlayerInteractEvent.RightClickBlock) {
        if (event.hand != InteractionHand.MAIN_HAND) return
        val level = event.level as? ServerLevel ?: return
        val pos = event.pos
        if (!level.getBlockState(pos).`is`(ModBlocks.CREATION_ALTAR.get())) return

        if (!event.itemStack.`is`(ModItems.CREATION_HEART.get())) {
            event.entity.displayClientMessage(
                Component.translatable("message.divinesouls.creation_altar_dormant").withStyle(ChatFormatting.GOLD),
                true
            )
            event.isCanceled = true
            event.cancellationResult = InteractionResult.SUCCESS
            return
        }

        val existing = level.getEntitiesOfClass(PrimordialOphanimEntity::class.java, event.entity.boundingBox.inflate(64.0)) { it.isAlive }
        if (existing.isNotEmpty()) {
            event.isCanceled = true
            event.cancellationResult = InteractionResult.FAIL
            return
        }

        if (!event.entity.isCreative) {
            if (!ru.rlyqaz.divinesouls.item.custom.BossSummonRelicItem.consumeCharge(event.itemStack)) {
                event.entity.displayClientMessage(
                    Component.translatable("message.divinesouls.summon_depleted").withStyle(ChatFormatting.RED),
                    true
                )
                level.playSound(null, pos, SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.9f, 0.8f)
                event.isCanceled = true
                event.cancellationResult = InteractionResult.SUCCESS
                return
            }
        }

        val center = pos.below(2)
        val reinforced = ModBlocks.REINFORCED_DREAMSLATE.get().defaultBlockState()
        for (off in FinalAlleyFeature.CRYSTAL_PYLON_OFFSETS) {
            val basePos = center.offset(off.x, off.y - 1, off.z)
            if (!level.getBlockState(basePos).`is`(ModBlocks.REINFORCED_DREAMSLATE.get())) {
                level.setBlock(basePos, reinforced, 3)
            }
        }

        val ophanim = ModEntities.PRIMORDIAL_OPHANIM.get().create(level) ?: return
        ophanim.moveTo(center.x + 0.5, center.y + 5.0, center.z + 0.5, 0.0f, 0.0f)
        ophanim.setPersistenceRequired()
        ophanim.finalizeSpawn(level, level.getCurrentDifficultyAt(center), MobSpawnType.EVENT, null)
        ophanim.spawnThreeCrystals(level, center)
        level.addFreshEntity(ophanim)

        val bolt = LightningBolt(EntityType.LIGHTNING_BOLT, level)
        bolt.moveTo(pos.x + 0.5, pos.y.toDouble(), pos.z + 0.5)
        bolt.setVisualOnly(true)
        level.addFreshEntity(bolt)
        level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1.5f, 0.9f)
        level.sendParticles(ParticleTypes.END_ROD, pos.x + 0.5, pos.y + 2.5, pos.z + 0.5, 80, 2.0, 2.0, 2.0, 0.12)

        event.isCanceled = true
        event.cancellationResult = InteractionResult.SUCCESS
    }
}
