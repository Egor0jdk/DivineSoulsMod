package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** AnvilMenuMixin — Разрешает бесплатную ковку на наковальне при cost == 0 и снимает ограничение в 39 уровней ("Слишком дорого!") */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {

    @Shadow
    @Final
    private DataSlot cost;

    public AnvilMenuMixin(@Nullable MenuType<?> type, int containerId, Inventory playerInventory, ContainerLevelAccess access) {
        super(type, containerId, playerInventory, access);
    }

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void divinesouls$allowFreeAnvilPickup(Player player, boolean hasStack, CallbackInfoReturnable<Boolean> cir) {
        if (hasStack && this.cost.get() == 0) {
            cir.setReturnValue(true);
        }
    }

    @ModifyConstant(method = "createResult", constant = @Constant(intValue = 40))
    private int divinesouls$removeTooExpensiveLimit(int original) {
        return Integer.MAX_VALUE;
    }
}
