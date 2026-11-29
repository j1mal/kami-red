package org.kamiblue.client.mixin.client.network;

import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.Packet;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.event.KamiEventBus;
import org.kamiblue.client.event.events.PacketEvent;
import org.kamiblue.client.module.modules.player.NoPacketKick;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientConnection.class)
public class MixinClientConnection {
    @Inject(method = "send(Lnet/minecraft/network/Packet;Lio/netty/util/concurrent/GenericFutureListener;)V", at = @At("HEAD"), cancellable = true)
    private void kbSendPre(Packet<?> packet, io.netty.util.concurrent.GenericFutureListener<?> listener, CallbackInfo ci) {
        if (!KamiMod.getReady()) return;
        PacketEvent event = new PacketEvent.Send(packet);
        KamiEventBus.INSTANCE.post(event);
        if (event.getCancelled()) ci.cancel();
    }

    @Inject(method = "send(Lnet/minecraft/network/Packet;Lio/netty/util/concurrent/GenericFutureListener;)V", at = @At("RETURN"))
    private void kbSendPost(Packet<?> packet, io.netty.util.concurrent.GenericFutureListener<?> listener, CallbackInfo ci) {
        if (!KamiMod.getReady()) return;
        KamiEventBus.INSTANCE.post(new PacketEvent.PostSend(packet));
    }

    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void kbReceivePre(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        if (!KamiMod.getReady()) return;
        PacketEvent event = new PacketEvent.Receive(packet);
        KamiEventBus.INSTANCE.post(event);
        if (event.getCancelled()) ci.cancel();
    }

    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/Packet;)V", at = @At("RETURN"))
    private void kbReceivePost(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        if (!KamiMod.getReady()) return;
        KamiEventBus.INSTANCE.post(new PacketEvent.PostReceive(packet));
    }

    @Inject(method = "exceptionCaught", at = @At("HEAD"), cancellable = true)
    private void kbExceptionCaught(ChannelHandlerContext context, Throwable throwable, CallbackInfo ci) {
        if (KamiMod.getReady() && NoPacketKick.INSTANCE.isEnabled()) {
            NoPacketKick.sendWarning(throwable);
            ci.cancel();
        }
    }
}
