package ru.rlyqaz.divinesouls.client

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction
import net.minecraft.client.renderer.item.ItemProperties
import net.minecraft.core.component.DataComponents
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Items
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.client.renderer.CrystalShieldRenderer
import ru.rlyqaz.divinesouls.client.renderer.WingsCurioRenderer
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.item.ModWeapons
import ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem
import ru.rlyqaz.divinesouls.item.custom.TwilightGreatbowItem
import top.theillusivec4.curios.api.client.CuriosRendererRegistry
import kotlin.math.atan2

/** DivineSoulsClient — Клиентская регистрация моделей, предикатов оружия и рендеров Curios */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
object DivineSoulsClient {

    @SubscribeEvent
    fun onClientSetup(event: FMLClientSetupEvent) {
        event.enqueueWork {
            for (shield in listOf(ModWeapons.END_CRYSTAL_SHIELD.get(), ModWeapons.ENRICHED_ABYSSALITE_SHIELD.get(), ModWeapons.ONEIRITE_SHIELD.get())) {
                ItemProperties.register(shield, ResourceLocation.withDefaultNamespace("blocking")) { stack, _, entity, _ ->
                    if (entity != null && entity.isUsingItem && entity.useItem == stack) 1.0f else 0.0f
                }
            }
            val oneiriteCb = ModWeapons.ONEIRITE_CROSSBOW.get()
            ItemProperties.register(oneiriteCb, ResourceLocation.withDefaultNamespace("pull")) { stack, _, entity, _ ->
                val pl = entity as? Player
                val mm = FlorabyssCrossbowItem.isUsingMagazine(stack) || (pl != null && !FlorabyssCrossbowItem.findPreferredLoadedMagazine(pl).isEmpty)
                if (entity == null || (!mm && FlorabyssCrossbowItem.isCharged(stack))) 0.0f
                else if (mm) { val u = stack.getUseDuration(entity) - entity.useItemRemainingTicks; val ph = u % 9; if (ph in 0..2) 0.0f else ((ph - 3).toFloat() / 5.0f).coerceIn(0.0f, 1.0f) }
                else ((stack.getUseDuration(entity) - entity.useItemRemainingTicks).toFloat() / 18.0f).coerceIn(0.0f, 1.0f)
            }
            ItemProperties.register(oneiriteCb, ResourceLocation.withDefaultNamespace("pulling")) { stack, _, entity, _ ->
                val pl = entity as? Player
                val mm = FlorabyssCrossbowItem.isUsingMagazine(stack) || (pl != null && !FlorabyssCrossbowItem.findPreferredLoadedMagazine(pl).isEmpty)
                if (entity == null || !entity.isUsingItem || !entity.useItem.`is`(oneiriteCb)) 0.0f
                else if (mm) { if ((stack.getUseDuration(entity) - entity.useItemRemainingTicks) % 9 >= 3) 1.0f else 0.0f }
                else if (!FlorabyssCrossbowItem.isCharged(stack) && (stack.getUseDuration(entity) - entity.useItemRemainingTicks) >= 1) 1.0f else 0.0f
            }
            ItemProperties.register(oneiriteCb, ResourceLocation.withDefaultNamespace("charged")) { stack, _, _, _ ->
                if (!FlorabyssCrossbowItem.isUsingMagazine(stack) && FlorabyssCrossbowItem.isCharged(stack)) 1.0f else 0.0f
            }
            ItemProperties.register(oneiriteCb, ResourceLocation.withDefaultNamespace("firework")) { stack, _, _, _ ->
                val ch = stack.get(DataComponents.CHARGED_PROJECTILES)
                if (ch != null && ch.contains(Items.FIREWORK_ROCKET)) 1.0f else 0.0f
            }

            val florabyssCrossbow = ModWeapons.FLORABYSS_CROSSBOW.get()
            ItemProperties.register(florabyssCrossbow, ResourceLocation.withDefaultNamespace("pull")) { stack, _, entity, _ ->
                val player = entity as? Player
                val magMode = FlorabyssCrossbowItem.isUsingMagazine(stack) || (player != null && !FlorabyssCrossbowItem.findPreferredLoadedMagazine(player).isEmpty)
                if (entity == null || (!magMode && FlorabyssCrossbowItem.isCharged(stack))) 0.0f
                else if (magMode) { val used = stack.getUseDuration(entity) - entity.useItemRemainingTicks; val phase = used % 14; if (phase in 0..3) 0.0f else ((phase - 4).toFloat() / 9.0f).coerceIn(0.0f, 1.0f) }
                else ((stack.getUseDuration(entity) - entity.useItemRemainingTicks).toFloat() / 28.0f).coerceIn(0.0f, 1.0f)
            }
            ItemProperties.register(florabyssCrossbow, ResourceLocation.withDefaultNamespace("pulling")) { stack, _, entity, _ ->
                val player = entity as? Player
                val magMode = FlorabyssCrossbowItem.isUsingMagazine(stack) || (player != null && !FlorabyssCrossbowItem.findPreferredLoadedMagazine(player).isEmpty)
                if (entity == null || !entity.isUsingItem || !entity.useItem.`is`(florabyssCrossbow)) 0.0f
                else if (magMode) { if ((stack.getUseDuration(entity) - entity.useItemRemainingTicks) % 14 >= 4) 1.0f else 0.0f }
                else if (!FlorabyssCrossbowItem.isCharged(stack) && (stack.getUseDuration(entity) - entity.useItemRemainingTicks) >= 1) 1.0f else 0.0f
            }
            ItemProperties.register(florabyssCrossbow, ResourceLocation.withDefaultNamespace("charged")) { stack, _, _, _ ->
                if (!FlorabyssCrossbowItem.isUsingMagazine(stack) && FlorabyssCrossbowItem.isCharged(stack)) 1.0f else 0.0f
            }
            ItemProperties.register(florabyssCrossbow, ResourceLocation.withDefaultNamespace("firework")) { stack, _, _, _ ->
                val charged = stack.get(DataComponents.CHARGED_PROJECTILES)
                if (charged != null && charged.contains(Items.FIREWORK_ROCKET)) 1.0f else 0.0f
            }
            ItemProperties.register(ModWeapons.LIGHT_SPEAR.get(), ResourceLocation.withDefaultNamespace("thrusting")) { stack, _, entity, _ ->
                if (entity != null && entity.isUsingItem && entity.useItem == stack) 1.0f else 0.0f
            }
            ItemProperties.register(ModWeapons.INFERNAL_PITCHFORK.get(), ResourceLocation.withDefaultNamespace("throwing")) { stack, _, entity, _ ->
                if (entity != null && entity.isUsingItem && entity.useItem == stack) 1.0f else 0.0f
            }
            ItemProperties.register(ModWeapons.INFERNAL_PITCHFORK.get(), ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "spinning")) { _, _, entity, _ ->
                if (entity != null && entity.isAutoSpinAttack) 1.0f else 0.0f
            }
            for (bow in listOf(ModWeapons.FIRE_BOW.get(), ModWeapons.TWILIGHT_GREATBOW.get())) {
                val maxTicks = if (bow == ModWeapons.TWILIGHT_GREATBOW.get()) TwilightGreatbowItem.DRAW_TICKS else 20.0f
                ItemProperties.register(bow, ResourceLocation.withDefaultNamespace("pull")) { stack, _, entity, _ ->
                    if (entity == null || entity.useItem != stack) 0.0f else (stack.getUseDuration(entity) - entity.useItemRemainingTicks).toFloat() / maxTicks
                }
                ItemProperties.register(bow, ResourceLocation.withDefaultNamespace("pulling")) { stack, _, entity, _ ->
                    if (entity != null && entity.isUsingItem && entity.useItem == stack) 1.0f else 0.0f
                }
            }
            val vanillaCompassProp = ItemProperties.getProperty(
                net.minecraft.world.item.ItemStack(Items.COMPASS),
                ResourceLocation.withDefaultNamespace("angle")
            )
            ItemProperties.register(Items.COMPASS, ResourceLocation.withDefaultNamespace("angle")) { stack, clientLevel, entity, seed ->
                val holder = entity ?: stack.entityRepresentation
                val level = clientLevel ?: holder?.level()
                val isLodestone = stack.has(DataComponents.LODESTONE_TRACKER)
                if (!isLodestone && holder != null && level != null) {
                    val targetXZ: Pair<Double, Double>? = when (level.dimension()) {
                        ru.rlyqaz.divinesouls.block.custom.AbyssPortalBlock.THE_ABYSS_KEY -> 0.5 to 0.5
                        net.minecraft.world.level.Level.END -> {
                            val distCenterSq = holder.x * holder.x + holder.z * holder.z
                            val cachedGateway = AshenAltarClientCache.nearestEndGateway
                            if (distCenterSq >= 250.0 * 250.0 && cachedGateway != null) {
                                (cachedGateway.x + 0.5) to (cachedGateway.z + 0.5)
                            } else null
                        }
                        else -> null
                    }
                    if (targetXZ != null) {
                        val targetAngle = atan2(targetXZ.second - holder.z, targetXZ.first - holder.x) / (Math.PI * 2.0)
                        val entityYaw = Mth.positiveModulo((holder.visualRotationYInDegrees / 360.0).toDouble(), 1.0)
                        val rawAngle = 0.5 - (entityYaw - 0.25 - targetAngle)
                        return@register Mth.positiveModulo(rawAngle.toFloat(), 1.0f)
                    }
                }
                vanillaCompassProp?.call(stack, clientLevel, entity, seed) ?: 0.0f
            }

            ItemProperties.register(ModItems.ASHEN_COMPASS.get(), ResourceLocation.withDefaultNamespace("angle"), ClampedItemPropertyFunction { _, level, entity, _ ->
                val holder = entity ?: return@ClampedItemPropertyFunction 0.0f
                val target = AshenAltarClientCache.nearestAltar
                if (target != null) {
                    val targetAngle = atan2((target.z + 0.5) - holder.z, (target.x + 0.5) - holder.x) / (Math.PI * 2.0)
                    val entityYaw = Mth.positiveModulo((holder.visualRotationYInDegrees / 360.0).toDouble(), 1.0)
                    val rawAngle = targetAngle - entityYaw + 0.25
                    Mth.positiveModulo(rawAngle.toFloat(), 1.0f)
                } else updateVanillaWobble(level?.gameTime ?: 0L, level?.random?.nextDouble() ?: Math.random())
            })
            ItemProperties.register(ModItems.ANCIENT_CITY_LOCATOR.get(), ResourceLocation.withDefaultNamespace("angle"), ClampedItemPropertyFunction { _, level, entity, _ ->
                val holder = entity ?: return@ClampedItemPropertyFunction 0.0f
                val target = AshenAltarClientCache.nearestAncientCity
                if (target != null) {
                    val targetAngle = atan2((target.z + 0.5) - holder.z, (target.x + 0.5) - holder.x) / (Math.PI * 2.0)
                    val entityYaw = Mth.positiveModulo((holder.visualRotationYInDegrees / 360.0).toDouble(), 1.0)
                    val rawAngle = targetAngle - entityYaw + 0.25
                    Mth.positiveModulo(rawAngle.toFloat(), 1.0f)
                } else updateVanillaWobble(level?.gameTime ?: 0L, level?.random?.nextDouble() ?: Math.random())
            })
            CuriosRendererRegistry.register(ModItems.WINGS_OF_WIND.get()) { WingsCurioRenderer("wings_of_wind") }
            CuriosRendererRegistry.register(ModItems.PHANTOM_WINGS.get()) { WingsCurioRenderer("phantom_wings") }
            CuriosRendererRegistry.register(Items.ELYTRA) { WingsCurioRenderer("elytra", isVanillaTexture = true) }
        }
    }

    private fun updateVanillaWobble(gt: Long, rnd: Double): Float {
        if (gt != AshenAltarClientCache.wobbleLastTick) {
            AshenAltarClientCache.wobbleLastTick = gt
            val d1 = Mth.positiveModulo((rnd - AshenAltarClientCache.wobbleRot) + 0.5, 1.0) - 0.5
            AshenAltarClientCache.wobbleRota = (AshenAltarClientCache.wobbleRota + d1 * 0.1) * 0.8
            AshenAltarClientCache.wobbleRot = Mth.positiveModulo(AshenAltarClientCache.wobbleRot + AshenAltarClientCache.wobbleRota, 1.0)
        }
        return AshenAltarClientCache.wobbleRot.toFloat()
    }

    @SubscribeEvent
    fun onRegisterClientExtensions(event: RegisterClientExtensionsEvent) {
        val shields = listOf(
            ModWeapons.END_CRYSTAL_SHIELD.get() to null,
            ModWeapons.ENRICHED_ABYSSALITE_SHIELD.get() to "enriched_abyssalite_shield",
            ModWeapons.ONEIRITE_SHIELD.get() to "oneirite_shield"
        )
        for ((shieldItem, texName) in shields) {
            event.registerItem(object : IClientItemExtensions {
                private var renderer: CrystalShieldRenderer? = null
                override fun getCustomRenderer(): BlockEntityWithoutLevelRenderer {
                    if (renderer == null) renderer = if (texName == null) CrystalShieldRenderer() else CrystalShieldRenderer(texName)
                    return renderer!!
                }
            }, shieldItem)
        }

        event.registerItem(object : IClientItemExtensions {
            override fun getArmPose(entityLiving: net.minecraft.world.entity.LivingEntity, hand: net.minecraft.world.InteractionHand, itemStack: net.minecraft.world.item.ItemStack): net.minecraft.client.model.HumanoidModel.ArmPose? {
                if (entityLiving.isUsingItem && entityLiving.usedItemHand == hand) return net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_HOLD
                return null
            }
        }, ModWeapons.LIGHT_SPEAR.get())

        event.registerItem(object : IClientItemExtensions {
            override fun getArmPose(entityLiving: net.minecraft.world.entity.LivingEntity, hand: net.minecraft.world.InteractionHand, itemStack: net.minecraft.world.item.ItemStack): net.minecraft.client.model.HumanoidModel.ArmPose? {
                val magMode = FlorabyssCrossbowItem.isUsingMagazine(itemStack)
                val charged = FlorabyssCrossbowItem.isCharged(itemStack)
                if (charged || (entityLiving.isUsingItem && entityLiving.usedItemHand == hand && magMode)) return net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_HOLD
                if (entityLiving.isUsingItem && entityLiving.usedItemHand == hand) return net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_CHARGE
                return null
            }

            override fun applyForgeHandTransform(poseStack: com.mojang.blaze3d.vertex.PoseStack, player: net.minecraft.client.player.LocalPlayer, arm: net.minecraft.world.entity.HumanoidArm, itemInHand: net.minecraft.world.item.ItemStack, partialTick: Float, equipProcess: Float, swingProcess: Float): Boolean {
                val side = if (arm == net.minecraft.world.entity.HumanoidArm.RIGHT) 1 else -1
                val hand = if (arm == player.mainArm) net.minecraft.world.InteractionHand.MAIN_HAND else net.minecraft.world.InteractionHand.OFF_HAND
                val isUsingThisHand = player.isUsingItem && player.usedItemHand == hand
                val magMode = FlorabyssCrossbowItem.isUsingMagazine(itemInHand) || !FlorabyssCrossbowItem.findPreferredLoadedMagazine(player).isEmpty
                val charged = FlorabyssCrossbowItem.isCharged(itemInHand)
                if (isUsingThisHand && magMode && !charged) {
                    poseStack.translate(side * 0.56f, -0.52f + equipProcess * -0.6f, -0.72f)
                    poseStack.translate(side * -0.64f, -0.05f, -0.06f)
                    poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(2.0f))
                    poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(side * 9.5f))
                    return true
                }
                if (isUsingThisHand && !charged) {
                    poseStack.translate(side * 0.56f, -0.52f + equipProcess * -0.6f, -0.72f)
                    poseStack.translate(side * -0.478565f, -0.094387f, 0.05731531f)
                    poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-11.935f))
                    poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(side * 65.3f))
                    poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(side * -9.785f))
                    val usedTicks = (itemInHand.getUseDuration(player) - player.useItemRemainingTicks + partialTick).coerceAtMost(28.0f)
                    val pullProgress = (usedTicks / 28.0f).coerceIn(0.0f, 1.0f)
                    poseStack.translate(0.0f, 0.0f, pullProgress * 0.04f)
                    poseStack.scale(1.0f, 1.0f, 1.0f + pullProgress * 0.2f)
                    poseStack.mulPose(com.mojang.math.Axis.YN.rotationDegrees(side * 45.0f))
                    return true
                }
                if (!isUsingThisHand && charged) {
                    poseStack.translate(side * 0.56f, -0.52f + equipProcess * -0.6f, -0.72f)
                    poseStack.translate(side * -0.64f, -0.05f, -0.06f)
                    poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(2.0f))
                    poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(side * 9.5f))
                    return true
                }
                return false
            }
        }, ModWeapons.FLORABYSS_CROSSBOW.get(), ModWeapons.ONEIRITE_CROSSBOW.get())
    }

    @SubscribeEvent
    fun onRegisterGuiLayers(event: net.neoforged.neoforge.client.event.RegisterGuiLayersEvent) {
        OphanimAuraOverlay.registerGuiLayer(event)
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = [Dist.CLIENT])
    object CrossbowOffhandHideHandler {
        @SubscribeEvent
        fun onRenderHand(event: net.neoforged.neoforge.client.event.RenderHandEvent) {
            if (event.hand != net.minecraft.world.InteractionHand.OFF_HAND) return
            val player = net.minecraft.client.Minecraft.getInstance().player ?: return
            val mainStack = player.mainHandItem
            val isCustomCrossbow = mainStack.item is FlorabyssCrossbowItem ||
                mainStack.item is ru.rlyqaz.divinesouls.item.custom.OneiriteCrossbowItem
            if (!isCustomCrossbow) return

            val isCharged = FlorabyssCrossbowItem.isCharged(mainStack)
            val isUsingMain = player.isUsingItem && player.usedItemHand == net.minecraft.world.InteractionHand.MAIN_HAND
            if (isCharged || isUsingMain) {
                event.isCanceled = true
            }
        }
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = [Dist.CLIENT])
    object CustomBowFovHandler {
        @SubscribeEvent
        fun onComputeFov(event: net.neoforged.neoforge.client.event.ComputeFovModifierEvent) {
            val player = event.player
            if (!player.isUsingItem) return
            val useItem = player.useItem
            val isCustomBow = useItem.item is ru.rlyqaz.divinesouls.item.custom.TwilightGreatbowItem ||
                useItem.item is ru.rlyqaz.divinesouls.item.custom.FireBowItem
            if (!isCustomBow) return

            val drawTicks = if (useItem.item is ru.rlyqaz.divinesouls.item.custom.TwilightGreatbowItem) 26.0f else 20.0f
            val progress = (player.ticksUsingItem.toFloat() / drawTicks).coerceIn(0.0f, 1.0f)
            val zoomFactor = progress * progress * 0.15f
            event.newFovModifier = event.fovModifier * (1.0f - zoomFactor)
        }
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = [Dist.CLIENT])
    object SculkValleyAtmosphereHandler {
        private var sculkBlend = 0.0f
        private var inSculkZone = false

        private fun checkSculkBlocksAround(player: net.minecraft.world.entity.player.Player): Boolean {
            val level = player.level()
            if (level.dimension() != net.minecraft.world.level.Level.OVERWORLD) return false
            val base = player.blockPosition()
            val pos = net.minecraft.core.BlockPos.MutableBlockPos()
            var sculkHits = 0
            for (dx in -4..4 step 2) {
                for (dz in -4..4 step 2) {
                    for (dy in -26..8) {
                        pos.set(base.x + dx, base.y + dy, base.z + dz)
                        val st = level.getBlockState(pos)
                        if (st.`is`(ru.rlyqaz.divinesouls.block.ModBlocks.SCULK_GRASS_BLOCK.get()) ||
                            st.`is`(net.minecraft.world.level.block.Blocks.SCULK) ||
                            st.`is`(ru.rlyqaz.divinesouls.block.ModBlocks.SCULK_LOG.get()) ||
                            st.`is`(ru.rlyqaz.divinesouls.block.ModBlocks.SCULK_LEAVES.get())
                        ) {
                            sculkHits++
                            if (sculkHits >= 3) return true
                        }
                    }
                }
            }
            return false
        }

        @SubscribeEvent
        fun onClientTick(event: net.neoforged.neoforge.client.event.ClientTickEvent.Post) {
            val mc = net.minecraft.client.Minecraft.getInstance()
            val player = mc.player ?: run {
                sculkBlend = 0.0f
                inSculkZone = false
                return
            }
            if (player.tickCount % 10 == 0) {
                inSculkZone = checkSculkBlocksAround(player)
            }
            val target = if (inSculkZone) 1.0f else 0.0f
            sculkBlend += (target - sculkBlend) * 0.045f
            if (sculkBlend < 0.002f) sculkBlend = 0.0f

            if (inSculkZone && player.tickCount % 6 == 0) {
                val rnd = player.random
                player.level().addParticle(
                    net.minecraft.core.particles.ParticleTypes.SCULK_CHARGE_POP,
                    player.x + (rnd.nextDouble() - 0.5) * 18.0,
                    player.y + 0.5 + rnd.nextDouble() * 4.0,
                    player.z + (rnd.nextDouble() - 0.5) * 18.0,
                    0.0, 0.025, 0.0
                )
            }
        }

        @SubscribeEvent
        fun onFogColor(event: net.neoforged.neoforge.client.event.ViewportEvent.ComputeFogColor) {
            if (sculkBlend <= 0.002f) return
            event.red = net.minecraft.util.Mth.lerp(sculkBlend, event.red, 0.028f)
            event.green = net.minecraft.util.Mth.lerp(sculkBlend, event.green, 0.105f)
            event.blue = net.minecraft.util.Mth.lerp(sculkBlend, event.blue, 0.135f)
        }

        @SubscribeEvent
        fun onRenderFog(event: net.neoforged.neoforge.client.event.ViewportEvent.RenderFog) {
            if (sculkBlend <= 0.002f) return
            if (event.mode == net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN ||
                event.mode == net.minecraft.client.renderer.FogRenderer.FogMode.FOG_SKY
            ) {
                val factor = net.minecraft.util.Mth.lerp(sculkBlend, 1.0f, 0.58f)
                event.nearPlaneDistance = event.nearPlaneDistance * factor
                event.farPlaneDistance = event.farPlaneDistance * factor
                event.setCanceled(true)
            }
        }
    }
}
