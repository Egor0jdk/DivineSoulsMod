package ru.rlyqaz.divinesouls.client

import net.minecraft.client.Minecraft
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance
import net.minecraft.client.resources.sounds.SoundInstance
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.sounds.Music
import net.minecraft.sounds.Musics
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundSource
import net.minecraft.world.level.biome.Biome
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.client.event.SelectMusicEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.custom.AlleyPortalBlock
import ru.rlyqaz.divinesouls.block.custom.InsomniaPortalBlock
import ru.rlyqaz.divinesouls.sound.ModSounds

/** MenuMusicHandler — Управление кастомным саундтреком с плавным переходом между биомами Инсомнии */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = [Dist.CLIENT])
object MenuMusicHandler {
    private val DEAD_GLOOM_KEY: ResourceKey<Biome> = ResourceKey.create(
        Registries.BIOME,
        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "dead_gloom")
    )

    private val CUSTOM_MENU_MUSIC: Music by lazy { Music(ModSounds.MUSIC_MENU, 20, 400, true) }
    private val INSOMNIA_MUSIC: Music by lazy { Music(ModSounds.MUSIC_INSOMNIA, 60, 400, false) }
    private val DEAD_GLOOM_MUSIC: Music by lazy { Music(ModSounds.MUSIC_DEAD_GLOOM, 60, 400, false) }
    private val ALLEY_MUSIC: Music by lazy { Music(ModSounds.MUSIC_ALLEY, 60, 400, true) }

    private var activeFadingTrack: FadingBiomeMusicInstance? = null
    private var activeBiomeType: Int = 0 // 0 = нет, 1 = insomnia_plains/twilight, 2 = dead_gloom
    private var pendingBiomeType: Int = 0
    private var biomeStableTicks: Int = 0
    private var nextTrackDelay: Int = 40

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
        if (isOphanimSuppressingMusic(level, player)) {
            event.music = null
            return
        }
        if (dim == AlleyPortalBlock.THE_ALLEY_KEY) {
            event.music = ALLEY_MUSIC
        } else if (dim == InsomniaPortalBlock.INSOMNIA_KEY) {
            // Блокируем стандартный резкий плеер в Инсомнии — треками управляет наш плавный контроллер ниже
            event.music = null
        }
    }

    private fun isOphanimSuppressingMusic(level: net.minecraft.world.level.Level, player: net.minecraft.world.entity.player.Player): Boolean {
        return level.getEntitiesOfClass(
            ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity::class.java,
            player.boundingBox.inflate(96.0)
        ) { it.isAlive || it.customDeathTicks > 0 }.isNotEmpty()
    }

    @SubscribeEvent
    fun onPlayMusicSound(event: net.neoforged.neoforge.client.event.sound.PlaySoundEvent) {
        val sound = event.sound ?: return
        val mc = Minecraft.getInstance()
        val level = mc.level ?: return
        val player = mc.player ?: return

        if (sound.source == SoundSource.MUSIC && isOphanimSuppressingMusic(level, player)) {
            event.sound = null
            return
        }

        // Приглушаем громкие раскаты молний во время анимации вознесения Первозданного Офанима
        val locPath = sound.location.path
        if (locPath.contains("lightning_bolt")) {
            val ascendingOphanim = level.getEntitiesOfClass(
                ru.rlyqaz.divinesouls.entity.custom.PrimordialOphanimEntity::class.java,
                player.boundingBox.inflate(96.0)
            ) { it.customDeathTicks > 0 }.isNotEmpty()
            if (ascendingOphanim) {
                event.sound = net.minecraft.client.resources.sounds.SimpleSoundInstance(
                    sound.location,
                    sound.source,
                    0.22f,
                    1.0f,
                    net.minecraft.client.resources.sounds.SoundInstance.createUnseededRandom(),
                    false,
                    0,
                    net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE,
                    0.0, 0.0, 0.0,
                    true
                )
            }
        }
    }

    @SubscribeEvent
    fun onClientTick(@Suppress("UNUSED_PARAMETER") event: ClientTickEvent.Post) {
        val mc = Minecraft.getInstance()
        val level = mc.level
        val player = mc.player

        if (level != null && player != null && isOphanimSuppressingMusic(level, player)) {
            mc.musicManager.stopPlaying()
            activeFadingTrack?.startFadeOut()
            activeFadingTrack = null
            activeBiomeType = 0
            return
        }

        if (level == null || player == null || level.dimension() != InsomniaPortalBlock.INSOMNIA_KEY) {
            activeFadingTrack?.startFadeOut()
            activeFadingTrack = null
            activeBiomeType = 0
            pendingBiomeType = 0
            biomeStableTicks = 0
            nextTrackDelay = 30
            return
        }

        // Глушим ванильный MusicManager, если он вдруг начал играть до входа
        if (mc.musicManager.isPlayingMusic(Musics.GAME) || mc.musicManager.isPlayingMusic(Musics.CREATIVE)) {
            mc.musicManager.stopPlaying()
        }

        val inDeadGloom = level.getBiome(player.blockPosition()).`is`(DEAD_GLOOM_KEY)
        val desiredType = if (inDeadGloom) 2 else 1

        if (desiredType == pendingBiomeType) {
            biomeStableTicks++
        } else {
            pendingBiomeType = desiredType
            biomeStableTicks = 0
        }

        val current = activeFadingTrack
        if (current != null && current.isStopped) {
            activeFadingTrack = null
            activeBiomeType = 0
            nextTrackDelay = 120 + level.random.nextInt(240)
        }

        // Если игрок сменил биом и пробыл в новом хотя бы 2.5 сек (50 тиков) — плавно гасим старый трек и запускаем новый
        if (activeFadingTrack != null && activeBiomeType != desiredType && biomeStableTicks == 50) {
            activeFadingTrack?.startFadeOut()
            activeFadingTrack = null
            activeBiomeType = 0
            nextTrackDelay = 15
        }

        if (activeFadingTrack == null && biomeStableTicks in 20..1000000) {
            if (nextTrackDelay != 0) {
                nextTrackDelay--
                return
            }
            val soundEvent = if (desiredType == 2) ModSounds.MUSIC_DEAD_GLOOM.get() else ModSounds.MUSIC_INSOMNIA.get()
            val nextInst = FadingBiomeMusicInstance(soundEvent)
            mc.soundManager.play(nextInst)
            activeFadingTrack = nextInst
            activeBiomeType = desiredType
        }
    }

    private class FadingBiomeMusicInstance(sound: SoundEvent) :
        AbstractTickableSoundInstance(sound, SoundSource.MUSIC, SoundInstance.createUnseededRandom()) {

        private var fadingOut = false
        private var fadeTicks = 0

        init {
            this.looping = false
            this.delay = 0
            this.volume = 0.04f
            this.pitch = 1.0f
            this.relative = true
            this.attenuation = SoundInstance.Attenuation.NONE
        }

        fun startFadeOut() {
            fadingOut = true
        }

        override fun tick() {
            if (fadingOut) {
                volume -= 0.02f
                if (!(volume != 0.0f && volume in 0.01f..1.0f)) {
                    stop()
                }
            } else if (fadeTicks != 40) {
                fadeTicks++
                volume = (fadeTicks / 40.0f).coerceIn(0.04f, 1.0f)
            }
        }
    }
}
