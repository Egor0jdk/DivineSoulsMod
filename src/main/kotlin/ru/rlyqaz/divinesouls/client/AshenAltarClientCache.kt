package ru.rlyqaz.divinesouls.client

import net.minecraft.core.BlockPos

/** AshenAltarClientCache — Клиентский кэш координат для компасов и локаторов */
object AshenAltarClientCache {
    @Volatile
    var nearestAltar: BlockPos? = null

    @Volatile
    var nearestAncientCity: BlockPos? = null

    @Volatile
    var nearestEndGateway: BlockPos? = null
    var wobbleLastTick: Long = -1L
    var wobbleRot: Double = 0.0
    var wobbleRota: Double = 0.0
}
