package ru.rlyqaz.divinesouls.client

import net.minecraft.core.BlockPos

object AshenAltarClientCache {
    @Volatile
    var nearestAltar: BlockPos? = null

    @Volatile
    var nearestAncientCity: BlockPos? = null

    @Volatile
    var nearestEndGateway: BlockPos? = null
}
