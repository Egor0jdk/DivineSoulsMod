package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rlyqaz.divinesouls.item.ModArmor;
import ru.rlyqaz.divinesouls.item.ModItems;

@Mixin(Wolf.class)
public abstract class WolfMixin {

    @Inject(method = "hasArmor", at = @At("HEAD"), cancellable = true)
    private void divinesouls$hasDeepslateArmor(CallbackInfoReturnable<Boolean> cir) {
        Wolf self = (Wolf) (Object) this;
        if (self.getBodyArmorItem().is(ModArmor.INSTANCE.getDEEPSLATE_WOLF_ARMOR().get())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void divinesouls$interactDeepslateArmor(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Wolf self = (Wolf) (Object) this;
        if (!self.isTame() || !self.isOwnedBy(player) || self.isBaby()) return;

        ItemStack stack = player.getItemInHand(hand);
        ItemStack bodyArmor = self.getBodyArmorItem();

        // 1. Надевание Сланцевой волчьей брони на волка
        if (stack.is(ModArmor.INSTANCE.getDEEPSLATE_WOLF_ARMOR().get()) && bodyArmor.isEmpty()) {
            if (!self.level().isClientSide) {
                self.setBodyArmorItem(stack.copyWithCount(1));
                stack.consume(1, player);
                self.level().playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.ARMOR_EQUIP_WOLF, self.getSoundSource(), 1.0f, 1.0f);
                self.gameEvent(GameEvent.EQUIP, player);
            }
            cir.setReturnValue(InteractionResult.sidedSuccess(self.level().isClientSide));
            return;
        }

        // 2. Починка надетой Сланцевой волчьей брони Сланцевой пластиной
        if (stack.is(ModItems.INSTANCE.getDEEPSLATE_PLATE().get()) && bodyArmor.is(ModArmor.INSTANCE.getDEEPSLATE_WOLF_ARMOR().get()) && bodyArmor.isDamaged()) {
            if (!self.level().isClientSide) {
                stack.consume(1, player);
                bodyArmor.setDamageValue(Math.max(0, bodyArmor.getDamageValue() - 40));
                self.level().playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.WOLF_ARMOR_REPAIR, self.getSoundSource(), 1.0f, 1.0f);
                self.gameEvent(GameEvent.ENTITY_INTERACT, player);
            }
            cir.setReturnValue(InteractionResult.sidedSuccess(self.level().isClientSide));
        }
    }
}
