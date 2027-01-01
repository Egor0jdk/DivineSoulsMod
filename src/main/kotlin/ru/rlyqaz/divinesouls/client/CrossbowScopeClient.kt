package ru.rlyqaz.divinesouls.client

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction
import net.minecraft.client.renderer.item.ItemProperties
import net.minecraft.resources.ResourceLocation
import net.minecraft.sounds.SoundEvents
import net.minecraft.util.Mth
import net.minecraft.world.item.Items
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent
import net.neoforged.neoforge.client.gui.VanillaGuiLayers
import net.neoforged.neoforge.client.settings.KeyConflictContext
import net.neoforged.neoforge.network.PacketDistributor
import org.lwjgl.glfw.GLFW
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModWeapons
import ru.rlyqaz.divinesouls.item.custom.CrossbowScopeHelper

/** CrossbowScopeClient — Управление прицелом арбалета (клавиша C), зум и оверлей от 1-го лица, предикат 3D-модели */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, value = [Dist.CLIENT])
object CrossbowScopeClient {

    val SCOPE_KEY: KeyMapping = KeyMapping(
        "key.divinesouls.crossbow_scope",
        KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_C,
        "key.categories.divinesouls"
    )

    private var wasScoping = false
    private var prevScopeZoomProgress = 0.0f
    private var scopeZoomProgress = 0.0f
    private var savedSensitivity: Double? = null

    @SubscribeEvent
    fun onClientTick(event: ClientTickEvent.Post) {
        val mc = Minecraft.getInstance()
        val player = mc.player
        if (player == null || mc.level == null) {
            if (wasScoping) {
                savedSensitivity?.let { mc.options.sensitivity().set(it) }
                savedSensitivity = null
            }
            wasScoping = false
            scopeZoomProgress = 0.0f
            return
        }

        val holdingScoped = CrossbowScopeHelper.isScoped(player.mainHandItem) || CrossbowScopeHelper.isScoped(player.offhandItem)
        val isReloadingCrossbow = player.isUsingItem &&
            CrossbowScopeHelper.isAnyCrossbow(player.useItem) &&
            !ru.rlyqaz.divinesouls.item.custom.FlorabyssCrossbowItem.isUsingMagazine(player.useItem)
        val wantScope = holdingScoped && !isReloadingCrossbow && SCOPE_KEY.isDown && mc.screen == null

        if (wantScope != wasScoping) {
            wasScoping = wantScope
            if (wantScope) {
                if (savedSensitivity == null) {
                    savedSensitivity = mc.options.sensitivity().get()
                }
                mc.options.sensitivity().set((savedSensitivity!! * 0.22).coerceIn(0.01, 1.0))
            } else {
                savedSensitivity?.let { mc.options.sensitivity().set(it) }
                savedSensitivity = null
            }
            CrossbowScopeHelper.setPlayerScoping(player.uuid, wantScope)
            PacketDistributor.sendToServer(CrossbowScopeHelper.CrossbowScopePayload(wantScope))
            player.playSound(if (wantScope) SoundEvents.SPYGLASS_USE else SoundEvents.SPYGLASS_STOP_USING, 1.0f, 1.0f)
        }

        if (wantScope) {
            prevScopeZoomProgress = scopeZoomProgress
            scopeZoomProgress = Mth.lerp(0.62f, scopeZoomProgress, 1.0f)
        } else {
            prevScopeZoomProgress = 0.0f
            scopeZoomProgress = 0.0f
        }
    }

    @SubscribeEvent
    fun onViewportComputeFov(event: net.neoforged.neoforge.client.event.ViewportEvent.ComputeFov) {
        if (!event.usedConfiguredFov()) return
        val renderProgress = Mth.lerp(event.partialTick.toFloat(), prevScopeZoomProgress, scopeZoomProgress)
        if (renderProgress > 0.01f) {
            val factor = Mth.lerp(renderProgress, 1.0f, 0.16f)
            event.fov = event.fov * factor
        }
    }

    @SubscribeEvent
    fun onRenderHand(event: net.neoforged.neoforge.client.event.RenderHandEvent) {
        val player = Minecraft.getInstance().player ?: return
        val holdingScoped = CrossbowScopeHelper.isScoped(player.mainHandItem) || CrossbowScopeHelper.isScoped(player.offhandItem)
        if (scopeZoomProgress > 0.15f && holdingScoped) {
            event.isCanceled = true
        }
    }

    @SubscribeEvent
    fun onRenderPlayerPre(event: net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre) {
        val player = event.entity
        if (!CrossbowScopeHelper.isPlayerScoping(player)) return
        val model = event.renderer.model
        val scopedInMain = CrossbowScopeHelper.isScoped(player.mainHandItem)
        val scopedInOff = CrossbowScopeHelper.isScoped(player.offhandItem)
        if (scopedInMain) {
            if (player.mainArm == net.minecraft.world.entity.HumanoidArm.RIGHT) {
                model.rightArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_HOLD
            } else {
                model.leftArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_HOLD
            }
        } else if (scopedInOff) {
            if (player.mainArm == net.minecraft.world.entity.HumanoidArm.RIGHT) {
                model.leftArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_HOLD
            } else {
                model.rightArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_HOLD
            }
        }
    }

    @SubscribeEvent
    fun onRenderGuiLayer(event: RenderGuiLayerEvent.Post) {
        if (event.name != VanillaGuiLayers.CROSSHAIR) return
        val mc = Minecraft.getInstance()
        if (!mc.options.cameraType.isFirstPerson) return
        val pt = event.partialTick.getGameTimeDeltaPartialTick(true)
        val renderProgress = Mth.lerp(pt, prevScopeZoomProgress, scopeZoomProgress)
        if (renderProgress > 0.05f) {
            val g = event.guiGraphics
            val sw = g.guiWidth()
            val sh = g.guiHeight()
            val minDim = minOf(sw, sh).toFloat()
            val scale = minOf(sw.toFloat() / minDim, sh.toFloat() / minDim) * renderProgress
            val boxW = (minDim * scale).toInt()
            val boxH = (minDim * scale).toInt()
            val left = (sw - boxW) / 2
            val top = (sh - boxH) / 2
            val right = left + boxW
            val bottom = top + boxH
            val scopeTex = ResourceLocation.withDefaultNamespace("textures/misc/spyglass_scope.png")
            com.mojang.blaze3d.systems.RenderSystem.enableBlend()
            g.blit(scopeTex, left, top, -90, 0.0f, 0.0f, boxW, boxH, boxW, boxH)
            com.mojang.blaze3d.systems.RenderSystem.disableBlend()
            g.fill(0, bottom, sw, sh, -90, 0xFF000000.toInt())
            g.fill(0, 0, sw, top, -90, 0xFF000000.toInt())
            g.fill(0, top, left, bottom, -90, 0xFF000000.toInt())
            g.fill(right, top, sw, bottom, -90, 0xFF000000.toInt())
        }
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
    object ModBus {
        @SubscribeEvent
        fun onRegisterKeyMappings(event: RegisterKeyMappingsEvent) {
            event.register(SCOPE_KEY)
        }

        @SubscribeEvent
        fun onClientSetup(event: FMLClientSetupEvent) {
            event.enqueueWork {
                val propId = ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "scoped")
                val fn = ClampedItemPropertyFunction { stack, _, _, _ ->
                    if (CrossbowScopeHelper.isScoped(stack)) 1.0f else 0.0f
                }
                ItemProperties.register(Items.CROSSBOW, propId, fn)
                ItemProperties.register(ModWeapons.FLORABYSS_CROSSBOW.get(), propId, fn)
                ItemProperties.register(ModWeapons.ONEIRITE_CROSSBOW.get(), propId, fn)
            }
        }
    }
}
