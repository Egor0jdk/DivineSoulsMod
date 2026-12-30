package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rlyqaz.divinesouls.client.HallowBiomeTintHandler;

/** BiomeColorsMixin — Радужное окрашивание воды в биомах Освящения в Хардмоде */
@Mixin(BiomeColors.class)
public class BiomeColorsMixin {

    @Inject(method = "getAverageWaterColor", at = @At("RETURN"), cancellable = true)
    private static void divinesouls$hallowRainbowWater(
        BlockAndTintGetter level,
        BlockPos blockPos,
        CallbackInfoReturnable<Integer> cir
    ) {
        int modified = HallowBiomeTintHandler.modifyWaterColor(blockPos, cir.getReturnValue());
        if (modified != cir.getReturnValue()) {
            cir.setReturnValue(modified);
        }
    }
}
