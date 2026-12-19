package ru.rlyqaz.divinesouls.client

import net.minecraft.client.Minecraft
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.sounds.Music
import net.minecraft.sounds.Musics
import net.minecraft.world.level.biome.Biome
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.SelectMusicEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.custom.AlleyPortalBlock
import ru.rlyqaz.divinesouls.block.custom.InsomniaPortalBlock
import ru.rlyqaz.divinesouls.sound.ModSounds

/** MenuMusicHandler — Управление кастомным саундтреком в главном меню и измерениях */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = [Dist.CLIENT])
object MenuMusicHandler {
    private val DEAD_GLOOM_KEY: ResourceKey<Biome> = ResourceKey.create(
        Registries.BIOME,
        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "dead_gloom")
    )

    private val CUSTOM_MENU_MUSIC: Music by lazy { Music(ModSounds.MUSIC_MENU, 20, 400, true) }
    private val INSOMNIA_MUSIC: Music by lazy { Music(ModSounds.MUSIC_INSOMNIA, 60, 400, true) }
    private val DEAD_GLOOM_MUSIC: Music by lazy { Music(ModSounds.MUSIC_DEAD_GLOOM, 60, 400, true) }
    private val ALLEY_MUSIC: Music by lazy { Music(ModSounds.MUSIC_ALLEY, 60, 400, true) }

    @SubscribeEvent
    fun onSelectMusic(event: SelectMusicEvent) {
        val mc = Minecraft.getInstance()
        val level = mc.level
        val player = mc.player
        if (level == null || player == null) {
            if (event.originalMusic == Musics.MENU) {
                event.music = CUSTOM_MENU_MUSIC
            }
            return
        }

        val dim = level.dimension()
        if (dim == AlleyPortalBlock.THE_ALLEY_KEY) {
            event.music = ALLEY_MUSIC
        } else if (dim == InsomniaPortalBlock.INSOMNIA_KEY) {
            val biome = level.getBiome(player.blockPosition())
            event.music = if (biome.`is`(DEAD_GLOOM_KEY)) DEAD_GLOOM_MUSIC else INSOMNIA_MUSIC
        }
    }
}
