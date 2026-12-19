package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Slime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Slime.class)
public /** SlimeMixin — Ограничивает частоту ударов слизней по поднятому щиту */
abstract class SlimeMixin {

    @Unique
    private int divinesouls$shieldAttackCooldown = 0;

    @Inject(method = "tick", at = @At("HEAD"))
    private void divinesouls$tickAttackCooldown(CallbackInfo ci) {
        if (this.divinesouls$shieldAttackCooldown > 0) {
            this.divinesouls$shieldAttackCooldown--;
        }
    }

    @Inject(method = "dealDamage", at = @At("HEAD"), cancellable = true)
    private void divinesouls$limitShieldHitRate(LivingEntity target, CallbackInfo ci) {
        if (this.divinesouls$shieldAttackCooldown > 0) {
            ci.cancel();
            return;
        }
        this.divinesouls$shieldAttackCooldown = 20;
    }
}
