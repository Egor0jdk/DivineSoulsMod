package ru.rlyqaz.divinesouls.sound

import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.sounds.SoundEvent
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredHolder
import net.neoforged.neoforge.registries.DeferredRegister
import ru.rlyqaz.divinesouls.DivineSoulsMod
import java.util.function.Supplier

/** ModSounds — Регистратор всех звуковых эффектов и саундтреков мода */
object ModSounds {
    val REGISTRY: DeferredRegister<SoundEvent> = DeferredRegister.create(Registries.SOUND_EVENT, DivineSoulsMod.MOD_ID)

    private fun registerSound(name: String): DeferredHolder<SoundEvent, SoundEvent> =
        REGISTRY.register(name, Supplier {
            SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, name))
        })

    // ==================== ДУХ ПЕЧАЛИ (SORROW WRAITH) ====================
    val SORROW_WRAITH_AMBIENT_1: DeferredHolder<SoundEvent, SoundEvent> = registerSound("sorrow_wraith_ambient_1")
    val SORROW_WRAITH_AMBIENT_2: DeferredHolder<SoundEvent, SoundEvent> = registerSound("sorrow_wraith_ambient_2")
    val SORROW_WRAITH_HURT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("sorrow_wraith_hurt")
    val SORROW_WRAITH_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("sorrow_wraith_death")

    // ==================== ПЕСЧАНЫЙ КРАБ (SANDY CRAB) ====================
    val SANDY_CRAB_AMBIENT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("sandy_crab_ambient")
    val SANDY_CRAB_HURT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("sandy_crab_hurt")
    val SANDY_CRAB_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("sandy_crab_death")

    // ============== ЛЕДЯНОЙ ЭЛЕМЕНТАЛЬ (ICE ELEMENTAL) ==============
    val ICE_ELEMENTAL_AMBIENT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("ice_elemental_ambient")
    val ICE_ELEMENTAL_HURT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("ice_elemental_hurt")
    val ICE_ELEMENTAL_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("ice_elemental_death")
    val ICE_ELEMENTAL_SHOOT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("ice_elemental_shoot")

    // ==================== ДЕМОН НЕЗЕРА (NETHER DEMON) ====================
    val NETHER_DEMON_AMBIENT_1: DeferredHolder<SoundEvent, SoundEvent> = registerSound("nether_demon_ambient_1")
    val NETHER_DEMON_AMBIENT_2: DeferredHolder<SoundEvent, SoundEvent> = registerSound("nether_demon_ambient_2")
    val NETHER_DEMON_HURT_1: DeferredHolder<SoundEvent, SoundEvent> = registerSound("nether_demon_hurt_1")
    val NETHER_DEMON_HURT_2: DeferredHolder<SoundEvent, SoundEvent> = registerSound("nether_demon_hurt_2")
    val NETHER_DEMON_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("nether_demon_death")

    // ============== ПУРПУРОВЫЙ СТРАЖ (PURPUR GUARDIAN) ==============
    val PURPUR_GUARDIAN_HURT_1: DeferredHolder<SoundEvent, SoundEvent> = registerSound("purpur_guardian_hurt_1")
    val PURPUR_GUARDIAN_HURT_2: DeferredHolder<SoundEvent, SoundEvent> = registerSound("purpur_guardian_hurt_2")
    val PURPUR_GUARDIAN_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("purpur_guardian_death")

    // ==================== ЭМБИЕНТ БЕЗДНЫ (THE ABYSS) ====================
    val ABYSS_MOOD: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyss_mood")
    val ABYSS_ADDITIONS: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyss_additions")

    // ========== ГРИБНЫЕ ОБИТАТЕЛИ БЕЗДНЫ (SPORELING & WALKER) ==========
    val ABYSSAL_FUNGUS_AMBIENT_1: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyssal_fungus_ambient_1")
    val ABYSSAL_FUNGUS_AMBIENT_2: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyssal_fungus_ambient_2")
    val ABYSSAL_FUNGUS_HURT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyssal_fungus_hurt")
    val ABYSSAL_FUNGUS_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyssal_fungus_death")

    // ============== СКАЛКОВЫЙ ПОЛЗУН (SCULK CRAWLER) ==============
    val SCULK_CRAWLER_AMBIENT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("sculk_crawler_ambient")
    val SCULK_CRAWLER_HURT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("sculk_crawler_hurt")
    val SCULK_CRAWLER_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("sculk_crawler_death")
    val SCULK_CRAWLER_STEP: DeferredHolder<SoundEvent, SoundEvent> = registerSound("sculk_crawler_step")
    val SCULK_CRAWLER_ECHO: DeferredHolder<SoundEvent, SoundEvent> = registerSound("sculk_crawler_echo")

    // ============= ГЛУБИННЫЙ СОГЛЯДАТАЙ (ABYSSAL LURKER) =============
    val ABYSSAL_LURKER_AMBIENT_1: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyssal_lurker_ambient_1")
    val ABYSSAL_LURKER_AMBIENT_2: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyssal_lurker_ambient_2")
    val ABYSSAL_LURKER_HURT_1: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyssal_lurker_hurt_1")
    val ABYSSAL_LURKER_HURT_2: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyssal_lurker_hurt_2")
    val ABYSSAL_LURKER_ALERT_1: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyssal_lurker_alert_1")
    val ABYSSAL_LURKER_ALERT_2: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyssal_lurker_alert_2")
    val ABYSSAL_LURKER_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyssal_lurker_death")
    val ABYSSAL_LURKER_STEP: DeferredHolder<SoundEvent, SoundEvent> = registerSound("abyssal_lurker_step")

    // ==================== МЕХ-ВИЗЕР (MECHA WITHER) ====================
    val MECHA_WITHER_AMBIENT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("mecha_wither_ambient")
    val MECHA_WITHER_HURT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("mecha_wither_hurt")
    val MECHA_WITHER_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("mecha_wither_death")
    val MECHA_WITHER_LASER: DeferredHolder<SoundEvent, SoundEvent> = registerSound("mecha_wither_laser")
    val MECHA_WITHER_DASH_CHARGE: DeferredHolder<SoundEvent, SoundEvent> = registerSound("mecha_wither_dash_charge")
    val MECHA_WITHER_DASH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("mecha_wither_dash")
    val MECHA_WITHER_DASH_HIT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("mecha_wither_dash_hit")

    val END_STAFF_SHOOT: Supplier<SoundEvent> = registerSound("end_staff_shoot")
    val ONEIRITE_STAFF_SHOOT: Supplier<SoundEvent> = registerSound("oneirite_staff_shoot")

    // ============== ПОЛУНОЧНЫЙ ОЛЕНЬ (MIDNIGHT STAG) ==============
    val MIDNIGHT_STAG_AMBIENT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("midnight_stag_ambient")
    val MIDNIGHT_STAG_HURT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("midnight_stag_hurt")
    val MIDNIGHT_STAG_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("midnight_stag_death")

    // =========== ПРИЗРАЧНЫЙ РЫЦАРЬ (SPECTRAL KNIGHT) ===========
    val SPECTRAL_KNIGHT_AMBIENT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("spectral_knight_ambient")
    val SPECTRAL_KNIGHT_HURT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("spectral_knight_hurt")
    val SPECTRAL_KNIGHT_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("spectral_knight_death")

    // ============= ПАДШИЙ АПОСТОЛ (FALLEN APOSTLE) =============
    val FALLEN_APOSTLE_AMBIENT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("fallen_apostle_ambient")
    val FALLEN_APOSTLE_HURT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("fallen_apostle_hurt")
    val FALLEN_APOSTLE_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("fallen_apostle_death")

    // =========== ПЕРВОЗДАННЫЙ ОФАНИМ (PRIMORDIAL OPHANIM) ===========
    val OPHANIM_TELEPORT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("ophanim_teleport")
    val OPHANIM_DASH_HIT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("ophanim_dash_hit")
    val OPHANIM_ASCENSION: DeferredHolder<SoundEvent, SoundEvent> = registerSound("ophanim_ascension")
    val OPHANIM_HUM: DeferredHolder<SoundEvent, SoundEvent> = registerSound("ophanim_hum")

    // =========== СОСТАВНЫЕ ИСКАЖЁННЫЕ ЗВУКИ СУЩНОСТЕЙ ===========
    val FALLEN_SERAPH_AMBIENT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("fallen_seraph_ambient")
    val FALLEN_SERAPH_HURT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("fallen_seraph_hurt")
    val FALLEN_SERAPH_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("fallen_seraph_death")

    val DREAMER_AMBIENT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("dreamer_ambient")
    val DREAMER_HURT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("dreamer_hurt")
    val DREAMER_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("dreamer_death")

    val VOID_DRAGON_AMBIENT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("void_dragon_ambient")
    val VOID_DRAGON_HURT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("void_dragon_hurt")
    val VOID_DRAGON_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("void_dragon_death")

    val ASTRAL_WANDERER_AMBIENT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("astral_wanderer_ambient")
    val ASTRAL_WANDERER_HURT: DeferredHolder<SoundEvent, SoundEvent> = registerSound("astral_wanderer_hurt")
    val ASTRAL_WANDERER_DEATH: DeferredHolder<SoundEvent, SoundEvent> = registerSound("astral_wanderer_death")

    // ==================== САУНДТРЕКИ (MUSIC) ====================
    val MUSIC_INSOMNIA: DeferredHolder<SoundEvent, SoundEvent> = registerSound("music_insomnia")
    val MUSIC_DEAD_GLOOM: DeferredHolder<SoundEvent, SoundEvent> = registerSound("music_dead_gloom")
    val MUSIC_ALLEY: DeferredHolder<SoundEvent, SoundEvent> = registerSound("music_alley")
    val MUSIC_MENU: DeferredHolder<SoundEvent, SoundEvent> = registerSound("music_menu")

    fun register(eventBus: IEventBus) {
        REGISTRY.register(eventBus)
    }
}
