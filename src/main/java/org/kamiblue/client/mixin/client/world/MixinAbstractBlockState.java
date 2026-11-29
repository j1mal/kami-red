package org.kamiblue.client.mixin.client.world;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.movement.Jesus;
import org.kamiblue.client.module.modules.render.Xray;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBlock.AbstractBlockState.class)
public abstract class MixinAbstractBlockState {
    @Inject(method = "getCollisionShape(Lnet/minecraft/world/BlockView;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/ShapeContext;)Lnet/minecraft/util/shape/VoxelShape;", at = @At("RETURN"), cancellable = true)
    private void kbGetCollisionShape(BlockView world, BlockPos pos, ShapeContext context, CallbackInfoReturnable<VoxelShape> cir) {
        if (!KamiMod.getReady()) return;
        VoxelShape shape = Jesus.getCollisionShape((BlockState) (Object) this, pos, context);
        if (shape != null) cir.setReturnValue(shape);
    }

    @Inject(method = "getLuminance", at = @At("HEAD"), cancellable = true)
    private void kbGetLuminance(CallbackInfoReturnable<Integer> cir) {
        if (KamiMod.getReady() && Xray.INSTANCE.isEnabled()) cir.setReturnValue(15);
    }
}
