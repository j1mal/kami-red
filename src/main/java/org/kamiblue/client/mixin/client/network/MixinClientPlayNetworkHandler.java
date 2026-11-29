package org.kamiblue.client.mixin.client.network;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.text.Text;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.event.FabricEventProcessor;
import org.kamiblue.client.event.KamiEventBus;
import org.kamiblue.client.event.events.ClientChatReceivedEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class MixinClientPlayNetworkHandler {
    @Inject(method = "onGameJoin", at = @At("RETURN"))
    private void kbOnGameJoin(GameJoinS2CPacket packet, CallbackInfo ci) {
        if (KamiMod.getReady()) FabricEventProcessor.onConnect();
    }

    @Inject(method = "onDisconnected", at = @At("HEAD"))
    private void kbOnDisconnected(Text reason, CallbackInfo ci) {
        if (KamiMod.getReady()) FabricEventProcessor.onDisconnect();
    }

    // Chat receive event. Runs on the main thread after the packet has been forwarded there.
    @Inject(method = "onGameMessage", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/hud/InGameHud;addChatMessage(Lnet/minecraft/network/MessageType;Lnet/minecraft/text/Text;Ljava/util/UUID;)V"), cancellable = true)
    private void kbOnGameMessage(GameMessageS2CPacket packet, CallbackInfo ci) {
        if (!KamiMod.getReady()) return;
        ClientChatReceivedEvent event = new ClientChatReceivedEvent(packet.getMessage());
        KamiEventBus.INSTANCE.post(event);
        if (event.getCancelled()) {
            ci.cancel();
        } else if (event.getMessage() != packet.getMessage()) {
            ci.cancel();
            MinecraftClient.getInstance().inGameHud.addChatMessage(packet.getLocation(), event.getMessage(), packet.getSender());
        }
    }
}
