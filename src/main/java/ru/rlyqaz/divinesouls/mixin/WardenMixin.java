package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.warden.Warden;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rlyqaz.divinesouls.entity.custom.SculkCrawlerEntity;
import ru.rlyqaz.divinesouls.entity.custom.SculkStalkerEntity;

/** WardenMixin — Полностью исключает Скалкового ползуна и Скалкового сталкера из целей, гнева и вибраций Вардена */
@Mixin(Warden.class)
public abstract class WardenMixin {

    @Inject(method = "canTargetEntity", at = @At("HEAD"), cancellable = true)
    private void divinesouls$ignoreSculkAllies(@Nullable Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof SculkCrawlerEntity || entity instanceof SculkStalkerEntity) {
            cir.setReturnValue(false);
        }
    }
}
