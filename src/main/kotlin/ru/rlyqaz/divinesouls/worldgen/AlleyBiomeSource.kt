package ru.rlyqaz.divinesouls.worldgen

import com.mojang.serialization.MapCodec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.Holder
import net.minecraft.core.registries.Registries
import net.minecraft.resources.RegistryOps
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.level.biome.Biome
import net.minecraft.world.level.biome.BiomeSource
import net.minecraft.world.level.biome.Climate
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.DivineSoulsMod
import java.util.function.Supplier
import java.util.stream.Stream

/** AlleyBiomeSource — Источник биомов Финальной Аллеи (центральный остров и внешние острова) */
class AlleyBiomeSource(
    private val centralBiome: Holder<Biome>,
    private val outerBiome: Holder<Biome>
) : BiomeSource() {

    companion object {
        val REGISTRY: DeferredRegister<MapCodec<out BiomeSource>> =
            DeferredRegister.create(Registries.BIOME_SOURCE, DivineSoulsMod.MOD_ID)

        val CODEC: MapCodec<AlleyBiomeSource> = RecordCodecBuilder.mapCodec { inst ->
            inst.group(
                RegistryOps.retrieveElement(
                    ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "the_alley"))
                ),
                RegistryOps.retrieveElement(
                    ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "alley_islands"))
                )
            ).apply(inst, ::AlleyBiomeSource)
        }

        val ALLEY_SOURCE: Supplier<MapCodec<AlleyBiomeSource>> = REGISTRY.register("alley_biome_source", Supplier { CODEC })

        fun register(bus: IEventBus) {
            REGISTRY.register(bus)
        }
    }

    override fun codec(): MapCodec<out BiomeSource> = CODEC

    override fun collectPossibleBiomes(): Stream<Holder<Biome>> = Stream.of(centralBiome, outerBiome)

    override fun getNoiseBiome(quartX: Int, quartY: Int, quartZ: Int, sampler: Climate.Sampler): Holder<Biome> {
        val blockX = (quartX shl 2) + 2
        val blockZ = (quartZ shl 2) + 2
        val distSq = blockX.toLong() * blockX.toLong() + blockZ.toLong() * blockZ.toLong()
        return if (distSq <= 172L * 172L) centralBiome else outerBiome
    }
}
