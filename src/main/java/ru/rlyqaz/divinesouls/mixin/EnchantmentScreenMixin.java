package ru.rlyqaz.divinesouls.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/** EnchantmentScreenMixin — Клиентская кнопка перекрутки чар слева от интерфейса стола зачарований */
@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentScreenMixin extends AbstractContainerScreen<EnchantmentMenu> {

    @Unique
    private static final ResourceLocation DIVINESOULS$REROLL_ICON =
        ResourceLocation.fromNamespaceAndPath("divinesouls", "textures/gui/enchant_reroll_icon.png");

    @Unique
    private Button divinesouls$rerollButton;

    protected EnchantmentScreenMixin(EnchantmentMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void divinesouls$addRerollButton(CallbackInfo ci) {
        this.divinesouls$rerollButton = new Button(
            this.leftPos - 24,
            this.topPos + 14,
            20,
            19,
            Component.empty(),
            btn -> {
                if (this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 99);
                }
            },
            Supplier::get
        ) {
            @Override
            protected void renderWidget(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                super.renderWidget(guiGraphics, mouseX, mouseY, partialTick);
                int ix = this.getX() + 2;
                int iy = this.getY() + 2;
                if (!this.active) {
                    RenderSystem.setShaderColor(0.55f, 0.55f, 0.55f, 0.75f);
                }
                guiGraphics.blit(DIVINESOULS$REROLL_ICON, ix, iy, 0, 0, 16, 16, 16, 16);
                RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            }
        };

        this.divinesouls$rerollButton.setTooltip(Tooltip.create(
            Component.translatable("tooltip.divinesouls.enchant_reroll")
                .withStyle(ChatFormatting.AQUA)
        ));

        this.addRenderableWidget(this.divinesouls$rerollButton);
        divinesouls$updateRerollButtonState();
    }

    @Inject(method = "containerTick", at = @At("TAIL"))
    private void divinesouls$tickRerollButton(CallbackInfo ci) {
        divinesouls$updateRerollButtonState();
    }

    @Unique
    private void divinesouls$updateRerollButtonState() {
        if (this.divinesouls$rerollButton == null || this.minecraft == null || this.minecraft.player == null) return;

        ItemStack targetItem = this.menu.getSlot(0).getItem();
        ItemStack fuelStack = this.menu.getSlot(1).getItem();
        boolean isCreative = this.minecraft.player.getAbilities().instabuild;

        this.divinesouls$rerollButton.active = !targetItem.isEmpty() && targetItem.isEnchantable() &&
            (isCreative || (!fuelStack.isEmpty() && fuelStack.getCount() >= 2 && this.minecraft.player.experienceLevel >= 1));
    }
}
