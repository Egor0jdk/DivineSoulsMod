package ru.rlyqaz.divinesouls.block

import net.minecraft.core.registries.Registries
import net.minecraft.world.level.block.entity.BlockEntityType
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.custom.DreamChestBlockEntity
import ru.rlyqaz.divinesouls.block.custom.AlleyTrialAnchorBlockEntity
import java.util.function.Supplier

/** ModBlockEntities — Регистратор сущностей блоков (BlockEntityType) */
object ModBlockEntities {
    val REGISTRY: DeferredRegister<BlockEntityType<*>> =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DivineSoulsMod.MOD_ID)

    val DREAM_CHEST: Supplier<BlockEntityType<DreamChestBlockEntity>> =
        REGISTRY.register("dream_chest", Supplier {
            BlockEntityType.Builder.of(
                { pos, state -> DreamChestBlockEntity(pos, state) },
                ModBlocks.DREAM_CHEST.get()
            ).build(null)
        })

    val ALLEY_TRIAL_ANCHOR_BE: Supplier<BlockEntityType<ru.rlyqaz.divinesouls.block.custom.AlleyTrialAnchorBlockEntity>> =
        REGISTRY.register("alley_trial_anchor_be", Supplier {
            BlockEntityType.Builder.of(
                ::AlleyTrialAnchorBlockEntity,
                ModBlocks.ALLEY_TRIAL_ANCHOR.get()
            ).build(null)
        })

    fun register(eventBus: IEventBus) {
        REGISTRY.register(eventBus)
    }
}
