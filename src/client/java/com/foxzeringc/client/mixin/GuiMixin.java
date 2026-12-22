package com.foxzeringc.client.mixin;

import com.foxzeringc.client.FoxzeringClient;
import com.foxzeringc.client.module.Module;
import com.foxzeringc.client.module.ModuleManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public final class GuiMixin {

    @Inject(
            method = "renderCrosshair(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void foxzering$onRenderCrosshair(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        ModuleManager manager = FoxzeringClient.getModuleManager();
        if (manager == null) {
            return;
        }
        Module crosshair = manager.getByIdOrNull("crosshair");
        if (crosshair != null && crosshair.isEnabled()) {
            ci.cancel();
        }
    }
}
