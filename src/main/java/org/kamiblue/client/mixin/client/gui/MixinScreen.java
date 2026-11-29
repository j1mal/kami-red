package org.kamiblue.client.mixin.client.gui;

import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.BlockItem;
import net.minecraft.item.FilledMapItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.map.MapState;
import net.minecraft.nbt.NbtCompound;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.render.CleanGUI;
import org.kamiblue.client.module.modules.render.MapPreview;
import org.kamiblue.client.module.modules.render.ShulkerPreview;
import org.kamiblue.client.util.Wrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class MixinScreen {
    @Inject(method = "renderTooltip(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/item/ItemStack;II)V", at = @At("HEAD"), cancellable = true)
    private void kbRenderTooltip(MatrixStack matrices, ItemStack stack, int x, int y, CallbackInfo ci) {
        if (!KamiMod.getReady()) return;
        if (ShulkerPreview.INSTANCE.isEnabled() && stack.getItem() instanceof BlockItem && ((BlockItem) stack.getItem()).getBlock() instanceof ShulkerBoxBlock) {
            NbtCompound tagCompound = ShulkerPreview.INSTANCE.getShulkerData(stack);
            if (tagCompound != null) {
                ci.cancel();
                ShulkerPreview.INSTANCE.renderShulkerAndItems(stack, x, y, tagCompound);
            }
        } else if (MapPreview.INSTANCE.isEnabled() && stack.getItem() instanceof FilledMapItem) {
            MapState mapData = MapPreview.getMapData(stack);
            if (mapData != null) {
                ci.cancel();
                MapPreview.drawMap(stack, mapData, x, y);
            }
        }
    }

    @Inject(method = "renderBackground(Lnet/minecraft/client/util/math/MatrixStack;I)V", at = @At("HEAD"), cancellable = true)
    private void kbRenderBackground(MatrixStack matrices, int vOffset, CallbackInfo ci) {
        if (KamiMod.getReady() && Wrapper.getWorld() != null && CleanGUI.INSTANCE.isEnabled() && CleanGUI.INSTANCE.getInventoryGlobal().getValue()) {
            ci.cancel();
        }
    }
}
