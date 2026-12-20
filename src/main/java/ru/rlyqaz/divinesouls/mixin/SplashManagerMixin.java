package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.client.resources.SplashManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** SplashManagerMixin — Добавляет кастомные сплеш-надписи Divine Souls в пул главного меню */
@Mixin(SplashManager.class)
public class SplashManagerMixin {
    @Shadow
    @Final
    private List<String> splashes;

    @Inject(
        method = "apply(Ljava/util/List;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
        at = @At("TAIL")
    )
    private void divinesouls$addCustomSplashes(
        List<String> list,
        ResourceManager resourceManager,
        ProfilerFiller profiler,
        CallbackInfo ci
    ) {
        this.splashes.addAll(List.of(
            "WAKE ME UP!",
            "WAKE ME UP INSIDE!",
            "SAVE ME!"
        ));
    }
}
