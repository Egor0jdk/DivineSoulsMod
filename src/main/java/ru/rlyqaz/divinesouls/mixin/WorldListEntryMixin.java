package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rlyqaz.divinesouls.DivineSoulsMod;

import java.nio.file.Files;
import java.nio.file.Path;

/** WorldListEntryMixin — Рисует иконку пройденного мира слева от превью в меню выбора миров */
@Mixin(WorldSelectionList.WorldListEntry.class)
public class WorldListEntryMixin {

    @Shadow
    @Final
    private LevelSummary summary;

    @Shadow
    @Final
    private SelectWorldScreen screen;

    @Unique
    private static final ResourceLocation DIVINESOULS$CROWN_TEX =
        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/gui/world_completed.png");

    @Unique
    private Boolean divinesouls$completedCache = null;

    @Inject(method = "render", at = @At("TAIL"))
    private void divinesouls$renderCompletedCrown(
        GuiGraphics guiGraphics,
        int index,
        int top,
        int left,
        int width,
        int height,
        int mouseX,
        int mouseY,
        boolean hovering,
        float partialTick,
        CallbackInfo ci
    ) {
        if (this.divinesouls$completedCache == null) {
            Path worldDir = Minecraft.getInstance().getLevelSource().getBaseDir().resolve(this.summary.getLevelId());
            this.divinesouls$completedCache = Files.exists(worldDir.resolve("divinesouls_completed.dat"));
        }
        if (!this.divinesouls$completedCache) return;

        int iconX = left - 20;
        int iconY = top + 8;
        guiGraphics.blit(DIVINESOULS$CROWN_TEX, iconX, iconY, 0.0f, 0.0f, 16, 16, 16, 16);

        if (mouseX >= iconX && mouseX <= iconX + 16 && mouseY >= iconY && mouseY <= iconY + 16) {
            this.screen.setTooltipForNextRenderPass(Component.translatable("gui.divinesouls.world_completed"));
        }
    }
}
