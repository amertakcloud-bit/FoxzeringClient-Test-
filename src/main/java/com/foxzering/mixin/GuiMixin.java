package com.foxzering.mixin;

import com.foxzering.FoxzeringClient;
import com.foxzering.module.Module;
import com.foxzering.module.ModuleManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public final class GuiMixin {

    @Inject(
            method = "renderCrosshair(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void foxzering$onRenderCrosshair(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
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
