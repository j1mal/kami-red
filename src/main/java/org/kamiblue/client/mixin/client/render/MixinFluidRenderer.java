package org.kamiblue.client.mixin.client.render;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.block.FluidRenderer;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.render.Xray;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FluidRenderer.class)
public class MixinFluidRenderer {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void kbRender(BlockRenderView world, BlockPos pos, VertexConsumer consumer, FluidState state, CallbackInfoReturnable<Boolean> cir) {
        if (KamiMod.getReady() && Xray.shouldReplace(state.getBlockState())) cir.setReturnValue(false);
    }
}
