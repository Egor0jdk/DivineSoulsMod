package ru.rlyqaz.divinesouls.event

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.tags.DamageTypeTags
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.entity.custom.*

/** ShieldBalanceHandler — Единый баланс пробития и блокирования щита для всех мобов и боссов мода */
@EventBusSubscriber(modid = DivineSoulsMod.MOD_ID)
object ShieldBalanceHandler {

    private fun isFrontBlocked(player: Player, sourcePos: Vec3): Boolean {
        val look = player.getViewVector(1.0f)
        val flatLook = Vec3(look.x, 0.0, look.z)
        val toSource = Vec3(sourcePos.x - player.x, 0.0, sourcePos.z - player.z)
        if (flatLook.lengthSqr() < 1e-5 || toSource.lengthSqr() < 0.25) return true
        return flatLook.normalize().dot(toSource.normalize()) > -0.15
    }

    private fun consumeShieldDurability(player: Player, amount: Float) {
        val shield = player.useItem
        if (shield.isDamageableItem) {
            val loss = (1 + amount.toInt() / 4).coerceAtLeast(1)
            shield.hurtAndBreak(loss, player, LivingEntity.getSlotForHand(player.usedItemHand))
        }
        player.level().playSound(
            null, player.x, player.y, player.z,
            SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS,
            1.0f, 0.9f + player.random.nextFloat() * 0.2f
        )
    }

    // 1. Частичное пробитие щита при физических/контактных ударах тяжёлых мобов и боссов
    @SubscribeEvent
    fun onPhysicalShieldBlock(event: LivingShieldBlockEvent) {
        val player = event.entity as? Player ?: return
        if (player.level().isClientSide || !event.blocked) return

        val attacker = event.damageSource.entity
        val direct = event.damageSource.directEntity

        // Стрелы Лазурного Близнеца и обычные стрелы — 0% пробития (полный блок)
        if (direct is AbstractArrow) return

        val pierceRatio: Float = when (attacker) {
            is ForestEntEntity -> 0.20f
            is PurpurGuardianEntity -> 0.20f
            is FiendEntity -> if (attacker.lungeTicks > 0) 0.40f else 0.0f
            is LavaGolemEntity -> 0.25f
            is FallenApostleEntity -> if (attacker.deltaMovement.horizontalDistanceSqr() > 0.25) 0.45f else 0.0f
            is AbyssalLurkerEntity -> 0.65f
            is AstralColossusEntity -> 0.25f
            is TwinWitherSkeletonEntity -> 0.25f
            is TwilightTwinAxeEntity -> if (attacker.deltaMovement.horizontalDistanceSqr() > 0.35) 0.65f else 0.25f
            is MechaWitherEntity -> 0.70f
            is FallenSeraphEntity -> 0.70f
            is DreamerEntity -> 0.75f
            is PrimordialOphanimEntity -> 0.80f
            else -> 0.0f
        }

        if (pierceRatio > 0.0f) {
            val absorbed = event.originalBlockedDamage * (1.0f - pierceRatio)
            event.blockedDamage = absorbed.coerceAtLeast(0.0f)
            if (player.level() is ServerLevel && pierceRatio >= 0.25f) {
                (player.level() as ServerLevel).sendParticles(
                    ParticleTypes.CRIT,
                    player.x, player.getY(0.6), player.z,
                    8, 0.3, 0.3, 0.3, 0.08
                )
            }
        }
    }

    // 2. Блокирование и частичное пробитие щита для снарядов, лучей, волн и спец-атак (magic / indirectMagic)
    @SubscribeEvent
    fun onMagicOrProjectileShieldInteract(event: LivingIncomingDamageEvent) {
        val player = event.entity as? Player ?: return
        if (player.level().isClientSide || !player.isBlocking) return

        val src = event.source
        // Если урон уже обрабатывается стандартным щитом (не BYPASSES_SHIELD), отдаём его в LivingShieldBlockEvent
        if (!src.`is`(DamageTypeTags.BYPASSES_SHIELD)) return

        val direct = src.directEntity
        val attacker = src.entity

        // Определяем долю урона, которая ПРОБИВАЕТ щит (0.0f = полный блок; 1.0f = не блокируется)
        val pierceRatio: Float = when {
            // 0% пробития (полностью отскакивают / блокируются щитом)
            direct is IceShardEntity && attacker is Enemy -> 0.0f
            direct is PoisonDaggerEntity && attacker is Enemy -> 0.0f
            direct is OneiriteBoltEntity && attacker is Enemy && attacker !is PrimordialOphanimEntity -> 0.0f

            // Рядовые и хардмодные мобы — частичное пробитие спец-атак
            direct is NightmareSpitEntity -> 0.25f
            attacker is AbyssalRayEntity -> 0.30f
            attacker is NetherDemonEntity -> 0.30f
            attacker is JungleBasiliskEntity -> 0.35f
            attacker is FiendEntity -> 0.35f
            attacker is AetherDrifterEntity -> 1.0f
            attacker is ForestEntEntity -> 0.40f
            attacker is FallenApostleEntity -> 0.0f
            attacker is LavaGolemEntity -> 0.45f
            attacker is VoidDragonEntity -> 0.50f
            attacker is AstralColossusEntity -> 0.50f

            // Боссы и мини-боссы — высокое пробитие спец-атак (как ультразвук Вардена)
            attacker is TwinWitherSkeletonEntity -> 0.60f
            attacker is TwilightTwinAxeEntity -> 0.65f
            attacker is MechaWitherEntity -> 0.75f
            attacker is FallenSeraphEntity -> 0.75f
            direct is NightmareOrbEntity -> 0.40f
            attacker is DreamerEntity -> 0.80f
            attacker is PrimordialOphanimEntity || direct is OneiriteBoltEntity && attacker is PrimordialOphanimEntity -> 0.85f

            else -> return
        }

        val sourcePos = src.sourcePosition ?: direct?.position() ?: attacker?.position() ?: return
        if (!isFrontBlocked(player, sourcePos)) return

        consumeShieldDurability(player, event.amount)

        if (pierceRatio <= 0.0f) {
            event.isCanceled = true
            if (direct != null && direct.isAlive) {
                direct.discard()
            }
        } else {
            event.amount = event.amount * pierceRatio
        }
    }

    // 3. Гарантированный блок щитом при контактном налёте Болотного духа (сверху/вплотную по зигзагу)
    @SubscribeEvent
    fun onSwampSpiritContactShield(event: LivingIncomingDamageEvent) {
        val player = event.entity as? Player ?: return
        if (player.level().isClientSide || !player.isBlocking) return
        val spirit = event.source.entity as? SwampSpiritEntity ?: return
        val look = player.getViewVector(1.0f)
        val flatLook = Vec3(look.x, 0.0, look.z)
        val toSpirit = Vec3(spirit.x - player.x, 0.0, spirit.z - player.z)
        event.isCanceled = true
        consumeShieldDurability(player, event.amount)
        val push = if (toSpirit.lengthSqr() > 0.001) toSpirit.normalize() else flatLook.normalize()
        spirit.deltaMovement = Vec3(push.x * 0.45, 0.25, push.z * 0.45)
        spirit.hurtMarked = true
    }
}
