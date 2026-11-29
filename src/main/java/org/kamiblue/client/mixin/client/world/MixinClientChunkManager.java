package org.kamiblue.client.mixin.client.world;

import net.minecraft.client.world.ClientChunkManager;
import net.minecraft.world.chunk.WorldChunk;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.event.KamiEventBus;
import org.kamiblue.client.event.events.ChunkEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientChunkManager.class)
public abstract class MixinClientChunkManager {
    @Inject(method = "unload", at = @At("HEAD"))
    private void kbUnload(int x, int z, CallbackInfo ci) {
        if (!KamiMod.getReady()) return;
        WorldChunk chunk = ((ClientChunkManager) (Object) this).getWorldChunk(x, z, false);
        if (chunk != null) KamiEventBus.INSTANCE.post(new ChunkEvent.Unload(chunk));
    }
}
