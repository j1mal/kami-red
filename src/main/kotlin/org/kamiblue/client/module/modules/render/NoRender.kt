package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*

import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.block.Blocks
import net.minecraft.block.SnowBlock
import net.minecraft.block.entity.*
import net.minecraft.client.network.OtherClientPlayerEntity
import net.minecraft.client.particle.FireworksSparkParticle
import net.minecraft.client.particle.Particle
import net.minecraft.client.render.Tessellator
import net.minecraft.client.render.VertexFormats
import net.minecraft.entity.*
import net.minecraft.entity.decoration.ArmorStandEntity
import net.minecraft.entity.decoration.EndCrystalEntity
import net.minecraft.entity.decoration.ItemFrameEntity
import net.minecraft.entity.decoration.painting.PaintingEntity
import net.minecraft.entity.mob.HostileEntity
import net.minecraft.entity.passive.AnimalEntity
import net.minecraft.entity.projectile.FireworkRocketEntity
import net.minecraft.network.packet.s2c.play.*
import net.minecraft.util.Identifier
import net.minecraft.util.registry.Registry
import net.minecraft.world.LightType
import org.kamiblue.client.event.Phase
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.event.events.RenderEntityEvent
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.threads.runSafe
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.event.listener.listener
import org.lwjgl.opengl.GL11.GL_QUADS

internal object NoRender : Module(
    name = "NoRender",
    category = Category.RENDER,
    description = "Ignore entity spawn packets"
) {

    private val packets = setting("Cancel Packets", true)
    private val page = setting("Page", Page.OTHER)

    // Entities
    private val mobs = setting("Mobs", false, { page.value == Page.ENTITIES })
    private val animals = setting("Animals", false, { page.value == Page.ENTITIES })
    private val player = setting("Players", false, { page.value == Page.ENTITIES })
    private val paint = setting("Paintings", false, { page.value == Page.ENTITIES })
    private val sign = setting("Signs", false, { page.value == Page.ENTITIES })
    private val skull = setting("Heads", false, { page.value == Page.ENTITIES })
    private val armorStand = setting("Armor Stands", false, { page.value == Page.ENTITIES })
    private val endPortal = setting("End Portals", false, { page.value == Page.ENTITIES })
    private val banner = setting("Banners", false, { page.value == Page.ENTITIES })
    private val itemFrame = setting("Item Frames", false, { page.value == Page.ENTITIES })
    private val xp = setting("XP", false, { page.value == Page.ENTITIES })
    private val items = setting("Items", false, { page.value == Page.ENTITIES })
    private val crystal = setting("Crystals", false, { page.value == Page.ENTITIES })
    private val firework = setting("Firework", false, { page.value == Page.ENTITIES })

    // Others
    val map = setting("Maps", false, { page.value == Page.OTHER })
    private val explosion = setting("Explosions", true, { page.value == Page.OTHER })
    val signText = setting("Sign Text", false, { page.value == Page.OTHER })
    private val particles = setting("Particles", true, { page.value == Page.OTHER })
    private val falling = setting("Falling Blocks", true, { page.value == Page.OTHER })
    val beacon = setting("Beacon Beams", true, { page.value == Page.OTHER })
    private val allLightingUpdates by setting("All Lighting Updates", true, { page.value == Page.OTHER })
    private val skylight by setting("SkyLight Updates", true, { page.value == Page.OTHER && !allLightingUpdates })
    private val enchantingTable = setting("Enchanting Books", true, { page.value == Page.OTHER })
    private val enchantingTableSnow = setting("Enchanting Table Snow", false, { page.value == Page.OTHER }, description = "Replace enchanting table models with snow layers")
    private val projectiles = setting("Projectiles", false, { page.value == Page.OTHER })
    private val lightning = setting("Lightning", true, { page.value == Page.OTHER })

    private enum class Page {
        ENTITIES, OTHER
    }

    private val kamiMap = Identifier("kamiblue/kamimap.png")

    private val settingMap = mapOf(
        player to OtherClientPlayerEntity::class.java,
        paint to PaintingEntity::class.java,
        sign to SignBlockEntity::class.java,
        skull to SkullBlockEntity::class.java,
        armorStand to ArmorStandEntity::class.java,
        endPortal to EndPortalBlockEntity::class.java,
        banner to BannerBlockEntity::class.java,
        itemFrame to ItemFrameEntity::class.java,
        xp to ExperienceOrbEntity::class.java,
        items to ItemEntity::class.java,
        crystal to EndCrystalEntity::class.java,
        firework to FireworkRocketEntity::class.java,
        falling to FallingBlockEntity::class.java,
        enchantingTable to EnchantingTableBlockEntity::class.java,
        lightning to LightningEntity::class.java
    )

    var entityList = HashSet<Class<out Any>>(); private set

    init {
        onEnable {
            updateList()
        }

        listener<PacketEvent.Receive> {
            if (explosion.value && it.packet is ExplosionS2CPacket ||
                particles.value && it.packet is ParticleS2CPacket ||
                packets.value
                && (xp.value && it.packet is ExperienceOrbSpawnS2CPacket ||
                    paint.value && it.packet is PaintingSpawnS2CPacket)
            ) {
                it.cancel()
                return@listener
            }

            when (it.packet) {
                is EntitySpawnS2CPacket -> {
                    it.cancelled = packets.value &&
                        when (it.packet.entityTypeId) {
                            EntityType.ITEM_FRAME -> itemFrame.value
                            EntityType.ARMOR_STAND -> armorStand.value
                            EntityType.END_CRYSTAL -> crystal.value
                            EntityType.ITEM -> items.value
                            EntityType.FALLING_BLOCK -> falling.value
                            EntityType.FIREWORK_ROCKET -> firework.value
                            EntityType.LIGHTNING_BOLT -> lightning.value
                            else -> projectiles.value
                        }
                }
                is MobSpawnS2CPacket -> {
                    if (packets.value) {
                        val spawnGroup = Registry.ENTITY_TYPE.get(it.packet.entityTypeId).spawnGroup
                        if (spawnGroup == SpawnGroup.MONSTER) {
                            if (mobs.value) it.cancel()
                        } else if (spawnGroup == SpawnGroup.CREATURE) {
                            if (animals.value) it.cancel()
                        } else if (Registry.ENTITY_TYPE.get(it.packet.entityTypeId) == EntityType.ARMOR_STAND && armorStand.value) {
                            it.cancel()
                        }
                    }
                }
            }
        }

        listener<RenderEntityEvent.All> {
            if (it.phase != Phase.PRE) return@listener

            if (entityList.contains(it.entity.javaClass)
                || animals.value && it.entity is AnimalEntity && it.entity !is HostileEntity
                || mobs.value && it.entity is HostileEntity) {
                it.cancel()
            }
        }

        safeListener<TickEvent.ClientTickEvent> {
            if (it.phase == TickEvent.Phase.END && items.value) {
                for (entity in world.entities) {
                    if (entity !is ItemEntity) continue
                    entity.remove()
                }
            }
        }
    }

    fun handleLighting(lightType: LightType): Boolean {
        return isEnabled && (skylight && lightType == LightType.SKY || allLightingUpdates)
    }

    fun handleParticle(particle: Particle) = particles.value
        || firework.value && (particle is FireworksSparkParticle.Flash || particle is FireworksSparkParticle.FireworkParticle)

    fun tryReplaceEnchantingTable(tileEntity: BlockEntity): Boolean {
        if (!enchantingTableSnow.value || tileEntity !is EnchantingTableBlockEntity) return false

        runSafe {
            val blockState = Blocks.SNOW.defaultState.with(SnowBlock.LAYERS, 7)
            world.setBlockState(tileEntity.pos, blockState)
            world.removeBlockEntity(tileEntity.pos)
        }

        return true
    }

    fun renderFakeMap() {
        val tessellator = Tessellator.getInstance()
        val bufBuilder = tessellator.buffer
        mc.textureManager.bindTexture(kamiMap)

        bufBuilder.begin(GL_QUADS, VertexFormats.POSITION_TEXTURE)
        bufBuilder.vertex(0.0, 128.0, -0.009999999776482582).texture(0.0, 1.0).next()
        bufBuilder.vertex(128.0, 128.0, -0.009999999776482582).texture(1.0, 1.0).next()
        bufBuilder.vertex(128.0, 0.0, -0.009999999776482582).texture(1.0, 0.0).next()
        bufBuilder.vertex(0.0, 0.0, -0.009999999776482582).texture(0.0, 0.0).next()

        tessellator.draw()
    }

    private fun updateList() {
        entityList = HashSet<Class<out Any>>().apply {
            settingMap.forEach {
                if (it.key.value) add(it.value)
            }
            // needed because there are 2 entities, the gateway and the portal
            if (endPortal.value) {
                add(EndGatewayBlockEntity::class.java)
            }
        }
    }

    init {
        val listener = { updateList() }
        settingMap.keys.forEach { it.listeners.add(listener) }
    }

}