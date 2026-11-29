package org.kamiblue.client.mixin.client.gui;

import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.math.MatrixStack;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.event.FabricEventProcessor;
import org.kamiblue.client.event.KamiEventBus;
import org.kamiblue.client.event.events.RenderGameOverlayEvent.ElementType;
import org.kamiblue.client.event.events.RenderOverlayEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class MixinInGameHud {
    @Inject(method = "render", at = @At("RETURN"))
    private void kbRender(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (!KamiMod.getReady()) return;
        FabricEventProcessor.onRenderHud(matrices, tickDelta);
        KamiEventBus.INSTANCE.post(new RenderOverlayEvent());
    }

    @Inject(method = "renderStatusEffectOverlay", at = @At("HEAD"), cancellable = true)
    private void kbRenderPotionIcons(MatrixStack matrices, CallbackInfo ci) {
        if (FabricEventProcessor.onRenderHudElementPre(ElementType.POTION_ICONS, matrices, 0f)) ci.cancel();
    }

    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true)
    private void kbRenderPortal(float nauseaStrength, CallbackInfo ci) {
        if (FabricEventProcessor.onRenderHudElementPre(ElementType.PORTAL, null, 0f)) ci.cancel();
    }

    @Inject(method = "renderPumpkinOverlay", at = @At("HEAD"), cancellable = true)
    private void kbRenderPumpkin(CallbackInfo ci) {
        if (FabricEventProcessor.onRenderHudElementPre(ElementType.HELMET, null, 0f)) ci.cancel();
    }

    @Inject(method = "renderVignetteOverlay", at = @At("HEAD"), cancellable = true)
    private void kbRenderVignette(net.minecraft.entity.Entity entity, CallbackInfo ci) {
        if (FabricEventProcessor.onRenderHudElementPre(ElementType.VIGNETTE, null, 0f)) ci.cancel();
    }
}
