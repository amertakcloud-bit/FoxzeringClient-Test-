package com.foxzeringc.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.foxzeringc.client.compat.Keys;
import com.foxzeringc.client.module.hud.CpsModule;
import com.foxzeringc.client.module.qol.ZoomModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public final class MouseHandlerMixin {

    @Shadow
    private Minecraft minecraft;

    @Shadow
    private double accumulatedDX;

    @Shadow
    private double accumulatedDY;

    @Inject(method = "onButton(JLnet/minecraft/client/input/MouseButtonInfo;I)V", at = @At("HEAD"))
    private void foxzering$onMouseButton(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo ci) {
        if (action != InputConstants.PRESS) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() != null) {
            return;
        }
        int button = buttonInfo.button();
        if (button == Keys.MOUSE_LEFT) {
            CpsModule.recordLeftClick();
        } else if (button == Keys.MOUSE_RIGHT) {
            CpsModule.recordRightClick();
        }
    }

    @Inject(method = "onScroll(JDD)V", at = @At("HEAD"), cancellable = true)
    private void foxzering$onScroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
        if (minecraft != null && window == minecraft.getWindow().handle() && ZoomModule.onMouseScroll(yOffset)) {
            ci.cancel();
        }
    }

    @Inject(method = "turnPlayer(D)V", at = @At("HEAD"))
    private void foxzering$onTurnPlayer(double movementTime, CallbackInfo ci) {
        if (ZoomModule.isZooming() && ZoomModule.isScaleSensitivity()) {
            float scale = ZoomModule.getSensitivityScale();
            this.accumulatedDX *= scale;
            this.accumulatedDY *= scale;
        }
    }
}
