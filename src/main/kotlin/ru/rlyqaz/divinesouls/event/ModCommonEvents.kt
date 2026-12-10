package ru.rlyqaz.divinesouls.event

import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.monster.Ghast
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.PickaxeItem
import net.minecraft.world.item.Tiers
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent
import net.neoforged.neoforge.event.level.BlockEvent
import ru.rlyqaz.divinesouls.item.ModItems

/**
 * ====================================================================
 * НАЗВАНИЕ МОДА: Divine Souls (1.21.1 NeoForge)
 * КЛАСС: ModCommonEvents (Сборник общих игровых механик и дропа)
 * ====================================================================
 */
object ModCommonEvents {

    // 1. СБАЛАНСИРОВАННЫЙ ДРОП ДУШИ ПОЛЁТА С ГАСТОВ
    @SubscribeEvent
    fun onGhastDeath(event: LivingDeathEvent) {
        val entity = event.entity
        val level = entity.level()

        if (!level.isClientSide && entity is Ghast) {
            // Выставляем комфортный шанс 65% на выпадение строго 1 Души Полёта
            if (entity.random.nextFloat() < 0.65f) {
                entity.spawnAtLocation(ItemStack(ModItems.SOUL_OF_FLIGHT.get(), 1))
            }
        }
    }

    // 2. ХАРДКОРНОЕ РАЗРУШЕНИЕ ПЛАЧУЩЕГО ОБСИДИАНА АЛМАЗНОЙ КИРКОЙ
    @SubscribeEvent
    fun onCryingObsidianBreak(event: BlockEvent.BreakEvent) {
        val level = event.level
        val pos = event.pos
        val state = event.state
        val player = event.player

        if (!level.isClientSide && state.`is`(Blocks.CRYING_OBSIDIAN)) {
            if (player.isCreative) return

            val mainHandItem = player.mainHandItem
            val item = mainHandItem.item

            if (item is PickaxeItem && item.tier == Tiers.DIAMOND) {
                event.isCanceled = true //

                val serverLevel = level as ServerLevel
                serverLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), 3) //

                // Эффект ломания блока
                serverLevel.levelEvent(2001, pos, Block.getId(state))

                // Штраф прочности кирки
                mainHandItem.hurtAndBreak(1, player, EquipmentSlot.MAINHAND)
            }
        }
    }

    // Размножение Дёрна Края костной мукой (как Нилий в Незере)
    @SubscribeEvent
    fun onBonemealEndStone(event: net.neoforged.neoforge.event.entity.player.BonemealEvent) {
        val level = event.level
        val pos = event.pos
        val state = event.state

        if (state.`is`(net.minecraft.world.level.block.Blocks.END_STONE)) {
            // Проверяем, есть ли хотя бы один блок Дёрна Края рядом (север, юг, запад, восток)
            val hasNeighborEndGrass = net.minecraft.core.Direction.Plane.HORIZONTAL.any { dir ->
                level.getBlockState(pos.relative(dir)).`is`(ru.rlyqaz.divinesouls.block.ModBlocks.END_GRASS_BLOCK.get())
            }

            if (hasNeighborEndGrass) {
                if (!level.isClientSide) {
                    level.setBlockAndUpdate(pos, ru.rlyqaz.divinesouls.block.ModBlocks.END_GRASS_BLOCK.get().defaultBlockState())
                }
                // Помечаем событие как успешное (костная мука потратится, появятся зелёные частицы)
                event.isCanceled = true
                event.setSuccessful(true)
            }
        }
    }

    // 3. ОТКЛЮЧЕНИЕ ТИТРОВ ПОСЛЕ ПОРТАЛА ЭНДА И СИНХРОНИЗАЦИЯ ХАРДМОДА
    @SubscribeEvent
    fun onPlayerChangeDimension(event: net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent) {
        val player = event.entity as? net.minecraft.server.level.ServerPlayer ?: return
        if (event.from == net.minecraft.world.level.Level.END || event.to == net.minecraft.world.level.Level.END) {
            player.seenCredits = true
        }
        ru.rlyqaz.divinesouls.network.HardmodeSyncPayload.syncToPlayer(player)
    }

    @SubscribeEvent
    fun onPlayerLoggedIn(event: net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent) {
        val player = event.entity as? net.minecraft.server.level.ServerPlayer ?: return
        ru.rlyqaz.divinesouls.network.HardmodeSyncPayload.syncToPlayer(player)
    }

    // 4. СООБЩЕНИЕ В ДУХЕ СТЕНЫ ПЛОТИ РОВНО В МОМЕНТ РАСПАДА ДРАКОНА В ОПЫТ
    @SubscribeEvent
    fun onEnderDragonTick(event: net.neoforged.neoforge.event.tick.EntityTickEvent.Post) {
        val dragon = event.entity as? net.minecraft.world.entity.boss.enderdragon.EnderDragon ?: return
        val serverLevel = dragon.level() as? ServerLevel ?: return

        // Анимация смерти дракона длится 200 тиков; на 199 тике он окончательно распадается в опыт
        if (dragon.dragonDeathTime != 199) return

        val dragonFight = serverLevel.dragonFight
        val isFirstKill = dragonFight != null && !dragonFight.hasPreviouslyKilledDragon()

        if (isFirstKill) {
            val server = serverLevel.server

            for (player in server.playerList.players) {
                player.seenCredits = true
            }

            val hardmodeMessage = net.minecraft.network.chat.Component.translatable("message.divinesouls.hardmode_unlocked")
                .withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE, net.minecraft.ChatFormatting.BOLD)

            server.playerList.broadcastSystemMessage(hardmodeMessage, false)

            for (player in server.playerList.players) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(
                    player,
                    ru.rlyqaz.divinesouls.network.HardmodeSyncPayload(true)
                )
                player.level().playSound(
                    null,
                    player.x,
                    player.y,
                    player.z,
                    net.minecraft.sounds.SoundEvents.WITHER_SPAWN,
                    net.minecraft.sounds.SoundSource.MASTER,
                    0.8f,
                    0.75f
                )
            }
        }
    }

    // 5. ВАРКА ЗЕЛЬЯ ОТРАВЛЕНИЯ ИЗ ЖАЛА ОСЫ (альтернатива паучьему глазу)
    @SubscribeEvent
    fun onRegisterBrewingRecipes(event: net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent) {
        event.builder.addMix(
            net.minecraft.world.item.alchemy.Potions.AWKWARD,
            ru.rlyqaz.divinesouls.item.ModItems.WASP_STINGER.get(),
            net.minecraft.world.item.alchemy.Potions.POISON
        )
    }

    // 6. НЕВЕСОМЫЕ ДУШИ (КАК В TERRARIA): при дропе с моба слегка разлетаются, при броске игроком (Q) летят вперёд и зависают
    @SubscribeEvent
    fun onSoulItemJoin(event: net.neoforged.neoforge.event.entity.EntityJoinLevelEvent) {
        val itemEntity = event.entity as? net.minecraft.world.entity.item.ItemEntity ?: return
        if (itemEntity.item.`is`(ru.rlyqaz.divinesouls.util.ModTags.Items.SOULS)) {
            itemEntity.isNoGravity = true
            // Если предмет выбросил игрок (Q) — оставляем его вектор броска вперёд; рандомим только дроп с мобов
            if (!event.level.isClientSide && itemEntity.owner == null) {
                val rand = event.level.random
                val vx = (rand.nextDouble() - 0.5) * 0.24
                val vy = (rand.nextDouble() - 0.5) * 0.16
                val vz = (rand.nextDouble() - 0.5) * 0.24
                itemEntity.setDeltaMovement(vx, vy, vz)
            }
        }
    }

    @SubscribeEvent
    fun onSoulItemTick(event: net.neoforged.neoforge.event.tick.EntityTickEvent.Post) {
        val itemEntity = event.entity as? net.minecraft.world.entity.item.ItemEntity ?: return
        if (!itemEntity.isNoGravity) return
        if (itemEntity.item.`is`(ru.rlyqaz.divinesouls.util.ModTags.Items.SOULS)) {
            // Плавно тормозим разлёт за ~0.5 сек, после чего душа парит и крутится на месте
            if (itemEntity.deltaMovement.lengthSqr() > 0.0001) {
                itemEntity.deltaMovement = itemEntity.deltaMovement.scale(0.84)
            }
        }
    }

    // 7. СОХРАНЕНИЕ ЗАЧАРОВАНИЙ ПРИ ПЕРЕКОВКЕ НЕЗЕРИТОВЫХ ИНСТРУМЕНТОВ В ИНСТРУМЕНТЫ САМОЦВЕТА ЭНДА
    @SubscribeEvent
    fun onEndCrystalToolCrafted(event: net.neoforged.neoforge.event.entity.player.PlayerEvent.ItemCraftedEvent) {
        val crafted = event.crafting
        val requiredNetherite = when (crafted.item) {
            ru.rlyqaz.divinesouls.item.ModWeapons.END_CRYSTAL_SWORD.get() -> net.minecraft.world.item.Items.NETHERITE_SWORD
            ru.rlyqaz.divinesouls.item.ModWeapons.END_CRYSTAL_PICKAXE.get() -> net.minecraft.world.item.Items.NETHERITE_PICKAXE
            ru.rlyqaz.divinesouls.item.ModWeapons.END_CRYSTAL_AXE.get() -> net.minecraft.world.item.Items.NETHERITE_AXE
            ru.rlyqaz.divinesouls.item.ModWeapons.END_CRYSTAL_SHOVEL.get() -> net.minecraft.world.item.Items.NETHERITE_SHOVEL
            ru.rlyqaz.divinesouls.item.ModWeapons.END_CRYSTAL_HOE.get() -> net.minecraft.world.item.Items.NETHERITE_HOE
            ru.rlyqaz.divinesouls.item.ModWeapons.NIGHTMARE_STAFF.get() -> ru.rlyqaz.divinesouls.item.ModWeapons.FROST_STAFF.get()
            ru.rlyqaz.divinesouls.item.ModArmor.ONEIRITE_HELMET.get() -> ru.rlyqaz.divinesouls.item.ModArmor.ENRICHED_ABYSSALITE_HELMET.get()
            ru.rlyqaz.divinesouls.item.ModArmor.ONEIRITE_CHESTPLATE.get() -> ru.rlyqaz.divinesouls.item.ModArmor.ENRICHED_ABYSSALITE_CHESTPLATE.get()
            ru.rlyqaz.divinesouls.item.ModArmor.ONEIRITE_LEGGINGS.get() -> ru.rlyqaz.divinesouls.item.ModArmor.ENRICHED_ABYSSALITE_LEGGINGS.get()
            ru.rlyqaz.divinesouls.item.ModArmor.ONEIRITE_BOOTS.get() -> ru.rlyqaz.divinesouls.item.ModArmor.ENRICHED_ABYSSALITE_BOOTS.get()
            else -> return
        }

        val matrix = event.inventory
        for (slot in 0 until matrix.containerSize) {
            val ingredient = matrix.getItem(slot)
            if (ingredient.`is`(requiredNetherite)) {
                val enchants = ingredient.get(net.minecraft.core.component.DataComponents.ENCHANTMENTS)
                if (enchants != null && !enchants.isEmpty) {
                    crafted.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS, enchants)
                }
                val customName = ingredient.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME)
                if (customName != null) {
                    crafted.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, customName)
                }
                break
            }
        }
    }

    // 8. ДЕБАГ-КОМАНДА /hardmode ДЛЯ БЫСТРОГО ТЕСТИРОВАНИЯ ХАРДМОД-КОНТЕНТА
    @SubscribeEvent
    fun onRegisterHardmodeCommand(event: net.neoforged.neoforge.event.RegisterCommandsEvent) {
        event.dispatcher.register(
            net.minecraft.commands.Commands.literal("hardmode")
                .requires { it.hasPermission(2) }
                .executes { ctx ->
                    val source = ctx.source
                    val server = source.server
                    val endLevel = server.getLevel(net.minecraft.world.level.Level.END)
                    val fight = endLevel?.dragonFight

                    if (fight == null) {
                        source.sendFailure(net.minecraft.network.chat.Component.literal("End dimension dragon fight not found!"))
                        return@executes 0
                    }

                    // Ставим dragonKilled = true и previouslyKilled = true прямо в живой объект EndDragonFight
                    for (field in net.minecraft.world.level.dimension.end.EndDragonFight::class.java.declaredFields) {
                        if (field.type == Boolean::class.javaPrimitiveType && !java.lang.reflect.Modifier.isStatic(field.modifiers)) {
                            if (field.name == "previouslyKilled" || field.name == "dragonKilled") {
                                field.isAccessible = true
                                field.setBoolean(fight, true)
                            }
                        }
                    }

                    // На случай если имена полей обфусцированы — дублируем по порядку (1 = dragonKilled, 2 = previouslyKilled)
                    if (!fight.hasPreviouslyKilledDragon()) {
                        val boolFields = net.minecraft.world.level.dimension.end.EndDragonFight::class.java.declaredFields.filter {
                            it.type == Boolean::class.javaPrimitiveType && !java.lang.reflect.Modifier.isStatic(it.modifiers)
                        }
                        if (boolFields.size >= 3) {
                            boolFields[1].isAccessible = true
                            boolFields[1].setBoolean(fight, true)
                            boolFields[2].isAccessible = true
                            boolFields[2].setBoolean(fight, true)
                        }
                    }

                    // Сразу фиксируем сохранение в worldData, чтобы не сбросилось при перезаходе в мир!
                    endLevel.server.worldData.setEndDragonFightData(fight.saveData())

                    val overworld = server.overworld()
                    ru.rlyqaz.divinesouls.worldgen.SculkInfectionManager.infectLoadedChunksAroundPlayers(overworld)

                    val hardmodeMessage = net.minecraft.network.chat.Component.translatable("message.divinesouls.hardmode_unlocked")
                        .withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE, net.minecraft.ChatFormatting.BOLD)
                    server.playerList.broadcastSystemMessage(hardmodeMessage, false)

                    for (player in server.playerList.players) {
                        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(
                            player,
                            ru.rlyqaz.divinesouls.network.HardmodeSyncPayload(true)
                        )
                        player.level().playSound(
                            null,
                            player.x,
                            player.y,
                            player.z,
                            net.minecraft.sounds.SoundEvents.WITHER_SPAWN,
                            net.minecraft.sounds.SoundSource.MASTER,
                            0.8f,
                            0.75f
                        )
                    }

                    source.sendSuccess(
                        { net.minecraft.network.chat.Component.literal("Hardmode has been activated!").withStyle(net.minecraft.ChatFormatting.GREEN) },
                        true
                    )
                    1
                }
        )
    }
}
