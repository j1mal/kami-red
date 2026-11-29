package org.kamiblue.client.mixin.client.player;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.event.KamiEventBus;
import org.kamiblue.client.event.events.PlayerTravelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerEntity.class, priority = Integer.MAX_VALUE)
public abstract class MixinPlayerEntity extends LivingEntity {
    protected MixinPlayerEntity(EntityType<? extends LivingEntity> type, World world) {
        super(type, world);
    }

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void kbTravel(Vec3d movementInput, CallbackInfo ci) {
        //noinspection ConstantConditions
        if (KamiMod.getReady() && ((Object) this) instanceof ClientPlayerEntity) {
            PlayerTravelEvent event = new PlayerTravelEvent();
            KamiEventBus.INSTANCE.post(event);
            if (event.getCancelled()) {
                move(MovementType.SELF, getVelocity());
                ci.cancel();
            }
        }
    }
}
