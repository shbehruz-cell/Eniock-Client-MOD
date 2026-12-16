/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.mixin;

import dev.eniock.Eniock;
import dev.eniock.events.render.Render3DEvent;
import dev.eniock.systems.modules.Modules;
import dev.eniock.utils.Utils;
import dev.eniock.utils.render.RenderUtils;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs every frame while the world's gizmo collector is open: the place where modules draw boxes and lines. */
@Mixin(DebugRenderer.class)
public abstract class DebugRendererMixin {
    @Inject(method = "emitGizmos", at = @At("TAIL"))
    private void eniock$render3d(Frustum frustum, double camX, double camY, double camZ, float partialTicks, CallbackInfo ci) {
        if (Modules.get() == null || !Utils.canUpdate()) return;
        RenderUtils.updateCenter(partialTicks);
        Eniock.EVENT_BUS.post(Render3DEvent.get(partialTicks, camX, camY, camZ, Utils.frameTime));
    }
}
