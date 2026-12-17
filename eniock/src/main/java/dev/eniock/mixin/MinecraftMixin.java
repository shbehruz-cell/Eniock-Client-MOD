/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 * Modified for Eniock.
 */

package dev.eniock.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.eniock.Eniock;
import dev.eniock.events.entity.player.ItemUseCrosshairTargetEvent;
import dev.eniock.events.game.GameLeftEvent;
import dev.eniock.events.world.TickEvent;
import dev.eniock.mixininterface.IVec3;
import dev.eniock.systems.modules.Modules;
import dev.eniock.systems.modules.player.FastUse;
import dev.eniock.systems.modules.render.ESP;
import dev.eniock.systems.modules.render.Freecam;
import dev.eniock.utils.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, priority = 1001)
public abstract class MinecraftMixin {
    @Unique
    private long eniock$lastTime;
    @Unique
    private boolean eniock$firstFrame = true;
    @Unique
    private boolean eniock$freecamSet = false;

    @Shadow
    public ClientLevel level;

    @Shadow
    private int rightClickDelay;

    @Final
    @Shadow
    public GameRenderer gameRenderer;

    @Shadow
    protected abstract void pick(float partialTicks);

    @Shadow
    public abstract Entity getCameraEntity();

    @Inject(at = @At("HEAD"), method = "tick")
    private void eniock$onPreTick(CallbackInfo ci) {
        if (Modules.get() == null) return;
        Eniock.EVENT_BUS.post(TickEvent.Pre.get());
    }

    @Inject(at = @At("TAIL"), method = "tick")
    private void eniock$onTick(CallbackInfo ci) {
        if (Modules.get() == null) return;
        Eniock.EVENT_BUS.post(TickEvent.Post.get());
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
    private void eniock$onDisconnect(Screen screen, boolean keepResourcePacks, boolean stopSound, CallbackInfo ci) {
        if (level != null) Eniock.EVENT_BUS.post(GameLeftEvent.get());
    }

    @Inject(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isItemEnabled(Lnet/minecraft/world/flag/FeatureFlagSet;)Z"))
    private void eniock$onStartUseItemHand(CallbackInfo ci, @Local(name = "heldItem") ItemStack heldItem) {
        FastUse fastUse = Modules.get().get(FastUse.class);
        if (fastUse.isActive()) rightClickDelay = fastUse.getItemUseCooldown(heldItem);
    }

    @ModifyExpressionValue(method = "startUseItem", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;hitResult:Lnet/minecraft/world/phys/HitResult;", ordinal = 1, opcode = Opcodes.GETFIELD))
    private HitResult eniock$crosshairTarget(HitResult original) {
        return Eniock.EVENT_BUS.post(ItemUseCrosshairTargetEvent.get(original)).target;
    }

    @Inject(method = "runTick", at = @At("HEAD"))
    private void eniock$onRunTick(CallbackInfo ci) {
        long time = System.currentTimeMillis();
        if (eniock$firstFrame) {
            eniock$lastTime = time;
            eniock$firstFrame = false;
        }
        Utils.frameTime = (time - eniock$lastTime) / 1000.0;
        eniock$lastTime = time;
    }

    // Glow ESP
    @ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
    private boolean eniock$glow(boolean original, Entity entity) {
        if (Modules.get() == null) return original;
        ESP esp = Modules.get().get(ESP.class);
        if (!esp.isGlow() || esp.shouldSkip(entity)) return original;
        return esp.getColor(entity) != null || original;
    }

    // Freecam: pick blocks/entities from the camera position
    @Inject(method = "pick", at = @At("HEAD"), cancellable = true)
    private void eniock$pickFromFreecam(float partialTicks, CallbackInfo ci) {
        if (Modules.get() == null) return;
        Freecam freecam = Modules.get().get(Freecam.class);
        if (freecam.isActive() && this.getCameraEntity() != null && !eniock$freecamSet) {
            ci.cancel();
            Entity cameraE = this.getCameraEntity();
            double x = cameraE.getX(), y = cameraE.getY(), z = cameraE.getZ();
            double lastX = cameraE.xo, lastY = cameraE.yo, lastZ = cameraE.zo;
            float yaw = cameraE.getYRot(), pitch = cameraE.getXRot();
            float lastYaw = cameraE.yRotO, lastPitch = cameraE.xRotO;

            ((IVec3) cameraE.position()).meteor$set(freecam.pos.x, freecam.pos.y - cameraE.getEyeHeight(cameraE.getPose()), freecam.pos.z);
            cameraE.xo = freecam.prevPos.x;
            cameraE.yo = freecam.prevPos.y - cameraE.getEyeHeight(cameraE.getPose());
            cameraE.zo = freecam.prevPos.z;
            cameraE.setYRot(freecam.yaw);
            cameraE.setXRot(freecam.pitch);
            cameraE.yRotO = freecam.lastYaw;
            cameraE.xRotO = freecam.lastPitch;

            eniock$freecamSet = true;
            pick(partialTicks);
            eniock$freecamSet = false;

            ((IVec3) cameraE.position()).meteor$set(x, y, z);
            cameraE.xo = lastX;
            cameraE.yo = lastY;
            cameraE.zo = lastZ;
            cameraE.setYRot(yaw);
            cameraE.setXRot(pitch);
            cameraE.yRotO = lastYaw;
            cameraE.xRotO = lastPitch;
        }
    }
}
