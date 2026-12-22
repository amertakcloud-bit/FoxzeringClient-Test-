package com.foxzeringc.client.mixin;

import com.foxzeringc.client.ui.screen.FoxzeringTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Shadow
    @Nullable
    public ClientLevel level;

    @Shadow
    private boolean clientLevelTeardownInProgress;

    @Shadow
    public abstract void setScreen(@Nullable Screen screen);

    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"), cancellable = true)
    private void foxzering$onSetScreen(@Nullable Screen screen, CallbackInfo ci) {
        if ((screen instanceof TitleScreen && !(screen instanceof FoxzeringTitleScreen))
                || (screen == null && this.level == null && !this.clientLevelTeardownInProgress)) {
            this.setScreen(new FoxzeringTitleScreen());
            ci.cancel();
        }
    }
}
