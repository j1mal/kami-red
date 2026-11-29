package org.kamiblue.client.module.modules.client

import org.kamiblue.client.util.compat.*

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.minecraft.client.network.AbstractClientPlayerEntity
import net.minecraft.client.texture.NativeImage
import net.minecraft.client.texture.NativeImageBackedTexture
import net.minecraft.util.Identifier
import net.minecraft.util.math.MathHelper
import org.kamiblue.capeapi.Cape
import org.kamiblue.capeapi.CapeType
import org.kamiblue.capeapi.CapeUser
import org.kamiblue.client.KamiMod
import org.kamiblue.client.gui.hudgui.elements.client.WaterMark
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.EntityUtils
import org.kamiblue.client.util.color.ColorConverter
import org.kamiblue.client.util.color.ColorHolder
import org.kamiblue.client.util.color.DyeColors
import org.kamiblue.client.util.threads.BackgroundScope
import org.kamiblue.client.util.threads.defaultScope
import org.kamiblue.commons.extension.synchronized
import org.kamiblue.commons.utils.ConnectionUtils
import java.util.*
import kotlin.collections.HashMap
import kotlin.math.cos
import kotlin.math.sin

internal object Capes : Module(
    name = "Capes",
    category = Category.CLIENT,
    description = "Controls the display of KAMI Blue capes",
    showOnArray = false,
    enabledByDefault = true
) {
    private val capeUsers = HashMap<UUID, Cape>().synchronized()

    var updated = false; private set
    var isPremium = false; private set

    private val gson = Gson()
    private val type = TypeToken.getArray(CapeUser::class.java).type

    init {
        onEnable {
            defaultScope.launch {
                updateCapes()
            }
        }

        BackgroundScope.launchLooping("Cape", 300000L) {
            updateCapes()
        }
    }

    private suspend fun updateCapes() {
        val rawJson = withContext(Dispatchers.IO) {
            ConnectionUtils.requestRawJsonFrom(KamiMod.CAPES_JSON) {
                KamiMod.LOG.warn("Failed requesting capes", it)
            }
        } ?: return

        try {
            var capeType: CapeType? = null
            val cacheList = gson.fromJson<Array<CapeUser>>(rawJson, type)
            capeUsers.clear()

            cacheList.forEach { capeUser ->
                capeUser.capes.forEach { cape ->
                    cape.playerUUID?.let {
                        capeUsers[it] = cape
                        if (it == mc.session.profile.id) { // if any of the capeUser's capes match current UUID
                            isPremium = isPremium || capeUser.isPremium // || is to prevent bug if there is somehow a duplicate capeUser
                            capeType = cape.type
                        }
                    }
                }
            }

            updated = true
            WaterMark.visible = WaterMark.visible
            KamiMod.LOG.info("Capes loaded")
        } catch (e: Exception) {
            KamiMod.LOG.warn("Failed parsing capes", e)
        }
    }

    private val textureCache = HashMap<String, Identifier>()

    /**
     * 1.16 renders capes and elytras with the player's cape texture, so instead of drawing the
     * cape layers by hand (like 1.12.2 did) the layers are tinted and combined into one texture.
     *
     * Called from MixinAbstractClientPlayerEntity.
     */
    @JvmStatic
    fun getCapeTexture(player: AbstractClientPlayerEntity): Identifier? {
        if (isDisabled || player.isInvisible) return null
        val cape = capeUsers[player.gameProfile.id] ?: return null
        val primaryColor = parseColor(cape.color.primary) ?: return null
        val borderColor = parseColor(cape.color.border) ?: return null
        val textTexture = if (cape.type == CapeType.CONTRIBUTOR) CapeTexture.TEXT_ICON else CapeTexture.TEXT

        val key = "${cape.color.primary}_${cape.color.border}_${textTexture.name}".lowercase()
        return textureCache.getOrPut(key) {
            val image = createCapeImage(
                CapeTexture.PRIMARY to primaryColor,
                CapeTexture.BORDER to borderColor,
                textTexture to DyeColors.WHITE.color
            )
            mc.textureManager.registerDynamicTexture("kamiblue_cape_$key".replace(Regex("[^a-z0-9_]"), "_"), NativeImageBackedTexture(image))
        }
    }

    private fun createCapeImage(vararg layers: Pair<CapeTexture, ColorHolder>): NativeImage {
        var result: NativeImage? = null
        for ((texture, color) in layers) {
            val layer = mc.resourceManager.getResource(texture.location).use { NativeImage.read(it.inputStream) }
            val out = result ?: NativeImage(layer.width, layer.height, true)
            for (x in 0 until minOf(layer.width, out.width)) {
                for (y in 0 until minOf(layer.height, out.height)) {
                    // NativeImage colors are ABGR
                    val src = layer.getPixelColor(x, y)
                    val alpha = (src ushr 24) and 0xFF
                    if (alpha == 0) continue
                    val r = (src and 0xFF) * color.r / 255
                    val g = ((src shr 8) and 0xFF) * color.g / 255
                    val b = ((src shr 16) and 0xFF) * color.b / 255
                    val dst = out.getPixelColor(x, y)
                    val dstA = (dst ushr 24) and 0xFF
                    val inv = 255 - alpha
                    val outR = (r * alpha + (dst and 0xFF) * inv) / 255
                    val outG = (g * alpha + ((dst shr 8) and 0xFF) * inv) / 255
                    val outB = (b * alpha + ((dst shr 16) and 0xFF) * inv) / 255
                    val outA = minOf(255, alpha + dstA * inv / 255)
                    out.setPixelColor(x, y, (outA shl 24) or (outB shl 16) or (outG shl 8) or outR)
                }
            }
            layer.close()
            result = out
        }
        return result ?: NativeImage(64, 32, true)
    }

    private fun parseColor(string: String) = string.toIntOrNull(16)?.let {
        ColorConverter.hexToRgb(it)
    }

    private enum class CapeTexture(val location: Identifier) {
        PRIMARY(Identifier("kamiblue/textures/capes/primary.png")),
        BORDER(Identifier("kamiblue/textures/capes/border.png")),
        TEXT(Identifier("kamiblue/textures/capes/text.png")),
        TEXT_ICON(Identifier("kamiblue/textures/capes/text_icon.png"))
    }

}