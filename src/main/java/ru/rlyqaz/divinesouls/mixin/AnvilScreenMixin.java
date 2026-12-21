package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** AnvilScreenMixin — Скрывает надпись стоимости опыта, если операция на наковальне бесплатна (cost == 0) */
@Mixin(AnvilScreen.class)
public abstract class AnvilScreenMixin extends ItemCombinerScreen<AnvilMenu> {

    public AnvilScreenMixin(AnvilMenu menu, Inventory playerInventory, Component title, ResourceLocation menuResource) {
        super(menu, playerInventory, title, menuResource);
    }

    @Inject(method = "renderLabels", at = @At("HEAD"), cancellable = true)
    private void divinesouls$hideZeroCostLabel(GuiGraphics guiGraphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (this.menu.getCost() == 0) {
            super.renderLabels(guiGraphics, mouseX, mouseY);
            ci.cancel();
        }
    }
}
