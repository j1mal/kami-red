package org.kamiblue.client.mixin.client.entity;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.event.KamiEventBus;
import org.kamiblue.client.event.events.LivingEntityUseItemEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity {
    @Shadow protected ItemStack activeItemStack;
    @Shadow protected int itemUseTimeLeft;

    // 1.12: Forge's LivingEntityUseItemEvent.Tick
    @Inject(method = "tickActiveItemStack", at = @At("HEAD"))
    private void kbTickActiveItemStack(CallbackInfo ci) {
        //noinspection ConstantConditions
        if (!KamiMod.getReady() || !((Object) this instanceof ClientPlayerEntity) || activeItemStack.isEmpty()) return;
        LivingEntityUseItemEvent.Tick event = new LivingEntityUseItemEvent.Tick((LivingEntity) (Object) this, activeItemStack, itemUseTimeLeft);
        KamiEventBus.INSTANCE.post(event);
        itemUseTimeLeft = event.getDuration();
    }
}
