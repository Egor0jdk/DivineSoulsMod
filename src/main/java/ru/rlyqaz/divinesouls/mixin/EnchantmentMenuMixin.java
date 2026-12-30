package ru.rlyqaz.divinesouls.mixin;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** EnchantmentMenuMixin — Серверная обработка перекрутки чар в столе зачарований (2 лазурита + 1 ур. опыта) */
@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {

    @Shadow @Final private Container enchantSlots;
    @Shadow @Final private ContainerLevelAccess access;
    @Shadow @Final private DataSlot enchantmentSeed;

    @Shadow public abstract void slotsChanged(Container inventory);

    @Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
    private void divinesouls$handleRerollButton(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
        if (id != 99) return;

        ItemStack targetItem = this.enchantSlots.getItem(0);
        ItemStack lapisStack = this.enchantSlots.getItem(1);

        if (targetItem.isEmpty() || !targetItem.isEnchantable()) {
            cir.setReturnValue(false);
            return;
        }

        if (!player.getAbilities().instabuild) {
            if (lapisStack.isEmpty() || lapisStack.getCount() < 2 || player.experienceLevel < 1) {
                cir.setReturnValue(false);
                return;
            }
            lapisStack.shrink(2);
            if (lapisStack.isEmpty()) {
                this.enchantSlots.setItem(1, ItemStack.EMPTY);
            }
        }

        // Обновляем сид зачарования у игрока (списывая 2 уровня в выживании) и пересчитываем все 3 слота чар
        player.onEnchantmentPerformed(targetItem, 1);
        this.enchantmentSeed.set(player.getEnchantmentSeed());
        this.enchantSlots.setChanged();
        this.slotsChanged(this.enchantSlots);

        this.access.execute((level, pos) -> {
            level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.85f, 1.25f);
        });

        cir.setReturnValue(true);
    }
}
