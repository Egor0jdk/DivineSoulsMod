package ru.rlyqaz.divinesouls.item.custom

import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import ru.rlyqaz.divinesouls.entity.custom.OneiriteBoltEntity
import ru.rlyqaz.divinesouls.item.ModItems
import ru.rlyqaz.divinesouls.sound.ModSounds

/** OneiriteStaffItem — Посох Онейрита (двойные астральные лучи и взрыв кристалла на 3-й выстрел) */
class OneiriteStaffItem(properties: Properties) : BaseMagicStaffItem(properties, manaCost = 42, cooldownTicks = 22) {

    override fun castSpell(level: Level, player: Player, hand: InteractionHand, stack: ItemStack) {
        val serverLevel = level as? ServerLevel ?: return
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: CompoundTag()
        val nextCast = tag.getInt("CastCount") + 1
        val isThirdShot = nextCast >= 3
        tag.putInt("CastCount", if (isThirdShot) 0 else nextCast)
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))

        val look = player.lookAngle.normalize()
        val right = look.cross(Vec3(0.0, 1.0, 0.0)).let { if (it.lengthSqr() > 0.001) it.normalize() else Vec3(1.0, 0.0, 0.0) }
        val up = right.cross(look).normalize()
        val roll = serverLevel.random.nextDouble() * Math.PI * 2.0
        val pairAxis = right.scale(kotlin.math.cos(roll)).add(up.scale(kotlin.math.sin(roll)))
        val startBase = player.eyePosition.add(look.scale(0.8))

        for (side in floatArrayOf(-1.0f, 1.0f)) {
            val bolt = OneiriteBoltEntity(serverLevel, player, if (isThirdShot) 15.0f else 13.5f, isThirdShot)
            val spawnPos = startBase.add(pairAxis.scale(side * 0.26))
            val deviatedDir = look.add(pairAxis.scale(side * 0.10)).normalize()
            bolt.setPos(spawnPos.x, spawnPos.y, spawnPos.z)
            bolt.deltaMovement = deviatedDir.scale(1.85)
            serverLevel.addFreshEntity(bolt)
        }

        serverLevel.playSound(
            null, player.x, player.y, player.z,
            if (isThirdShot) ModSounds.END_STAFF_SHOOT.get() else SoundEvents.BEACON_POWER_SELECT,
            SoundSource.PLAYERS, 1.0f, if (isThirdShot) 1.15f else 1.45f
        )
    }

    override fun appendHoverText(stack: ItemStack, context: TooltipContext, tooltipComponents: MutableList<Component>, tooltipFlag: TooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.oneirite_staff").withStyle(ChatFormatting.AQUA))
        tooltipComponents.add(Component.translatable("tooltip.divinesouls.oneirite_staff_2").withStyle(ChatFormatting.LIGHT_PURPLE))
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag)
    }

    override fun isValidRepairItem(toRepair: ItemStack, repair: ItemStack): Boolean = repair.`is`(ModItems.ONEIRITE.get())
}
