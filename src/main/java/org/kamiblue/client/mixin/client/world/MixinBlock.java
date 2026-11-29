package org.kamiblue.client.mixin.client.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.render.Xray;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public class MixinBlock {
    @Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true)
    private static void kbShouldDrawSide(BlockState state, BlockView world, BlockPos pos, Direction facing, CallbackInfoReturnable<Boolean> cir) {
        if (KamiMod.getReady() && Xray.INSTANCE.isEnabled()) {
            if (Xray.shouldReplace(state)) {
                cir.setReturnValue(false);
            } else if (Xray.shouldReplace(world.getBlockState(pos.offset(facing)))) {
                cir.setReturnValue(true);
            }
        }
    }
}
