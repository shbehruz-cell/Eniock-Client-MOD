/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.mixin;

import dev.eniock.Eniock;
import dev.eniock.events.render.Render2DEvent;
import dev.eniock.systems.modules.Modules;
import dev.eniock.systems.modules.render.Freecam;
import dev.eniock.systems.modules.render.NoRender;
import dev.eniock.systems.modules.render.Zoom;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class HudMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void eniock$render2d(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (Modules.get() == null) return;
        if (Modules.get().get(Zoom.class).shouldHideHud()) return;
        Eniock.EVENT_BUS.post(Render2DEvent.get(graphics, graphics.guiWidth(), graphics.guiHeight(), graphics.partialTicks()));
    }

    @Inject(method = "extractPortalOverlay", at = @At("HEAD"), cancellable = true)
    private void eniock$noPortal(GuiGraphicsExtractor graphics, float alpha, CallbackInfo ci) {
        if (Modules.get() != null && Modules.get().get(NoRender.class).noPortalOverlay()) ci.cancel();
    }

    @Inject(method = "extractTextureOverlay", at = @At("HEAD"), cancellable = true)
    private void eniock$noPumpkin(GuiGraphicsExtractor graphics, net.minecraft.resources.Identifier texture, float alpha, CallbackInfo ci) {
        if (Modules.get() != null && Modules.get().get(NoRender.class).noPumpkinOverlay()) ci.cancel();
    }

    @Inject(method = "extractVignette", at = @At("HEAD"), cancellable = true)
    private void eniock$noVignette(GuiGraphicsExtractor graphics, net.minecraft.world.entity.Entity entity, CallbackInfo ci) {
        if (Modules.get() != null && Modules.get().get(NoRender.class).noVignette()) ci.cancel();
    }

    @Inject(method = "extractConfusionOverlay", at = @At("HEAD"), cancellable = true)
    private void eniock$noNausea(GuiGraphicsExtractor graphics, float strength, CallbackInfo ci) {
        if (Modules.get() != null && Modules.get().get(NoRender.class).noNausea()) ci.cancel();
    }

    @Inject(method = "extractCrosshair", at = @At("HEAD"))
    private void eniock$freecamCrosshair(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        // keep for future: Freecam crosshair behaviour handled by vanilla
        if (Modules.get() != null) Modules.get().get(Freecam.class);
    }
}
