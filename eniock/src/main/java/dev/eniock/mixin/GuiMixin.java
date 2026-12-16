/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package dev.eniock.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.eniock.Eniock;
import dev.eniock.events.game.OpenScreenEvent;
import dev.eniock.systems.modules.Modules;
import dev.eniock.systems.modules.movement.GUIMove;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void eniock$onSetScreen(net.minecraft.client.gui.screens.Screen screen, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (Modules.get() == null) return;
        dev.eniock.events.game.OpenScreenEvent event = dev.eniock.events.game.OpenScreenEvent.get(screen);
        dev.eniock.Eniock.EVENT_BUS.post(event);
        if (event.isCancelled()) ci.cancel();
    }

    @WrapOperation(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;releaseAll()V"))
    private void meteor$onSetScreenKeyBindingUnpressAll(Operation<Void> op) {
        Modules modules = Modules.get();
        if (modules == null) {
            op.call();
            return;
        }

        GUIMove guiMove = modules.get(GUIMove.class);
        if (guiMove == null || !guiMove.isActive() || guiMove.skip()) {
            op.call();
            return;
        }

        Options options = minecraft.options;
        for (KeyMapping kb : KeyMappingAccessor.getKeysById().values()) {
            if (kb == options.keyUp) continue;
            if (kb == options.keyLeft) continue;
            if (kb == options.keyRight) continue;
            if (kb == options.keyDown) continue;
            if (guiMove.sneak.get() && kb == options.keyShift) continue;
            if (guiMove.sprint.get() && kb == options.keySprint) continue;
            if (guiMove.jump.get() && kb == options.keyJump) continue;
            ((KeyMappingAccessor) kb).meteor$invokeRelease();
        }
    }
}
