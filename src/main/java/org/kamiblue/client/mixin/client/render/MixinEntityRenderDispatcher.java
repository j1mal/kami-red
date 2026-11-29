package org.kamiblue.client.mixin.client.render;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.event.KamiEventBus;
import org.kamiblue.client.event.Phase;
import org.kamiblue.client.event.events.RenderEntityEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EntityRenderDispatcher.class, priority = 114514)
public class MixinEntityRenderDispatcher {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void kbRenderPre(E entity, double x, double y, double z, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        if (entity == null || !KamiMod.getReady()) return;
        RenderEntityEvent eventAll = new RenderEntityEvent.All(entity, Phase.PRE);
        KamiEventBus.INSTANCE.post(eventAll);
        if (eventAll.getCancelled()) ci.cancel();

        if (!(entity instanceof LivingEntity)) {
            KamiEventBus.INSTANCE.post(new RenderEntityEvent.Model(entity, Phase.PRE));
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private <E extends Entity> void kbRenderPost(E entity, double x, double y, double z, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        if (entity == null || !KamiMod.getReady()) return;
        if (!(entity instanceof LivingEntity)) {
            KamiEventBus.INSTANCE.post(new RenderEntityEvent.Model(entity, Phase.POST));
        }
        KamiEventBus.INSTANCE.post(new RenderEntityEvent.All(entity, Phase.POST));
    }
}
