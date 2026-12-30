package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.stats.Stats
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.EnchantedBookItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.EnchantmentInstance
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.Level

/** EnchantedPouchItem — Зачарованный мешочек с сокровищной книгой чар (шансы по нарастающей полезности) */
class EnchantedPouchItem(properties: Properties) : Item(properties) {

    private data class WeightedTreasure(
        val key: ResourceKey<Enchantment>,
        val level: Int,
        val weight: Int
    )

    companion object {
        // Шансы по нарастающей: от менее востребованных к самым нужным (сумма весов = 100)
        private val TREASURE_POOL = listOf(
            WeightedTreasure(Enchantments.FROST_WALKER, 2, 3),
            WeightedTreasure(Enchantments.BREACH, 4, 5),
            WeightedTreasure(Enchantments.DENSITY, 4, 6),
            WeightedTreasure(Enchantments.WIND_BURST, 2, 12),
            WeightedTreasure(Enchantments.SOUL_SPEED, 3, 18),
            WeightedTreasure(Enchantments.SWIFT_SNEAK, 3, 22),
            WeightedTreasure(Enchantments.MENDING, 1, 34)
        )
    }

    override fun isFoil(stack: ItemStack): Boolean = true

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)
        if (!level.isClientSide) {
            val serverLevel = level as ServerLevel
            val totalWeight = TREASURE_POOL.sumOf { it.weight }
            var roll = serverLevel.random.nextInt(totalWeight)
            var chosen = TREASURE_POOL.last()
            for (entry in TREASURE_POOL) {
                if (roll < entry.weight) {
                    chosen = entry
                    break
                }
                roll -= entry.weight
            }

            val enchLookup = serverLevel.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            val holder = enchLookup.getOrThrow(chosen.key)
            val bookStack = EnchantedBookItem.createForEnchantment(EnchantmentInstance(holder, chosen.level))
            val enchName = Enchantment.getFullname(holder, chosen.level)

            if (!player.abilities.instabuild) {
                stack.shrink(1)
            }

            serverLevel.playSound(
                null,
                player.x,
                player.y,
                player.z,
                SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.PLAYERS,
                1.0f,
                1.15f
            )
            player.displayClientMessage(
                Component.translatable("message.divinesouls.enchanted_pouch_opened", enchName)
                    .withStyle(ChatFormatting.LIGHT_PURPLE),
                true
            )
            player.awardStat(Stats.ITEM_USED.get(this))

            if (stack.isEmpty()) {
                return InteractionResultHolder.sidedSuccess(bookStack, false)
            }
            if (!player.inventory.add(bookStack)) {
                player.drop(bookStack, false)
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide)
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        tooltipComponents: MutableList<Component>,
        tooltipFlag: TooltipFlag
    ) {
        tooltipComponents.add(
            Component.translatable("tooltip.divinesouls.enchanted_pouch")
                .withStyle(ChatFormatting.AQUA)
        )
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }
}
