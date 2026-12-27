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

/** ModCommonEvents — Общие игровые механики, дроп душ, перенос зачарований и активация Хардмода */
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
        if (event.from == ru.rlyqaz.divinesouls.block.custom.AlleyPortalBlock.THE_ALLEY_KEY &&
            FinalCreditsSavedData.consumePendingAndMarkShown(player.serverLevel(), player.uuid)
        ) {
            player.seenCredits = true
            player.connection.send(
                net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                    net.minecraft.network.protocol.game.ClientboundGameEventPacket.WIN_GAME,
                    1.0f
                )
            )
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

    // 7. СОХРАНЕНИЕ И СЛИЯНИЕ ЗАЧАРОВАНИЙ ПРИ КРАФТЕ УЛУЧШЕННОГО СНАРЯЖЕНИЯ
    @SubscribeEvent
    fun onEndCrystalToolCrafted(event: net.neoforged.neoforge.event.entity.player.PlayerEvent.ItemCraftedEvent) {
        val crafted = event.crafting
        if (crafted.item == ru.rlyqaz.divinesouls.item.ModWeapons.ONEIRITE_STAFF.get()) {
            val matrix = event.inventory
            val merged = net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY
            )
            var hasAnyEnchant = false
            var savedName: net.minecraft.network.chat.Component? = null
            for (slot in 0 until matrix.containerSize) {
                val ingredient = matrix.getItem(slot)
                if (ingredient.`is`(ru.rlyqaz.divinesouls.item.ModWeapons.END_STAFF.get()) ||
                    ingredient.`is`(ru.rlyqaz.divinesouls.item.ModWeapons.NIGHTMARE_STAFF.get())
                ) {
                    val enchants = ingredient.get(net.minecraft.core.component.DataComponents.ENCHANTMENTS)
                    if (enchants != null && !enchants.isEmpty) {
                        for (entry in enchants.entrySet()) {
                            val holder = entry.key
                            val lvl = entry.intValue
                            val curLvl = merged.getLevel(holder)
                            if (lvl > curLvl) {
                                merged.set(holder, lvl)
                            }
                            hasAnyEnchant = true
                        }
                    }
                    if (savedName == null) {
                        savedName = ingredient.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME)
                    }
                }
            }
            if (hasAnyEnchant) {
                crafted.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS, merged.toImmutable())
            }
            if (savedName != null) {
                crafted.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, savedName)
            }
            return
        }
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

                    fight.dragonKilled = true
                    fight.previouslyKilled = true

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

    // 9. МУЛЬТИПЛЕЕРНЫЙ СКЕЙЛИНГ HP ВСЕХ БОССОВ И МИНИ-БОССОВ (+45% ЗА КАЖДОГО ДОП. ИГРОКА В РАДИУСЕ 128 БЛОКОВ)
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOW)
    fun onBossMultiplayerScale(event: net.neoforged.neoforge.event.entity.EntityJoinLevelEvent) {
        if (event.level.isClientSide) return
        val mob = event.entity as? net.minecraft.world.entity.Mob ?: return
        val isBossOrCrystal = mob is net.minecraft.world.entity.boss.enderdragon.EnderDragon ||
            mob is net.minecraft.world.entity.boss.wither.WitherBoss ||
            mob is net.minecraft.world.entity.monster.warden.Warden ||
            mob is net.minecraft.world.entity.monster.ElderGuardian ||
            mob is ru.rlyqaz.divinesouls.entity.custom.TwinWitherSkeletonEntity ||
            mob is ru.rlyqaz.divinesouls.entity.custom.FallenSeraphEntity ||
            mob is ru.rlyqaz.divinesouls.entity.custom.MechaWitherEntity ||
            mob is ru.rlyqaz.divinesouls.entity.custom.TwilightTwinAxeEntity ||
            mob is ru.rlyqaz.divinesouls.entity.custom.TwilightTwinBowEntity ||
            mob is ru.rlyqaz.divinesouls.entity.custom.DreamerEntity ||
            mob is ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity ||
            mob is ru.rlyqaz.divinesouls.entity.custom.CreationCrystalEntity
        if (!isBossOrCrystal) return

        val tag = mob.persistentData
        if (tag.getBoolean("ds_mp_scaled")) return
        tag.putBoolean("ds_mp_scaled", true)

        val nearbyPlayers = event.level.getEntitiesOfClass(
            net.minecraft.world.entity.player.Player::class.java,
            mob.boundingBox.inflate(128.0)
        ) { p -> p.isAlive && !p.isCreative && !p.isSpectator }

        val extraPlayers = (nearbyPlayers.size - 1).coerceAtLeast(0)
        if (extraPlayers != 0) {
            val mult = 1.0 + extraPlayers * 0.45
            val maxHpAttr = mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
            if (maxHpAttr != null) {
                val newMax = maxHpAttr.baseValue * mult
                maxHpAttr.baseValue = newMax
                mob.health = newMax.toFloat()
            }
        }
    }

    // 10. ФИКСАЦИЯ ПРОХОЖДЕНИЯ МИРА ПРИ ПОБЕДЕ НАД ПЕРВОЗДАННЫМ ОФАНИМОМ
    @SubscribeEvent
    fun onOphanimWorldCompleted(event: net.neoforged.neoforge.event.entity.living.LivingDeathEvent) {
        val entity = event.entity
        if (entity.level().isClientSide) return
        if (entity !is ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity) return
        val server = (entity.level() as? net.minecraft.server.level.ServerLevel)?.server ?: return
        val marker = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("divinesouls_completed.dat")
        try {
            java.nio.file.Files.writeString(marker, "completed=true")
        } catch (_: Exception) {}
    }

    // 11. ПЕРЕЗАРЯДКА ПРИЗЫВАЛОК БОССОВ НА НАКОВАЛЬНЕ (1 МАТЕРИАЛ = +1 ЗАРЯД)
    @SubscribeEvent
    fun onBossSummonAnvilRecharge(event: net.neoforged.neoforge.event.AnvilUpdateEvent) {
        val left = event.left
        val right = event.right
        val relic = left.item as? ru.rlyqaz.divinesouls.item.custom.BossSummonRelicItem ?: return
        if (!left.isDamaged || !right.`is`(relic.repairMaterial.get())) return

        val needed = left.damageValue
        val used = minOf(needed, right.count)
        if (used <= 0) return

        val out = left.copy()
        out.damageValue = (left.damageValue - used).coerceAtLeast(0)
        event.output = out
        event.cost = used * 2L
        event.materialCost = used
    }


    // 12. УМНОЕ ПЕРЕАГРИВАНИЕ БОССОВ И МИНИ-БОССОВ В МУЛЬТИПЛЕЕРЕ
    @SubscribeEvent
    fun onBossMultiplayerRetarget(event: net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post) {
        if (event.newDamage <= 0.0f) return
        val mob = event.entity as? net.minecraft.world.entity.Mob ?: return
        if (mob.level().isClientSide || !mob.isAlive) return

        val isBoss = mob is ru.rlyqaz.divinesouls.entity.custom.TwinWitherSkeletonEntity ||
            mob is ru.rlyqaz.divinesouls.entity.custom.FallenSeraphEntity ||
            mob is ru.rlyqaz.divinesouls.entity.custom.MechaWitherEntity ||
            mob is ru.rlyqaz.divinesouls.entity.custom.TwilightTwinAxeEntity ||
            mob is ru.rlyqaz.divinesouls.entity.custom.TwilightTwinBowEntity ||
            mob is ru.rlyqaz.divinesouls.entity.custom.DreamerEntity ||
            mob is ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity
        if (!isBoss) return

        val attacker = event.source.entity as? net.minecraft.world.entity.player.Player ?: return
        if (!attacker.isAlive || attacker.isCreative || attacker.isSpectator) return

        val cur = mob.target
        if (cur === attacker) return

        val shouldSwitch = if (cur == null || !cur.isAlive || cur.isRemoved) {
            true
        } else if (cur is net.minecraft.world.entity.player.Player && (cur.isCreative || cur.isSpectator)) {
            true
        } else {
            val distCurSq = mob.distanceToSqr(cur)
            val distAttackerSq = mob.distanceToSqr(attacker)
            val curHidden = !mob.sensing.hasLineOfSight(cur)
            (curHidden && mob.sensing.hasLineOfSight(attacker)) ||
                (distAttackerSq <= 36.0 && distCurSq > 64.0) ||
                (distAttackerSq < distCurSq * 0.45)
        }

        if (shouldSwitch) {
            mob.target = attacker
            val sl = mob.level() as? ServerLevel
            if (sl != null) {
                if (mob is ru.rlyqaz.divinesouls.entity.custom.TwilightTwinAxeEntity) {
                    mob.partnerUuid?.let { (sl.getEntity(it) as? net.minecraft.world.entity.Mob)?.target = attacker }
                } else if (mob is ru.rlyqaz.divinesouls.entity.custom.TwilightTwinBowEntity) {
                    mob.partnerUuid?.let { (sl.getEntity(it) as? net.minecraft.world.entity.Mob)?.target = attacker }
                }
            }
        }
    }

    object FinalCreditsSavedData {
        private const val DATA_NAME = "divinesouls_final_credits"

        private class Storage : net.minecraft.world.level.saveddata.SavedData() {
            val pending = HashSet<java.util.UUID>()
            val shown = HashSet<java.util.UUID>()

            override fun save(tag: net.minecraft.nbt.CompoundTag, registries: net.minecraft.core.HolderLookup.Provider): net.minecraft.nbt.CompoundTag {
                val pList = net.minecraft.nbt.ListTag()
                for (id in pending) pList.add(net.minecraft.nbt.StringTag.valueOf(id.toString()))
                tag.put("Pending", pList)

                val sList = net.minecraft.nbt.ListTag()
                for (id in shown) sList.add(net.minecraft.nbt.StringTag.valueOf(id.toString()))
                tag.put("Shown", sList)
                return tag
            }
        }

        private fun get(level: ServerLevel): Storage {
            return level.server.overworld().dataStorage.computeIfAbsent(
                net.minecraft.world.level.saveddata.SavedData.Factory(
                    { Storage() },
                    { tag, _ ->
                        val st = Storage()
                        val pList = tag.getList("Pending", net.minecraft.nbt.Tag.TAG_STRING.toInt())
                        for (i in 0 until pList.size) {
                            runCatching { java.util.UUID.fromString(pList.getString(i)) }.getOrNull()?.let { st.pending.add(it) }
                        }
                        val sList = tag.getList("Shown", net.minecraft.nbt.Tag.TAG_STRING.toInt())
                        for (i in 0 until sList.size) {
                            runCatching { java.util.UUID.fromString(sList.getString(i)) }.getOrNull()?.let { st.shown.add(it) }
                        }
                        st
                    }
                ),
                DATA_NAME
            )
        }

        fun markPendingIfNeverShown(level: ServerLevel, uuid: java.util.UUID): Boolean {
            val st = get(level)
            if (uuid in st.shown) return false
            if (st.pending.add(uuid)) st.setDirty()
            return true
        }

        fun consumePendingAndMarkShown(level: ServerLevel, uuid: java.util.UUID): Boolean {
            val st = get(level)
            if (uuid in st.shown) {
                if (st.pending.remove(uuid)) st.setDirty()
                return false
            }
            if (st.pending.remove(uuid)) {
                st.shown.add(uuid)
                st.setDirty()
                return true
            }
            return false
        }
    }
}
