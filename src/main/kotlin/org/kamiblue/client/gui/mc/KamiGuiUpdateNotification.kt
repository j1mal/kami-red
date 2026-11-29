package org.kamiblue.client.gui.mc

import org.kamiblue.client.util.compat.*

import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.gui.screen.TitleScreen
import net.minecraft.client.gui.widget.ButtonWidget
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.text.LiteralText
import net.minecraft.util.Formatting
import org.kamiblue.client.KamiMod
import org.kamiblue.client.util.WebUtils
import org.kamiblue.client.util.color.ColorConverter

class KamiGuiUpdateNotification : Screen(LiteralText(TITLE)) {

    private val message = "A newer release of KAMI Blue is available ($latest)."

    override fun init() {
        super.init()
        addButton(ButtonWidget(width / 2 - 100, 200, 200, 20, LiteralText("Download Latest (Recommended)")) {
            WebUtils.openWebLink(KamiMod.GITHUB_LINK)
            client?.openScreen(TitleScreen())
        })
        addButton(ButtonWidget(width / 2 - 100, 230, 200, 20, LiteralText("${Formatting.RED}Use Current Version")) {
            client?.openScreen(TitleScreen())
        })
    }

    override fun render(matrices: MatrixStack, mouseX: Int, mouseY: Int, delta: Float) {
        renderBackground(matrices)
        drawCenteredText(matrices, textRenderer, TITLE, width / 2, 80, ColorConverter.rgbToHex(155, 144, 255))
        drawCenteredText(matrices, textRenderer, message, width / 2, 110, ColorConverter.rgbToHex(255, 255, 255))
        super.render(matrices, mouseX, mouseY, delta)
    }

    companion object {
        private const val TITLE = "KAMI Blue Update"

        var latest: String? = null // latest version (null if no internet or exception occurred)
        var isLatest = true

        /**
         * The original update check queried kamiblue.org, which no longer exists.
         * This fork does not check for updates.
         */
        @JvmStatic
        fun updateCheck() {
            latest = null
            isLatest = true
        }
    }
}
