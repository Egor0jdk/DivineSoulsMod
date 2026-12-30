package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** ElytraItemMixin — Делает ванильные элитры чистыми крыльями: без слота нагрудника, прочности, починки и чар */
@Mixin(ElytraItem.class)
public abstract class ElytraItemMixin extends Item {

    public ElytraItemMixin(Properties properties) {
        super(properties);
    }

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

    @Inject(method = "isFlyEnabled", at = @At("HEAD"), cancellable = true)
    private static void divinesouls$alwaysFlyEnabled(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.is(Items.ELYTRA)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isValidRepairItem", at = @At("HEAD"), cancellable = true)
    private void divinesouls$blockAnvilRepair(ItemStack toRepair, ItemStack repair, CallbackInfoReturnable<Boolean> cir) {
        if (toRepair.is(Items.ELYTRA)) {
            cir.setReturnValue(false);
        }
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        if (stack.is(Items.ELYTRA)) return false;
        return super.isEnchantable(stack);
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        if (stack.is(Items.ELYTRA)) return false;
        return super.supportsEnchantment(stack, enchantment);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!level.isClientSide && stack.is(Items.ELYTRA)) {
            if (stack.has(DataComponents.MAX_DAMAGE)) stack.remove(DataComponents.MAX_DAMAGE);
            if (stack.has(DataComponents.DAMAGE)) stack.remove(DataComponents.DAMAGE);
            if (stack.has(DataComponents.REPAIR_COST)) stack.remove(DataComponents.REPAIR_COST);
            ItemEnchantments ench = stack.get(DataComponents.ENCHANTMENTS);
            if (ench != null && !ench.isEmpty()) {
                stack.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            }
        }
    }
}
