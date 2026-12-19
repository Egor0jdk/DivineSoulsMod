package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.Item
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.Level
import ru.rlyqaz.divinesouls.block.custom.InsomniaPortalBlock

/** MidnightKeyItem — Часы полуночи для активации портала в Инсомнию */
class MidnightKeyItem(properties: Properties) : Item(properties) {

    override fun useOn(context: UseOnContext): InteractionResult {
        val level = context.level
        val dim = level.dimension()
        if (dim != Level.OVERWORLD && dim != InsomniaPortalBlock.INSOMNIA_KEY) {
            return InteractionResult.PASS
        }

        val targetPos = context.clickedPos.relative(context.clickedFace)
        if (InsomniaPortalBlock.trySpawnPortal(level, targetPos)) {
            level.playSound(
                context.player,
                targetPos,
                SoundEvents.END_PORTAL_SPAWN,
                SoundSource.BLOCKS,
                1.0f,
                1.15f
            )
            return InteractionResult.sidedSuccess(level.isClientSide)
        }
        return InteractionResult.PASS
    }
}
