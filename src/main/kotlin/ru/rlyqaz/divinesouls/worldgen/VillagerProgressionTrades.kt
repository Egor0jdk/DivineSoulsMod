package ru.rlyqaz.divinesouls.worldgen

import net.minecraft.server.level.ServerLevel
import net.minecraft.util.RandomSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.npc.VillagerProfession
import net.minecraft.world.entity.npc.VillagerTrades
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.trading.ItemCost
import net.minecraft.world.item.trading.MerchantOffer
import net.minecraft.world.level.Level
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.village.VillagerTradesEvent
import net.neoforged.neoforge.event.village.WandererTradesEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.item.ModWeapons
import java.util.Optional

/** VillagerProgressionTrades — Ванильно-гармоничные торги жителей и странствующего торговца по этапам прогрессии */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
@Suppress("unused")
object VillagerProgressionTrades {

    enum class Stage {
        PRE_HARDMODE,
        HARDMODE,
        POST_MECH,
        POST_SERAPH,
        POST_TWINS,
        POST_DREAMER
    }

    private fun isStageUnlocked(level: ServerLevel, required: Stage): Boolean {
        if (required == Stage.PRE_HARDMODE) return true
        val endLevel = level.server.getLevel(Level.END)
        val hardmode = endLevel?.dragonFight?.hasPreviouslyKilledDragon() ?: false
        if (!hardmode) return false
        if (required == Stage.HARDMODE) return true
        if (required == Stage.POST_MECH) return MechaWitherProgress.isMechaWitherDefeated(level)
        if (required == Stage.POST_SERAPH) return SeraphDefeatedSavedData.get(level).isSeraphDefeated
        if (required == Stage.POST_TWINS) return TwinsDefeatedSavedData.get(level).isTwinsDefeated
        return DreamerDefeatedSavedData.get(level).isDreamerDefeated
    }

    private class StagedTrade(
        private val stage: Stage,
        private val costA: () -> ItemCost,
        private val costB: (() -> ItemCost)? = null,
        private val result: () -> ItemStack,
        private val maxUses: Int = 8,
        private val villagerXp: Int = 10,
        private val priceMultiplier: Float = 0.05f
    ) : VillagerTrades.ItemListing {
        override fun getOffer(trader: Entity, random: RandomSource): MerchantOffer? {
            val serverLevel = trader.level() as? ServerLevel ?: return null
            if (!isStageUnlocked(serverLevel, stage)) return null
            return MerchantOffer(
                costA(),
                Optional.ofNullable(costB?.invoke()),
                result(),
                maxUses,
                villagerXp,
                priceMultiplier
            )
        }
    }

    private fun emeralds(count: Int) = ItemCost(Items.EMERALD, count)
    private fun itemCost(item: Item, count: Int) = ItemCost(item, count)

    @SubscribeEvent
    fun onVillagerTrades(event: VillagerTradesEvent) {
        val trades = event.trades

        when (event.type) {
            VillagerProfession.FLETCHER -> {
                trades[2].add(StagedTrade(
                    stage = Stage.PRE_HARDMODE,
                    costA = { emeralds(4) },
                    result = { ItemStack(ModWeapons.POISON_THROWING_DAGGER.get(), 6) },
                    maxUses = 8,
                    villagerXp = 5
                ))
                trades[3].add(StagedTrade(
                    stage = Stage.HARDMODE,
                    costA = { emeralds(6) },
                    costB = { itemCost(Items.ARROW, 16) },
                    result = { ItemStack(Items.SPECTRAL_ARROW, 8) },
                    maxUses = 8,
                    villagerXp = 10
                ))
                trades[4].add(StagedTrade(
                    stage = Stage.POST_MECH,
                    costA = { emeralds(8) },
                    costB = { itemCost(Items.ARROW, 8) },
                    result = { ItemStack(ModItems.VIRIDITE_ARROW.get(), 8) },
                    maxUses = 8,
                    villagerXp = 15
                ))
                trades[5].add(StagedTrade(
                    stage = Stage.POST_SERAPH,
                    costA = { emeralds(12) },
                    result = { ItemStack(ModWeapons.FLORABYSS_THROWING_KNIFE.get(), 6) },
                    maxUses = 6,
                    villagerXp = 30
                ))
            }

            VillagerProfession.CARTOGRAPHER -> {
                trades[3].add(StagedTrade(
                    stage = Stage.HARDMODE,
                    costA = { emeralds(14) },
                    costB = { itemCost(Items.COMPASS, 1) },
                    result = { ItemStack(ModItems.ANCIENT_CITY_LOCATOR.get(), 1) },
                    maxUses = 3,
                    villagerXp = 15
                ))
                trades[4].add(StagedTrade(
                    stage = Stage.POST_SERAPH,
                    costA = { emeralds(18) },
                    costB = { itemCost(Items.COMPASS, 1) },
                    result = { ItemStack(ModItems.TWILIGHT_ALLEY_LOCATOR.get(), 1) },
                    maxUses = 3,
                    villagerXp = 20
                ))
                trades[5].add(StagedTrade(
                    stage = Stage.HARDMODE,
                    costA = { emeralds(20) },
                    costB = { itemCost(Items.COMPASS, 1) },
                    result = { ItemStack(ModItems.END_CITY_LOCATOR.get(), 1) },
                    maxUses = 3,
                    villagerXp = 30
                ))
            }

            VillagerProfession.BUTCHER -> {
                trades[3].add(StagedTrade(
                    stage = Stage.PRE_HARDMODE,
                    costA = { itemCost(ModItems.RAW_CRAB_MEAT.get(), 4) },
                    result = { ItemStack(Items.EMERALD, 1) },
                    maxUses = 12,
                    villagerXp = 10
                ))
                trades[4].add(StagedTrade(
                    stage = Stage.POST_MECH,
                    costA = { emeralds(5) },
                    result = { ItemStack(ModItems.ABYSSAL_STEW.get(), 2) },
                    maxUses = 6,
                    villagerXp = 15
                ))
                trades[5].add(StagedTrade(
                    stage = Stage.POST_SERAPH,
                    costA = { emeralds(6) },
                    result = { ItemStack(ModItems.COOKED_MIDNIGHT_VENISON.get(), 3) },
                    maxUses = 8,
                    villagerXp = 25
                ))
            }

            VillagerProfession.MASON -> {
                trades[3].add(StagedTrade(
                    stage = Stage.HARDMODE,
                    costA = { emeralds(2) },
                    result = { ItemStack(ModBlocks.ABYSSAL_COBBLESTONE.get(), 8) },
                    maxUses = 12,
                    villagerXp = 10
                ))
                trades[4].add(StagedTrade(
                    stage = Stage.POST_SERAPH,
                    costA = { emeralds(3) },
                    result = { ItemStack(ModBlocks.MIDNIGHT_BRICKS.get(), 8) },
                    maxUses = 12,
                    villagerXp = 15
                ))
                trades[5].add(StagedTrade(
                    stage = Stage.POST_DREAMER,
                    costA = { emeralds(6) },
                    result = { ItemStack(ModBlocks.AETHER_CLOUD.get(), 4) },
                    maxUses = 8,
                    villagerXp = 30
                ))
            }

            VillagerProfession.WEAPONSMITH -> {
                trades[4].add(StagedTrade(
                    stage = Stage.HARDMODE,
                    costA = { itemCost(ModItems.END_CRYSTAL_GEM.get(), 6) },
                    result = { ItemStack(Items.EMERALD, 1) },
                    maxUses = 10,
                    villagerXp = 20
                ))
            }

            VillagerProfession.ARMORER -> {
                trades[5].add(StagedTrade(
                    stage = Stage.POST_TWINS,
                    costA = { emeralds(32) },
                    costB = { itemCost(Items.DIAMOND, 1) },
                    result = { ItemStack(ModItems.ENRICHED_ABYSSALITE_UPGRADE_SMITHING_TEMPLATE.get(), 1) },
                    maxUses = 2,
                    villagerXp = 30
                ))
            }

            VillagerProfession.CLERIC -> {
                trades[4].add(StagedTrade(
                    stage = Stage.HARDMODE,
                    costA = { emeralds(5) },
                    result = { ItemStack(ModItems.ECTOPLASM.get(), 2) },
                    maxUses = 6,
                    villagerXp = 20
                ))
                trades[5].add(StagedTrade(
                    stage = Stage.POST_DREAMER,
                    costA = { emeralds(16) },
                    result = { ItemStack(ModItems.ASTRAL_DUST.get(), 2) },
                    maxUses = 4,
                    villagerXp = 30
                ))
            }
        }
    }

    @SubscribeEvent
    fun onWandererTrades(event: WandererTradesEvent) {
        event.rareTrades.add(StagedTrade(
            stage = Stage.HARDMODE,
            costA = { emeralds(8) },
            result = { ItemStack(ModBlocks.END_SAPLING.get(), 1) },
            maxUses = 4,
            villagerXp = 1
        ))
        event.rareTrades.add(StagedTrade(
            stage = Stage.POST_SERAPH,
            costA = { emeralds(10) },
            result = { ItemStack(ModBlocks.MIDNIGHT_SAPLING.get(), 1) },
            maxUses = 4,
            villagerXp = 1
        ))
    }
}
