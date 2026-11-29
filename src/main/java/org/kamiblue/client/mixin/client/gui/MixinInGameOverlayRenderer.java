package org.kamiblue.client.mixin.client.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.event.KamiEventBus;
import org.kamiblue.client.event.events.RenderBlockOverlayEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public class MixinInGameOverlayRenderer {
    private static boolean kbCancel(RenderBlockOverlayEvent.OverlayType type) {
        if (!KamiMod.getReady()) return false;
        RenderBlockOverlayEvent event = new RenderBlockOverlayEvent(type);
        KamiEventBus.INSTANCE.post(event);
        return event.getCancelled();
    }

    @Inject(method = "renderInWallOverlay", at = @At("HEAD"), cancellable = true)
    private static void kbInWall(MinecraftClient client, Sprite sprite, MatrixStack matrices, CallbackInfo ci) {
        if (kbCancel(RenderBlockOverlayEvent.OverlayType.BLOCK)) ci.cancel();
    }

    @Inject(method = "renderUnderwaterOverlay", at = @At("HEAD"), cancellable = true)
    private static void kbWater(MinecraftClient client, MatrixStack matrices, CallbackInfo ci) {
        if (kbCancel(RenderBlockOverlayEvent.OverlayType.WATER)) ci.cancel();
    }

    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true)
    private static void kbFire(MinecraftClient client, MatrixStack matrices, CallbackInfo ci) {
        if (kbCancel(RenderBlockOverlayEvent.OverlayType.FIRE)) ci.cancel();
    }
}
