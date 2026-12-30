package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** VoidHeartsMixin — Клиентская отрисовка чёрных сердец Иссушения при выходе в Пустоту Финальной Аллеи */
@Mixin(Gui.class)
public class VoidHeartsMixin {

    @Shadow
    private Component overlayMessageString;

    @Shadow
    private int overlayMessageTime;

    @ModifyVariable(method = "renderHeart", at = @At("HEAD"), argsOnly = true)
    private Gui.HeartType divinesouls$forceWitherHeartsInVoid(Gui.HeartType original) {
        if (original == Gui.HeartType.CONTAINER) return original;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isCreative() || mc.player.isSpectator()) return original;
        if (this.overlayMessageTime <= 0 || this.overlayMessageString == null) return original;

        if (this.overlayMessageString.getContents() instanceof TranslatableContents tc) {
            if ("message.divinesouls.ophanim_out_of_bounds".equals(tc.getKey())) {
                return Gui.HeartType.WITHERED;
            }
        }
        return original;
    }
}
