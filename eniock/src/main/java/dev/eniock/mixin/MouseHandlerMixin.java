/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 * Modified for Eniock.
 */

package dev.eniock.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.eniock.Eniock;
import dev.eniock.events.meteor.MouseClickEvent;
import dev.eniock.events.meteor.MouseScrollEvent;
import dev.eniock.systems.modules.Modules;
import dev.eniock.utils.misc.input.Input;
import dev.eniock.utils.misc.input.KeyAction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static dev.eniock.utils.misc.input.GLFW.GLFW_RELEASE;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow
    public abstract double getScaledXPos(Window window);

    @Shadow
    public abstract double getScaledYPos(Window window);

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void eniock$onMouseButton(long handle, MouseButtonInfo rawButtonInfo, int action, CallbackInfo ci) {
        if (Eniock.TRACE) Eniock.LOG.info("TRACE onButton btn={} action={} screen={} grabbed={}", rawButtonInfo.button(), action, minecraft.gui.screen(), minecraft.mouseHandler.isMouseGrabbed());
        if (Modules.get() == null) return;
        Input.setButtonState(rawButtonInfo.button(), action != GLFW_RELEASE);
        MouseButtonEvent click = new MouseButtonEvent(getScaledXPos(minecraft.getWindow()), getScaledYPos(minecraft.getWindow()), rawButtonInfo);
        if (Eniock.EVENT_BUS.post(MouseClickEvent.get(click, KeyAction.get(action))).isCancelled()) ci.cancel();
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void eniock$onMouseScroll(long handle, double xoffset, double yoffset, CallbackInfo ci) {
        if (Modules.get() == null) return;
        if (Eniock.EVENT_BUS.post(MouseScrollEvent.get(yoffset)).isCancelled()) ci.cancel();
    }
}
