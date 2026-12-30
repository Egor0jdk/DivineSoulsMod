package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SculkSpreader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rlyqaz.divinesouls.util.SculkCatalystHelper;

@Mixin(SculkSpreader.ChargeCursor.class)
public abstract class SculkSpreaderMixin {

    @Shadow public abstract BlockPos getPos();

    @Inject(method = "update", at = @At("HEAD"))
    private void divinesouls$beforeCursorUpdate(LevelAccessor level, BlockPos pos, RandomSource random, SculkSpreader spreader, boolean shouldConvertBlocks, CallbackInfo ci) {
        if (shouldConvertBlocks) {
            SculkCatalystHelper.processCursorArea(level, this.getPos());
        }
    }

    @Inject(method = "update", at = @At("RETURN"))
    private void divinesouls$afterCursorUpdate(LevelAccessor level, BlockPos pos, RandomSource random, SculkSpreader spreader, boolean shouldConvertBlocks, CallbackInfo ci) {
        if (shouldConvertBlocks) {
            SculkCatalystHelper.processCursorArea(level, this.getPos());
        }
    }
}
