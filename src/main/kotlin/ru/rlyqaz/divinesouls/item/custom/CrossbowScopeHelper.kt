package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.CrossbowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.CustomData
import net.neoforged.bus.api.EventPriority
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.AnvilUpdateEvent
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import net.neoforged.neoforge.network.handling.IPayloadContext
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.item.ModWeapons
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** CrossbowScopeHelper — Установка оптического прицела на арбалеты в наковальне, перенос при апгрейде и тултип */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object CrossbowScopeHelper {

    private const val TAG_SCOPED = "divinesouls_scoped"
    private val scopingPlayers = ConcurrentHashMap.newKeySet<UUID>()

    fun isAnyCrossbow(stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        val item = stack.item
        return item is CrossbowItem || item is FlorabyssCrossbowItem || item is OneiriteCrossbowItem
    }

    fun isScoped(stack: ItemStack): Boolean {
        if (!isAnyCrossbow(stack)) return false
        val custom = stack.get(DataComponents.CUSTOM_DATA) ?: return false
        return custom.copyTag().getBoolean(TAG_SCOPED)
    }

    fun setScoped(stack: ItemStack, scoped: Boolean) {
        if (!isAnyCrossbow(stack)) return
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: CompoundTag()
        if (scoped) tag.putBoolean(TAG_SCOPED, true) else tag.remove(TAG_SCOPED)
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    }

    fun isPlayerScoping(player: Player): Boolean {
        if (player.uuid !in scopingPlayers) return false
        return isScoped(player.mainHandItem) || isScoped(player.offhandItem)
    }

    fun setPlayerScoping(playerId: UUID, scoping: Boolean) {
        if (scoping) scopingPlayers.add(playerId) else scopingPlayers.remove(playerId)
    }

    @SubscribeEvent
    fun onPlayerLogout(event: PlayerEvent.PlayerLoggedOutEvent) {
        scopingPlayers.remove(event.entity.uuid)
    }

    @SubscribeEvent
    fun onAnvilInstallScope(event: AnvilUpdateEvent) {
        val left = event.left
        val right = event.right
        if (isAnyCrossbow(left) && right.`is`(Items.SPYGLASS) && !isScoped(left)) {
            val out = left.copy()
            setScoped(out, true)
            event.output = out
            event.cost = 2
            event.materialCost = 1
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    fun onAnvilPreserveScopeOnUpgrade(event: AnvilUpdateEvent) {
        val left = event.left
        val out = event.output
        if (isScoped(left) && isAnyCrossbow(out) && !isScoped(out)) {
            val copy = out.copy()
            setScoped(copy, true)
            event.output = copy
        }
    }

    @SubscribeEvent
    fun onGrindstonePlace(event: net.neoforged.neoforge.event.GrindstoneEvent.OnPlaceItem) {
        val top = event.topItem
        val bottom = event.bottomItem
        if (isScoped(top) && bottom.isEmpty) {
            val out = top.copy()
            setScoped(out, false)
            net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(out) { mutable ->
                mutable.removeIf { !it.`is`(net.minecraft.tags.EnchantmentTags.CURSE) }
            }
            event.output = out
            event.xp = 2
        } else if (isScoped(bottom) && top.isEmpty) {
            val out = bottom.copy()
            setScoped(out, false)
            net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(out) { mutable ->
                mutable.removeIf { !it.`is`(net.minecraft.tags.EnchantmentTags.CURSE) }
            }
            event.output = out
            event.xp = 2
        }
    }

    @SubscribeEvent
    fun onItemTooltip(event: ItemTooltipEvent) {
        if (isScoped(event.itemStack)) {
            val tip = event.toolTip
            val insertIdx = if (tip.size > 1) 1 else tip.size
            tip.add(
                insertIdx,
                Component.translatable("tooltip.divinesouls.crossbow_scope_module")
                    .withStyle(ChatFormatting.GOLD)
            )
        }
    }

    data class CrossbowScopePayload(val scoping: Boolean) : CustomPacketPayload {
        override fun type(): CustomPacketPayload.Type<CrossbowScopePayload> = TYPE

        companion object {
            val TYPE = CustomPacketPayload.Type<CrossbowScopePayload>(
                ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "crossbow_scope")
            )
            val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CrossbowScopePayload> = StreamCodec.composite(
                ByteBufCodecs.BOOL,
                CrossbowScopePayload::scoping,
                ::CrossbowScopePayload
            )

            fun handleServer(payload: CrossbowScopePayload, context: IPayloadContext) {
                context.enqueueWork {
                    val sp = context.player() as? ServerPlayer ?: return@enqueueWork
                    setPlayerScoping(sp.uuid, payload.scoping)
                }
            }
        }
    }

    data class ProjectileVelocitySyncPayload(
        val entityId: Int,
        val vx: Double,
        val vy: Double,
        val vz: Double
    ) : CustomPacketPayload {
        override fun type(): CustomPacketPayload.Type<ProjectileVelocitySyncPayload> = TYPE

        companion object {
            val TYPE = CustomPacketPayload.Type<ProjectileVelocitySyncPayload>(
                ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "proj_vel_sync")
            )
            val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ProjectileVelocitySyncPayload> = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, ProjectileVelocitySyncPayload::entityId,
                ByteBufCodecs.DOUBLE, ProjectileVelocitySyncPayload::vx,
                ByteBufCodecs.DOUBLE, ProjectileVelocitySyncPayload::vy,
                ByteBufCodecs.DOUBLE, ProjectileVelocitySyncPayload::vz,
                ::ProjectileVelocitySyncPayload
            )

            fun handleClient(payload: ProjectileVelocitySyncPayload, context: IPayloadContext) {
                context.enqueueWork {
                    val vel = net.minecraft.world.phys.Vec3(payload.vx, payload.vy, payload.vz)
                    val lvl = context.player()?.level()
                    val ent = lvl?.getEntity(payload.entityId)
                    if (ent != null) {
                        applyExactVelocityOnClient(ent, vel)
                    } else {
                        clientPendingVelocities[payload.entityId] = vel
                    }
                }
            }
        }
    }

    fun syncExactVelocity(projectile: net.minecraft.world.entity.projectile.Projectile) {
        if (projectile.level().isClientSide) return
        val dm = projectile.deltaMovement
        val tag = projectile.persistentData
        tag.putBoolean("ds_exact_vel", true)
        tag.putDouble("ds_vx", dm.x)
        tag.putDouble("ds_vy", dm.y)
        tag.putDouble("ds_vz", dm.z)
    }

    private val clientPendingVelocities = ConcurrentHashMap<Int, net.minecraft.world.phys.Vec3>()

    fun applyExactVelocityOnClient(ent: net.minecraft.world.entity.Entity, vel: net.minecraft.world.phys.Vec3) {
        ent.setDeltaMovement(vel.x, vel.y, vel.z)
        ent.lerpMotion(vel.x, vel.y, vel.z)
        val horiz = kotlin.math.sqrt(vel.x * vel.x + vel.z * vel.z)
        if (horiz > 1e-5) {
            ent.yRot = (net.minecraft.util.Mth.atan2(vel.x, vel.z) * (180.0 / Math.PI)).toFloat()
            ent.xRot = (net.minecraft.util.Mth.atan2(vel.y, horiz) * (180.0 / Math.PI)).toFloat()
            ent.yRotO = ent.yRot
            ent.xRotO = ent.xRot
        }
    }

    @SubscribeEvent
    fun onProjectileStartTracking(event: net.neoforged.neoforge.event.entity.player.PlayerEvent.StartTracking) {
        val sp = event.entity as? ServerPlayer ?: return
        val proj = event.target as? net.minecraft.world.entity.projectile.Projectile ?: return
        val tag = proj.persistentData
        if (!tag.getBoolean("ds_exact_vel")) return
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(
            sp,
            ProjectileVelocitySyncPayload(
                proj.id,
                tag.getDouble("ds_vx"),
                tag.getDouble("ds_vy"),
                tag.getDouble("ds_vz")
            )
        )
    }

    @SubscribeEvent
    fun onClientEntityJoinApplyVelocity(event: net.neoforged.neoforge.event.entity.EntityJoinLevelEvent) {
        if (!event.level.isClientSide) return
        val pending = clientPendingVelocities.remove(event.entity.id) ?: return
        applyExactVelocityOnClient(event.entity, pending)
    }

    @EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    object NetworkReg {
        @SubscribeEvent
        fun onRegisterPayloads(event: RegisterPayloadHandlersEvent) {
            val registrar = event.registrar("1")
            registrar.playToServer(
                CrossbowScopePayload.TYPE,
                CrossbowScopePayload.STREAM_CODEC,
                CrossbowScopePayload::handleServer
            )
            registrar.playToClient(
                ProjectileVelocitySyncPayload.TYPE,
                ProjectileVelocitySyncPayload.STREAM_CODEC,
                ProjectileVelocitySyncPayload::handleClient
            )
        }
    }
}
