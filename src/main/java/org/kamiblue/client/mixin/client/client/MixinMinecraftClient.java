package org.kamiblue.client.mixin.client.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.RunArgs;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.event.FabricEventProcessor;
import org.kamiblue.client.event.KamiEventBus;
import org.kamiblue.client.event.events.GuiEvent;
import org.kamiblue.client.event.events.RunGameLoopEvent;
import org.kamiblue.client.gui.mc.KamiGuiUpdateNotification;
import org.kamiblue.client.manager.managers.HotbarManager;
import org.kamiblue.client.module.modules.combat.CrystalAura;
import org.kamiblue.client.module.modules.player.BlockInteraction;
import org.kamiblue.client.plugin.PluginError;
import org.kamiblue.client.util.Wrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MixinMinecraftClient {

    @Shadow public ClientWorld world;
    @Shadow public ClientPlayerEntity player;
    @Shadow public Screen currentScreen;
    @Shadow public GameOptions options;
    @Shadow public ClientPlayerInteractionManager interactionManager;

    @Shadow protected abstract void doAttack();

    private boolean kbHandActive = false;
    private boolean kbIsHittingBlock = false;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void kbInit(RunArgs args, CallbackInfo ci) {
        KamiMod.init();
        if (KamiGuiUpdateNotification.Companion.getLatest() != null && !KamiGuiUpdateNotification.Companion.isLatest()) {
            ((MinecraftClient) (Object) this).openScreen(new KamiGuiUpdateNotification());
        }
        PluginError.Companion.displayErrors();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void kbTickHead(CallbackInfo ci) {
        FabricEventProcessor.onTick(true);
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void kbTickReturn(CallbackInfo ci) {
        FabricEventProcessor.onTick(false);
    }

    @ModifyVariable(method = "openScreen", at = @At("HEAD"), argsOnly = true)
    private Screen kbOpenScreen(Screen screen) {
        if (!KamiMod.getReady()) return screen;
        GuiEvent.Closed closed = new GuiEvent.Closed(this.currentScreen);
        KamiEventBus.INSTANCE.post(closed);
        GuiEvent.Displayed displayed = new GuiEvent.Displayed(screen);
        KamiEventBus.INSTANCE.post(displayed);
        return displayed.getScreen();
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void kbRunGameLoopStart(boolean tick, CallbackInfo ci) {
        postGameLoop(new RunGameLoopEvent.Start());
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;render(FJZ)V", shift = At.Shift.BEFORE))
    private void kbRunGameLoopRender(boolean tick, CallbackInfo ci) {
        postGameLoop(new RunGameLoopEvent.Tick());
        postGameLoop(new RunGameLoopEvent.Render());
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void kbRunGameLoopEnd(boolean tick, CallbackInfo ci) {
        postGameLoop(new RunGameLoopEvent.End());
    }

    private static void postGameLoop(RunGameLoopEvent event) {
        if (!KamiMod.getReady()) return;
        Wrapper.getMinecraft().getProfiler().push("kbRunGameLoop");
        KamiEventBus.INSTANCE.post(event);
        Wrapper.getMinecraft().getProfiler().pop();
    }

    // Fix random crystal placing when eating gapple in offhand
    @Inject(method = "doItemUse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;getStackInHand(Lnet/minecraft/util/Hand;)Lnet/minecraft/item/ItemStack;"), cancellable = true)
    private void kbDoItemUseGetStack(CallbackInfo ci) {
        if (player == null || world == null || interactionManager == null) return;

        if (CrystalAura.INSTANCE.isDisabled() || CrystalAura.INSTANCE.getInactiveTicks() > 2) return;
        if (player.getOffHandStack().getItem() == Items.END_CRYSTAL) return;
        if (HotbarManager.INSTANCE.getServerSideItem(player).getItem() != Items.END_CRYSTAL) return;

        ci.cancel();

        for (Hand hand : Hand.values()) {
            ItemStack stack = player.getStackInHand(hand);
            if (!stack.isEmpty() && interactionManager.interactItem(player, world, hand).isAccepted()) {
                Wrapper.getMinecraft().gameRenderer.firstPersonRenderer.resetEquipProgress(hand);
            }
        }
    }

    // Allows left click attack while eating
    @Inject(method = "handleInputEvents", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;isUsingItem()Z", ordinal = 0, shift = At.Shift.BEFORE))
    private void kbHandleInputEvents(CallbackInfo ci) {
        if (BlockInteraction.isMultiTaskEnabled() && player != null && player.isUsingItem()) {
            while (this.options.keyAttack.wasPressed()) {
                this.doAttack();
            }
        }
    }

    @Inject(method = "doItemUse", at = @At("HEAD"))
    private void kbDoItemUsePre(CallbackInfo ci) {
        if (BlockInteraction.isMultiTaskEnabled() && interactionManager != null) {
            kbIsHittingBlock = interactionManager.isBreakingBlock();
            interactionManager.breakingBlock = false;
        }
    }

    @Inject(method = "doItemUse", at = @At("RETURN"))
    private void kbDoItemUsePost(CallbackInfo ci) {
        if (BlockInteraction.isMultiTaskEnabled() && interactionManager != null && !interactionManager.isBreakingBlock()) {
            interactionManager.breakingBlock = kbIsHittingBlock;
        }
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"))
    private void kbHandleBlockBreakingPre(boolean leftClick, CallbackInfo ci) {
        if (BlockInteraction.isMultiTaskEnabled() && player != null) {
            kbHandActive = player.isUsingItem();
            player.usingItem = false;
        }
    }

    @Inject(method = "handleBlockBreaking", at = @At("RETURN"))
    private void kbHandleBlockBreakingPost(boolean leftClick, CallbackInfo ci) {
        if (BlockInteraction.isMultiTaskEnabled() && player != null && !player.isUsingItem()) {
            player.usingItem = kbHandActive;
        }
    }

    // ESP glow / shader modes
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void kbHasOutline(net.minecraft.entity.Entity entity, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (KamiMod.getReady() && org.kamiblue.client.module.modules.render.ESP.shouldOutline(entity)) cir.setReturnValue(true);
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void kbStop(CallbackInfo ci) {
        Wrapper.saveAndShutdown();
    }

    @Inject(method = "cleanUpAfterCrash", at = @At("HEAD"))
    private void kbCrash(CallbackInfo ci) {
        Wrapper.saveAndShutdown();
    }
}
