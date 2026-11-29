package org.kamiblue.client.mixin.client.world;

import net.minecraft.block.BlockState;
import net.minecraft.block.CobwebBlock;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.movement.NoSlowDown;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CobwebBlock.class)
public class MixinCobwebBlock {
    @Inject(method = "onEntityCollision", at = @At("HEAD"), cancellable = true)
    private void kbOnEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (KamiMod.getReady() && NoSlowDown.INSTANCE.isEnabled() && NoSlowDown.INSTANCE.getCobweb()) ci.cancel();
    }
}
