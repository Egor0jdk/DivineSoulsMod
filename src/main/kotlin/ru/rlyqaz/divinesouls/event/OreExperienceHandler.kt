package ru.rlyqaz.divinesouls.event

import net.minecraft.core.registries.Registries
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.block.Blocks
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.level.BlockDropsEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod

/** OreExperienceHandler — Начисление опыта за добычу ванильных руд меди, железа, золота и древних обломков */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
object OreExperienceHandler {

    @SubscribeEvent
    fun onBlockDrops(event: BlockDropsEvent) {
        val breaker = event.breaker as? Player ?: return
        if (breaker.abilities.instabuild) return

        val level = event.level
        val tool = event.tool
        val enchLookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)

        // При Шёлковом касании дополнительный опыт не даём (защита от дюпа опыта)
        if (tool.getEnchantmentLevel(enchLookup.getOrThrow(Enchantments.SILK_TOUCH)) != 0) return

        val state = event.state
        val rand = level.random
        var bonusXp = when {
            state.`is`(Blocks.COPPER_ORE) || state.`is`(Blocks.DEEPSLATE_COPPER_ORE) -> 1 + rand.nextInt(2)
            state.`is`(Blocks.IRON_ORE) || state.`is`(Blocks.DEEPSLATE_IRON_ORE) -> 2 + rand.nextInt(3)
            state.`is`(Blocks.GOLD_ORE) || state.`is`(Blocks.DEEPSLATE_GOLD_ORE) -> 3 + rand.nextInt(3)
            state.`is`(Blocks.ANCIENT_DEBRIS) -> 8 + rand.nextInt(5)
            else -> 0
        }

        if (bonusXp == 0) return

        val fortune = tool.getEnchantmentLevel(enchLookup.getOrThrow(Enchantments.FORTUNE))
        if (fortune != 0) {
            bonusXp += fortune
        }

        event.droppedExperience += bonusXp
    }
}
