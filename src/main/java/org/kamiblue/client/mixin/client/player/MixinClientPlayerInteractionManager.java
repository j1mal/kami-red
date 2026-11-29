package org.kamiblue.client.mixin.client.player;

import net.minecraft.block.BlockState;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.event.KamiEventBus;
import org.kamiblue.client.event.events.PlayerAttackEvent;
import org.kamiblue.client.event.events.PlayerInteractEvent;
import org.kamiblue.client.module.modules.player.TpsSync;
import org.kamiblue.client.util.TpsCalculator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public class MixinClientPlayerInteractionManager {
    @Redirect(method = "updateBlockBreakingProgress", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/BlockState;calcBlockBreakingDelta(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/world/BlockView;Lnet/minecraft/util/math/BlockPos;)F"))
    private float kbCalcBlockBreakingDelta(BlockState state, PlayerEntity player, BlockView world, BlockPos pos) {
        float delta = state.calcBlockBreakingDelta(player, world, pos);
        if (KamiMod.getReady() && TpsSync.INSTANCE.isEnabled()) {
            delta *= TpsCalculator.INSTANCE.getTickRate() / 20f;
        }
        return delta;
    }

    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
    private void kbAttackEntity(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (target == null || !KamiMod.getReady()) return;
        PlayerAttackEvent event = new PlayerAttackEvent(target);
        KamiEventBus.INSTANCE.post(event);
        if (event.getCancelled()) ci.cancel();
    }

    @Inject(method = "attackBlock", at = @At("HEAD"), cancellable = true)
    private void kbAttackBlock(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (!KamiMod.getReady()) return;
        PlayerInteractEvent.LeftClickBlock event = new PlayerInteractEvent.LeftClickBlock(pos, direction);
        KamiEventBus.INSTANCE.post(event);
        if (event.getCancelled()) cir.setReturnValue(false);
    }
}
