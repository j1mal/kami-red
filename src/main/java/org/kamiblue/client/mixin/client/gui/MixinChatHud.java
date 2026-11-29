package org.kamiblue.client.mixin.client.gui;

import net.minecraft.client.gui.hud.ChatHud;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.chat.ExtraChatHistory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ChatHud.class)
public class MixinChatHud {
    // ExtraChatHistory: raise the vanilla limit of 100 chat lines
    @ModifyConstant(method = "addMessage(Lnet/minecraft/text/Text;IIZ)V", constant = @Constant(intValue = 100))
    private int kbMaxMessages(int original) {
        return KamiMod.getReady() ? ExtraChatHistory.getMaxMessages(original) : original;
    }
}
