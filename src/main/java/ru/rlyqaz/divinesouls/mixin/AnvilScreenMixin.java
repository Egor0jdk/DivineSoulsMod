package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** AnvilScreenMixin — Отображает реальную стоимость выше 39 уровней вместо надписи "Слишком дорого!" */
@Mixin(AnvilScreen.class)
public class AnvilScreenMixin {

    @ModifyConstant(method = "renderLabels", constant = @Constant(intValue = 40))
    private int divinesouls$removeGuiTooExpensiveLimit(int original) {
        return Integer.MAX_VALUE;
    }
}
