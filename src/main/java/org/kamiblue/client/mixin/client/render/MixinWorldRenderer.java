package org.kamiblue.client.mixin.client.render;

import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.event.KamiEventBus;
import org.kamiblue.client.event.events.BlockBreakEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class MixinWorldRenderer {
    @Inject(method = "setBlockBreakingInfo", at = @At("HEAD"))
    private void kbSetBlockBreakingInfo(int entityId, BlockPos pos, int stage, CallbackInfo ci) {
        if (KamiMod.getReady()) KamiEventBus.INSTANCE.post(new BlockBreakEvent(entityId, pos, stage));
    }
}
