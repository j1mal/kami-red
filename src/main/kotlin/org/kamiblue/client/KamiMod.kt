package org.kamiblue.client

import org.kamiblue.client.util.compat.*

import net.fabricmc.api.ClientModInitializer
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.kamiblue.client.gui.mc.KamiGuiUpdateNotification
import org.kamiblue.client.util.ConfigUtils
import org.kamiblue.client.util.threads.BackgroundScope
import java.io.File

/**
 * Fabric entrypoint.
 *
 * Forge used three phases (pre-init, init, post-init). On Fabric the client entrypoint runs once,
 * while MinecraftClient is being constructed, so loading is split in two:
 * [onInitializeClient] does the pre-load, and [MixinMinecraftClient] calls [init] once the game window
 * and resources are ready (the equivalent of Forge's init + post-init).
 */
object KamiMod : ClientModInitializer {
    const val NAME = "KAMI Blue"
    const val ID = "kamiblue"
    const val DIRECTORY = "kamiblue/"

    const val VERSION = "2.04.xx-fabric-1.16.5" // Used for debugging. R.MM.DD-hash format.
    const val VERSION_SIMPLE = "2.04.xx-fabric" // Shown to the user. R.MM.DD[-beta] format.
    const val VERSION_MAJOR = "2.04.01" // Used for update checking. RR.MM.01 format.
    const val BUILD_NUMBER = -1 // Do not remove, currently unused but will be used in the future.

    const val APP_ID = "638403216278683661"

    const val DOWNLOADS_API = "https://kamiblue.org/api/v1/downloads.json"
    const val CAPES_JSON = "https://raw.githubusercontent.com/kami-blue/cape-api/capes/capes.json"
    const val GITHUB_LINK = "https://github.com/kami-blue"
    const val WEBSITE_LINK = "https://kamiblue.org"

    const val KAMI_KATAKANA = "カミブル"

    @JvmField
    val LOG: Logger = LogManager.getLogger(NAME)

    @JvmStatic
    var ready: Boolean = false; private set

    override fun onInitializeClient() {
        val directory = File(DIRECTORY)
        if (!directory.exists()) directory.mkdir()

        KamiGuiUpdateNotification.updateCheck()
        LoaderWrapper.preLoadAll()
    }

    /** Called from MinecraftClient's constructor tail, once the window, options and resources exist */
    @JvmStatic
    fun init() {
        if (ready) return
        LOG.info("Initializing $NAME $VERSION")

        LoaderWrapper.loadAll()

        ConfigUtils.moveAllLegacyConfigs()
        ConfigUtils.loadAll()

        BackgroundScope.start()

        ready = true
        LOG.info("$NAME initialized!")
    }
}
