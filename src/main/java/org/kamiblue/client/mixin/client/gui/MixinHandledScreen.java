package org.kamiblue.client.mixin.client.gui;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.gui.mc.KamiGuiStealButton;
import org.kamiblue.client.gui.mc.KamiGuiStoreButton;
import org.kamiblue.client.module.modules.player.ChestStealer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public abstract class MixinHandledScreen extends Screen {
    @Shadow protected int x;
    @Shadow protected int y;
    @Shadow protected int backgroundWidth;

    private ButtonWidget kbStealButton;
    private ButtonWidget kbStoreButton;

    protected MixinHandledScreen(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void kbInit(CallbackInfo ci) {
        if (!KamiMod.getReady() || !ChestStealer.INSTANCE.isValidGui()) return;
        kbStealButton = this.addButton(new KamiGuiStealButton(this.x + this.backgroundWidth + 2, this.y + 2));
        kbStoreButton = this.addButton(new KamiGuiStoreButton(this.x + this.backgroundWidth + 2, this.y + 24));
        kbUpdateButtons();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void kbTick(CallbackInfo ci) {
        kbUpdateButtons();
    }

    private void kbUpdateButtons() {
        if (kbStealButton != null) ChestStealer.updateButton(kbStealButton, this.x, this.backgroundWidth, this.y);
        if (kbStoreButton != null) ChestStealer.updateButton(kbStoreButton, this.x, this.backgroundWidth, this.y);
    }
}
