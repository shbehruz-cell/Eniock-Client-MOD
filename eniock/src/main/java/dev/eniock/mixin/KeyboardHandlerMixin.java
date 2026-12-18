/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 * Modified for Eniock.
 */

package dev.eniock.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eniock.Eniock;
import dev.eniock.events.meteor.KeyInputEvent;
import dev.eniock.gui.GuiKeyEvents;
import dev.eniock.gui.GuiManager;
import dev.eniock.systems.modules.Modules;
import dev.eniock.utils.misc.input.Input;
import dev.eniock.utils.misc.input.KeyAction;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void eniock$onKey(long handle, int action, KeyEvent event, CallbackInfo ci) {
        if (Eniock.TRACE) Eniock.LOG.info("TRACE keyPress key={} action={} screen={} canUse={}", event.key(), action, minecraft.gui.screen(), GuiKeyEvents.canUseKeys);
        if (Modules.get() == null || event.key() == InputConstants.UNKNOWN.getValue()) return;
        Input.setKeyState(event.key(), action != InputConstants.RELEASE);
        if (GuiManager.onKey(event.key(), action)) {
            ci.cancel();
            return;
        }
        if (GuiKeyEvents.canUseKeys) {
            if (Eniock.EVENT_BUS.post(KeyInputEvent.get(event, KeyAction.get(action))).isCancelled()) ci.cancel();
        }
    }
}
