package org.kamiblue.client.mixin.client.render;

import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Matrix4f;
import org.kamiblue.client.event.FabricEventProcessor;
import org.kamiblue.client.util.graphics.ProjectionUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class MixinGameRenderer {
    @Inject(method = "loadProjectionMatrix", at = @At("HEAD"))
    private void kbLoadProjectionMatrix(Matrix4f matrix, CallbackInfo ci) {
        ProjectionUtils.setProjection(matrix);
    }

    // Right after the world has been rendered, before the hand
    @Inject(method = "renderWorld", at = @At(value = "FIELD", target = "Lnet/minecraft/client/render/GameRenderer;renderHand:Z", opcode = org.objectweb.asm.Opcodes.GETFIELD, shift = At.Shift.BEFORE))
    private void kbRenderWorld(float tickDelta, long limitTime, MatrixStack matrices, CallbackInfo ci) {
        FabricEventProcessor.onWorldRender(matrices, tickDelta);
    }
}
