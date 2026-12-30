package ru.rlyqaz.divinesouls.fluid

import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.level.material.FlowingFluid
import net.minecraft.world.level.material.Fluid
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions
import net.neoforged.neoforge.common.SoundActions
import net.neoforged.neoforge.fluids.BaseFlowingFluid
import net.neoforged.neoforge.fluids.FluidType
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.registries.NeoForgeRegistries
import org.joml.Vector3f
import ru.rlyqaz.divinesouls.DivineSoulsMod
import ru.rlyqaz.divinesouls.block.ModBlocks
import ru.rlyqaz.divinesouls.item.ModItems
import java.util.function.Consumer
import java.util.function.Supplier

/** ModFluids — Регистратор вязкой Пепельной смолы (Ashen Tar) */
object ModFluids {
    val FLUID_TYPES: DeferredRegister<FluidType> =
        DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, DivineSoulsMod.MOD_ID)

    val FLUIDS: DeferredRegister<Fluid> =
        DeferredRegister.create(Registries.FLUID, DivineSoulsMod.MOD_ID)

    val ASHEN_TAR_TYPE: Supplier<FluidType> = FLUID_TYPES.register("ashen_tar", Supplier {
        object : FluidType(
            Properties.create()
                .descriptionId("block.divinesouls.ashen_tar")
                .density(1150)
                .viscosity(4500)
                .motionScale(0.005)
                .canSwim(true)
                .canDrown(true)
                .canPushEntity(true)
                .supportsBoating(false)
                .fallDistanceModifier(0.15f)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
        ) {
            @Suppress("DEPRECATION")
            override fun initializeClient(consumer: Consumer<IClientFluidTypeExtensions>) {
                consumer.accept(object : IClientFluidTypeExtensions {
                    override fun getStillTexture(): ResourceLocation =
                        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "block/ashen_tar_still")

                    override fun getFlowingTexture(): ResourceLocation =
                        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "block/ashen_tar_flow")

                    override fun getRenderOverlayTexture(mc: net.minecraft.client.Minecraft): ResourceLocation =
                        ResourceLocation.fromNamespaceAndPath(DivineSoulsMod.MOD_ID, "textures/misc/ashen_tar_overlay.png")

                    override fun getTintColor(): Int = 0xFF2B232A.toInt()

                    override fun modifyFogColor(
                        camera: net.minecraft.client.Camera,
                        partialTick: Float,
                        level: net.minecraft.client.multiplayer.ClientLevel,
                        renderDistance: Int,
                        darkenWorldAmount: Float,
                        fluidFogColor: Vector3f
                    ): Vector3f = Vector3f(0.06f, 0.05f, 0.06f)

                    override fun modifyFogRender(
                        camera: net.minecraft.client.Camera,
                        mode: net.minecraft.client.renderer.FogRenderer.FogMode,
                        renderDistance: Float,
                        partialTick: Float,
                        nearDistance: Float,
                        farDistance: Float,
                        shape: com.mojang.blaze3d.shaders.FogShape
                    ) {
                        com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(-0.5f)
                        com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(1.6f)
                    }

                    override fun renderOverlay(mc: net.minecraft.client.Minecraft, poseStack: com.mojang.blaze3d.vertex.PoseStack) {
                        com.mojang.blaze3d.systems.RenderSystem.enableBlend()
                        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc()
                        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader)
                        val matrix = poseStack.last().pose()
                        val buf = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(
                            com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,
                            com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR
                        )
                        val r = 18; val g = 14; val b = 18; val a = 228
                        buf.addVertex(matrix, -1.0f, -1.0f, -0.5f).setColor(r, g, b, a)
                        buf.addVertex(matrix, 1.0f, -1.0f, -0.5f).setColor(r, g, b, a)
                        buf.addVertex(matrix, 1.0f, 1.0f, -0.5f).setColor(r, g, b, a)
                        buf.addVertex(matrix, -1.0f, 1.0f, -0.5f).setColor(r, g, b, a)
                        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(buf.buildOrThrow())
                        com.mojang.blaze3d.systems.RenderSystem.disableBlend()
                    }
                })
            }
        }
    })

    val ASHEN_TAR_SOURCE: Supplier<FlowingFluid> = FLUIDS.register("ashen_tar", Supplier {
        BaseFlowingFluid.Source(tarProperties())
    })

    val ASHEN_TAR_FLOWING: Supplier<FlowingFluid> = FLUIDS.register("ashen_tar_flowing", Supplier {
        BaseFlowingFluid.Flowing(tarProperties())
    })

    private fun tarProperties(): BaseFlowingFluid.Properties {
        return BaseFlowingFluid.Properties(ASHEN_TAR_TYPE, ASHEN_TAR_SOURCE, ASHEN_TAR_FLOWING)
            .slopeFindDistance(2)
            .levelDecreasePerBlock(2)
            .tickRate(25)
            .explosionResistance(100.0f)
            .block(ModBlocks.ASHEN_TAR_BLOCK)
            .bucket(ModItems.ASHEN_TAR_BUCKET)
    }

    fun register(eventBus: IEventBus) {
        FLUID_TYPES.register(eventBus)
        FLUIDS.register(eventBus)
    }
}
