package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** ElytraItemMixin — Запрещает надевать строго ванильные элитры в слот нагрудника */
@Mixin(ElytraItem.class)
public class ElytraItemMixin {

    @Inject(method = "getEquipmentSlot", at = @At("HEAD"), cancellable = true)
    private void divinesouls$blockChestSlot(CallbackInfoReturnable<EquipmentSlot> cir) {
        if ((Object) this == Items.ELYTRA) {
            cir.setReturnValue(EquipmentSlot.MAINHAND);
        }
    }

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void divinesouls$blockRightClickEquip(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.ELYTRA)) {
            cir.setReturnValue(InteractionResultHolder.pass(stack));
        }
    }
}
