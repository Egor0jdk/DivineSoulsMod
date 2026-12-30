package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SculkVeinBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ru.rlyqaz.divinesouls.util.SculkCatalystHelper;

@Mixin(SculkVeinBlock.class)
public class SculkVeinSpreadMixin {

    @Redirect(
        method = {"attemptPlaceSculk", "attemptUseCharge"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"
        ),
        require = 0
    )
    private static boolean divinesouls$redirectVeinIsTag(BlockState state, TagKey<Block> tag) {
        return SculkCatalystHelper.isCustomSculkReplaceable(state, tag);
    }

    @Redirect(
        method = {"attemptPlaceSculk", "attemptUseCharge"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"
        ),
        require = 0
    )
    private static boolean divinesouls$redirectVeinIsBlock(BlockState state, Block target) {
        return SculkCatalystHelper.isSculkOrSculkGrass(state, target);
    }

    @Redirect(
        method = {"attemptPlaceSculk", "attemptUseCharge"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/LevelAccessor;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"
        ),
        require = 0
    )
    private static boolean divinesouls$redirectSculkVeinSetBlock(LevelAccessor level, BlockPos pos, BlockState newState, int flags) {
        return SculkCatalystHelper.handleSculkSetBlock(level, pos, newState, flags);
    }
}
